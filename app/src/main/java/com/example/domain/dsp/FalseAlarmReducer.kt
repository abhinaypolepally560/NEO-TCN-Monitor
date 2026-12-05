package com.example.domain.dsp

import com.example.domain.model.DetectionEvent
import com.example.domain.model.EegWindow
import com.example.domain.model.EvaluationMetrics
import com.example.domain.model.EventClassification
import com.example.domain.model.FalseAlarmConfig
import kotlin.math.max

data class PostProcessOutput(
    val updatedWindows: List<EegWindow>,
    val rawEvents: List<DetectionEvent>,
    val postProcessedEvents: List<DetectionEvent>,
    val metrics: EvaluationMetrics
)

object FalseAlarmReducer {

    fun apply(
        windows: List<EegWindow>,
        config: FalseAlarmConfig
    ): PostProcessOutput {
        if (windows.isEmpty()) {
            return PostProcessOutput(
                updatedWindows = emptyList(),
                rawEvents = emptyList(),
                postProcessedEvents = emptyList(),
                metrics = EvaluationMetrics(
                    hasGroundTruth = false,
                    sensitivity = null,
                    specificity = null,
                    precision = null,
                    recall = null,
                    f1Score = null,
                    rawFalseAlarms = 0,
                    postFalseAlarms = 0,
                    rawEventsCount = 0,
                    postEventsCount = 0,
                    falseAlarmReductionPct = 0f
                )
            )
        }

        // 1. Causal temporal moving-average smoothing
        val kSmooth = config.temporalSmoothingWindows.coerceAtLeast(1)
        val smoothedProbs = windows.indices.map { i ->
            val from = max(0, i - kSmooth + 1)
            val slice = windows.subList(from, i + 1)
            slice.map { it.rawProbability }.average().toFloat()
        }

        // 2. Raw threshold flags vs smoothed threshold flags
        val rawPositive = windows.map { it.rawProbability >= config.probabilityThreshold }
        val smoothedPositive = smoothedProbs.map { it >= config.probabilityThreshold }

        // 3. Consecutive positive window gate
        val reqConsecutive = config.consecutivePositiveWindows.coerceAtLeast(1)
        val consecutivePassed = BooleanArray(windows.size) { false }
        var runLength = 0
        for (i in windows.indices) {
            if (smoothedPositive[i]) {
                runLength++
                if (runLength >= reqConsecutive) {
                    val markFrom = (i - reqConsecutive + 1).coerceAtLeast(0)
                    for (j in markFrom..i) {
                        consecutivePassed[j] = true
                    }
                }
            } else {
                runLength = 0
            }
        }

        // Group raw events (before false-alarm suppression)
        val rawEvents = groupEvents(
            windows = windows,
            flags = rawPositive,
            probs = windows.map { it.rawProbability },
            isPostProcessed = false
        )

        // 4. Group consecutive-passed spans and enforce minimum seizure duration + refractory period
        val candidateSpans = extractSpans(consecutivePassed)
        val acceptedWindows = BooleanArray(windows.size) { false }
        val postEvents = mutableListOf<DetectionEvent>()
        var lastAlertEndSec = Double.NEGATIVE_INFINITY
        var eventCounter = 1

        for (span in candidateSpans) {
            val startSec = windows[span.first].startSec
            val endSec = windows[span.last].endSec
            val duration = endSec - startSec

            if (duration < config.minSeizureDurationSec) {
                continue
            }
            if (startSec - lastAlertEndSec < config.refractoryPeriodSec) {
                // Within refractory period: merge/suppress redundant alert
                continue
            }

            for (idx in span) {
                acceptedWindows[idx] = true
            }
            lastAlertEndSec = endSec
            val peak = span.maxOf { smoothedProbs[it] }
            postEvents.add(
                DetectionEvent(
                    id = "FA-EVT-$eventCounter",
                    startSec = startSec,
                    endSec = endSec,
                    peakProbability = peak,
                    confidence = (peak * 0.96f).coerceIn(0f, 1f),
                    classification = EventClassification.SEIZURE_CONFIRMED,
                    isPostProcessed = true,
                    description = "Sustained ictal activity (${String.format("%.1f", duration)}s) validated across $reqConsecutive+ windows"
                )
            )
            eventCounter++
        }

        val updatedWindows = windows.mapIndexed { i, w ->
            w.copy(
                smoothedProbability = smoothedProbs[i],
                rawDetected = rawPositive[i],
                postProcessedDetected = acceptedWindows[i]
            )
        }

        val metrics = computeMetrics(
            windows = updatedWindows,
            rawEvents = rawEvents,
            postEvents = postEvents
        )

        return PostProcessOutput(
            updatedWindows = updatedWindows,
            rawEvents = rawEvents,
            postProcessedEvents = postEvents,
            metrics = metrics
        )
    }

