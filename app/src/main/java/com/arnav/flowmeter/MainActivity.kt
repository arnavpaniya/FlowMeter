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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.components.navigation.FloatingBottomNavBar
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
            fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
        },
        label = "SplashToMainTransition"
    ) { showSplash ->
        if (showSplash) {
            SplashScreen(
                onSplashFinished = { isSplashVisible = false }
            )
        } else {
            FlowMeterApp(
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
    themeIndex: Int = 1,
    fontSizeIndex: Int = 1,
    accentIndex: Int = 0,
    onThemeChange: (Int) -> Unit = {},
    onFontSizeChange: (Int) -> Unit = {},
    onAccentChange: (Int) -> Unit = {}
) {
    val stateHolder = remember { FlowMeterStateHolder() }
    DisposableEffect(stateHolder) {
        onDispose { stateHolder.dispose() }
    }
    val uiState by stateHolder.uiState.collectAsState()

    var currentDestination by remember { mutableStateOf<AppDestination>(AppDestination.MainTab(NavigationTab.HOME)) }
    var selectedTab by remember { mutableStateOf(NavigationTab.HOME) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FlowMeterColors.BackgroundDark)
    ) {
        // Screen Content Router with Smooth Crossfade
        AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
                fadeIn(animationSpec = tween(280)) togetherWith fadeOut(animationSpec = tween(280))
            },
            label = "ScreenTransition"
        ) { destination ->
            when (destination) {
                is AppDestination.MainTab -> {
                    when (destination.tab) {
                        NavigationTab.HOME -> HomeScreen(
                            uiState = uiState,
                            onNotificationsClick = {
                                selectedTab = NavigationTab.ALERTS
                                currentDestination = AppDestination.MainTab(NavigationTab.ALERTS)
                            },
                            onSettingsClick = {
                                selectedTab = NavigationTab.SETTINGS
                                currentDestination = AppDestination.MainTab(NavigationTab.SETTINGS)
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
                            onBuildPdfData = { stateHolder.buildPdfReportData() },
                            onNotificationsClick = {
                                selectedTab = NavigationTab.ALERTS
                                currentDestination = AppDestination.MainTab(NavigationTab.ALERTS)
                            },
                            onSettingsClick = {
                                selectedTab = NavigationTab.SETTINGS
                                currentDestination = AppDestination.MainTab(NavigationTab.SETTINGS)
                            }
                        )
                        NavigationTab.ALERTS -> AlertsScreen(
                            uiState = uiState,
                            onNotificationsClick = {
                                selectedTab = NavigationTab.ALERTS
                                currentDestination = AppDestination.MainTab(NavigationTab.ALERTS)
                            },
                            onSettingsClick = {
                                selectedTab = NavigationTab.SETTINGS
                                currentDestination = AppDestination.MainTab(NavigationTab.SETTINGS)
                            }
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
                            onNotificationsClick = {
                                selectedTab = NavigationTab.ALERTS
                                currentDestination = AppDestination.MainTab(NavigationTab.ALERTS)
                            },
                            onSettingsClick = {
                                selectedTab = NavigationTab.SETTINGS
                                currentDestination = AppDestination.MainTab(NavigationTab.SETTINGS)
                            },
                            onConnectDeviceClick = {
                                currentDestination = AppDestination.DeviceHealth(fromTab = NavigationTab.SETTINGS)
                            },
                            onDeviceInfoClick = {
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

        // Floating Bottom Navigation Bar (Visible on Main Tabs)
        if (currentDestination is AppDestination.MainTab) {
            FloatingBottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    currentDestination = AppDestination.MainTab(tab)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F19)
@Composable
fun FlowMeterAppPreview() {
    FlowMeterTheme {
        FlowMeterApp()
    }
}