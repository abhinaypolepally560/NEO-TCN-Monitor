package com.example.domain.sim

import com.example.domain.model.CsvParseResult
import com.example.domain.model.MonitoringScenario
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class SimulatedPreset(
    val id: String,
    val title: String,
    val researchPatientId: String,
    val description: String,
    val hasGroundTruth: Boolean,
    val csvData: CsvParseResult.Success
)

object SimulatedEegGenerator {

    fun getPresets(): List<SimulatedPreset> {
        return listOf(
            generateSeizureAndArtifactPreset(),
            generateNormalBackgroundPreset(),
            generateUnlabeledSegmentPreset()
        )
    }

    private fun generateSeizureAndArtifactPreset(): SimulatedPreset {
        val fs = 64.0
        val durationSec = 60
        val totalSamples = (durationSec * fs).toInt()
        val rng = Random(42)

        val timestamps = MutableList(totalSamples) { it / fs }
        val ch1 = MutableList(totalSamples) { 0.0 }
        val ch2 = MutableList(totalSamples) { 0.0 }
        val labels = MutableList(totalSamples) { 0 }

        for (i in 0 until totalSamples) {
            val t = timestamps[i]
            // Baseline neonatal delta/theta background + slow DC wander + slight 50Hz noise
            val baseline = 8.0 * sin(2 * PI * 0.12 * t)
            val background = 14.0 * sin(2 * PI * 1.1 * t) + 7.0 * sin(2 * PI * 3.8 * t) + rng.nextDouble(-4.5, 4.5)

            // Two labeled neonatal seizure epochs: 12–24s and 40–54s
            val inSeizure1 = t in 12.0..24.0
            val inSeizure2 = t in 40.0..54.0

            // Two brief non-seizure motion/electrode artifacts: 5.5–7.0s and 30.5–32.0s
            val inArtifact1 = t in 5.5..7.0
            val inArtifact2 = t in 30.5..32.0

            var signal = baseline + background
            if (inSeizure1 || inSeizure2) {
                labels[i] = 1
                // Rhythmic evolving 2.4 Hz spike-wave neonatal seizure discharge
                signal += 42.0 * sin(2 * PI * 2.4 * t) + 18.0 * sin(2 * PI * 4.8 * t)
            } else if (inArtifact1 || inArtifact2) {
                // High-frequency brief burst that triggers raw threshold without sustained ictal duration
                signal += 95.0 * sin(2 * PI * 14.5 * t) + rng.nextDouble(-35.0, 35.0)
            }

            ch1[i] = signal
            ch2[i] = signal * 0.85 + rng.nextDouble(-3.0, 3.0)
        }

        return SimulatedPreset(
            id = "preset_seizure_artifact",
            title = "Simulated NICU Seizure + Artifacts (Labeled)",
            researchPatientId = "RES-NEO-101",
            description = "60s synthetic single-channel EEG with 2 rhythmic ictal epochs (12–24s, 40–54s) and 2 brief motion artifacts (6s, 31s) for testing false alarm minimization.",
            hasGroundTruth = true,
            csvData = CsvParseResult.Success(
                fileName = "sim_nicus_seizure_labeled.csv",
                availableChannels = listOf("C3_P3_uV", "C4_P4_uV"),
                timestampsSec = timestamps,
                channelMap = mapOf("C3_P3_uV" to ch1, "C4_P4_uV" to ch2),
                groundTruthLabels = labels,
                estimatedSamplingRateHz = fs,
                warnings = listOf("Simulated research dataset with synthetic ground-truth labels.")
            )
        )
    }

