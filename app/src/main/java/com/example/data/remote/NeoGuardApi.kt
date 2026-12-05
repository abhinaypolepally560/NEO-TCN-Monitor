package com.example.data.remote

/**
 * Modular REST API contract matching the NeoGuard EEG backend specification.
 * Enables optional integration with a Python/FastAPI server hosting a trained
 * PyTorch or TensorFlow Lightweight TCN model while keeping on-device processing
 * functional offline.
 */
interface NeoGuardApi {

    /** GET /api/health */
    suspend fun healthCheck(): HealthResponse

    /** POST /api/eeg/upload */
    suspend fun uploadEegCsv(request: EegUploadRequest): EegUploadResponse

    /** POST /api/eeg/preprocess */
    suspend fun preprocessEeg(request: EegPreprocessRequest): EegPreprocessResponse

    /** POST /api/eeg/analyze */
    suspend fun analyzeEeg(request: EegAnalyzeRequest): EegAnalyzeResponse

    /** POST /api/detection/predict */
    suspend fun predictWindow(request: DetectionPredictRequest): DetectionPredictResponse

    /** GET /api/monitoring/status */
    suspend fun getMonitoringStatus(): MonitoringStatusResponse

    /** POST /api/monitoring/start */
    suspend fun startMonitoring(request: MonitoringStartRequest): MonitoringStatusResponse

    /** POST /api/monitoring/stop */
    suspend fun stopMonitoring(): MonitoringStatusResponse

    /** GET /api/reports */
    suspend fun getReports(): List<ReportSummaryDto>
}

data class HealthResponse(
    val status: String,
    val modelLoaded: Boolean,
    val modelName: String
)

data class EegUploadRequest(
    val fileName: String,
    val csvContent: String
)

data class EegUploadResponse(
    val sessionId: String,
    val channels: List<String>,
    val samplingRateHz: Double,
    val sampleCount: Int
)

data class EegPreprocessRequest(
    val sessionId: String,
    val channel: String,
    val lowCutHz: Double,
    val highCutHz: Double,
    val removeBaseline: Boolean,
    val normalizeZScore: Boolean,
    val windowSizeSec: Int
)

data class EegPreprocessResponse(
    val sessionId: String,
    val windowsCount: Int,
    val filteredPreview: List<Double>
)

data class EegAnalyzeRequest(
    val sessionId: String,
    val channel: String,
    val probabilityThreshold: Float,
    val minSeizureDurationSec: Float,
    val consecutivePositiveWindows: Int,
    val temporalSmoothingWindows: Int,
    val refractoryPeriodSec: Float
)

data class EegAnalyzeResponse(
    val sessionId: String,
    val rawEventsCount: Int,
    val postProcessedEventsCount: Int,
    val windowProbabilities: List<Float>
)

data class DetectionPredictRequest(
    val normalizedSamples: List<Float>,
    val samplingRateHz: Double
)

data class DetectionPredictResponse(
    val seizureProbability: Float,
    val normalProbability: Float,
    val isSimulatedDemo: Boolean
)

data class MonitoringStartRequest(
    val patientResearchId: String,
    val channel: String
)

data class MonitoringStatusResponse(
    val active: Boolean,
    val elapsedSeconds: Double,
    val latestProbability: Float,
    val statusLabel: String
)

data class ReportSummaryDto(
    val id: String,
    val patientResearchId: String,
    val createdAtIso: String,
    val durationSec: Double,
    val detectedEventsCount: Int
)
