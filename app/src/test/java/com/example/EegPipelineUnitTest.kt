package com.example

import com.example.domain.dsp.EegSignalProcessor
import com.example.domain.dsp.FalseAlarmReducer
import com.example.domain.ml.SimulatedTcnDemoModel
import com.example.domain.model.CsvParseResult
import com.example.domain.model.EegWindow
import com.example.domain.model.FalseAlarmConfig
import com.example.domain.model.PreprocessConfig
import com.example.domain.sim.SimulatedEegGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EegPipelineUnitTest {

    @Test
    fun csvParser_rejectsEmptyAndCorruptedFiles() {
        val emptyResult = EegSignalProcessor.parseCsv("   ", "empty.csv")
        assertTrue(emptyResult is CsvParseResult.Error)

        val corruptedCsv = buildString {
            appendLine("time_sec,C3_P3")
            repeat(40) { idx ->
                appendLine("$idx,not_a_number")
            }
        }
        val corruptedResult = EegSignalProcessor.parseCsv(corruptedCsv, "bad.csv")
        assertTrue(corruptedResult is CsvParseResult.Error)
    }

    @Test
    fun csvParser_parsesValidSingleChannelCsvWithLabels() {
        val validCsv = buildString {
            appendLine("time_sec,C3_P3_uV,label")
            for (i in 0 until 128) {
                val t = i / 64.0
                val v = 12.0 * kotlin.math.sin(2.0 * Math.PI * 2.0 * t)
                val label = if (i >= 64) 1 else 0
                appendLine("$t,$v,$label")
            }
        }
        val result = EegSignalProcessor.parseCsv(validCsv, "sample.csv")
        assertTrue(result is CsvParseResult.Success)
        val success = result as CsvParseResult.Success
        assertEquals(listOf("C3_P3_uV"), success.availableChannels)
        assertNotNull(success.groundTruthLabels)
        assertEquals(128, success.timestampsSec.size)
    }

    @Test
    fun falseAlarmReducer_suppressesTransientArtifactAndWithholdsMetricsWhenUnlabeled() {
        val presets = SimulatedEegGenerator.getPresets()
        val labeledPreset = presets.first { it.hasGroundTruth }
        val unlabeledPreset = presets.first { !it.hasGroundTruth }

        val model = SimulatedTcnDemoModel()
        val cfg = PreprocessConfig(samplingRateHz = labeledPreset.csvData.estimatedSamplingRateHz)

        val labeledChannel = EegSignalProcessor.preprocessChannel(
            sourceName = labeledPreset.csvData.fileName,
            channelName = labeledPreset.csvData.availableChannels.first(),
            timestampsSec = labeledPreset.csvData.timestampsSec,
            rawSignal = labeledPreset.csvData.channelMap.values.first(),
            groundTruthLabels = labeledPreset.csvData.groundTruthLabels,
            config = cfg
        )
        val segments = EegSignalProcessor.segmentWindows(labeledChannel, cfg)
        val windows = segments.mapIndexed { idx, (range, feats) ->
            val slice = labeledChannel.normalizedValues.subList(range.first, range.last + 1)
                .map { it.toFloat() }.toFloatArray()
            val pred = model.predictWindow(slice, feats)
            val gtSlice = labeledChannel.groundTruthLabels!!.subList(range.first, range.last + 1)
            val gt = if (gtSlice.count { it == 1 } >= gtSlice.size / 2) 1 else 0
            EegWindow(
                index = idx,
                startSec = labeledChannel.timestampsSec[range.first],
                endSec = labeledChannel.timestampsSec[range.last],
                samples = slice.take(32),
                features = feats,
                rawProbability = pred.seizureProbability,
                smoothedProbability = pred.seizureProbability,
                rawDetected = false,
                postProcessedDetected = false,
                groundTruthLabel = gt
            )
        }

        val postLabeled = FalseAlarmReducer.apply(windows, FalseAlarmConfig())
        assertTrue(postLabeled.metrics.hasGroundTruth)
        assertNotNull(postLabeled.metrics.f1Score)
        assertTrue(postLabeled.metrics.rawEventsCount >= postLabeled.metrics.postEventsCount)

        // Unlabeled windows must never fabricate Sensitivity/Precision/F1
        val unlabeledWindows = windows.map { it.copy(groundTruthLabel = null) }
        val postUnlabeled = FalseAlarmReducer.apply(unlabeledWindows, FalseAlarmConfig())
        assertFalse(postUnlabeled.metrics.hasGroundTruth)
        assertNull(postUnlabeled.metrics.sensitivity)
        assertNull(postUnlabeled.metrics.f1Score)
        assertNotNull(unlabeledPreset)
    }
}
