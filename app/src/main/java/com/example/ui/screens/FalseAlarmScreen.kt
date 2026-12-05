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
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnalysisResultBundle
import com.example.domain.model.FalseAlarmConfig
import com.example.domain.sim.SimulatedPreset
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.FalseAlarmComparisonChart
import com.example.ui.components.InfoPill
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
import kotlin.math.roundToInt

@Composable
fun FalseAlarmScreen(
    bundle: AnalysisResultBundle?,
    config: FalseAlarmConfig,
    labeledPreset: SimulatedPreset?,
    onUpdateConfig: ((FalseAlarmConfig) -> FalseAlarmConfig) -> Unit,
    onLoadLabeledPreset: (SimulatedPreset) -> Unit,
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
                ClinicalSectionCard(
                    title = "False Alarm Minimization Parameters",
                    subtitle = "Tune bedside post-processing gates in real time to suppress brief artifact spikes",
                    trailing = {
                        Icon(
                            imageVector = Icons.Outlined.FilterAlt,
                            contentDescription = "False alarm tuning",
                            tint = MedicalBlue
                        )
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ParameterSliderRow(
                            label = "Detection Probability Threshold",
                            valueText = "${String.format("%.0f%%", config.probabilityThreshold * 100f)}",
                            value = config.probabilityThreshold,
                            valueRange = 0.35f..0.90f,
                            onValueChange = { v -> onUpdateConfig { it.copy(probabilityThreshold = v) } },
                            testTag = "threshold_slider"
                        )
                        ParameterSliderRow(
                            label = "Minimum Seizure Duration",
                            valueText = "${String.format("%.0f", config.minSeizureDurationSec)} sec",
                            value = config.minSeizureDurationSec,
                            valueRange = 2f..24f,
                            steps = 10,
                            onValueChange = { v -> onUpdateConfig { it.copy(minSeizureDurationSec = v.roundToInt().toFloat()) } },
                            testTag = "min_duration_slider"
                        )
                        ParameterSliderRow(
                            label = "Consecutive Positive Windows Required",
                            valueText = "${config.consecutivePositiveWindows} windows",
                            value = config.consecutivePositiveWindows.toFloat(),
                            valueRange = 1f..6f,
                            steps = 4,
                            onValueChange = { v -> onUpdateConfig { it.copy(consecutivePositiveWindows = v.roundToInt()) } },
                            testTag = "consecutive_windows_slider"
                        )
                        ParameterSliderRow(
                            label = "Temporal Moving-Average Smoothing",
                            valueText = "${config.temporalSmoothingWindows} windows",
                            value = config.temporalSmoothingWindows.toFloat(),
                            valueRange = 1f..5f,
                            steps = 3,
                            onValueChange = { v -> onUpdateConfig { it.copy(temporalSmoothingWindows = v.roundToInt()) } },
                            testTag = "smoothing_slider"
                        )
                        ParameterSliderRow(
                            label = "Refractory Period Between Alerts",
                            valueText = "${String.format("%.0f", config.refractoryPeriodSec)} sec",
                            value = config.refractoryPeriodSec,
                            valueRange = 4f..40f,
                            steps = 8,
                            onValueChange = { v -> onUpdateConfig { it.copy(refractoryPeriodSec = v.roundToInt().toFloat()) } },
                            testTag = "refractory_slider"
                        )
                    }
                }
            }

            if (bundle != null) {
                val metrics = bundle.evaluationMetrics
                item {
                    ClinicalSectionCard(
                        title = "Raw vs Post-Processed Comparison",
                        subtitle = "Effect of temporal smoothing, persistence gating, and refractory suppression"
                    ) {
                        FalseAlarmComparisonChart(
                            rawEventsCount = metrics.rawEventsCount,
                            postEventsCount = metrics.postEventsCount,
                            rawFalseAlarms = metrics.rawFalseAlarms,
                            postFalseAlarms = metrics.postFalseAlarms,
                            hasGroundTruth = metrics.hasGroundTruth
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = WarningAmberBg
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Raw Detections", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                                    Text("${bundle.rawEvents.size} event(s)", style = MaterialTheme.typography.titleLarge, color = WarningAmber)
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = SkyTint
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Post-Processed", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                                    Text("${bundle.postProcessedEvents.size} event(s)", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                                }
                            }
                        }
                    }
                }

                // Labeled Evaluation Metrics (strictly calculated ONLY when ground-truth labels exist)
                item {
                    ClinicalSectionCard(
                        title = "Classification & Evaluation Metrics",
                        subtitle = "Calculated strictly from labeled ground-truth test data — never fabricated",
                        trailing = {
                            InfoPill(
                                text = if (metrics.hasGroundTruth) "Labels Present" else "Unlabeled Data",
                                color = if (metrics.hasGroundTruth) NormalEmerald else WarningAmber,
                                backgroundColor = if (metrics.hasGroundTruth) NormalEmeraldBg else WarningAmberBg
                            )
                        }
                    ) {
                        if (!metrics.hasGroundTruth) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WarningAmberBg,
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Science,
                                            contentDescription = "Ground truth notice",
                                            tint = WarningAmber
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Ground-Truth Labels Required",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color(0xFF92400E)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Sensitivity, Specificity, Precision, Recall, and F1-Score cannot be computed or invented for unlabeled EEG recordings. Upload a CSV containing a `label` (0/1) column or load the labeled synthetic test preset.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF92400E)
                                    )
                                    if (labeledPreset != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { onLoadLabeledPreset(labeledPreset) },
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                                        ) {
                                            Text("Load Labeled Synthetic Test Preset")
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Computed on ${bundle.channelData.sourceName} (synthetic/test ground-truth labels):",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSlate
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetricBox(
                                        "Sensitivity",
                                        metrics.sensitivity?.let { "${String.format("%.1f%%", it * 100f)}" } ?: "N/A",
                                        Modifier.weight(1f)
                                    )
                                    MetricBox(
                                        "Specificity",
                                        metrics.specificity?.let { "${String.format("%.1f%%", it * 100f)}" } ?: "N/A",
                                        Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetricBox(
                                        "Precision",
                                        metrics.precision?.let { "${String.format("%.1f%%", it * 100f)}" } ?: "N/A",
                                        Modifier.weight(1f)
                                    )
                                    MetricBox(
                                        "Recall",
                                        metrics.recall?.let { "${String.format("%.1f%%", it * 100f)}" } ?: "N/A",
                                        Modifier.weight(1f)
                                    )
                                    MetricBox(
                                        "F1-Score",
                                        metrics.f1Score?.let { "${String.format("%.3f", it)}" } ?: "N/A",
                                        Modifier.weight(1f)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = NormalEmeraldBg,
                                    border = BorderStroke(1.dp, NormalEmerald.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = "False Alarm Reduction: ${metrics.rawFalseAlarms} raw false alarm(s) → ${metrics.postFalseAlarms} post-processed (${String.format("%.0f%%", metrics.falseAlarmReductionPct)} reduction)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF065F46),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Event lists side by side / stacked
                item {
                    ClinicalSectionCard(
                        title = "Raw vs Post-Processed Event Log",
                        subtitle = "Inspect which transient events were filtered out"
                    ) {
                        Text("Raw Threshold Crossings (${bundle.rawEvents.size}):", style = MaterialTheme.typography.labelLarge, color = WarningAmber)
                        Spacer(modifier = Modifier.height(4.dp))
                        if (bundle.rawEvents.isEmpty()) {
                            Text("None", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                        } else {
                            bundle.rawEvents.forEach { evt ->
                                Text(
                                    text = "• ${evt.id}: ${String.format("%.1f", evt.startSec)}s–${String.format("%.1f", evt.endSec)}s (p=${String.format("%.0f%%", evt.peakProbability * 100)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSlate
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Post-Processed Confirmed Alerts (${bundle.postProcessedEvents.size}):", style = MaterialTheme.typography.labelLarge, color = SeizureCrimson)
                        Spacer(modifier = Modifier.height(4.dp))
                        if (bundle.postProcessedEvents.isEmpty()) {
                            Text("None — all transient spikes suppressed.", style = MaterialTheme.typography.bodyMedium, color = NormalEmerald)
                        } else {
                            bundle.postProcessedEvents.forEach { evt ->
                                Text(
                                    text = "• ${evt.id}: ${String.format("%.1f", evt.startSec)}s–${String.format("%.1f", evt.endSec)}s (${evt.description})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NavyPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParameterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            InfoPill(text = valueText, color = MedicalBlue, backgroundColor = SkyTint)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = NavyPrimary,
                activeTrackColor = MedicalBlue,
                inactiveTrackColor = SoftBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF8FBFF),
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
        }
    }
}
