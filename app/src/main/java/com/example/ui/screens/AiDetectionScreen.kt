package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnalysisResultBundle
import com.example.domain.model.TcnLayerSpec
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.DetectionTimelineStrip
import com.example.ui.components.InfoPill
import com.example.ui.components.SeizureProbabilityChart
import com.example.ui.components.SimulatedDemoBanner
import com.example.ui.components.TcnArchitectureDiagram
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

@Composable
fun AiDetectionScreen(
    bundle: AnalysisResultBundle?,
    tcnLayers: List<TcnLayerSpec>,
    totalParams: Int,
    selectedLayerIndex: Int,
    onSelectLayer: (Int) -> Unit,
    onOpenFalseAlarmLab: () -> Unit,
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
                    text = "DEMO MODE ACTIVE: No trained TFLite/PyTorch weights are bundled yet. Seizure probabilities shown below are simulated via LightweightTcnModel demo scoring; real model validation requires training & testing on a labeled clinical EEG dataset."
                )
            }

            // Pipeline Visualization
            item {
                ClinicalSectionCard(
                    title = "Inference Pipeline",
                    subtitle = "End-to-end single-channel detection architecture"
                ) {
                    val stages = listOf(
                        "EEG Input",
                        "Bandpass + Z-Score",
                        "Sliding Windows",
                        "Lightweight TCN",
                        "Sigmoid Prob",
                        "Post-Processing",
                        "Seizure Alert"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stages.forEachIndexed { idx, stage ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (idx == 3) NavyPrimary else SkyTint,
                                border = BorderStroke(1.dp, SoftBorder)
                            ) {
                                Text(
                                    text = stage,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (idx == 3) Color.White else NavyPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            if (idx < stages.lastIndex) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MedicalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (bundle != null) {
                val peakSeizureProb = bundle.windows.maxOfOrNull { it.smoothedProbability } ?: 0f
                val avgSeizureProb = if (bundle.windows.isNotEmpty()) {
                    bundle.windows.map { it.smoothedProbability }.average().toFloat()
                } else {
                    0f
                }
                val normalProb = (1f - peakSeizureProb).coerceIn(0f, 1f)
                val hasSeizure = bundle.postProcessedEvents.isNotEmpty()
                val confidence = if (hasSeizure) peakSeizureProb else normalProb

                item {
                    ClinicalSectionCard(
                        title = "TCN Classification Summary (Demo Mode)",
                        subtitle = "${bundle.modelModeLabel} • ${bundle.channelData.channelName}",
                        trailing = {
                            InfoPill(
                                text = if (hasSeizure) "SEIZURE DETECTED" else "NORMAL EEG",
                                color = if (hasSeizure) SeizureCrimson else NormalEmerald,
                                backgroundColor = if (hasSeizure) SeizureCrimsonBg else NormalEmeraldBg
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = SeizureCrimsonBg,
                                border = BorderStroke(1.dp, SeizureCrimson.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Peak Seizure Prob", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${String.format("%.1f%%", peakSeizureProb * 100f)}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = SeizureCrimson
                                    )
                                    Text(
                                        text = "Mean: ${String.format("%.1f%%", avgSeizureProb * 100f)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MutedSlate
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = NormalEmeraldBg,
                                border = BorderStroke(1.dp, NormalEmerald.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Normal Prob (Peak Complement)", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${String.format("%.1f%%", normalProb * 100f)}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = NormalEmerald
                                    )
                                    Text(
                                        text = "Demo Confidence: ${String.format("%.0f%%", confidence * 100f)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MutedSlate
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Decision Confidence Gauge (${String.format("%.1f%%", confidence * 100f)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { confidence.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = if (hasSeizure) SeizureCrimson else NormalEmerald,
                            trackColor = GridLineBlue
                        )
                    }
                }

                item {
                    ClinicalSectionCard(
                        title = "Detection Probability & Timeline",
                        subtitle = "Raw TCN probabilities vs temporally smoothed output"
                    ) {
                        SeizureProbabilityChart(
                            windows = bundle.windows,
                            threshold = bundle.falseAlarmConfig.probabilityThreshold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DetectionTimelineStrip(windows = bundle.windows)
                    }
                }

                item {
                    ClinicalSectionCard(
                        title = "Detected Seizure Intervals",
                        subtitle = "Start and end timestamps after post-processing (${bundle.postProcessedEvents.size} confirmed, ${bundle.rawEvents.size} raw crossings)"
                    ) {
                        if (bundle.postProcessedEvents.isEmpty()) {
                            Text(
                                text = "No sustained seizure intervals detected above the active post-processing criteria.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NormalEmerald
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                bundle.postProcessedEvents.forEach { evt ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFFEF2F2),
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
                                                    text = "${evt.id}: ${String.format("%.1f", evt.startSec)}s → ${String.format("%.1f", evt.endSec)}s (Δ ${String.format("%.1f", evt.endSec - evt.startSec)}s)",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = SeizureCrimson
                                                )
                                                Text(
                                                    text = evt.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MutedSlate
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
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenFalseAlarmLab,
                            border = BorderStroke(1.dp, MedicalBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Adjust Post-Processing in False Alarm Lab", color = MedicalBlue)
                        }
                    }
                }
            }

            // Lightweight TCN Visual Architecture Explorer
            item {
                ClinicalSectionCard(
                    title = "Lightweight TCN Architecture",
                    subtitle = "Causal dilated 1D convolutions (~$totalParams trainable params) — tap any block to inspect",
                    trailing = {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = "TCN architecture",
                            tint = MedicalBlue
                        )
                    }
                ) {
                    TcnArchitectureDiagram(
                        layers = tcnLayers,
                        selectedIndex = selectedLayerIndex,
                        onSelectLayer = onSelectLayer
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, SoftBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = "Model integration interface",
                                tint = NavyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "External Model Integration Interface",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyPrimary
                                )
                                Text(
                                    text = "Implement `SeizureDetectorModel` (ExternalTrainedTcnAdapter) using TensorFlow Lite or PyTorch Mobile with input tensor [1, T, 1] and sigmoid output to replace Simulated Demo Mode with trained neonatal EEG weights.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSlate
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
