package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AnalysisSessionEntity
import com.example.data.local.NeoGuardDatabase
import com.example.data.repository.SessionRepository
import com.example.domain.dsp.EegSignalProcessor
import com.example.domain.dsp.FalseAlarmReducer
import com.example.domain.ml.SimulatedTcnDemoModel
import com.example.domain.model.AnalysisResultBundle
import com.example.domain.model.CsvParseResult
import com.example.domain.model.DetectionEvent
import com.example.domain.model.EventClassification
import com.example.domain.model.FalseAlarmConfig
import com.example.domain.model.MonitoringScenario
import com.example.domain.model.PreprocessConfig
import com.example.domain.sim.SimulatedEegGenerator
import com.example.domain.sim.SimulatedPreset
import com.example.util.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LiveMonitoringState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val scenario: MonitoringScenario = MonitoringScenario.NORMAL_BACKGROUND,
    val elapsedSeconds: Double = 0.0,
    val waveformBuffer: List<Double> = List(256) { 0.0 },
    val probabilityHistory: List<Float> = emptyList(),
    val currentSeizureProbability: Float = 0.08f,
    val smoothedProbability: Float = 0.08f,
    val statusLabel: String = "STANDBY",
    val statusClassification: EventClassification = EventClassification.NORMAL,
    val liveEvents: List<DetectionEvent> = emptyList(),
    val notificationBanner: String? = null,
    val windowsEvaluated: Int = 0
)

data class NeoGuardUiState(
    val presets: List<SimulatedPreset> = SimulatedEegGenerator.getPresets(),
    val activeCsv: CsvParseResult.Success? = null,
    val selectedChannel: String = "",
    val patientResearchId: String = "RES-NEO-101",
    val preprocessConfig: PreprocessConfig = PreprocessConfig(),
    val falseAlarmConfig: FalseAlarmConfig = FalseAlarmConfig(),
    val analysisBundle: AnalysisResultBundle? = null,
    val isAnalyzing: Boolean = false,
    val uploadError: String? = null,
    val statusMessage: String? = null,
    val showRawOverlay: Boolean = true,
    val selectedTcnLayerIndex: Int = 1,
    val liveMonitor: LiveMonitoringState = LiveMonitoringState()
)

class NeoGuardViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NeoGuardDatabase.getInstance(application)
    private val tcnModel = SimulatedTcnDemoModel()
    private val repository = SessionRepository(database.analysisSessionDao(), tcnModel)

    val savedSessions: StateFlow<List<AnalysisSessionEntity>> = repository.sessionsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(NeoGuardUiState())
    val uiState: StateFlow<NeoGuardUiState> = _uiState.asStateFlow()

    val modelSpecs = tcnModel.architectureSpecs
    val totalModelParams = tcnModel.totalParameters

    private var monitorJob: Job? = null
    private val liveRawRingBuffer = ArrayDeque<Double>(512)
    private val liveProbBuffer = ArrayDeque<Float>(24)
    private var lastLiveAlertSec = -100.0
    private var consecutiveLiveHigh = 0

    init {
        val defaultPreset = _uiState.value.presets.first()
        viewModelScope.launch {
            repository.ensureSeededDemoSessions()
            loadPresetAndAnalyze(defaultPreset)
        }
    }

    fun loadPresetAndAnalyze(preset: SimulatedPreset) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeCsv = preset.csvData,
                    selectedChannel = preset.csvData.availableChannels.first(),
                    patientResearchId = preset.researchPatientId,
                    preprocessConfig = it.preprocessConfig.copy(
                        samplingRateHz = preset.csvData.estimatedSamplingRateHz
                    ),
                    uploadError = null
                )
            }
            runAnalysis(saveToHistory = false)
        }
    }

    fun importCsvFromUri(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, uploadError = null, statusMessage = null) }
            val result = withContext(Dispatchers.IO) {
                try {
                    val content = getApplication<Application>().contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: return@withContext CsvParseResult.Error("Unable to read the selected file.")
                    EegSignalProcessor.parseCsv(content, displayName)
                } catch (e: Exception) {
                    CsvParseResult.Error("Failed to parse file: ${e.message ?: "Unknown I/O error"}")
                }
            }

            when (result) {
                is CsvParseResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            uploadError = result.message
                        )
                    }
                }
                is CsvParseResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeCsv = result,
                            selectedChannel = result.availableChannels.first(),
                            patientResearchId = "RES-CSV-${(100..999).random()}",
                            preprocessConfig = it.preprocessConfig.copy(
                                samplingRateHz = result.estimatedSamplingRateHz
                            ),
                            uploadError = null,
                            statusMessage = "Loaded ${result.fileName} (${result.timestampsSec.size} samples)"
                        )
                    }
                    runAnalysis(saveToHistory = true)
                }
            }
        }
    }

    fun selectChannel(channel: String) {
        _uiState.update { it.copy(selectedChannel = channel) }
    }

    fun updatePreprocessConfig(transform: (PreprocessConfig) -> PreprocessConfig) {
        _uiState.update { it.copy(preprocessConfig = transform(it.preprocessConfig)) }
    }

    fun toggleRawOverlay(show: Boolean) {
        _uiState.update { it.copy(showRawOverlay = show) }
    }

    fun selectTcnLayer(index: Int) {
        _uiState.update { it.copy(selectedTcnLayerIndex = index) }
    }

    fun runAnalysis(saveToHistory: Boolean = true) {
        val state = _uiState.value
        val csv = state.activeCsv ?: return
        val channel = state.selectedChannel.ifBlank { csv.availableChannels.first() }

        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, uploadError = null) }
            val bundle = repository.analyzeChannel(
                patientResearchId = state.patientResearchId,
                csvData = csv,
                channelName = channel,
                preprocessConfig = state.preprocessConfig,
                falseAlarmConfig = state.falseAlarmConfig
            )
            if (saveToHistory) {
                repository.saveAnalysisSession(
                    bundle = bundle,
                    title = "EEG Analysis: ${csv.fileName}"
                )
            }
            _uiState.update {
                it.copy(
                    analysisBundle = bundle,
                    isAnalyzing = false,
                    statusMessage = "Analyzed ${bundle.windows.size} windows on $channel (${bundle.postProcessedEvents.size} confirmed event(s))."
                )
            }
        }
    }

    fun updateFalseAlarmConfig(transform: (FalseAlarmConfig) -> FalseAlarmConfig) {
        val newConfig = transform(_uiState.value.falseAlarmConfig)
        val currentBundle = _uiState.value.analysisBundle
        if (currentBundle == null) {
            _uiState.update { it.copy(falseAlarmConfig = newConfig) }
            return
        }

        val postOutput = FalseAlarmReducer.apply(currentBundle.windows, newConfig)
        _uiState.update {
            it.copy(
                falseAlarmConfig = newConfig,
                analysisBundle = currentBundle.copy(
                    falseAlarmConfig = newConfig,
                    windows = postOutput.updatedWindows,
                    rawEvents = postOutput.rawEvents,
                    postProcessedEvents = postOutput.postProcessedEvents,
                    evaluationMetrics = postOutput.metrics
                )
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null, uploadError = null) }
    }

    // --- Live Continuous Bedside Monitoring Simulation ---

    fun setMonitoringScenario(scenario: MonitoringScenario) {
        _uiState.update {
            it.copy(liveMonitor = it.liveMonitor.copy(scenario = scenario))
        }
    }

    fun startMonitoring() {
        val current = _uiState.value.liveMonitor
        if (current.isRunning && !current.isPaused) return

        if (!current.isRunning) {
            liveRawRingBuffer.clear()
            repeat(256) { liveRawRingBuffer.addLast(0.0) }
            liveProbBuffer.clear()
            lastLiveAlertSec = -100.0
            consecutiveLiveHigh = 0
        }

        _uiState.update {
            it.copy(
                liveMonitor = it.liveMonitor.copy(
                    isRunning = true,
                    isPaused = false,
                    statusLabel = "MONITORING (SIMULATED)",
                    notificationBanner = null
                )
            )
        }

        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            var tick = 0
            val dtSec = 0.0625 // 16 ticks/sec, advancing 4 virtual samples/tick (64 Hz)
            while (isActive) {
                val monState = _uiState.value.liveMonitor
                if (monState.isPaused) {
                    delay(120)
                    continue
                }

                val tBase = monState.elapsedSeconds
                for (s in 0 until 4) {
                    val sample = SimulatedEegGenerator.generateLiveSample(
                        timeSec = tBase + s * (1.0 / 64.0),
                        scenario = monState.scenario
                    )
                    if (liveRawRingBuffer.size >= 256) liveRawRingBuffer.removeFirst()
                    liveRawRingBuffer.addLast(sample)
                }

                val newElapsed = tBase + dtSec
                tick++

                // Every 0.5s (8 ticks), run single-channel preprocessing + TCN demo inference on 4s window
                if (tick % 8 == 0) {
                    val rawList = liveRawRingBuffer.toList()
                    val filtered = EegSignalProcessor.bandpassAndNotchFilter(
                        EegSignalProcessor.removeBaseline(rawList),
                        fs = 64.0,
                        lowCutHz = 0.5,
                        highCutHz = 30.0
                    )
                    val norm = EegSignalProcessor.zScoreNormalize(filtered)
                    val features = EegSignalProcessor.extractWindowFeatures(filtered, 64.0)
                    val pred = tcnModel.predictWindow(norm.map { it.toFloat() }.toFloatArray(), features)

                    val faCfg = _uiState.value.falseAlarmConfig
                    if (liveProbBuffer.size >= faCfg.temporalSmoothingWindows.coerceAtLeast(1)) {
                        liveProbBuffer.removeFirst()
                    }
                    liveProbBuffer.addLast(pred.seizureProbability)
                    val smoothed = liveProbBuffer.average().toFloat()

                    val aboveThresh = smoothed >= faCfg.probabilityThreshold
                    if (aboveThresh) consecutiveLiveHigh++ else consecutiveLiveHigh = 0

                    val isAlert = consecutiveLiveHigh >= faCfg.consecutivePositiveWindows &&
                        (newElapsed - lastLiveAlertSec >= faCfg.refractoryPeriodSec)

                    val classification: EventClassification
                    val statusText: String
                    var updatedEvents = monState.liveEvents
                    var banner = monState.notificationBanner

                    if (isAlert) {
                        lastLiveAlertSec = newElapsed
                        classification = EventClassification.SEIZURE_CONFIRMED
                        statusText = "SEIZURE ALERT (SIMULATED)"
                        val evt = DetectionEvent(
                            id = "LIVE-${updatedEvents.size + 1}",
                            startSec = (newElapsed - 4.0).coerceAtLeast(0.0),
                            endSec = newElapsed,
                            peakProbability = smoothed,
                            confidence = (smoothed * 0.95f).coerceIn(0f, 1f),
                            classification = EventClassification.SEIZURE_CONFIRMED,
                            isPostProcessed = true,
                            description = "Confirmed across $consecutiveLiveHigh consecutive windows (${monState.scenario.displayName})"
                        )
                        updatedEvents = (listOf(evt) + updatedEvents).take(20)
                        banner = "Simulated Seizure Alert at ${String.format("%.1f", newElapsed)}s (p=${String.format("%.0f%%", smoothed * 100)})"
                    } else if (pred.seizureProbability >= faCfg.probabilityThreshold && !aboveThresh) {
                        classification = EventClassification.ARTIFACT_REJECTED
                        statusText = "TRANSIENT ARTIFACT SUPPRESSED"
                    } else if (aboveThresh) {
                        classification = EventClassification.SEIZURE_SUSPECTED
                        statusText = "VERIFYING CONSECUTIVE WINDOWS ($consecutiveLiveHigh/${faCfg.consecutivePositiveWindows})"
                    } else {
                        classification = EventClassification.NORMAL
                        statusText = "NORMAL BACKGROUND (SIMULATED)"
                    }

                    val updatedHistory = (monState.probabilityHistory + smoothed).takeLast(40)
                    _uiState.update {
                        it.copy(
                            liveMonitor = it.liveMonitor.copy(
                                elapsedSeconds = newElapsed,
                                waveformBuffer = filtered.takeLast(200),
                                probabilityHistory = updatedHistory,
                                currentSeizureProbability = pred.seizureProbability,
                                smoothedProbability = smoothed,
                                statusLabel = statusText,
                                statusClassification = classification,
                                liveEvents = updatedEvents,
                                notificationBanner = banner,
                                windowsEvaluated = it.liveMonitor.windowsEvaluated + 1
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            liveMonitor = it.liveMonitor.copy(
                                elapsedSeconds = newElapsed,
                                waveformBuffer = liveRawRingBuffer.toList().takeLast(200)
                            )
                        )
                    }
                }
                delay(62)
            }
        }
    }

    fun pauseMonitoring() {
        _uiState.update {
            it.copy(
                liveMonitor = it.liveMonitor.copy(
                    isPaused = !it.liveMonitor.isPaused,
                    statusLabel = if (!it.liveMonitor.isPaused) "PAUSED" else "MONITORING (SIMULATED)"
                )
            )
        }
    }

    fun stopMonitoring(saveSession: Boolean = true) {
        monitorJob?.cancel()
        monitorJob = null
        val mon = _uiState.value.liveMonitor
        if (saveSession && mon.windowsEvaluated > 0) {
            viewModelScope.launch {
                val csvLines = buildString {
                    appendLine("window_idx,smoothed_prob")
                    mon.probabilityHistory.forEachIndexed { idx, p ->
                        appendLine("$idx,${String.format("%.4f", p)}")
                    }
                }
                repository.saveCustomSession(
                    AnalysisSessionEntity(
                        patientResearchId = "RES-MON-${(200..999).random()}",
                        sessionTitle = "Live Bedside Session (${mon.scenario.displayName})",
                        channelName = "C3_P3_uV (Simulated Stream)",
                        createdAtMillis = System.currentTimeMillis(),
                        durationSec = mon.elapsedSeconds,
                        windowsAnalyzed = mon.windowsEvaluated,
                        rawDetectionsCount = mon.liveEvents.size,
                        postProcessedEventsCount = mon.liveEvents.size,
                        peakSeizureProb = mon.probabilityHistory.maxOrNull() ?: mon.smoothedProbability,
                        falseAlarmRatePerHour = 0f,
                        modelMode = tcnModel.modelName,
                        hasGroundTruth = false,
                        sensitivity = null,
                        specificity = null,
                        f1Score = null,
                        summaryCsvText = csvLines
                    )
                )
            }
        }
        _uiState.update {
            it.copy(
                liveMonitor = LiveMonitoringState(scenario = mon.scenario),
                statusMessage = if (saveSession && mon.windowsEvaluated > 0) "Monitoring session archived to Reports & History." else null
            )
        }
    }

    fun exportPdf(uri: Uri, session: AnalysisSessionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = ReportExporter.writePdfReport(getApplication(), uri, session)
            _uiState.update {
                it.copy(
                    statusMessage = res.fold(
                        onSuccess = { "PDF report saved successfully." },
                        onFailure = { err -> "PDF export failed: ${err.message}" }
                    )
                )
            }
        }
    }

    fun exportCsv(uri: Uri, session: AnalysisSessionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = ReportExporter.writeCsvReport(getApplication(), uri, session)
            _uiState.update {
                it.copy(
                    statusMessage = res.fold(
                        onSuccess = { "CSV window log exported successfully." },
                        onFailure = { err -> "CSV export failed: ${err.message}" }
                    )
                )
            }
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSession(id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        monitorJob?.cancel()
    }
}
