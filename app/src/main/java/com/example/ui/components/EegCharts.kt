package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DetectionEvent
import com.example.domain.model.EegWindow
import com.example.domain.model.TcnLayerSpec
import com.example.ui.theme.GridLineBlue
import com.example.ui.theme.MedicalBlue
import com.example.ui.theme.MedicalCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NormalEmerald
import com.example.ui.theme.SeizureCrimson
import com.example.ui.theme.SeizureCrimsonBg
import com.example.ui.theme.SkyTint
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import kotlin.math.max

@Composable
fun ClinicalSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SoftBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary
                        )
                        if (subtitle != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }
                    }
                    if (trailing != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        trailing()
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun MetricStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = MedicalBlue,
    containerColor: Color = SkyTint,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SoftBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = NavyPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SimulatedDemoBanner(
    text: String = "Simulated Demo Mode: Synthetic EEG & heuristic TCN outputs for academic research only — not clinically validated.",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = WarningAmberBg,
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Science,
                contentDescription = "Simulated research mode notice",
                tint = WarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF92400E)
            )
        }
    }
}

@Composable
fun InfoPill(
    text: String,
    color: Color = MedicalBlue,
    backgroundColor: Color = SkyTint,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EegWaveformChart(
    primarySignal: List<Double>,
    secondaryOverlay: List<Double>? = null,
    seizureHighlightRanges: List<ClosedFloatingPointRange<Double>> = emptyList(),
    totalDurationSec: Double = 60.0,
    primaryLabel: String = "Filtered EEG (uV)",
    secondaryLabel: String = "Raw EEG (uV)",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = MedicalBlue, label = primaryLabel)
            if (secondaryOverlay != null) {
                LegendDot(color = Color(0xFF94A3B8), label = secondaryLabel)
            }
            if (seizureHighlightRanges.isNotEmpty()) {
                LegendDot(color = SeizureCrimson.copy(alpha = 0.55f), label = "Detected Seizure Span")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFAFDFF))
                .border(1.dp, SoftBorder, RoundedCornerShape(14.dp))
        ) {
            if (primarySignal.size < 2) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No EEG samples available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val midY = h / 2f

                    // Clinical EEG grid
                    val cols = 10
                    val rows = 6
                    for (c in 0..cols) {
                        val x = w * (c.toFloat() / cols)
                        drawLine(GridLineBlue, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    }
                    for (r in 0..rows) {
                        val y = h * (r.toFloat() / rows)
                        drawLine(GridLineBlue, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    // Seizure highlight spans
                    if (totalDurationSec > 0.0) {
                        seizureHighlightRanges.forEach { span ->
                            val xStart = ((span.start / totalDurationSec).toFloat().coerceIn(0f, 1f)) * w
                            val xEnd = ((span.endInclusive / totalDurationSec).toFloat().coerceIn(0f, 1f)) * w
                            if (xEnd > xStart) {
                                drawRect(
                                    color = SeizureCrimson.copy(alpha = 0.13f),
                                    topLeft = Offset(xStart, 0f),
                                    size = Size(xEnd - xStart, h)
                                )
                            }
                        }
                    }

                    // Zero baseline
                    drawLine(
                        color = NavyPrimary.copy(alpha = 0.25f),
                        start = Offset(0f, midY),
                        end = Offset(w, midY),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )

                    val maxAbs = max(
                        25.0,
                        max(
                            primarySignal.maxOf { kotlin.math.abs(it) },
                            secondaryOverlay?.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0
                        )
                    ).toFloat()

                    fun buildPath(data: List<Double>): Path {
                        val step = max(1, data.size / 360)
                        val sampled = data.filterIndexed { idx, _ -> idx % step == 0 }
                        val path = Path()
                        sampled.forEachIndexed { idx, value ->
                            val x = (idx.toFloat() / max(1, sampled.size - 1)) * w
                            val y = midY - ((value.toFloat() / maxAbs).coerceIn(-1f, 1f) * (h * 0.44f))
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        return path
                    }

                    if (secondaryOverlay != null && secondaryOverlay.size >= 2) {
                        drawPath(
                            path = buildPath(secondaryOverlay),
                            color = Color(0xFF94A3B8).copy(alpha = 0.55f),
                            style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    drawPath(
                        path = buildPath(primarySignal),
                        color = MedicalBlue,
                        style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                Text(
                    text = "0.0s",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                )
                Text(
                    text = "${String.format("%.1f", totalDurationSec)}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                )
            }
        }
    }
}

@Composable
fun SeizureProbabilityChart(
    windows: List<EegWindow>,
    threshold: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = MedicalCyan, label = "Smoothed TCN Prob")
            LegendDot(color = WarningAmber, label = "Raw Prob")
            LegendDot(color = SeizureCrimson, label = "Threshold (${String.format("%.0f%%", threshold * 100)})")
        }
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFAFDFF))
                .border(1.dp, SoftBorder, RoundedCornerShape(14.dp))
        ) {
            if (windows.size < 2) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Run analysis to view seizure probability curve", color = MutedSlate)
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    // Horizontal guide lines (0%, 50%, 100%)
                    listOf(0f, 0.5f, 1f).forEach { level ->
                        val y = h - level * h
                        drawLine(GridLineBlue, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    // Confirmed window shading
                    val stepW = w / max(1, windows.size - 1)
                    windows.forEachIndexed { idx, win ->
                        if (win.postProcessedDetected) {
                            drawRect(
                                color = SeizureCrimson.copy(alpha = 0.14f),
                                topLeft = Offset((idx * stepW) - stepW * 0.4f, 0f),
                                size = Size(stepW * 0.8f, h)
                            )
                        }
                    }

                    // Threshold line
                    val threshY = h - threshold.coerceIn(0f, 1f) * h
                    drawLine(
                        color = SeizureCrimson.copy(alpha = 0.75f),
                        start = Offset(0f, threshY),
                        end = Offset(w, threshY),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )

                    val rawPath = Path()
                    val smoothPath = Path()
                    windows.forEachIndexed { idx, win ->
                        val x = (idx.toFloat() / max(1, windows.size - 1)) * w
                        val yRaw = h - win.rawProbability.coerceIn(0f, 1f) * h
                        val ySmooth = h - win.smoothedProbability.coerceIn(0f, 1f) * h
                        if (idx == 0) {
                            rawPath.moveTo(x, yRaw)
                            smoothPath.moveTo(x, ySmooth)
                        } else {
                            rawPath.lineTo(x, yRaw)
                            smoothPath.lineTo(x, ySmooth)
                        }
                    }

                    drawPath(
                        path = rawPath,
                        color = WarningAmber.copy(alpha = 0.7f),
                        style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                    )
                    drawPath(
                        path = smoothPath,
                        color = MedicalCyan,
                        style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun NormalVsSeizureBarChart(
    normalWindows: Int,
    seizureWindows: Int,
    modifier: Modifier = Modifier
) {
    val total = max(1, normalWindows + seizureWindows)
    val normalRatio = normalWindows.toFloat() / total
    val seizureRatio = seizureWindows.toFloat() / total

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(GridLineBlue)
        ) {
            if (normalRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(normalRatio.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .background(NormalEmerald)
                )
            }
            if (seizureRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(seizureRatio.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .background(SeizureCrimson)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot(
                color = NormalEmerald,
                label = "Normal: $normalWindows (${String.format("%.1f%%", normalRatio * 100)})"
            )
            LegendDot(
                color = SeizureCrimson,
                label = "Seizure: $seizureWindows (${String.format("%.1f%%", seizureRatio * 100)})"
            )
        }
    }
}

@Composable
fun FalseAlarmComparisonChart(
    rawEventsCount: Int,
    postEventsCount: Int,
    rawFalseAlarms: Int,
    postFalseAlarms: Int,
    hasGroundTruth: Boolean,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1, maxOf(rawEventsCount, postEventsCount, rawFalseAlarms, postFalseAlarms))
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalMetricBar(
            label = "Raw TCN Detections (Unfiltered)",
            count = rawEventsCount,
            maxCount = maxVal,
            barColor = WarningAmber
        )
        HorizontalMetricBar(
            label = "Post-Processed Confirmed Events",
            count = postEventsCount,
            maxCount = maxVal,
            barColor = MedicalBlue
        )
        if (hasGroundTruth) {
            HorizontalMetricBar(
                label = "Raw False Alarms (Against Test Labels)",
                count = rawFalseAlarms,
                maxCount = maxVal,
                barColor = SeizureCrimson
            )
            HorizontalMetricBar(
                label = "Post-Processed False Alarms",
                count = postFalseAlarms,
                maxCount = maxVal,
                barColor = NormalEmerald
            )
        }
    }
}

@Composable
private fun HorizontalMetricBar(
    label: String,
    count: Int,
    maxCount: Int,
    barColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelLarge,
                color = barColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(GridLineBlue)
        ) {
            val fraction = (count.toFloat() / max(1, maxCount)).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(if (count > 0) 0.05f else 0f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun DetectionTimelineStrip(
    windows: List<EegWindow>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Window Timeline (Blue = Normal, Amber = Raw Spike Suppressed, Red = Confirmed Seizure)",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(GridLineBlue)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            windows.forEach { win ->
                val color = when {
                    win.postProcessedDetected -> SeizureCrimson
                    win.rawDetected -> WarningAmber
                    else -> MedicalBlue.copy(alpha = 0.28f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun TcnArchitectureDiagram(
    layers: List<TcnLayerSpec>,
    selectedIndex: Int,
    onSelectLayer: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        layers.forEachIndexed { idx, layer ->
            val isSelected = idx == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) NavyPrimary else SkyTint.copy(alpha = 0.65f),
                label = "tcn_layer_bg"
            )
            val titleColor = if (isSelected) Color.White else NavyPrimary
            val subColor = if (isSelected) Color(0xFFBAE6FD) else MutedSlate

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectLayer(idx) },
                color = bgColor,
                border = BorderStroke(1.dp, if (isSelected) MedicalCyan else SoftBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = layer.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = titleColor
                        )
                        Text(
                            text = "k=${layer.kernelSize}  •  d=${layer.dilation}  •  ch=${layer.channels}  •  RF=${layer.receptiveFieldSteps} steps",
                            style = MaterialTheme.typography.labelMedium,
                            color = subColor
                        )
                    }
                    InfoPill(
                        text = "${layer.paramsCount} params",
                        color = if (isSelected) NavyPrimary else MedicalBlue,
                        backgroundColor = if (isSelected) Color.White else Color.White
                    )
                }
            }
        }

        layers.getOrNull(selectedIndex)?.let { active ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF0F9FF),
                border = BorderStroke(1.dp, MedicalBlue.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Layer specification details",
                        tint = MedicalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = active.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NavyPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = MutedSlate
        )
    }
}
