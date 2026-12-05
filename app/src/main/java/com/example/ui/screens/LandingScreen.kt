package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.InfoPill
import com.example.ui.components.SimulatedDemoBanner
import com.example.ui.theme.MedicalBlue
import com.example.ui.theme.MedicalCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NormalEmerald
import com.example.ui.theme.SkyTint
import com.example.ui.theme.SoftBorder

@Composable
fun LandingScreen(
    totalParams: Int,
    onNavigateDashboard: () -> Unit,
    onNavigateAnalysis: () -> Unit,
    onNavigateDetection: () -> Unit,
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
                // Hero Card with Navy Gradient + Generated Neonatal EEG Illustration
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = NavyPrimary,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(NavyPrimary, NavyContainer)
                                )
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_neonatal_eeg_hero),
                                contentDescription = "Neonatal ICU single-channel EEG monitoring illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                NavyPrimary.copy(alpha = 0.92f)
                                            )
                                        )
                                    )
                            )
                            InfoPill(
                                text = "RESEARCH PROTOTYPE • SINGLE-CHANNEL EEG",
                                color = Color.White,
                                backgroundColor = MedicalBlue.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp)
                            )
                        }

                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                            Text(
                                text = "Neonatal Seizure Detection Using Lightweight TCNs",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Single-channel EEG monitoring prototype optimized for continuous bedside inference with multi-stage false alarm minimization.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFFCBD5E1)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onNavigateDashboard,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MedicalCyan,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("get_started_button")
                                ) {
                                    Text("Get Started")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open Dashboard",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                OutlinedButton(
                                    onClick = onNavigateAnalysis,
                                    border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("upload_eeg_cta")
                                ) {
                                    Text("Analyze CSV")
                                }
                            }
                        }
                    }
                }
            }

            item {
                SimulatedDemoBanner(
                    text = "Academic & Research Prototype Only: Not a clinically approved medical diagnostic system. Built-in predictions run in clearly labeled Simulated Demo Mode until a validated TFLite/PyTorch TCN model is bundled."
                )
            }

            item {
                ClinicalSectionCard(
                    title = "How the AI Detection Pipeline Works",
                    subtitle = "End-to-end single-channel processing designed for low-power bedside devices"
                ) {
                    val steps = listOf(
                        "1. Single-Channel Acquisition" to "Ingests 1-channel neonatal EEG (CSV or simulated NICU stream) with zero-permission document picker.",
                        "2. Signal Conditioning" to "Applies DC baseline removal, 0.5–30 Hz bandpass filtering, Z-score normalization, and sliding windows.",
                        "3. Lightweight TCN ($totalParams params)" to "Causal dilated 1D convolutions (d=1, 2, 4, 8) with residual skips extract multi-second rhythmicity.",
                        "4. False Alarm Minimization" to "Temporal smoothing, consecutive window gating, minimum duration, and refractory suppression filter transient artifacts."
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        steps.forEach { (heading, desc) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MedicalBlue)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(heading, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                    Text(desc, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                                }
                            }
                        }
                    }
                }
            }

            item {
                ClinicalSectionCard(
                    title = "Core Platform Capabilities",
                    subtitle = "Explore all seven biomedical research modules"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeatureRow(
                            icon = Icons.Outlined.GraphicEq,
                            title = "EEG Signal Analysis",
                            desc = "Upload multi-column CSVs, select a single channel, compare raw vs filtered waveforms, and tune window length."
                        )
                        FeatureRow(
                            icon = Icons.Outlined.Memory,
                            title = "Lightweight TCN Architecture",
                            desc = "Inspect causal dilated residual blocks and swap in trained TFLite/PyTorch Mobile weights via SeizureDetectorModel."
                        )
                        FeatureRow(
                            icon = Icons.Outlined.NotificationsOff,
                            title = "False Alarm Reduction Lab",
                            desc = "Tune thresholds, consecutive window counts, smoothing, and refractory gates with label-gated evaluation metrics."
                        )
                        FeatureRow(
                            icon = Icons.Outlined.MonitorHeart,
                            title = "Continuous Bedside Simulation",
                            desc = "Stream simulated background, motion artifacts, or evolving neonatal seizures with live alert notifications."
                        )
                        FeatureRow(
                            icon = Icons.Outlined.Analytics,
                            title = "PDF & CSV Research Reports",
                            desc = "Archive sessions locally using fictional research IDs and export native PDF or CSV logs."
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onNavigateDetection,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MedicalBlue)
                    ) {
                        Text("Inspect TCN Model Architecture", color = MedicalBlue)
                    }
                }
            }

            item {
                ClinicalSectionCard(
                    title = "Research Objectives & Technology Stack",
                    subtitle = "Built for biomedical signal processing & edge ML research"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Objectives: Minimize alarm fatigue in NICUs, reduce sensor count to single-channel EEG, keep model footprint ultra-lightweight (~27k parameters), and maintain transparent distinction between simulated demonstrations and clinically validated inference.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InfoPill("Kotlin + Compose", NavyPrimary, SkyTint, Modifier.weight(1f))
                            InfoPill("On-Device DSP", NormalEmerald, Color(0xFFECFDF5), Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InfoPill("Causal Dilated TCN", MedicalBlue, SkyTint, Modifier.weight(1f))
                            InfoPill("Room + PDF Export", NavyPrimary, Color(0xFFE2E8F0), Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = SkyTint.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, SoftBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = "About project",
                            tint = NavyPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "About NeoGuard EEG",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyPrimary
                            )
                            Text(
                                text = "Designed as a modular academic prototype. No real patient PII is stored; all built-in records use fictional IDs (RES-NEO-*).",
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

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FBFF))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SkyTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MedicalBlue,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
        }
    }
}
