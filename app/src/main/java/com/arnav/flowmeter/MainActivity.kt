package com.arnav.flowmeter

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.components.navigation.BottomNavBar
import com.arnav.flowmeter.components.navigation.NavigationTab
import com.arnav.flowmeter.data.state.FlowMeterStateHolder
import com.arnav.flowmeter.screens.alerts.AlertsScreen
import com.arnav.flowmeter.screens.analytics.AnalyticsScreen
import com.arnav.flowmeter.screens.device.DeviceScreen
import com.arnav.flowmeter.screens.flow.FlowDetailScreen
import com.arnav.flowmeter.screens.home.HomeScreen
import com.arnav.flowmeter.screens.livemonitoring.LiveMonitoringScreen
import com.arnav.flowmeter.screens.session.SessionDetailScreen
import com.arnav.flowmeter.screens.settings.SettingsScreen
import com.arnav.flowmeter.screens.splash.SplashScreen
import com.arnav.flowmeter.screens.volume.VolumeDetailScreen
import com.arnav.flowmeter.ui.theme.FlowMeterTheme

sealed interface AppDestination {
    data class MainTab(val tab: NavigationTab) : AppDestination
    data class FlowDetail(val fromTab: NavigationTab = NavigationTab.HOME) : AppDestination
    data class VolumeDetail(val fromTab: NavigationTab = NavigationTab.HOME) : AppDestination
    data class SessionDetail(val fromTab: NavigationTab = NavigationTab.HOME) : AppDestination
    data class DeviceHealth(val fromTab: NavigationTab = NavigationTab.HOME) : AppDestination
    data class LiveMonitoring(val fromTab: NavigationTab = NavigationTab.HOME) : AppDestination
}

class MainActivity : ComponentActivity() {
    private val meter by viewModels<FlowMeterStateHolder>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences("flowmeter_appearance", Context.MODE_PRIVATE) }
            var themeIndex by remember { mutableIntStateOf(prefs.getInt("theme_index", 1)) }
            var fontSizeIndex by remember { mutableIntStateOf(prefs.getInt("font_size_index", 1)) }
            var accentIndex by remember { mutableIntStateOf(prefs.getInt("accent_index", 0)) }

            FlowMeterTheme(
                themeIndex = themeIndex,
                fontSizeIndex = fontSizeIndex,
                accentIndex = accentIndex
            ) {
                FlowMeterRoot(
                    stateHolder = meter,
                    themeIndex = themeIndex,
                    fontSizeIndex = fontSizeIndex,
                    accentIndex = accentIndex,
                    onThemeChange = { idx ->
                        themeIndex = idx
                        prefs.edit().putInt("theme_index", idx).apply()
                    },
                    onFontSizeChange = { idx ->
                        fontSizeIndex = idx
                        prefs.edit().putInt("font_size_index", idx).apply()
                    },
                    onAccentChange = { idx ->
                        accentIndex = idx
                        prefs.edit().putInt("accent_index", idx).apply()
                    }
                )
            }
        }
    }
}

@Composable
fun FlowMeterRoot(
    stateHolder: FlowMeterStateHolder,
    themeIndex: Int = 1,
    fontSizeIndex: Int = 1,
    accentIndex: Int = 0,
    onThemeChange: (Int) -> Unit = {},
    onFontSizeChange: (Int) -> Unit = {},
    onAccentChange: (Int) -> Unit = {}
) {
    var isSplashVisible by remember { mutableStateOf(true) }

    AnimatedContent(
        targetState = isSplashVisible,
        transitionSpec = {
            fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
        },
        label = "SplashToMainTransition"
    ) { showSplash ->
        if (showSplash) {
            SplashScreen(
                onSplashFinished = { isSplashVisible = false }
            )
        } else {
            FlowMeterApp(
                stateHolder = stateHolder,
                themeIndex = themeIndex,
                fontSizeIndex = fontSizeIndex,
                accentIndex = accentIndex,
                onThemeChange = onThemeChange,
                onFontSizeChange = onFontSizeChange,
                onAccentChange = onAccentChange
            )
        }
    }
}

