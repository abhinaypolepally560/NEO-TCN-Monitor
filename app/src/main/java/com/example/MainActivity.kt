package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.sim.SimulatedEegGenerator
import com.example.ui.navigation.AppDestination
import com.example.ui.screens.AiDetectionScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FalseAlarmScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.LiveMonitoringScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SignalAnalysisScreen
import com.example.ui.theme.MedicalBlue
import com.example.ui.theme.MedicalCyan
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NeoGuardTheme
import com.example.ui.theme.SkyTint
import com.example.ui.viewmodel.NeoGuardViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeoGuardTheme {
                NeoGuardApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeoGuardApp(
    viewModel: NeoGuardViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.OVERVIEW.route
    val currentDest = AppDestination.entries.firstOrNull { it.route == currentRoute }
        ?: AppDestination.OVERVIEW

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    fun navigateTo(dest: AppDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = NavyPrimary,
                drawerContentColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyContainer)
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = "NeoGuard EEG",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Neonatal Seizure Detection • Lightweight TCN",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFBAE6FD)
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp)
                ) {
                    AppDestination.entries.forEach { dest ->
                        val selected = dest == currentDest
                        NavigationDrawerItem(
                            label = {
                                Column {
                                    Text(dest.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        dest.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) NavyPrimary.copy(alpha = 0.75f) else Color(0xFFCBD5E1)
                                    )
                                }
                            },
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTo(dest)
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.title
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = SkyTint,
                                selectedTextColor = NavyPrimary,
                                selectedIconColor = MedicalBlue,
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = Color.White,
                                unselectedIconColor = Color(0xFF93C5FD)
                            ),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_${dest.route}")
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 700.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = currentDest.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentDest.subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFBAE6FD),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = "Open navigation menu",
                                    tint = Color.White
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = NavyPrimary,
                            titleContentColor = Color.White
                        )
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = Color.White,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppDestination.entries.filter { it.showInBottomBar }.forEach { dest ->
                                val selected = dest == currentDest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.shortLabel
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.shortLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NavyPrimary,
                                        selectedTextColor = NavyPrimary,
                                        indicatorColor = SkyTint,
                                        unselectedIconColor = Color(0xFF64748B),
                                        unselectedTextColor = Color(0xFF64748B)
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = Color.White,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = dest == currentDest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.shortLabel
                                        )
                                    },
                                    label = { Text(dest.shortLabel) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    NavHost(
                        navController = navController,
                        startDestination = AppDestination.OVERVIEW.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(AppDestination.OVERVIEW.route) {
                            LandingScreen(
                                totalParams = viewModel.totalModelParams,
                                onNavigateDashboard = { navigateTo(AppDestination.DASHBOARD) },
                                onNavigateAnalysis = { navigateTo(AppDestination.SIGNAL_ANALYSIS) },
                                onNavigateDetection = { navigateTo(AppDestination.AI_DETECTION) }
                            )
                        }
                        composable(AppDestination.DASHBOARD.route) {
                            DashboardScreen(
                                bundle = uiState.analysisBundle,
                                liveMonitor = uiState.liveMonitor,
                                onOpenLiveMonitor = { navigateTo(AppDestination.LIVE_MONITOR) },
                                onOpenFalseAlarmLab = { navigateTo(AppDestination.FALSE_ALARM) },
                                onOpenSignalAnalysis = { navigateTo(AppDestination.SIGNAL_ANALYSIS) }
                            )
                        }
                        composable(AppDestination.SIGNAL_ANALYSIS.route) {
                            SignalAnalysisScreen(
                                uiState = uiState,
                                onImportCsv = viewModel::importCsvFromUri,
                                onSelectPreset = viewModel::loadPresetAndAnalyze,
                                onSelectChannel = viewModel::selectChannel,
                                onToggleBaseline = { enabled ->
                                    viewModel.updatePreprocessConfig { it.copy(removeBaseline = enabled) }
                                },
                                onToggleZScore = { enabled ->
                                    viewModel.updatePreprocessConfig { it.copy(normalizeZScore = enabled) }
                                },
                                onSelectWindowSize = { sec ->
                                    viewModel.updatePreprocessConfig { it.copy(windowSizeSec = sec) }
                                },
                                onToggleRawOverlay = viewModel::toggleRawOverlay,
                                onRunAnalysis = { viewModel.runAnalysis(saveToHistory = true) },
                                onGoToDetection = { navigateTo(AppDestination.AI_DETECTION) }
                            )
                        }
                        composable(AppDestination.AI_DETECTION.route) {
                            AiDetectionScreen(
                                bundle = uiState.analysisBundle,
                                tcnLayers = viewModel.modelSpecs,
                                totalParams = viewModel.totalModelParams,
                                selectedLayerIndex = uiState.selectedTcnLayerIndex,
                                onSelectLayer = viewModel::selectTcnLayer,
                                onOpenFalseAlarmLab = { navigateTo(AppDestination.FALSE_ALARM) }
                            )
                        }
                        composable(AppDestination.FALSE_ALARM.route) {
                            FalseAlarmScreen(
                                bundle = uiState.analysisBundle,
                                config = uiState.falseAlarmConfig,
                                labeledPreset = SimulatedEegGenerator.getPresets().firstOrNull { it.hasGroundTruth },
                                onUpdateConfig = viewModel::updateFalseAlarmConfig,
                                onLoadLabeledPreset = viewModel::loadPresetAndAnalyze
                            )
                        }
                        composable(AppDestination.LIVE_MONITOR.route) {
                            LiveMonitoringScreen(
                                state = uiState.liveMonitor,
                                onSelectScenario = viewModel::setMonitoringScenario,
                                onStart = viewModel::startMonitoring,
                                onPauseResume = viewModel::pauseMonitoring,
                                onStop = { viewModel.stopMonitoring(saveSession = true) }
                            )
                        }
                        composable(AppDestination.REPORTS.route) {
                            ReportsScreen(
                                sessions = savedSessions,
                                statusMessage = uiState.statusMessage,
                                onExportPdf = viewModel::exportPdf,
                                onExportCsv = viewModel::exportCsv,
                                onDeleteSession = viewModel::deleteSession
                            )
                        }
                    }
                }
            }
        }
    }
}
