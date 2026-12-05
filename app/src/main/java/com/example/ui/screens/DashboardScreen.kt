package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnalysisResultBundle
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.DetectionTimelineStrip
import com.example.ui.components.EegWaveformChart
import com.example.ui.components.InfoPill
import com.example.ui.components.MetricStatCard
import com.example.ui.components.NormalVsSeizureBarChart
import com.example.ui.components.SeizureProbabilityChart
import com.example.ui.components.SimulatedDemoBanner
import com.example.ui.theme.MedicalBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NormalEmerald
import com.example.ui.theme.NormalEmeraldBg
import com.example.ui.theme.SeizureCrimson
import com.example.ui.theme.SeizureCrimsonBg
import com.example.ui.theme.SkyTint
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.ui.viewmodel.LiveMonitoringState

@Composable
fun DashboardScreen(
    bundle: AnalysisResultBundle?,
    liveMonitor: LiveMonitoringState,
    onOpenLiveMonitor: () -> Unit,
    onOpenFalseAlarmLab: () -> Unit,
    onOpenSignalAnalysis: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SimulatedDemoBanner(
                    text = "Simulated Research Data: Metrics, waveforms, and seizure probabilities below are generated from simulated NICU demo presets or user-uploaded CSVs in Demo Mode."
                )
            }

            if (bundle == null) {
                item {
                    ClinicalSectionCard(title = "No EEG Session Loaded") {
                        Text(
                            text = "Upload a single-channel EEG CSV file or load a simulated preset to populate the dashboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onOpenSignalAnalysis) {
                            Text("Go to EEG Signal Analysis")
                        }
                    }
                }
            } else {
                val totalWindows = bundle.windows.size
                val seizureWindows = bundle.windows.count { it.postProcessedDetected }
                val normalWindows = (totalWindows - seizureWindows).coerceAtLeast(0)
                val confirmedEvents = bundle.postProcessedEvents.size
                val peakProb = bundle.windows.maxOfOrNull { it.smoothedProbability } ?: 0f
                val durationSec = bundle.channelData.timestampsSec.lastOrNull() ?: 0.0
                val durationHours = (durationSec / 3600.0).coerceAtLeast(1.0 / 60.0)
                val faRateStr = if (bundle.evaluationMetrics.hasGroundTruth) {
                    "${String.format("%.1f", bundle.evaluationMetrics.postFalseAlarms / durationHours)}/hr"
                } else {
                    "Unlabeled"
                }

                // Summary Cards Grid (2 columns)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isActiveMon = liveMonitor.isRunning && !liveMonitor.isPaused
                            MetricStatCard(
                                label = "Monitoring Status",
                                value = if (isActiveMon) "LIVE" else if (confirmedEvents > 0) "ALERT" else "NORMAL",
                                subtitle = if (isActiveMon) "Sim Stream Active" else bundle.patientResearchId,
                                icon = Icons.Outlined.MonitorHeart,
                                accentColor = if (confirmedEvents > 0) SeizureCrimson else NormalEmerald,
                                containerColor = if (confirmedEvents > 0) SeizureCrimsonBg else NormalEmeraldBg,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Windows Analyzed",
                                value = "$totalWindows",
                                subtitle = "${bundle.preprocessConfig.windowSizeSec}s sliding window",
                                icon = Icons.Outlined.Assessment,
                                accentColor = MedicalBlue,
                                containerColor = SkyTint,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricStatCard(
                                label = "Seizures Detected",
                                value = "$confirmedEvents",
                                subtitle = "Raw crossings: ${bundle.rawEvents.size}",
                                icon = Icons.Outlined.WarningAmber,
                                accentColor = if (confirmedEvents > 0) SeizureCrimson else NormalEmerald,
                                containerColor = if (confirmedEvents > 0) SeizureCrimsonBg else NormalEmeraldBg,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Normal Segments",
                                value = "$normalWindows",
                                subtitle = "Peak Prob: ${String.format("%.0f%%", peakProb * 100)}",
                                icon = Icons.Outlined.CheckCircle,
                                accentColor = NormalEmerald,
                                containerColor = NormalEmeraldBg,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricStatCard(
                                label = "False Alarm Rate",
                                value = faRateStr,
                                subtitle = if (bundle.evaluationMetrics.hasGroundTruth) {
                                    "-${String.format("%.0f%%", bundle.evaluationMetrics.falseAlarmReductionPct)} vs raw"
                                } else {
                                    "Requires labeled CSV"
                                },
                                icon = Icons.Outlined.NotificationsOff,
                                accentColor = WarningAmber,
                                containerColor = WarningAmberBg,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Session Duration",
                                value = "${String.format("%.1f", durationSec)}s",
                                subtitle = "Ch: ${bundle.channelData.channelName}",
                                icon = Icons.Outlined.Timer,
                                accentColor = NavyPrimary,
                                containerColor = SkyTint,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Live / Active Signal Waveform Card
                item {
                    ClinicalSectionCard(
                        title = "Single-Channel EEG Waveform",
                        subtitle = "${bundle.channelData.sourceName} • Channel ${bundle.channelData.channelName}",
                        trailing = {
                            InfoPill(
                                text = if (confirmedEvents > 0) "SEIZURE DETECTED" else "NORMAL",
                                color = if (confirmedEvents > 0) SeizureCrimson else NormalEmerald,
                                backgroundColor = if (confirmedEvents > 0) SeizureCrimsonBg else NormalEmeraldBg
                            )
                        }
                    ) {
                        val spans = bundle.postProcessedEvents.map { it.startSec..it.endSec }
                        EegWaveformChart(
                            primarySignal = bundle.channelData.filteredMicroVolts,
                            secondaryOverlay = bundle.channelData.rawMicroVolts,
                            seizureHighlightRanges = spans,
                            totalDurationSec = durationSec
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenLiveMonitor,
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_open_monitor")
                            ) {
                                Text("Live Monitor")
                            }
                            OutlinedButton(
                                onClick = onOpenFalseAlarmLab,
                                border = BorderStroke(1.dp, MedicalBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_open_fa_lab")
                            ) {
                                Text("Tune False Alarms", color = MedicalBlue)
                            }
                        }
                    }
                }

                // Seizure Probability & Timeline
                item {
                    ClinicalSectionCard(
                        title = "Seizure Probability & Confidence Trajectory",
                        subtitle = "AI Demo Confidence: ${String.format("%.1f%%", (peakProb * 0.96f) * 100f)} • Threshold: ${String.format("%.0f%%", bundle.falseAlarmConfig.probabilityThreshold * 100f)}"
                    ) {
                        SeizureProbabilityChart(
                            windows = bundle.windows,
                            threshold = bundle.falseAlarmConfig.probabilityThreshold
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        DetectionTimelineStrip(windows = bundle.windows)
                    }
                }

                // Normal vs Seizure Classification Breakdown
                item {
                    ClinicalSectionCard(
                        title = "Normal vs Seizure Classification Breakdown",
                        subtitle = "Post-processed window distribution"
                    ) {
                        NormalVsSeizureBarChart(
                            normalWindows = normalWindows,
                            seizureWindows = seizureWindows
                        )
                    }
                }

                // Recent Detection Events
                item {
                    ClinicalSectionCard(
                        title = "Recent Detection Events",
                        subtitle = "Post-processed alerts after artifact rejection"
                    ) {
                        if (bundle.postProcessedEvents.isEmpty()) {
                            Text(
                                text = "No sustained seizure events passed the false alarm filter for this recording.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NormalEmerald
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                bundle.postProcessedEvents.forEach { evt ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SeizureCrimsonBg,
                                        border = BorderStroke(1.dp, SeizureCrimson.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${evt.id} • ${String.format("%.1f", evt.startSec)}s – ${String.format("%.1f", evt.endSec)}s",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = SeizureCrimson
                                                )
                                                Text(
                                                    text = evt.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color(0xFF7F1D1D)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            InfoPill(
                                                text = "p=${String.format("%.0f%%", evt.peakProbability * 100)}",
                                                color = Color.White,
                                                backgroundColor = SeizureCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
