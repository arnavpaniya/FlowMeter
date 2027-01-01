package com.arnav.flowmeter.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.status.isOffline
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.model.BucketGranularity
import com.arnav.flowmeter.data.model.VolumeBucket
import com.arnav.flowmeter.data.state.FlowMeterUiState
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** Flow rate over the live window. */
@Composable
fun LiveFlowChartCard(uiState: FlowMeterUiState, modifier: Modifier = Modifier) {
    val readings = uiState.liveReadings
    ChartCard(
        title = "Live trend",
        unit = uiState.flowUnit.shortLabel,
        labels = readings.map { FlowClassifier.formatLocalTime(it.timestampUtcMillis) },
        values = readings.map { uiState.convertFlowRate(it.flowRate) },
        decimals = 2,
        emptyMessage = if (uiState.isOffline) "No live readings while the meter is offline" else "Collecting readings…",
        color = when {
            uiState.isOffline -> FlowMeterColors.TextMuted
            uiState.isStale -> FlowMeterColors.Warning
            else -> FlowMeterColors.Accent
        },
        modifier = modifier
    )
}

/**
 * A recorded series over the selected range. Turn [fromZero] off for running totals, where the
 * change across the range matters and a zero baseline would flatten it.
 */
@Composable
fun HistoryChartCard(
    title: String,
    unit: String,
    timestampsMillis: List<Long>,
    values: List<Double>,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    fromZero: Boolean = true
) {
    ChartCard(
        title = title,
        unit = unit,
        labels = timestampsMillis.map { FlowClassifier.formatLocalShortDateTime(it) },
        values = values,
        decimals = 2,
        emptyMessage = emptyMessage,
        color = FlowMeterColors.Accent,
        fromZero = fromZero,
        modifier = modifier
    )
}

/** Water used per hour, day, week or month. */
@Composable
fun ConsumptionChartCard(
    granularity: BucketGranularity,
    buckets: List<VolumeBucket>,
    uiState: FlowMeterUiState,
    modifier: Modifier = Modifier
) {
    val shown = buckets.takeLast(12)
    ChartCard(
        title = "${granularity.label} use",
        unit = uiState.volumeUnitLabel,
        labels = shown.map { it.label },
        values = shown.map { uiState.convertVolume(it.volumeLiters) },
        decimals = 1,
        emptyMessage = "No water use recorded for this view",
        color = FlowMeterColors.Accent,
        bars = true,
        modifier = modifier
    )
}

/**
 * One series, one axis. Touch or drag to read a point; the value replaces the unit in the header.
 */
@Composable
private fun ChartCard(
    title: String,
    unit: String,
    labels: List<String>,
    values: List<Double>,
    decimals: Int,
    emptyMessage: String,
    color: Color,
    modifier: Modifier = Modifier,
    bars: Boolean = false,
    fromZero: Boolean = true
) {
    val hasData = values.size >= if (bars) 1 else 2
    var selected by remember(title, labels.firstOrNull(), values.size) { mutableStateOf<Int?>(null) }
    val picked = selected?.takeIf { it in values.indices }

    FlowMeterCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = FlowMeterTypography.Heading)
                Text(
                    text = if (picked != null) {
                        "${displayNumber(values[picked], decimals)} $unit · ${labels[picked]}"
                    } else {
                        unit
                    },
                    style = if (picked != null) FlowMeterTypography.Label.copy(color = FlowMeterColors.TextPrimary)
                    else FlowMeterTypography.Caption
                )
            }
            Spacer(Modifier.height(14.dp))
            if (!hasData) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(88.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emptyMessage, style = FlowMeterTypography.BodySecondary)
                }
            } else {
                Plot(title, unit, labels, values, color, bars, fromZero, picked) { selected = it }
            }
        }
    }
}

