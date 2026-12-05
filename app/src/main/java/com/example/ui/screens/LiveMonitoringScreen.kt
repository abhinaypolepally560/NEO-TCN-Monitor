package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.EventClassification
import com.example.domain.model.MonitoringScenario
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.EegWaveformChart
import com.example.ui.components.InfoPill
import com.example.ui.components.SimulatedDemoBanner
import com.example.ui.theme.GridLineBlue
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
fun LiveMonitoringScreen(
    state: LiveMonitoringState,
    onSelectScenario: (MonitoringScenario) -> Unit,
    onStart: () -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = when (state.statusClassification) {
        EventClassification.SEIZURE_CONFIRMED -> SeizureCrimson to SeizureCrimsonBg
        EventClassification.SEIZURE_SUSPECTED, EventClassification.ARTIFACT_REJECTED -> WarningAmber to WarningAmberBg
        EventClassification.NORMAL -> NormalEmerald to NormalEmeraldBg
    }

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
                    text = "Simulated Bedside EEG Stream: Uses synthetic single-channel waveform generation for real-time TCN demonstration. Hardware BLE/USB neonatal EEG integration is reserved as a future clinical extension."
                )
            }

            // Control Deck
            item {
                ClinicalSectionCard(
                    title = "Continuous Bedside Monitor Controls",
                    subtitle = "Session Duration: ${formatDuration(state.elapsedSeconds)} • Windows Evaluated: ${state.windowsEvaluated}",
                    trailing = {
                        InfoPill(
                            text = state.statusLabel,
                            color = statusColors.first,
                            backgroundColor = statusColors.second
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onStart,
                            enabled = !state.isRunning || state.isPaused,
                            colors = ButtonDefaults.buttonColors(containerColor = NormalEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("monitor_start_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Start Monitoring", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.isPaused) "Resume" else "Start")
                        }

                        OutlinedButton(
                            onClick = onPauseResume,
                            enabled = state.isRunning,
                            border = BorderStroke(1.dp, WarningAmber),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("monitor_pause_button")
                        ) {
                            Icon(Icons.Outlined.Pause, contentDescription = "Pause Monitoring", tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.isPaused) "Paused" else "Pause", color = WarningAmber)
                        }

                        OutlinedButton(
                            onClick = onStop,
                            enabled = state.isRunning || state.windowsEvaluated > 0,
                            border = BorderStroke(1.dp, SeizureCrimson),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("monitor_stop_button")
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop Monitoring", tint = SeizureCrimson, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop", color = SeizureCrimson)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Simulated Signal Condition:", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonitoringScenario.entries.forEach { scenario ->
                            FilterChip(
                                selected = state.scenario == scenario,
                                onClick = { onSelectScenario(scenario) },
                                label = { Text(scenario.displayName) }
                            )
                        }
                    }
                    Text(
                        text = state.scenario.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }

            // Notification Banner if triggered
            state.notificationBanner?.let { alertMsg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SeizureCrimsonBg,
                        border = BorderStroke(1.5.dp, SeizureCrimson)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = "Seizure alert notification",
                                tint = SeizureCrimson,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = alertMsg,
                                style = MaterialTheme.typography.titleMedium,
                                color = SeizureCrimson
                            )
                        }
                    }
                }
            }

            // Live Waveform & Probability
            item {
                ClinicalSectionCard(
                    title = "Live Single-Channel EEG Trace (C3–P3)",
                    subtitle = "Rolling 3.1s buffer @ 64 Hz simulated sampling",
                    trailing = {
                        Icon(
                            imageVector = Icons.Outlined.Sensors,
                            contentDescription = "Live waveform stream",
                            tint = if (state.isRunning && !state.isPaused) NormalEmerald else MutedSlate
                        )
                    }
                ) {
                    EegWaveformChart(
                        primarySignal = state.waveformBuffer,
                        secondaryOverlay = null,
                        totalDurationSec = 3.1,
                        primaryLabel = "Filtered Live EEG (uV)"
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Smoothed TCN Seizure Probability",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary
                        )
                        Text(
                            text = "${String.format("%.1f%%", state.smoothedProbability * 100f)} (raw ${String.format("%.0f%%", state.currentSeizureProbability * 100f)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.smoothedProbability >= 0.65f) SeizureCrimson else MedicalBlue
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { state.smoothedProbability.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = when {
                            state.smoothedProbability >= 0.65f -> SeizureCrimson
                            state.smoothedProbability >= 0.45f -> WarningAmber
                            else -> NormalEmerald
                        },
                        trackColor = GridLineBlue
                    )
                }
            }

            // Event Timeline
            item {
                ClinicalSectionCard(
                    title = "Live Detection Event Timeline",
                    subtitle = "Alerts confirmed after consecutive window & refractory gating"
                ) {
                    if (state.liveEvents.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SkyTint.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, SoftBorder)
                        ) {
                            Text(
                                text = "No seizure alerts triggered in this session yet. Try switching to 'Evolving Neonatal Seizure' while monitoring is active, or test 'Motion & Electrode Artifact' to observe false alarm suppression.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.liveEvents.forEach { evt ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SeizureCrimsonBg,
                                    border = BorderStroke(1.dp, SeizureCrimson.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${evt.id} • t=${String.format("%.1f", evt.endSec)}s",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SeizureCrimson
                                            )
                                            Text(
                                                text = evt.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color(0xFF7F1D1D)
                                            )
                                        }
                                        InfoPill(
                                            text = "${String.format("%.0f%%", evt.peakProbability * 100)}",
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

private fun formatDuration(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return String.format("%02d:%02d", mins, secs)
}
