package com.example.domain.ml

import com.example.domain.model.TcnLayerSpec
import com.example.domain.model.WindowFeatures
import kotlin.math.exp

data class TcnPrediction(
    val seizureProbability: Float,
    val normalProbability: Float,
    val inferenceTimeMs: Float
)

/**
 * Modular model integration interface.
 * Replace SimulatedTcnDemoModel with a real TensorFlow Lite, PyTorch Mobile,
 * or ONNX Runtime implementation trained on labeled neonatal EEG datasets
 * (e.g., Helsinki NICU EEG or Siena/CHB-MIT adapted single-channel cohorts).
 */
interface SeizureDetectorModel {
    val modelName: String
    val isSimulatedDemo: Boolean
    val architectureSpecs: List<TcnLayerSpec>
    val totalParameters: Int

    fun predictWindow(
        normalizedWindow: FloatArray,
        features: WindowFeatures
    ): TcnPrediction
}

/**
 * Simulated Demo Mode detector.
 * Clearly flagged as simulated: computes deterministic, physiology-inspired
 * probabilities from single-channel rhythmicity, ictal band power, and line length
 * so users can explore the end-to-end pipeline and false-alarm minimization without
 * claiming real clinical model validation.
 */
class SimulatedTcnDemoModel : SeizureDetectorModel {

    override val modelName: String = "LiteTCN-Neo v1 (Simulated Demo Mode)"
    override val isSimulatedDemo: Boolean = true

    override val architectureSpecs: List<TcnLayerSpec> = listOf(
        TcnLayerSpec(
            name = "Input Layer",
            kernelSize = 1,
            dilation = 1,
            channels = 1,
            receptiveFieldSteps = 1,
            paramsCount = 0,
            description = "Normalized single-channel EEG window [B, T, 1]"
        ),
        TcnLayerSpec(
            name = "Causal ResBlock 1",
            kernelSize = 5,
            dilation = 1,
            channels = 16,
            receptiveFieldSteps = 9,
            paramsCount = 368,
            description = "Causal Conv1D (k=5, d=1) + LayerNorm + ReLU + Dropout(0.15) + Residual"
        ),
        TcnLayerSpec(
            name = "Causal ResBlock 2",
            kernelSize = 5,
            dilation = 2,
            channels = 24,
            receptiveFieldSteps = 25,
            paramsCount = 5208,
            description = "Dilated Causal Conv1D (k=5, d=2) + WeightNorm + Residual Skip"
        ),
        TcnLayerSpec(
            name = "Causal ResBlock 3",
            kernelSize = 5,
            dilation = 4,
            channels = 32,
            receptiveFieldSteps = 57,
            paramsCount = 11072,
            description = "Dilated Causal Conv1D (k=5, d=4) capturing multi-second rhythmic discharges"
        ),
        TcnLayerSpec(
            name = "Causal ResBlock 4",
            kernelSize = 5,
            dilation = 8,
            channels = 32,
            receptiveFieldSteps = 121,
            paramsCount = 10304,
            description = "Dilated Causal Conv1D (k=5, d=8) expanding bedside temporal context"
        ),
        TcnLayerSpec(
            name = "Global Avg Pool + Dense Sigmoid",
            kernelSize = 1,
            dilation = 1,
            channels = 1,
            receptiveFieldSteps = 121,
            paramsCount = 33,
            description = "Temporal pooling -> Linear(32->1) -> Sigmoid seizure probability p ∈ [0,1]"
        )
    )

    override val totalParameters: Int = architectureSpecs.sumOf { it.paramsCount }

    override fun predictWindow(
        normalizedWindow: FloatArray,
        features: WindowFeatures
    ): TcnPrediction {
        val startNs = System.nanoTime()

        // Physiology-guided heuristic scoring for realistic demo behavior:
        // True neonatal seizures exhibit sustained rhythmicity in 1.2–5.5 Hz with moderate-high amplitude.
        // Brief high-amplitude artifacts have high RMS & high ZCR, which can trigger isolated raw spikes.
        val rmsScore = ((features.rmsAmplitudeUv - 18.0) / 30.0).coerceIn(0.0, 1.5)
        val ictalRatioScore = (features.ictalBandRatio - 0.36) * 4.2
        val freqMatchScore = if (features.dominantFreqHz in 1.2..5.0) 1.15 else -0.65
        val lineLengthScore = ((features.lineLength - 3.5) / 8.0).coerceIn(-0.6, 1.2)
        val artifactBoost = if (features.rmsAmplitudeUv > 75.0 && features.zeroCrossingRate > 12.0) 0.95 else 0.0

        val logit = -1.35 +
            1.45 * ictalRatioScore +
            1.10 * rmsScore +
            0.90 * freqMatchScore +
            0.65 * lineLengthScore +
            artifactBoost

        val prob = (1.0 / (1.0 + exp(-logit))).toFloat().coerceIn(0.01f, 0.99f)
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000f).coerceAtLeast(0.4f)

        return TcnPrediction(
            seizureProbability = prob,
            normalProbability = 1f - prob,
            inferenceTimeMs = elapsedMs
        )
    }
}

/**
 * Integration Contract Placeholder for a Real Trained TFLite / PyTorch TCN Model.
 * When a trained `.tflite` or `.ptl` artifact is added to `app/src/main/assets/`,
 * implement `SeizureDetectorModel` using `org.tensorflow.lite.Interpreter`
 * or `org.pytorch.Module` with input shape [1, windowSamples, 1].
 */
class ExternalTrainedTcnAdapter(
    private val modelAssetPath: String = "lightweight_tcn_neonatal.tflite"
) : SeizureDetectorModel {

    override val modelName: String = "External Trained TCN ($modelAssetPath)"
    override val isSimulatedDemo: Boolean = false
    override val architectureSpecs: List<TcnLayerSpec> = SimulatedTcnDemoModel().architectureSpecs
    override val totalParameters: Int = SimulatedTcnDemoModel().totalParameters

    override fun predictWindow(
        normalizedWindow: FloatArray,
        features: WindowFeatures
    ): TcnPrediction {
        throw IllegalStateException(
            "No trained model weights bundled at assets/$modelAssetPath. " +
                "Switch to Simulated Demo Mode or bundle a validated .tflite/.ptl TCN model."
        )
    }
}
