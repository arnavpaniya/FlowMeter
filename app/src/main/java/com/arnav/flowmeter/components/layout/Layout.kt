package com.arnav.flowmeter.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.icons.FlowIcon
import com.arnav.flowmeter.components.icons.FlowIcons

private val ScreenPadding = 16.dp

/** Page frame for the main tabs: [header] scrolls with the content. */
@Composable
fun TabScreen(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FlowMeterColors.Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        header()
        content()
    }
}

/** Page frame for drill-down screens: the back bar stays pinned while content scrolls. */
@Composable
fun DetailScreen(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FlowMeterColors.Background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(end = ScreenPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick, modifier = Modifier.padding(start = 4.dp)) {
                FlowIcon(
                    FlowIcons.ArrowBack,
                    size = 22.dp,
                    tint = FlowMeterColors.TextPrimary,
                    contentDescription = "Back"
                )
            }
            Text(
                text = title,
                style = FlowMeterTypography.BarTitle,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            trailing()
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding)
                .padding(top = 8.dp, bottom = 28.dp)
                .navigationBarsPadding(),
            content = content
        )
    }
}

@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = FlowMeterTypography.ScreenTitle,
        modifier = modifier
            .padding(top = 8.dp, bottom = 16.dp)
            .semantics { heading() }
    )
}

/** Heading above a group. [note] states where the numbers come from or what they cover. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, note: String? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = FlowMeterTypography.Heading,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (note != null) Text(text = note, style = FlowMeterTypography.Caption)
    }
}

@Composable
fun Gap(size: Int = 12) = Spacer(Modifier.height(size.dp))