    private fun extractSpans(flags: BooleanArray): List<IntRange> {
        val spans = mutableListOf<IntRange>()
        var start: Int? = null
        for (i in flags.indices) {
            if (flags[i] && start == null) {
                start = i
            } else if (!flags[i] && start != null) {
                spans.add(start until i)
                start = null
            }
        }
        if (start != null) {
            spans.add(start until flags.size)
        }
        return spans
    }

    private fun groupEvents(
        windows: List<EegWindow>,
        flags: List<Boolean>,
        probs: List<Float>,
        isPostProcessed: Boolean
    ): List<DetectionEvent> {
        val spans = extractSpans(flags.toBooleanArray())
        return spans.mapIndexed { idx, span ->
            val startSec = windows[span.first].startSec
            val endSec = windows[span.last].endSec
            val peak = span.maxOf { probs[it] }
            DetectionEvent(
                id = if (isPostProcessed) "POST-${idx + 1}" else "RAW-${idx + 1}",
                startSec = startSec,
                endSec = endSec,
                peakProbability = peak,
                confidence = peak,
                classification = if (isPostProcessed) EventClassification.SEIZURE_CONFIRMED else EventClassification.SEIZURE_SUSPECTED,
                isPostProcessed = isPostProcessed,
                description = "Raw threshold crossing (${String.format("%.1f", endSec - startSec)}s)"
            )
        }
    }

    private fun computeMetrics(
        windows: List<EegWindow>,
        rawEvents: List<DetectionEvent>,
        postEvents: List<DetectionEvent>
    ): EvaluationMetrics {
        val hasLabels = windows.all { it.groundTruthLabel != null }
        if (!hasLabels) {
            val suppressed = (rawEvents.size - postEvents.size).coerceAtLeast(0)
            val reductionPct = if (rawEvents.isNotEmpty()) {
                (suppressed.toFloat() / rawEvents.size.toFloat()) * 100f
            } else {
                0f
            }
            return EvaluationMetrics(
                hasGroundTruth = false,
                sensitivity = null,
                specificity = null,
                precision = null,
                recall = null,
                f1Score = null,
                rawFalseAlarms = 0,
                postFalseAlarms = 0,
                rawEventsCount = rawEvents.size,
                postEventsCount = postEvents.size,
                falseAlarmReductionPct = reductionPct
            )
        }

        var tp = 0
        var tn = 0
        var fp = 0
        var fn = 0
        for (w in windows) {
            val truth = w.groundTruthLabel == 1
            val pred = w.postProcessedDetected
            when {
                truth && pred -> tp++
                !truth && !pred -> tn++
                !truth && pred -> fp++
                truth && !pred -> fn++
            }
        }

        // Event-level false alarms (events overlapping zero ground-truth seizure windows)
        val rawFalseAlarms = rawEvents.count { evt ->
            windows.none { w ->
                w.groundTruthLabel == 1 && w.endSec > evt.startSec && w.startSec < evt.endSec
            }
        }
        val postFalseAlarms = postEvents.count { evt ->
            windows.none { w ->
                w.groundTruthLabel == 1 && w.endSec > evt.startSec && w.startSec < evt.endSec
            }
        }

        val sensitivity = if (tp + fn > 0) tp.toFloat() / (tp + fn) else null
        val specificity = if (tn + fp > 0) tn.toFloat() / (tn + fp) else null
        val precision = if (tp + fp > 0) tp.toFloat() / (tp + fp) else 0f
        val recall = sensitivity ?: 0f
        val f1 = if (precision + recall > 0f) (2f * precision * recall) / (precision + recall) else 0f

        val reductionPct = if (rawFalseAlarms > 0) {
            ((rawFalseAlarms - postFalseAlarms).toFloat() / rawFalseAlarms.toFloat() * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }

        return EvaluationMetrics(
            hasGroundTruth = true,
            sensitivity = sensitivity,
            specificity = specificity,
            precision = precision,
            recall = recall,
            f1Score = f1,
            rawFalseAlarms = rawFalseAlarms,
            postFalseAlarms = postFalseAlarms,
            rawEventsCount = rawEvents.size,
            postEventsCount = postEvents.size,
            falseAlarmReductionPct = reductionPct
        )
    }
}
