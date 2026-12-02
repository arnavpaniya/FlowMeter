package com.arnav.flowmeter.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.icons.TrendingFlowIcon
import com.arnav.flowmeter.components.status.StatusChip
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.SensorReading
import kotlin.math.max

/**
 * Clean, readable live flow-rate line graph with timestamps and L/min axis labels.
 */
@Composable
fun LiveFlowRateChartCard(
    readings: List<SensorReading>,
    isStale: Boolean,
    isDisconnected: Boolean,
    modifier: Modifier = Modifier
) {
    FlowMeterCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(FlowMeterColors.DarkBlueIconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        TrendingFlowIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Live Flow Trend",
                            style = FlowMeterTypography.CardHeaderTitle.copy(fontSize = 14.sp)
                        )
                        Text(
                            text = "Flow Rate (L/min) · Local Time",
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                            color = FlowMeterColors.TextSecondary
                        )
                    }
                }

                StatusChip(
                    text = when {
                        isDisconnected -> "Offline"
                        isStale -> "Stale"
                        readings.isEmpty() -> "No data"
                        else -> "${readings.size} pts"
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (readings.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDisconnected) "Device disconnected — waiting for readings"
                        else "Collecting live readings...",
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                        color = FlowMeterColors.TextMuted
                    )
                }
            } else {
                val values = readings.map { it.flowRate }
                val maxVal = max(1.0, (values.maxOrNull() ?: 1.0) * 1.18)
                val lineColor = when {
                    isDisconnected -> FlowMeterColors.TextMuted
                    isStale -> Color(0xFFFBBF24)
                    else -> FlowMeterColors.CyanAccent
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    // Y-axis labels (L/min)
                    Column(
                        modifier = Modifier
                            .height(130.dp)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = FlowClassifier.formatDecimal(maxVal, 1),
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                        Text(
                            text = FlowClassifier.formatDecimal(maxVal / 2.0, 1),
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                        Text(
                            text = "0.0",
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp)
                    ) {
                        val w = size.width
                        val h = size.height

                        // Subtle horizontal grid lines
                        val gridColor = FlowMeterColors.CardBorderSubtle
                        for (i in 0..2) {
                            val gy = h * (i / 2f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val points = values.mapIndexed { index, v ->
                            val x = if (values.size == 1) w else (index.toFloat() / (values.size - 1)) * w
                            val normY = (v / maxVal).toFloat().coerceIn(0f, 1f)
                            val y = h - (normY * h)
                            Offset(x, y)
                        }

                        val linePath = Path()
                        val fillPath = Path()
                        points.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                linePath.moveTo(pt.x, pt.y)
                                fillPath.moveTo(pt.x, h)
                                fillPath.lineTo(pt.x, pt.y)
                            } else {
                                val prev = points[idx - 1]
                                val cx = (prev.x + pt.x) / 2f
                                linePath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                                fillPath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                            }
                        }
                        fillPath.lineTo(points.last().x, h)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.25f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = h
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Highlight latest point
                        val lastPt = points.last()
                        drawCircle(
                            color = lineColor,
                            radius = 4.dp.toPx(),
                            center = lastPt
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // X-axis localized timestamps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val firstTs = readings.first().timestampUtcMillis
                    val midTs = readings[readings.size / 2].timestampUtcMillis
                    val lastTs = readings.last().timestampUtcMillis
                    Text(
                        text = FlowClassifier.formatLocalTime(firstTs),
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                        color = FlowMeterColors.TextMuted
                    )
                    Text(
                        text = FlowClassifier.formatLocalTime(midTs),
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                        color = FlowMeterColors.TextMuted
                    )
                    Text(
                        text = FlowClassifier.formatLocalTime(lastTs),
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                        color = FlowMeterColors.TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Reusable historical time-series chart card for Analytics (Flow Rate or Total Volume).
 */
@Composable
fun HistoricalSeriesChartCard(
    title: String,
    subtitle: String,
    unit: String,
    timestampsMillis: List<Long>,
    values: List<Double>,
    accentColor: Color = FlowMeterColors.CyanAccent,
    emptyMessage: String = "No historical data for this range",
    modifier: Modifier = Modifier
) {
    FlowMeterCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = FlowMeterTypography.CardHeaderTitle.copy(fontSize = 14.sp)
                    )
                    Text(
                        text = subtitle,
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                        color = FlowMeterColors.TextSecondary
                    )
                }
                StatusChip(text = unit)
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (values.size < 2 || timestampsMillis.size != values.size) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emptyMessage,
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                        color = FlowMeterColors.TextMuted
                    )
                }
            } else {
                val minVal = (values.minOrNull() ?: 0.0).coerceAtLeast(0.0)
                val maxVal = max(minVal + 0.5, (values.maxOrNull() ?: 1.0) * 1.1)

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .height(120.dp)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = FlowClassifier.formatDecimal(maxVal, 1),
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                        Text(
                            text = FlowClassifier.formatDecimal((maxVal + minVal) / 2.0, 1),
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                        Text(
                            text = FlowClassifier.formatDecimal(minVal, 1),
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(120.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val span = max(0.001, maxVal - minVal)

                        for (i in 0..2) {
                            val gy = h * (i / 2f)
                            drawLine(
                                color = FlowMeterColors.CardBorderSubtle,
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val pts = values.mapIndexed { idx, v ->
                            val x = (idx.toFloat() / (values.size - 1)) * w
                            val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
                            Offset(x, h - norm * h)
                        }

                        val linePath = Path()
                        val fillPath = Path()
                        pts.forEachIndexed { idx, p ->
                            if (idx == 0) {
                                linePath.moveTo(p.x, p.y)
                                fillPath.moveTo(p.x, h)
                                fillPath.lineTo(p.x, p.y)
                            } else {
                                val prev = pts[idx - 1]
                                val cx = (prev.x + p.x) / 2f
                                linePath.cubicTo(cx, prev.y, cx, p.y, p.x, p.y)
                                fillPath.cubicTo(cx, prev.y, cx, p.y, p.x, p.y)
                            }
                        }
                        fillPath.lineTo(pts.last().x, h)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
                                startY = 0f,
                                endY = h
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = FlowClassifier.formatLocalShortDateTime(timestampsMillis.first()),
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                        color = FlowMeterColors.TextMuted
                    )
                    Text(
                        text = FlowClassifier.formatLocalShortDateTime(timestampsMillis.last()),
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                        color = FlowMeterColors.TextSecondary
                    )
                }
            }
        }
    }
}
