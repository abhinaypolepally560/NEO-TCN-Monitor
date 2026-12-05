package com.example.data.repository

import com.example.data.local.AnalysisSessionDao
import com.example.data.local.AnalysisSessionEntity
import com.example.domain.dsp.EegSignalProcessor
import com.example.domain.dsp.FalseAlarmReducer
import com.example.domain.ml.SeizureDetectorModel
import com.example.domain.ml.SimulatedTcnDemoModel
import com.example.domain.model.AnalysisResultBundle
import com.example.domain.model.CsvParseResult
import com.example.domain.model.EegWindow
import com.example.domain.model.FalseAlarmConfig
import com.example.domain.model.PreprocessConfig
import com.example.domain.sim.SimulatedEegGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SessionRepository(
    private val dao: AnalysisSessionDao,
    private val model: SeizureDetectorModel = SimulatedTcnDemoModel()
) {
    val sessionsFlow: Flow<List<AnalysisSessionEntity>> = dao.observeAllSessions()

    suspend fun ensureSeededDemoSessions() = withContext(Dispatchers.IO) {
        if (dao.countSessions() > 0) return@withContext

        val now = System.currentTimeMillis()
        val preset = SimulatedEegGenerator.getPresets().first()
        val bundle = analyzeChannel(
            patientResearchId = preset.researchPatientId,
            csvData = preset.csvData,
            channelName = preset.csvData.availableChannels.first(),
            preprocessConfig = PreprocessConfig(samplingRateHz = preset.csvData.estimatedSamplingRateHz),
            falseAlarmConfig = FalseAlarmConfig()
        )
        dao.insertSession(
            buildSessionEntity(
                bundle = bundle,
                sessionTitle = "NICU Bedside Simulation #01 (Demo)",
                createdAtMillis = now - 3_600_000L
            )
        )

        val normalPreset = SimulatedEegGenerator.getPresets()[1]
        val normalBundle = analyzeChannel(
            patientResearchId = normalPreset.researchPatientId,
            csvData = normalPreset.csvData,
            channelName = normalPreset.csvData.availableChannels.first(),
            preprocessConfig = PreprocessConfig(samplingRateHz = normalPreset.csvData.estimatedSamplingRateHz),
            falseAlarmConfig = FalseAlarmConfig()
        )
        dao.insertSession(
            buildSessionEntity(
                bundle = normalBundle,
                sessionTitle = "Quiet Sleep Baseline Check (Demo)",
                createdAtMillis = now - 86_400_000L
            )
        )
    }

    suspend fun analyzeChannel(
        patientResearchId: String,
        csvData: CsvParseResult.Success,
        channelName: String,
        preprocessConfig: PreprocessConfig,
        falseAlarmConfig: FalseAlarmConfig
    ): AnalysisResultBundle = withContext(Dispatchers.Default) {
        val rawSignal = csvData.channelMap[channelName]
            ?: csvData.channelMap.values.first()

        val channelData = EegSignalProcessor.preprocessChannel(
            sourceName = csvData.fileName,
            channelName = channelName,
            timestampsSec = csvData.timestampsSec,
            rawSignal = rawSignal,
            groundTruthLabels = csvData.groundTruthLabels,
            config = preprocessConfig
        )

        val segments = EegSignalProcessor.segmentWindows(channelData, preprocessConfig)
        val rawWindows = segments.mapIndexed { idx, (range, features) ->
            val normSlice = channelData.normalizedValues.subList(range.first, range.last + 1)
                .map { it.toFloat() }
                .toFloatArray()
            val pred = model.predictWindow(normSlice, features)

            val labelSlice = channelData.groundTruthLabels?.subList(range.first, range.last + 1)
            val windowTruth = labelSlice?.let { slice ->
                if (slice.count { it == 1 } >= slice.size / 2) 1 else 0
            }

            EegWindow(
                index = idx,
                startSec = channelData.timestampsSec[range.first],
                endSec = channelData.timestampsSec[range.last],
                samples = normSlice.take(64),
                features = features,
                rawProbability = pred.seizureProbability,
                smoothedProbability = pred.seizureProbability,
                rawDetected = false,
                postProcessedDetected = false,
                groundTruthLabel = windowTruth
            )
        }

        val postOutput = FalseAlarmReducer.apply(rawWindows, falseAlarmConfig)

        AnalysisResultBundle(
            patientResearchId = patientResearchId,
            channelData = channelData,
            preprocessConfig = preprocessConfig,
            falseAlarmConfig = falseAlarmConfig,
            windows = postOutput.updatedWindows,
            rawEvents = postOutput.rawEvents,
            postProcessedEvents = postOutput.postProcessedEvents,
            evaluationMetrics = postOutput.metrics,
            modelModeLabel = model.modelName,
            isSimulatedDemo = model.isSimulatedDemo
        )
    }

    suspend fun saveAnalysisSession(
        bundle: AnalysisResultBundle,
        title: String
    ): Long = withContext(Dispatchers.IO) {
        dao.insertSession(
            buildSessionEntity(
                bundle = bundle,
                sessionTitle = title,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveCustomSession(entity: AnalysisSessionEntity): Long = withContext(Dispatchers.IO) {
        dao.insertSession(entity)
    }

    suspend fun deleteSession(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteSession(id)
    }

    private fun buildSessionEntity(
        bundle: AnalysisResultBundle,
        sessionTitle: String,
        createdAtMillis: Long
    ): AnalysisSessionEntity {
        val durationSec = bundle.channelData.timestampsSec.lastOrNull() ?: 0.0
        val peakProb = bundle.windows.maxOfOrNull { it.smoothedProbability } ?: 0f
        val durationHours = (durationSec / 3600.0).coerceAtLeast(1.0 / 60.0)
        val faRatePerHour = if (bundle.evaluationMetrics.hasGroundTruth) {
            (bundle.evaluationMetrics.postFalseAlarms / durationHours).toFloat()
        } else {
            0f
        }

        val csvBuilder = StringBuilder()
        csvBuilder.appendLine("window_index,start_sec,end_sec,rms_uV,dom_freq_hz,raw_prob,smoothed_prob,raw_alert,post_alert,ground_truth")
        bundle.windows.forEach { w ->
            csvBuilder.appendLine(
                "${w.index},${String.format("%.2f", w.startSec)},${String.format("%.2f", w.endSec)}," +
                    "${String.format("%.2f", w.features.rmsAmplitudeUv)},${String.format("%.2f", w.features.dominantFreqHz)}," +
                    "${String.format("%.4f", w.rawProbability)},${String.format("%.4f", w.smoothedProbability)}," +
                    "${if (w.rawDetected) 1 else 0},${if (w.postProcessedDetected) 1 else 0},${w.groundTruthLabel ?: ""}"
            )
        }

        return AnalysisSessionEntity(
            patientResearchId = bundle.patientResearchId,
            sessionTitle = sessionTitle,
            channelName = bundle.channelData.channelName,
            createdAtMillis = createdAtMillis,
            durationSec = durationSec,
            windowsAnalyzed = bundle.windows.size,
            rawDetectionsCount = bundle.rawEvents.size,
            postProcessedEventsCount = bundle.postProcessedEvents.size,
            peakSeizureProb = peakProb,
            falseAlarmRatePerHour = faRatePerHour,
            modelMode = bundle.modelModeLabel,
            hasGroundTruth = bundle.evaluationMetrics.hasGroundTruth,
            sensitivity = bundle.evaluationMetrics.sensitivity,
            specificity = bundle.evaluationMetrics.specificity,
            f1Score = bundle.evaluationMetrics.f1Score,
            summaryCsvText = csvBuilder.toString()
        )
    }
}
