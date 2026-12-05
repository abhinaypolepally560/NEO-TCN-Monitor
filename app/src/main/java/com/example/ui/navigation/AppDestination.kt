package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val route: String,
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val showInBottomBar: Boolean
) {
    OVERVIEW(
        route = "overview",
        title = "NeoGuard EEG Overview",
        shortLabel = "Home",
        subtitle = "Research Overview & Architecture",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        showInBottomBar = true
    ),
    DASHBOARD(
        route = "dashboard",
        title = "Monitoring Dashboard",
        shortLabel = "Dashboard",
        subtitle = "Central Clinical Summary (Simulated)",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        showInBottomBar = true
    ),
    SIGNAL_ANALYSIS(
        route = "signal_analysis",
        title = "EEG Signal Analysis",
        shortLabel = "Analysis",
        subtitle = "CSV Upload, Filtering & Windows",
        selectedIcon = Icons.Filled.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        showInBottomBar = true
    ),
    AI_DETECTION(
        route = "ai_detection",
        title = "AI Seizure Detection",
        shortLabel = "TCN AI",
        subtitle = "Lightweight TCN Demo & Architecture",
        selectedIcon = Icons.Filled.Psychology,
        unselectedIcon = Icons.Outlined.Psychology,
        showInBottomBar = false
    ),
    FALSE_ALARM(
        route = "false_alarm",
        title = "False Alarm Reduction",
        shortLabel = "False Alarm",
        subtitle = "Post-Processing & Threshold Lab",
        selectedIcon = Icons.Filled.FilterAlt,
        unselectedIcon = Icons.Outlined.FilterAlt,
        showInBottomBar = false
    ),
    LIVE_MONITOR(
        route = "live_monitor",
        title = "Bedside Live Monitor",
        shortLabel = "Monitor",
        subtitle = "Continuous Stream Simulation",
        selectedIcon = Icons.Filled.MonitorHeart,
        unselectedIcon = Icons.Outlined.MonitorHeart,
        showInBottomBar = true
    ),
    REPORTS(
        route = "reports",
        title = "Reports & History",
        shortLabel = "Reports",
        subtitle = "PDF & CSV Research Exports",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        showInBottomBar = true
    )
}
