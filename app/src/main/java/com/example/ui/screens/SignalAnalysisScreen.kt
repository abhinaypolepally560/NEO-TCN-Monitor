package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.sim.SimulatedPreset
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.EegWaveformChart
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
import com.example.ui.viewmodel.NeoGuardUiState

@Composable
fun SignalAnalysisScreen(
    uiState: NeoGuardUiState,
    onImportCsv: (android.net.Uri, String) -> Unit,
    onSelectPreset: (SimulatedPreset) -> Unit,
    onSelectChannel: (String) -> Unit,
    onToggleBaseline: (Boolean) -> Unit,
    onToggleZScore: (Boolean) -> Unit,
    onSelectWindowSize: (Int) -> Unit,
    onToggleRawOverlay: (Boolean) -> Unit,
    onRunAnalysis: () -> Unit,
    onGoToDetection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var fileName = "uploaded_eeg.csv"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIdx >= 0) {
                    fileName = cursor.getString(nameIdx) ?: fileName
                }
            }
            onImportCsv(uri, fileName)
        }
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
                ClinicalSectionCard(
                    title = "Upload Single-Channel EEG (CSV)",
                    subtitle = "Import numeric EEG CSV via Android Document Picker or load a simulated NICU preset"
                ) {
                    Button(
                        onClick = {
                            csvPickerLauncher.launch(
                                arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MedicalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileUpload,
                            contentDescription = "Upload CSV file",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select EEG CSV File")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Expected CSV format: optional time_sec column, 1+ numeric EEG amplitude columns (uV), and optional label (0/1) column.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )

                    if (uiState.uploadError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SeizureCrimsonBg,
                            border = BorderStroke(1.dp, SeizureCrimson.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = "CSV validation error",
                                    tint = SeizureCrimson
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = uiState.uploadError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF991B1B)
                                )
                            }
                        }
                    }

                    if (uiState.statusMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NormalEmeraldBg,
                            border = BorderStroke(1.dp, NormalEmerald.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Analysis status",
                                    tint = NormalEmerald
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = uiState.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Or Load Built-In Simulated Research Presets:",
                        style = MaterialTheme.typography.labelLarge,
                        color = NavyPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.presets.forEach { preset ->
                            val isSelected = uiState.activeCsv?.fileName == preset.csvData.fileName
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectPreset(preset) },
                                label = { Text(preset.researchPatientId) }
                            )
                        }
                    }
                }
            }

            uiState.activeCsv?.let { csv ->
                item {
                    ClinicalSectionCard(
                        title = "CSV Preview & Channel Selection",
                        subtitle = "${csv.fileName} • ${csv.timestampsSec.size} samples @ ${String.format("%.1f", csv.estimatedSamplingRateHz)} Hz",
                        trailing = {
                            InfoPill(
                                text = if (csv.groundTruthLabels != null) "Labeled" else "Unlabeled",
                                color = if (csv.groundTruthLabels != null) NormalEmerald else MutedSlate,
                                backgroundColor = if (csv.groundTruthLabels != null) NormalEmeraldBg else SkyTint
                            )
                        }
                    ) {
                        Text(
                            text = "Select Single EEG Channel:",
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            csv.availableChannels.forEach { ch ->
                                FilterChip(
                                    selected = uiState.selectedChannel == ch,
                                    onClick = { onSelectChannel(ch) },
                                    label = { Text(ch) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        val activeData = csv.channelMap[uiState.selectedChannel] ?: csv.channelMap.values.first()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8FBFF),
                            border = BorderStroke(1.dp, SoftBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "First 5 Samples Preview (t_sec | ${uiState.selectedChannel} uV):",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NavyPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                (0 until minOf(5, activeData.size)).forEach { idx ->
                                    val t = csv.timestampsSec[idx]
                                    val v = activeData[idx]
                                    val lbl = csv.groundTruthLabels?.getOrNull(idx)?.let { " | label=$it" } ?: ""
                                    Text(
                                        text = "${String.format("%.3f", t)}s   |   ${String.format("%+.2f", v)} uV$lbl",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MutedSlate
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                ClinicalSectionCard(
                    title = "Preprocessing & Window Segmentation",
                    subtitle = "Configure noise filtering, baseline correction, normalization, and window size",
                    trailing = {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Preprocessing settings",
                            tint = MedicalBlue
                        )
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("DC Baseline Removal", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                Text("Subtracts channel mean offset before 0.5–30 Hz bandpass", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                            }
                            Switch(
                                checked = uiState.preprocessConfig.removeBaseline,
                                onCheckedChange = onToggleBaseline
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Z-Score Signal Normalization", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                Text("Standardizes amplitude variance for TCN input stability", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                            }
                            Switch(
                                checked = uiState.preprocessConfig.normalizeZScore,
                                onCheckedChange = onToggleZScore
                            )
                        }

                        Text(
                            text = "Sliding Window Size (50% overlap):",
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 4, 8).forEach { sec ->
                                FilterChip(
                                    selected = uiState.preprocessConfig.windowSizeSec == sec,
                                    onClick = { onSelectWindowSize(sec) },
                                    label = { Text("${sec}s window") }
                                )
                            }
                        }

                        Button(
                            onClick = onRunAnalysis,
                            enabled = !uiState.isAnalyzing && uiState.activeCsv != null,
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_eeg_analysis_button")
                        ) {
                            if (uiState.isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Processing Signal...")
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Start EEG Analysis",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start EEG Analysis & Save Session")
                            }
                        }
                    }
                }
            }

            uiState.analysisBundle?.let { bundle ->
                item {
                    ClinicalSectionCard(
                        title = "Raw vs Filtered EEG Signal",
                        subtitle = "0.5–30 Hz bandpass + baseline conditioning",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Raw", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                                Spacer(modifier = Modifier.width(4.dp))
                                Switch(
                                    checked = uiState.showRawOverlay,
                                    onCheckedChange = onToggleRawOverlay
                                )
                            }
                        }
                    ) {
                        val duration = bundle.channelData.timestampsSec.lastOrNull() ?: 60.0
                        EegWaveformChart(
                            primarySignal = bundle.channelData.filteredMicroVolts,
                            secondaryOverlay = if (uiState.showRawOverlay) bundle.channelData.rawMicroVolts else null,
                            seizureHighlightRanges = bundle.postProcessedEvents.map { it.startSec..it.endSec },
                            totalDurationSec = duration
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onGoToDetection,
                            border = BorderStroke(1.dp, MedicalBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("View AI TCN Seizure Detection Results", color = MedicalBlue)
                        }
                    }
                }
            }
        }
    }
}
