package com.arnav.flowmeter.components.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.icons.FlowIcon
import com.arnav.flowmeter.components.icons.FlowIcons

enum class NavigationTab(val title: String, val icon: ImageVector) {
    HOME("Home", FlowIcons.Home),
    ANALYTICS("Analytics", FlowIcons.Analytics),
    ALERTS("Alerts", FlowIcons.Alerts),
    SETTINGS("Settings", FlowIcons.Settings)
}

/** Docked navigation. Content sits above it, never underneath. */
@Composable
fun BottomNavBar(
    selectedTab: NavigationTab,
    hasActiveAlert: Boolean,
    onTabSelected: (NavigationTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FlowMeterColors.Surface)
    ) {
        HorizontalDivider(color = FlowMeterColors.Outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .selectableGroup()
        ) {
            NavigationTab.entries.forEach { tab ->
                NavItem(
                    tab = tab,
                    selected = tab == selectedTab,
                    showBadge = tab == NavigationTab.ALERTS && hasActiveAlert,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    tab: NavigationTab,
    selected: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) FlowMeterColors.Accent else FlowMeterColors.TextSecondary
    Column(
        modifier = modifier
            .height(64.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { if (showBadge) contentDescription = "Active alert" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(28.dp)
                .background(if (selected) tint.copy(alpha = 0.14f) else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            FlowIcon(tab.icon, size = 22.dp, tint = tint)
            if (showBadge) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .offset(x = 9.dp, y = (-8).dp)
                        .size(8.dp)
                        .background(FlowMeterColors.Danger, CircleShape)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = tab.title,
            style = FlowMeterTypography.Caption.copy(
                color = if (selected) FlowMeterColors.TextPrimary else FlowMeterColors.TextSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        )
    }
}
