package com.arnav.flowmeter.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.BuildConfig
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.logo.FlowMeterLogo
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.PrimaryButton
import com.arnav.flowmeter.components.buttons.SecondaryButton
import com.arnav.flowmeter.components.buttons.SegmentedControl
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.LinkRow
import com.arnav.flowmeter.components.icons.FlowIcon
import com.arnav.flowmeter.components.icons.FlowIcons
import com.arnav.flowmeter.components.layout.Gap
import com.arnav.flowmeter.components.layout.ScreenTitle
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.components.layout.TabScreen
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.model.FlowThresholds
import com.arnav.flowmeter.data.model.FlowUnit
import com.arnav.flowmeter.data.state.FlowMeterUiState
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class SettingsSheet { CONNECTION, ABOUT, PRIVACY, TERMS }

private val PipePresetsMm = listOf(15.0, 20.0, 25.0, 32.0, 50.0)

/** Connection choices. Held in memory only; nothing reads them yet. */
private class ConnectionPreferences {
    var autoReconnect by mutableStateOf(true)
    var backgroundSync by mutableStateOf(true)
    var signalLossAlert by mutableStateOf(false)
    var syncIntervalIndex by mutableIntStateOf(1)
    var timeoutIndex by mutableIntStateOf(1)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    selectedThemeIndex: Int = 1,
    selectedFontSizeIndex: Int = 1,
    selectedAccentIndex: Int = 0,
    onThemeSelected: (Int) -> Unit = {},
    onFontSizeSelected: (Int) -> Unit = {},
    onAccentSelected: (Int) -> Unit = {},
    onUpdateThresholds: (FlowThresholds) -> Unit = {},
    onSelectFlowUnit: (FlowUnit) -> Unit = {},
    onUpdatePipeDiameter: (Double) -> Unit = {},
    modifier: Modifier = Modifier,
    onDeviceClick: () -> Unit = {}
) {
    var alertNotifications by remember { mutableStateOf(true) }
    var deviceNotifications by remember { mutableStateOf(true) }
    var updateNotifications by remember { mutableStateOf(true) }
    val connection = remember { ConnectionPreferences() }
    var openSheet by remember { mutableStateOf<SettingsSheet?>(null) }

    TabScreen(modifier = modifier, header = { ScreenTitle("Settings") }) {
        GroupHeader("Measurement", first = true)
        SettingsGroup {
            SettingBlock("Flow unit", uiState.flowUnit.label) {
                val units = FlowUnit.entries
                SegmentedControl(
                    options = units.map { it.shortLabel },
                    selectedIndex = units.indexOf(uiState.flowUnit),
                    onSelect = { onSelectFlowUnit(units[it]) }
                )
            }
            GroupDivider()
            SettingBlock("Pipe diameter", "${uiState.pipeDiameterMm.toInt()} mm") {
                SegmentedControl(
                    options = PipePresetsMm.map { it.toInt().toString() },
                    selectedIndex = PipePresetsMm.indexOfFirst { abs(it - uiState.pipeDiameterMm) < 0.5 },
                    onSelect = { onUpdatePipeDiameter(PipePresetsMm[it]) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-5.0 to "−5", -1.0 to "−1", 1.0 to "+1", 5.0 to "+5").forEach { (delta, label) ->
                        SecondaryButton(
                            text = label,
                            onClick = {
                                onUpdatePipeDiameter((uiState.pipeDiameterMm + delta).coerceIn(1.0, 2000.0))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(text = "Used to calculate flow velocity.", style = FlowMeterTypography.Caption)
            }
            GroupDivider()
            val limits = uiState.thresholds
            fun limit(lpm: Double) = displayNumber(uiState.convertFlowRate(lpm), 1)
            LinkRow(
                title = "Reset flow limits",
                subtitle = "Normal is ${limit(limits.lowFlowMaxLpm)} – ${limit(limits.normalFlowMaxLpm)} ${uiState.flowUnit.shortLabel}",
                onClick = { onUpdateThresholds(FlowThresholds()) }
            )
        }

        GroupHeader("Device")
        SettingsGroup {
            LinkRow(
                title = uiState.device?.deviceName ?: "ESP32 FlowMeter",
                subtitle = "Status, health and calibration",
                onClick = onDeviceClick
            )
            GroupDivider()
            LinkRow(title = "Connection", onClick = { openSheet = SettingsSheet.CONNECTION })
        }

        GroupHeader("Appearance")
        SettingsGroup {
            SettingBlock("Theme") {
                SegmentedControl(listOf("Light", "Dark", "System"), selectedThemeIndex, onThemeSelected)
            }
            GroupDivider()
            SettingBlock("Text size") {
                SegmentedControl(listOf("Small", "Default", "Large"), selectedFontSizeIndex, onFontSizeSelected)
            }
            GroupDivider()
            SettingBlock("Accent", FlowMeterColors.Accents.getOrNull(selectedAccentIndex)?.name) {
                AccentPicker(selectedAccentIndex, onAccentSelected)
            }
        }

        GroupHeader("Notifications")
        SettingsGroup {
            SwitchRow("Alerts", "Unusual water use", alertNotifications) { alertNotifications = it }
            GroupDivider()
            SwitchRow("Device", "Connection and status changes", deviceNotifications) { deviceNotifications = it }
            GroupDivider()
            SwitchRow("App updates", "New versions", updateNotifications) { updateNotifications = it }
        }

        GroupHeader("About")
        SettingsGroup {
            LinkRow(
                title = "About FlowMeter",
                subtitle = "Version ${BuildConfig.VERSION_NAME}",
                onClick = { openSheet = SettingsSheet.ABOUT }
            )
            GroupDivider()
            LinkRow(title = "Privacy policy", onClick = { openSheet = SettingsSheet.PRIVACY })
            GroupDivider()
            LinkRow(title = "Terms of service", onClick = { openSheet = SettingsSheet.TERMS })
        }
    }

    openSheet?.let { sheet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        val close: () -> Unit = {
            scope.launch { sheetState.hide() }.invokeOnCompletion { openSheet = null }
        }
        ModalBottomSheet(
            onDismissRequest = { openSheet = null },
            sheetState = sheetState,
            containerColor = FlowMeterColors.Surface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp)
            ) {
                when (sheet) {
                    SettingsSheet.CONNECTION -> ConnectionSheet(connection)
                    SettingsSheet.ABOUT -> AboutSheet()
                    SettingsSheet.PRIVACY -> PrivacySheet()
                    SettingsSheet.TERMS -> TermsSheet()
                }
                Gap(20)
                PrimaryButton(text = "Done", onClick = close, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun GroupHeader(title: String, first: Boolean = false) {
    if (first) {
        Text(
            text = title,
            style = FlowMeterTypography.Heading,
            modifier = Modifier
                .padding(bottom = 10.dp)
                .semantics { heading() }
        )
    } else {
        SectionHeader(title)
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    FlowMeterCard(modifier = Modifier.fillMaxWidth(), padded = false) { Column(content = content) }
}

@Composable
private fun GroupDivider() = HorizontalDivider(color = FlowMeterColors.Outline)

/** A setting whose control needs the full width, with its current [value] beside the title. */
@Composable
private fun SettingBlock(title: String, value: String? = null, control: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = title, style = FlowMeterTypography.Value)
            if (value != null) Text(text = value, style = FlowMeterTypography.BodySecondary)
        }
        control()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 16,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 60.dp)
            .padding(horizontal = horizontalPadding.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = FlowMeterTypography.Value)
            Text(text = subtitle, style = FlowMeterTypography.Caption)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = FlowMeterColors.OnAccent,
                checkedTrackColor = FlowMeterColors.Accent,
                uncheckedThumbColor = FlowMeterColors.TextMuted,
                uncheckedTrackColor = FlowMeterColors.SurfaceMuted,
                uncheckedBorderColor = FlowMeterColors.TextMuted
            )
        )
    }
}

@Composable
private fun AccentPicker(selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowMeterColors.Accents.forEachIndexed { index, accent ->
            val selected = index == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = selected, role = Role.RadioButton) { onSelect(index) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (FlowMeterColors.IsDark) accent.dark else accent.light, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) FlowIcon(FlowIcons.Check, size = 20.dp, tint = FlowMeterColors.OnAccent)
                }
                Text(text = accent.name, style = FlowMeterTypography.Caption)
            }
        }
    }
}

