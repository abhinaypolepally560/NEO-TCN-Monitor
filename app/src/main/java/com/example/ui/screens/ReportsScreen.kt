package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AnalysisSessionEntity
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.InfoPill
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(
    sessions: List<AnalysisSessionEntity>,
    statusMessage: String?,
    onExportPdf: (Uri, AnalysisSessionEntity) -> Unit,
    onExportCsv: (Uri, AnalysisSessionEntity) -> Unit,
    onDeleteSession: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingExportSession by remember { mutableStateOf<AnalysisSessionEntity?>(null) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val session = pendingExportSession
        if (uri != null && session != null) {
            onExportPdf(uri, session)
        }
        pendingExportSession = null
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val session = pendingExportSession
        if (uri != null && session != null) {
            onExportCsv(uri, session)
        }
        pendingExportSession = null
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SimulatedDemoBanner(
                    text = "Fictional Research IDs Only (RES-NEO-*): No real patient identifiers are stored. Sessions are archived locally for academic PDF & CSV reporting."
                )
            }

            if (statusMessage != null) {
                item {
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
                            Icon(Icons.Outlined.Download, contentDescription = null, tint = NormalEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF065F46))
                        }
                    }
                }
            }

            if (sessions.isEmpty()) {
                item {
                    ClinicalSectionCard(title = "No Archived Sessions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = "Empty reports",
                                tint = MedicalBlue,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Run an EEG CSV analysis or complete a Live Monitoring session to generate downloadable PDF and CSV research reports.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }
                    }
                }
            } else {
                items(sessions, key = { it.id }) { session ->
                    SessionReportCard(
                        session = session,
                        onDownloadPdf = {
                            pendingExportSession = session
                            pdfExportLauncher.launch("${session.patientResearchId}_report.pdf")
                        },
                        onDownloadCsv = {
                            pendingExportSession = session
                            csvExportLauncher.launch("${session.patientResearchId}_windows.csv")
                        },
                        onDelete = { onDeleteSession(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionReportCard(
    session: AnalysisSessionEntity,
    onDownloadPdf: () -> Unit,
    onDownloadCsv: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(session.createdAtMillis) {
        SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date(session.createdAtMillis))
    }

    ClinicalSectionCard(
        title = session.sessionTitle,
        subtitle = "Research ID: ${session.patientResearchId} • $dateStr",
        trailing = {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete session report",
                    tint = MutedSlate
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoPill(
                    text = "Duration: ${String.format("%.1f", session.durationSec)}s",
                    color = NavyPrimary,
                    backgroundColor = SkyTint
                )
                InfoPill(
                    text = "Events: ${session.postProcessedEventsCount} (raw ${session.rawDetectionsCount})",
                    color = if (session.postProcessedEventsCount > 0) SeizureCrimson else NormalEmerald,
                    backgroundColor = if (session.postProcessedEventsCount > 0) SeizureCrimsonBg else NormalEmeraldBg
                )
            }

            Text(
                text = "Channel: ${session.channelName} • Windows: ${session.windowsAnalyzed} • Peak Prob: ${String.format("%.1f%%", session.peakSeizureProb * 100f)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            Text(
                text = "Model Mode: ${session.modelMode}",
                style = MaterialTheme.typography.labelMedium,
                color = MedicalBlue
            )

            if (session.hasGroundTruth && session.f1Score != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF8FBFF),
                    border = BorderStroke(1.dp, SoftBorder)
                ) {
                    Text(
                        text = "Labeled Eval — Sens: ${session.sensitivity?.let { String.format("%.0f%%", it * 100) } ?: "N/A"} | Spec: ${session.specificity?.let { String.format("%.0f%%", it * 100) } ?: "N/A"} | F1: ${String.format("%.3f", session.f1Score)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                Text(
                    text = "Performance metrics omitted (no ground-truth labels attached).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDownloadPdf,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_pdf_${session.id}")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Download PDF", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF Report")
                }
                OutlinedButton(
                    onClick = onDownloadCsv,
                    border = BorderStroke(1.dp, MedicalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_${session.id}")
                ) {
                    Icon(Icons.Outlined.TableView, contentDescription = "Export CSV", tint = MedicalBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSV Export", color = MedicalBlue)
                }
            }
        }
    }
}
