package com.arnav.flowmeter.components.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.icons.FlowIcon
import com.arnav.flowmeter.components.icons.FlowIcons

/** Base surface. Set [padded] to false for content that draws its own edge-to-edge rows. */
@Composable
fun FlowMeterCard(
    modifier: Modifier = Modifier,
    padded: Boolean = true,
    borderColor: Color = FlowMeterColors.Outline,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(FlowMeterColors.CardShape)
            .background(FlowMeterColors.Surface)
            .border(BorderStroke(1.dp, borderColor), FlowMeterColors.CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .then(if (padded) Modifier.padding(16.dp) else Modifier)
    ) {
        content()
    }
}

/** A number with its unit (omitted when there is no reading). Shrinks rather than wrapping or clipping when space is tight. */
@Composable
fun ValueWithUnit(
    value: String,
    unit: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    unitStyle: TextStyle = FlowMeterTypography.Label,
    minSize: TextUnit = 14.sp
) {
    Row(modifier = modifier) {
        Text(
            text = value,
            style = style,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = style.fontSize, stepSize = 1.sp),
            modifier = Modifier
                .weight(1f, fill = false)
                .alignByBaseline()
        )
        if (unit.isNotEmpty() && value != "—") {
            Spacer(Modifier.width(5.dp))
            Text(text = unit, style = unitStyle, maxLines = 1, modifier = Modifier.alignByBaseline())
        }
    }
}

data class Metric(
    val label: String,
    val value: String,
    val unit: String = "",
    val note: String = "",
    val onClick: (() -> Unit)? = null
)

/** Two-column grid of readings in one card, separated by hairlines. */
@Composable
fun MetricGrid(metrics: List<Metric>, modifier: Modifier = Modifier) {
    FlowMeterCard(modifier = modifier.fillMaxWidth(), padded = false) {
        Column {
            metrics.chunked(2).forEachIndexed { row, pair ->
                if (row > 0) HorizontalDivider(color = FlowMeterColors.Outline)
                val divider = FlowMeterColors.Outline
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            if (pair.size == 2) {
                                val x = size.width / 2
                                drawLine(divider, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                            }
                        }
                ) {
                    pair.forEach { MetricCell(it, Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MetricCell(metric: Metric, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .then(metric.onClick?.let { Modifier.clickable(onClick = it) } ?: Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = metric.label, style = FlowMeterTypography.Label)
        ValueWithUnit(
            value = metric.value,
            unit = metric.unit,
            style = FlowMeterTypography.Metric
        )
        if (metric.note.isNotEmpty()) Text(text = metric.note, style = FlowMeterTypography.Caption)
    }
}

data class Info(
    val label: String,
    val value: String,
    val valueColor: Color? = null
)

/** Formats a nullable reading with its unit, or [missing] when the device did not report it. */
fun reading(value: String?, unit: String, missing: String = "—"): String =
    value?.let { "$it $unit" } ?: missing

/** Label and value rows in one card. */
@Composable
fun InfoCard(rows: List<Info>, modifier: Modifier = Modifier) {
    FlowMeterCard(modifier = modifier.fillMaxWidth(), padded = false) {
        InfoRows(rows, Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
fun InfoRows(rows: List<Info>, modifier: Modifier = Modifier) {
    Column(modifier) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = FlowMeterColors.Outline)
            InfoRow(row)
        }
    }
}

@Composable
private fun InfoRow(info: Info) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = info.label, style = FlowMeterTypography.BodySecondary)
        Text(
            text = info.value,
            style = FlowMeterTypography.Value.copy(color = info.valueColor ?: FlowMeterColors.TextPrimary),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Status message with an icon. Used for alerts and for the all-clear state. */
@Composable
fun NoticeCard(
    title: String,
    message: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    footnote: String? = null,
    onClick: (() -> Unit)? = null
) {
    FlowMeterCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = color.copy(alpha = 0.45f),
        onClick = onClick
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowIcon(icon, size = 22.dp, tint = color)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = FlowMeterTypography.Heading)
                Text(text = message, style = FlowMeterTypography.BodySecondary)
                if (footnote != null) Text(text = footnote, style = FlowMeterTypography.Caption)
            }
            if (onClick != null) {
                FlowIcon(
                    FlowIcons.ChevronRight,
                    modifier = Modifier.align(Alignment.CenterVertically),
                    size = 18.dp,
                    tint = FlowMeterColors.TextMuted
                )
            }
        }
    }
}

/** Tappable row with a title, optional detail and a chevron. */
@Composable
fun LinkRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = FlowMeterTypography.Value)
            if (subtitle != null) Text(text = subtitle, style = FlowMeterTypography.Caption)
        }
        trailing()
        FlowIcon(FlowIcons.ChevronRight, size = 18.dp, tint = FlowMeterColors.TextMuted)
    }
}

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    FlowMeterCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = FlowMeterTypography.Value)
            Text(text = message, style = FlowMeterTypography.BodySecondary)
        }
    }
}