@Composable
fun FlowMeterApp(
    stateHolder: FlowMeterStateHolder,
    themeIndex: Int = 1,
    fontSizeIndex: Int = 1,
    accentIndex: Int = 0,
    onThemeChange: (Int) -> Unit = {},
    onFontSizeChange: (Int) -> Unit = {},
    onAccentChange: (Int) -> Unit = {}
) {
    val uiState by stateHolder.uiState.collectAsState()

    var currentDestination by remember { mutableStateOf<AppDestination>(AppDestination.MainTab(NavigationTab.HOME)) }
    var selectedTab by remember { mutableStateOf(NavigationTab.HOME) }

    val showNavBar = currentDestination is AppDestination.MainTab
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlowMeterColors.Background)
    ) {
        AnimatedContent(
            targetState = currentDestination,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
            },
            label = "ScreenTransition"
        ) { destination ->
            when (destination) {
                is AppDestination.MainTab -> {
                    when (destination.tab) {
                        NavigationTab.HOME -> HomeScreen(
                            onDemoAction = stateHolder::demoAction,
                            uiState = uiState,
                            onAlertsClick = {
                                selectedTab = NavigationTab.ALERTS
                                currentDestination = AppDestination.MainTab(NavigationTab.ALERTS)
                            },
                            onFlowDetailClick = {
                                currentDestination = AppDestination.FlowDetail(fromTab = NavigationTab.HOME)
                            },
                            onVolumeDetailClick = {
                                currentDestination = AppDestination.VolumeDetail(fromTab = NavigationTab.HOME)
                            },
                            onSessionDetailClick = {
                                currentDestination = AppDestination.SessionDetail(fromTab = NavigationTab.HOME)
                            },
                            onDeviceHealthClick = {
                                currentDestination = AppDestination.DeviceHealth(fromTab = NavigationTab.HOME)
                            }
                        )
                        NavigationTab.ANALYTICS -> AnalyticsScreen(
                            uiState = uiState,
                            onSelectTimeRange = { stateHolder.selectAnalyticsTimeRange(it) },
                            onSelectCustomRange = { start, end -> stateHolder.setCustomDateRange(start, end) },
                            onSelectSession = { stateHolder.selectSession(it) },
                            onSelectBucketGranularity = { stateHolder.updateBucketGranularity(it) },
                            onBuildCsv = { stateHolder.buildCsvExport() },
                            onBuildRawCsv = { stateHolder.buildRawCsvExport() },
                            onBuildAlertsCsv = { stateHolder.buildAlertHistoryCsvExport() },
                            onBuildPdfData = { stateHolder.buildPdfReportData() }
                        )
                        NavigationTab.ALERTS -> AlertsScreen(
                            uiState = uiState
                        )
                        NavigationTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            selectedThemeIndex = themeIndex,
                            selectedFontSizeIndex = fontSizeIndex,
                            selectedAccentIndex = accentIndex,
                            onThemeSelected = onThemeChange,
                            onFontSizeSelected = onFontSizeChange,
                            onAccentSelected = onAccentChange,
                            onUpdateThresholds = { stateHolder.updateThresholds(it) },
                            onSelectFlowUnit = { stateHolder.updateFlowUnit(it) },
                            onUpdatePipeDiameter = { stateHolder.updatePipeDiameterMm(it) },
                            onDeviceClick = {
                                currentDestination = AppDestination.DeviceHealth(fromTab = NavigationTab.SETTINGS)
                            }
                        )
                    }
                }
                is AppDestination.FlowDetail -> FlowDetailScreen(
                    uiState = uiState,
                    onBackClick = {
                        currentDestination = AppDestination.MainTab(destination.fromTab)
                    }
                )
                is AppDestination.VolumeDetail -> VolumeDetailScreen(
                    uiState = uiState,
                    onBackClick = {
                        currentDestination = AppDestination.MainTab(destination.fromTab)
                    },
                    onViewSessionsClick = {
                        currentDestination = AppDestination.SessionDetail(fromTab = destination.fromTab)
                    }
                )
                is AppDestination.SessionDetail -> SessionDetailScreen(
                    uiState = uiState,
                    onBackClick = {
                        currentDestination = AppDestination.MainTab(destination.fromTab)
                    }
                )
                is AppDestination.DeviceHealth -> DeviceScreen(
                    uiState = uiState,
                    onBackClick = {
                        currentDestination = AppDestination.MainTab(destination.fromTab)
                    },
                    onRefreshClick = {
                        stateHolder.refreshNow()
                    }
                )
                is AppDestination.LiveMonitoring -> LiveMonitoringScreen(
                    uiState = uiState,
                    onBackClick = {
                        currentDestination = AppDestination.MainTab(destination.fromTab)
                    }
                )
            }
        }

        if (showNavBar) {
            BottomNavBar(
                selectedTab = selectedTab,
                hasActiveAlert = uiState.activeAlert != null,
                onTabSelected = { tab ->
                    selectedTab = tab
                    currentDestination = AppDestination.MainTab(tab)
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FlowMeterAppPreview() {
    FlowMeterTheme {
        HomeScreen(com.arnav.flowmeter.data.state.FlowMeterUiState())
    }
}