@Composable
private fun SheetTitle(title: String) {
    Text(
        text = title,
        style = FlowMeterTypography.BarTitle,
        modifier = Modifier
            .padding(bottom = 12.dp)
            .semantics { heading() }
    )
}

@Composable
private fun ConnectionSheet(preferences: ConnectionPreferences) {
    SheetTitle("Connection")
    SwitchRow("Reconnect automatically", "Find the meter again on launch", preferences.autoReconnect,
        horizontalPadding = 0) { preferences.autoReconnect = it }
    GroupDivider()
    SwitchRow("Sync in background", "Keep readings current while the app is minimised", preferences.backgroundSync,
        horizontalPadding = 0) { preferences.backgroundSync = it }
    GroupDivider()
    SwitchRow("Signal loss alert", "Notify when the signal becomes weak", preferences.signalLossAlert,
        horizontalPadding = 0) { preferences.signalLossAlert = it }
    Gap(16)
    Text(text = "Sync interval", style = FlowMeterTypography.Value)
    Gap(8)
    SegmentedControl(listOf("5 s", "10 s", "30 s", "60 s"), preferences.syncIntervalIndex,
        { preferences.syncIntervalIndex = it })
    Gap(16)
    Text(text = "Connection timeout", style = FlowMeterTypography.Value)
    Gap(8)
    SegmentedControl(listOf("15 s", "30 s", "60 s"), preferences.timeoutIndex,
        { preferences.timeoutIndex = it })
}