    private fun generateNormalBackgroundPreset(): SimulatedPreset {
        val fs = 64.0
        val durationSec = 48
        val totalSamples = (durationSec * fs).toInt()
        val rng = Random(99)

        val timestamps = MutableList(totalSamples) { it / fs }
        val ch1 = MutableList(totalSamples) { 0.0 }
        val labels = MutableList(totalSamples) { 0 }

        for (i in 0 until totalSamples) {
            val t = timestamps[i]
            val envelope = 0.6 + 0.4 * sin(2 * PI * 0.15 * t)
            val quietSleep = envelope * (13.0 * sin(2 * PI * 0.9 * t) + 8.0 * sin(2 * PI * 2.1 * t)) +
                rng.nextDouble(-3.5, 3.5)
            ch1[i] = quietSleep + 5.0 * sin(2 * PI * 0.08 * t)
        }

        return SimulatedPreset(
            id = "preset_normal_sleep",
            title = "Simulated Normal Quiet Sleep (Labeled)",
            researchPatientId = "RES-NEO-102",
            description = "48s synthetic Tracé Alternant normal neonatal background without ictal discharges.",
            hasGroundTruth = true,
            csvData = CsvParseResult.Success(
                fileName = "sim_normal_trace_alternant.csv",
                availableChannels = listOf("Fp1_C3_uV"),
                timestampsSec = timestamps,
                channelMap = mapOf("Fp1_C3_uV" to ch1),
                groundTruthLabels = labels,
                estimatedSamplingRateHz = fs,
                warnings = listOf("Simulated normal baseline dataset (all labels = 0).")
            )
        )
    }

    private fun generateUnlabeledSegmentPreset(): SimulatedPreset {
        val fs = 64.0
        val durationSec = 44
        val totalSamples = (durationSec * fs).toInt()
        val rng = Random(123)

        val timestamps = MutableList(totalSamples) { it / fs }
        val ch1 = MutableList(totalSamples) { 0.0 }

        for (i in 0 until totalSamples) {
            val t = timestamps[i]
            var signal = 11.0 * sin(2 * PI * 1.3 * t) + 6.0 * sin(2 * PI * 3.1 * t) + rng.nextDouble(-4.0, 4.0)
            if (t in 16.0..28.0) {
                signal += 36.0 * sin(2 * PI * 2.6 * t) + 14.0 * sin(2 * PI * 5.2 * t)
            }
            ch1[i] = signal
        }

        return SimulatedPreset(
            id = "preset_unlabeled",
            title = "Simulated Unlabeled Bedside Stream",
            researchPatientId = "RES-NEO-103",
            description = "44s unlabeled recording demonstrating that Sensitivity/Precision/F1 are withheld without ground-truth labels.",
            hasGroundTruth = false,
            csvData = CsvParseResult.Success(
                fileName = "sim_unlabeled_bedside.csv",
                availableChannels = listOf("Cz_C4_uV"),
                timestampsSec = timestamps,
                channelMap = mapOf("Cz_C4_uV" to ch1),
                groundTruthLabels = null,
                estimatedSamplingRateHz = fs,
                warnings = listOf("No ground-truth label column present in this file.")
            )
        )
    }

    fun generateLiveSample(
        timeSec: Double,
        scenario: MonitoringScenario,
        rng: Random = Random.Default
    ): Double {
        val base = 12.0 * sin(2 * PI * 1.1 * timeSec) +
            6.5 * sin(2 * PI * 3.5 * timeSec) +
            rng.nextDouble(-4.0, 4.0)

        return when (scenario) {
            MonitoringScenario.NORMAL_BACKGROUND -> base
            MonitoringScenario.ARTIFACT_BURST -> {
                // Periodic 1.5s motion artifact burst every 10s
                val cycle = timeSec % 10.0
                if (cycle in 3.0..4.4) {
                    base + 88.0 * sin(2 * PI * 15.0 * timeSec) + rng.nextDouble(-25.0, 25.0)
                } else {
                    base
                }
            }
            MonitoringScenario.EVOLVING_SEIZURE -> {
                // Rhythmic 2.5 Hz ictal waveform
                base + 44.0 * sin(2 * PI * 2.5 * timeSec) + 18.0 * sin(2 * PI * 5.0 * timeSec)
            }
        }
    }
}