@Composable
internal fun Plot(
    title: String,
    unit: String,
    labels: List<String>,
    values: List<Double>,
    color: Color,
    bars: Boolean,
    fromZero: Boolean,
    selected: Int?,
    height: androidx.compose.ui.unit.Dp = 168.dp,
    onSelect: (Int) -> Unit
) {
    val measurer = rememberTextMeasurer()
    val axisStyle = FlowMeterTypography.Caption
    val grid = FlowMeterColors.Outline
    val surface = FlowMeterColors.Surface
    val crosshair = FlowMeterColors.TextMuted

    // Reverse flow is negative, so the axis extends below zero when the data does.
    val axis = axisFor(if (fromZero) minOf(0.0, values.min()) else values.min(), values.max())
    val tickLabels = axis.ticks.map { measurer.measure(axis.format(it), axisStyle) }
    val gutter = tickLabels.maxOf { it.size.width }
    val labelHeight = tickLabels.maxOf { it.size.height }
    val latest = displayNumber(values.last(), 2)

    fun indexAt(x: Float, width: Int, gutterPx: Float): Int {
        val fraction = ((x - gutterPx) / (width - gutterPx)).coerceIn(0f, 1f)
        return if (bars) floor(fraction * values.size).toInt().coerceAtMost(values.lastIndex)
        else (fraction * values.lastIndex).roundToInt()
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .semantics {
                contentDescription = "$title chart, ${values.size} points, latest $latest $unit"
            }
            .pointerInput(values.size, bars, gutter) {
                detectTapGestures { onSelect(indexAt(it.x, size.width, gutter + 8.dp.toPx())) }
            }
            .pointerInput(values.size, bars, gutter) {
                detectHorizontalDragGestures { change, _ ->
                    onSelect(indexAt(change.position.x, size.width, gutter + 8.dp.toPx()))
                }
            }
    ) {
        val left = gutter + 8.dp.toPx()
        val top = labelHeight / 2f
        val bottom = size.height - labelHeight - 8.dp.toPx()
        val plot = Rect(left, top, size.width, bottom)
        fun y(value: Double) =
            (plot.bottom - (value - axis.min) / (axis.max - axis.min) * plot.height).toFloat()

        axis.ticks.forEachIndexed { index, tick ->
            val lineY = y(tick)
            drawLine(grid, Offset(plot.left, lineY), Offset(plot.right, lineY), 1.dp.toPx())
            val text = tickLabels[index]
            drawText(text, topLeft = Offset(gutter - text.size.width.toFloat(), lineY - text.size.height / 2f))
        }

        if (bars) drawBars(plot, values, color, selected, ::y)
        else drawSeries(plot, values, color, surface, crosshair, fromZero, selected, ::y)

        // First and last labels only; touch gives the exact point in between.
        val first = measurer.measure(labels.first(), axisStyle, maxLines = 1)
        val last = measurer.measure(labels.last(), axisStyle, maxLines = 1)
        val labelTop = size.height - labelHeight
        if (labels.size == 1) {
            drawText(first, topLeft = Offset(plot.center.x - first.size.width / 2f, labelTop))
        } else {
            drawText(first, topLeft = Offset(plot.left, labelTop))
            drawText(last, topLeft = Offset(plot.right - last.size.width, labelTop))
        }
    }
}

private fun DrawScope.drawSeries(
    plot: Rect,
    values: List<Double>,
    color: Color,
    surface: Color,
    crosshair: Color,
    fillToZero: Boolean,
    selected: Int?,
    y: (Double) -> Float
) {
    fun point(index: Int) = Offset(plot.left + plot.width * index / values.lastIndex, y(values[index]))

    val line = Path()
    values.indices.forEach { index ->
        val p = point(index)
        if (index == 0) line.moveTo(p.x, p.y) else line.lineTo(p.x, p.y)
    }
    if (fillToZero) {
        val baseline = y(0.0)
        val area = Path().apply {
            addPath(line)
            lineTo(plot.right, baseline)
            lineTo(plot.left, baseline)
            close()
        }
        drawPath(area, androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(color.copy(alpha = 0.24f), color.copy(alpha = 0.02f)),
            startY = plot.top, endY = plot.bottom
        ))
    }
    drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

    val marked = selected ?: values.lastIndex
    val p = point(marked)
    if (selected != null) drawLine(crosshair, Offset(p.x, plot.top), Offset(p.x, plot.bottom), 1.dp.toPx())
    drawCircle(surface, 6.dp.toPx(), p)
    drawCircle(color, 4.dp.toPx(), p)
}

private fun DrawScope.drawBars(
    plot: Rect,
    values: List<Double>,
    color: Color,
    selected: Int?,
    y: (Double) -> Float
) {
    val slot = plot.width / values.size
    val width = (slot * 0.64f).coerceAtMost(28.dp.toPx())
    val radius = CornerRadius(4.dp.toPx())
    values.forEachIndexed { index, value ->
        if (value == 0.0) return@forEachIndexed
        val x = plot.left + slot * index + (slot - width) / 2
        // Keep a sliver visible for tiny non-zero values.
        val barTop = minOf(y(value), y(0.0) - 2.dp.toPx())
        val bar = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(x, barTop, x + width, y(0.0)),
                    topLeft = radius,
                    topRight = radius
                )
            )
        }
        drawPath(bar, if (selected == null || selected == index) color else color.copy(alpha = 0.4f))
    }
}

private class Axis(val min: Double, val max: Double, val ticks: List<Double>, private val decimals: Int) {
    fun format(value: Double) = displayNumber(value, decimals)
}

/** Picks round tick values (1, 2, 2.5 or 5 times a power of ten) covering [low]..[high]. */
private fun axisFor(low: Double, high: Double): Axis {
    val span = (high - low).takeIf { it > 1e-9 } ?: 1.0
    val raw = span / 3
    val magnitude = 10.0.pow(floor(log10(raw)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * magnitude >= raw * 0.999 } * magnitude
    val from = floor(low / step + 1e-9).toInt()
    val to = ceil(high / step - 1e-9).toInt().coerceAtLeast(from + 1)
    val ticks = (from..to).map { it * step }
    val decimals = (0..4).first { d ->
        val scaled = step * 10.0.pow(d)
        d == 4 || abs(scaled - scaled.roundToInt()) < 1e-6
    }
    return Axis(ticks.first(), ticks.last(), ticks, decimals)
}