@Composable
private fun TextSections(sections: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        sections.forEach { (heading, body) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = heading, style = FlowMeterTypography.Heading)
                Text(text = body, style = FlowMeterTypography.BodySecondary)
            }
        }
    }
}

@Composable
private fun AboutSheet() {
    val links = LocalUriHandler.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        FlowMeterLogo(size = 52.dp)
        Column {
            Text(text = "FlowMeter", style = FlowMeterTypography.BarTitle)
            Text(
                text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                style = FlowMeterTypography.Caption
            )
        }
    }
    Gap(16)
    Text(
        text = "An ESP32 counts flow sensor pulses and sends readings over Wi-Fi to Supabase. The Android app tracks flow and compares each pour with a 1,000 mL reference.",
        style = FlowMeterTypography.BodySecondary
    )
    Gap(20)
    TextSections(
        listOf(
            "Student team" to "Arnav Paniya\nChinmay Ravindra Gowda\nNiharika M",
            "Institution" to "BMS Institute of Technology and Management (BMSIT)",
            "Project guides" to "Dr. Vijayalakshmi G V\nProfessor, Electronics and Communication Engineering, BMSIT"
        )
    )
    Gap(8)
    Text(
        text = "Dr. Alex Noel Joseph Raj · LinkedIn ↗",
        style = FlowMeterTypography.Value.copy(color = FlowMeterColors.Accent),
        modifier = Modifier
            .clickable { links.openUri("https://www.linkedin.com/in/alex-noel-joseph-raj-25b35b13/") }
            .padding(vertical = 8.dp)
    )
    Text(
        text = "Senior Engineer, Cyber AI Hub\nMomentum One Zero (formerly ECIT)\nQueen’s University Belfast\nNorthern Ireland, United Kingdom",
        style = FlowMeterTypography.BodySecondary
    )
}

@Composable
private fun PrivacySheet() {
    SheetTitle("Privacy policy")
    TextSections(
        listOf(
            "Zero Cloud Telemetry Harvesting" to "FlowMeter never transmits your water consumption habits, sensor readings, or device identifiers to external third-party servers without your explicit manual export action.",
            "Local BLE & On-Device Storage" to "All live measurements, daily aggregations, and alert history are stored and calculated strictly on your local device hardware.",
            "Device Permissions" to "Bluetooth Nearby Devices permissions are utilized exclusively to discover and maintain communication with your local FlowMeter sensor node."
        )
    )
}

@Composable
private fun TermsSheet() {
    SheetTitle("Terms of service")
    TextSections(
        listOf(
            "1. IoT Telemetry Monitoring" to "FlowMeter is designed for monitoring water flow rate, cumulative volume, and system alerts. Sensor accuracy depends on proper hardware calibration and fluid viscosity.",
            "2. Critical & Industrial Use" to "For commercial or critical infrastructure, ensure secondary physical verification meters and appropriate fail-safe backflow prevention systems are in place.",
            "3. Software Updates & Firmware" to "Periodic firmware updates may be required to maintain peak sensor timing accuracy and secure BLE communication."
        )
    )
}
