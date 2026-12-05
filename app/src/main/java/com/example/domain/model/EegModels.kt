package com.example.domain.model

enum class EventClassification {
    NORMAL,
    ARTIFACT_REJECTED,
    SEIZURE_SUSPECTED,
    SEIZURE_CONFIRMED
}

enum class MonitoringScenario(val displayName: String, val subtitle: String) {
    NORMAL_BACKGROUND("Normal Tracé Alternant", "Quiet neonatal sleep baseline with low seizure probability"),
    ARTIFACT_BURST("Motion & Electrode Artifact", "High-amplitude transient spikes suppressed by false alarm logic"),
    EVOLVING_SEIZURE("Evolving Neonatal Seizure", "Rhythmic 2–3 Hz spike-and-wave discharge exceeding duration gate")
}

data class PreprocessConfig(
    val samplingRateHz: Double = 64.0,
    val lowCutHz: Double = 0.5,
    val highCutHz: Double = 30.0,
    val removeBaseline: Boolean = true,
    val normalizeZScore: Boolean = true,
    val windowSizeSec: Int = 4,
    val overlapRatio: Float = 0.5f
)

data class FalseAlarmConfig(
    val probabilityThreshold: Float = 0.65f,
    val minSeizureDurationSec: Float = 8.0f,
    val consecutivePositiveWindows: Int = 3,
    val temporalSmoothingWindows: Int = 3,
    val refractoryPeriodSec: Float = 12.0f
)

data class EegChannelData(
    val sourceName: String,
    val channelName: String,
    val samplingRateHz: Double,
    val timestampsSec: List<Double>,
    val rawMicroVolts: List<Double>,
    val filteredMicroVolts: List<Double>,
    val normalizedValues: List<Double>,
    val groundTruthLabels: List<Int>? = null
)

data class WindowFeatures(
    val rmsAmplitudeUv: Double,
    val lineLength: Double,
    val dominantFreqHz: Double,
    val zeroCrossingRate: Double,
    val ictalBandRatio: Double
)

data class EegWindow(
    val index: Int,
    val startSec: Double,
    val endSec: Double,
    val samples: List<Float>,
    val features: WindowFeatures,
    val rawProbability: Float,
    val smoothedProbability: Float,
    val rawDetected: Boolean,
    val postProcessedDetected: Boolean,
    val groundTruthLabel: Int? = null
)

data class DetectionEvent(
    val id: String,
    val startSec: Double,
    val endSec: Double,
    val peakProbability: Float,
    val confidence: Float,
    val classification: EventClassification,
    val isPostProcessed: Boolean,
    val description: String
)

data class EvaluationMetrics(
    val hasGroundTruth: Boolean,
    val sensitivity: Float?,
    val specificity: Float?,
    val precision: Float?,
    val recall: Float?,
    val f1Score: Float?,
    val rawFalseAlarms: Int,
    val postFalseAlarms: Int,
    val rawEventsCount: Int,
    val postEventsCount: Int,
    val falseAlarmReductionPct: Float
)

data class TcnLayerSpec(
    val name: String,
    val kernelSize: Int,
    val dilation: Int,
    val channels: Int,
    val receptiveFieldSteps: Int,
    val paramsCount: Int,
    val description: String
)

data class AnalysisResultBundle(
    val patientResearchId: String,
    val channelData: EegChannelData,
    val preprocessConfig: PreprocessConfig,
    val falseAlarmConfig: FalseAlarmConfig,
    val windows: List<EegWindow>,
    val rawEvents: List<DetectionEvent>,
    val postProcessedEvents: List<DetectionEvent>,
    val evaluationMetrics: EvaluationMetrics,
    val modelModeLabel: String,
    val isSimulatedDemo: Boolean
)

sealed class CsvParseResult {
    data class Success(
        val fileName: String,
        val availableChannels: List<String>,
        val timestampsSec: List<Double>,
        val channelMap: Map<String, List<Double>>,
        val groundTruthLabels: List<Int>?,
        val estimatedSamplingRateHz: Double,
        val warnings: List<String>
    ) : CsvParseResult()

    data class Error(val message: String) : CsvParseResult()
}
