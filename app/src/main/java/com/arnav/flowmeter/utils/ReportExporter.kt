package com.arnav.flowmeter.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.PdfReportData
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ExportResult {
    data class Success(val fileName: String, val message: String) : ExportResult
    data class Error(val message: String) : ExportResult
}

class ReportExporter internal constructor(
    private val launchCsvPicker: (fileName: String, content: String) -> Unit,
    private val launchPdfPicker: (fileName: String, data: PdfReportData) -> Unit
) {
    fun exportCsv(
        prefix: String,
        content: String
    ) {
        val fileName = "${prefix}_${timestampSlug()}.csv"
        launchCsvPicker(fileName, content)
    }

    fun exportPdf(
        prefix: String,
        reportData: PdfReportData
    ) {
        val fileName = "${prefix}_${timestampSlug()}.pdf"
        launchPdfPicker(fileName, reportData)
    }

    private fun timestampSlug(): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return fmt.format(Date())
    }
}

@Composable
fun rememberReportExporter(
    onResult: (ExportResult) -> Unit = {}
): ReportExporter {
    val context = LocalContext.current
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingCsvName by remember { mutableStateOf("flowmeter_report.csv") }
    var pendingPdfData by remember { mutableStateOf<PdfReportData?>(null) }
    var pendingPdfName by remember { mutableStateOf("flowmeter_report.pdf") }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri == null || content == null) {
            return@rememberLauncherForActivityResult
        }
        val result = writeTextToUri(context, uri, content, pendingCsvName)
        onResult(result)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val data = pendingPdfData
        pendingPdfData = null
        if (uri == null || data == null) {
            return@rememberLauncherForActivityResult
        }
        val result = writePdfToUri(context, uri, data, pendingPdfName)
        onResult(result)
    }

    return remember(csvLauncher, pdfLauncher) {
        ReportExporter(
            launchCsvPicker = { fileName, content ->
                pendingCsvName = fileName
                pendingCsvContent = content
                csvLauncher.launch(fileName)
            },
            launchPdfPicker = { fileName, data ->
                pendingPdfName = fileName
                pendingPdfData = data
                pdfLauncher.launch(fileName)
            }
        )
    }
}

private fun writeTextToUri(
    context: Context,
    uri: Uri,
    content: String,
    fileName: String
): ExportResult {
    return try {
        val out = context.contentResolver.openOutputStream(uri)
            ?: return ExportResult.Error("Unable to open destination file")
        out.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
        ExportResult.Success(fileName, "Saved $fileName")
    } catch (e: Exception) {
        ExportResult.Error(e.message ?: "Failed to save CSV report")
    }
}

private fun writePdfToUri(
    context: Context,
    uri: Uri,
    data: PdfReportData,
    fileName: String
): ExportResult {
    return try {
        val out = context.contentResolver.openOutputStream(uri)
            ?: return ExportResult.Error("Unable to open destination file")
        out.use { stream ->
            ReportPdfRenderer.render(data, stream)
            stream.flush()
        }
        ExportResult.Success(fileName, "Saved $fileName")
    } catch (e: Exception) {
        ExportResult.Error(e.message ?: "Failed to generate PDF report")
    }
}

object ReportPdfRenderer {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val MARGIN_TOP = 48f
    private const val MARGIN_BOTTOM = 48f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN_X

    fun render(data: PdfReportData, outputStream: OutputStream) {
        val document = PdfDocument()
        val writer = PdfPageWriter(document)

        try {
            writer.drawTitle("FlowMeter Telemetry & Analytics Report")
            writer.drawSubtitle("Generated: ${data.generatedAtLabel}")
            writer.drawDivider()

            writer.drawSectionHeader("Device & Scope")
            writer.drawKeyValue("Device", "${data.deviceName} (${data.deviceId})")
            writer.drawKeyValue("Location", data.location)
            writer.drawKeyValue("Time Range", data.timeRangeLabel)
            writer.drawKeyValue(
                "Pipe / Display Unit",
                "${FlowClassifier.formatDecimal(data.pipeDiameterMm, 1)} mm  |  ${data.flowUnit.label}"
            )
            writer.drawKeyValue("Sensor Health", data.sensorHealthLabel)
            writer.drawKeyValue("Calibration", data.calibrationStatusLabel)
            writer.drawKeyValue("Readings / Alerts", "${data.totalReadingsCount} readings  |  ${data.totalAlertsCount} alerts")

            writer.addSpace(10f)
            writer.drawSectionHeader("Today's Consumption")
            writer.drawKeyValue(
                "Total Volume",
                "${FlowClassifier.formatDecimal(data.flowUnit.convertVolumeFromLiters(data.todayConsumptionLiters), 2)} ${data.flowUnit.volumeShortLabel}"
            )
            writer.drawKeyValue(
                "Average Flow Rate",
                "${FlowClassifier.formatDecimal(data.flowUnit.convertFromLpm(data.todayAvgFlowRateLpm), 2)} ${data.flowUnit.label}"
            )
            writer.drawKeyValue(
                "Peak Flow Rate",
                "${FlowClassifier.formatDecimal(data.flowUnit.convertFromLpm(data.todayPeakFlowRateLpm), 2)} ${data.flowUnit.label}"
            )

            writer.addSpace(10f)
            writer.drawSectionHeader("Analytics Summary")
            val summary = data.analyticsSummary
            val unitLabel = data.flowUnit.label
            writer.drawKeyValue(
                "Average Flow",
                "${FlowClassifier.formatDecimal(data.flowUnit.convertFromLpm(summary.avgFlowRateLpm), 2)} $unitLabel"
            )
            writer.drawKeyValue(
                "Minimum Flow",
                "${FlowClassifier.formatDecimal(data.flowUnit.convertFromLpm(summary.minFlowRateLpm), 2)} $unitLabel"
            )
            writer.drawKeyValue(
                "Maximum Flow",
                "${FlowClassifier.formatDecimal(data.flowUnit.convertFromLpm(summary.maxFlowRateLpm), 2)} $unitLabel"
            )
            writer.drawKeyValue(
                "Period Volume",
                "${FlowClassifier.formatDecimal(data.flowUnit.convertVolumeFromLiters(summary.totalVolumeLiters), 2)} ${data.flowUnit.volumeShortLabel}"
            )
            writer.drawKeyValue("Peak Usage Window", summary.peakUsageWindow)
            writer.drawKeyValue(
                "Usage Frequency",
                "${summary.usageFrequencyCount} active intervals (${summary.activeSessionCount} sessions)"
            )
            writer.drawKeyValue("Idle Time", summary.idleTimeFormatted)
            val trendText = summary.consumptionTrendPercent?.let { pct ->
                val sign = if (pct >= 0.0) "+" else ""
                "$sign${FlowClassifier.formatDecimal(pct, 1)}%"
            } ?: "—"
            writer.drawKeyValue("Consumption Trend", trendText)

            writer.addSpace(10f)
            writer.drawSectionHeader("Leakage & Anomaly Diagnostics")
            val leak = data.leakageAnalysis
            writer.drawKeyValue("Leakage Status", "${leak.leakageStatus.label} (${leak.leakageProbability}% probability)")
            writer.drawKeyValue("Summary", leak.summary)
            writer.drawKeyValue(
                "Flags",
                "Continuous=${yesNo(leak.continuousFlowDetected)}, " +
                    "Spike=${yesNo(leak.suddenFlowIncreaseDetected)}, " +
                    "Drop=${yesNo(leak.suddenFlowDecreaseDetected)}, " +
                    "Night=${yesNo(leak.unusualNightConsumptionDetected)}, " +
                    "Reverse=${yesNo(leak.reverseFlowDetected)}"
            )

            if (data.topSessions.isNotEmpty()) {
                writer.addSpace(10f)
                writer.drawSectionHeader("Monitoring Sessions (${data.topSessions.size})")
                for (session in data.topSessions) {
                    val avgConv = FlowClassifier.formatDecimal(data.flowUnit.convertFromLpm(session.avgFlowRate), 2)
                    val maxConv = FlowClassifier.formatDecimal(data.flowUnit.convertFromLpm(session.maxFlowRate), 2)
                    writer.drawBullet(
                        "${session.label}: ${FlowClassifier.formatDuration(session.durationSeconds)}, " +
                            "${FlowClassifier.formatDecimal(data.flowUnit.convertVolumeFromLiters(session.totalVolumeLiters), 2)} ${data.flowUnit.volumeShortLabel}, " +
                            "avg $avgConv / max $maxConv $unitLabel"
                    )
                }
            }

            if (data.recentAlerts.isNotEmpty()) {
                writer.addSpace(10f)
                writer.drawSectionHeader("Recent Alerts (${data.recentAlerts.size})")
                for (alert in data.recentAlerts) {
                    val timeLabel = FlowClassifier.formatLocalFullDateTime(alert.timestampMillis)
                    writer.drawBullet("[$timeLabel] ${alert.title}: ${alert.message}")
                }
            }

            writer.finishCurrentPage()
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private fun yesNo(flag: Boolean): String = if (flag) "Yes" else "No"

    private class PdfPageWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var cursorY = MARGIN_TOP

        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 10f
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 116, 144)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
        }
        private val dividerPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(pageInfo)
            canvas = currentPage?.canvas
            cursorY = MARGIN_TOP
        }

        fun finishCurrentPage() {
            val page = currentPage ?: return
            canvas?.drawText(
                "Page $pageNumber",
                PAGE_WIDTH - MARGIN_X - 40f,
                PAGE_HEIGHT - 22f,
                subtitlePaint
            )
            document.finishPage(page)
            currentPage = null
            canvas = null
        }

        private fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun addSpace(height: Float) {
            cursorY += height
        }

        fun drawTitle(text: String) {
            ensureSpace(26f)
            canvas?.drawText(text, MARGIN_X, cursorY, titlePaint)
            cursorY += 22f
        }

        fun drawSubtitle(text: String) {
            ensureSpace(18f)
            canvas?.drawText(text, MARGIN_X, cursorY, subtitlePaint)
            cursorY += 16f
        }

        fun drawDivider() {
            ensureSpace(12f)
            canvas?.drawLine(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY, dividerPaint)
            cursorY += 14f
        }

        fun drawSectionHeader(text: String) {
            ensureSpace(22f)
            canvas?.drawText(text, MARGIN_X, cursorY, sectionPaint)
            cursorY += 16f
        }

        fun drawKeyValue(key: String, value: String) {
            val labelWidth = 150f
            val valueMaxWidth = CONTENT_WIDTH - labelWidth
            val wrapped = wrapText(value, bodyPaint, valueMaxWidth)
            val lineHeight = 14f
            ensureSpace(wrapped.size * lineHeight + 4f)

            canvas?.drawText("$key:", MARGIN_X, cursorY, labelPaint)
            for ((index, line) in wrapped.withIndex()) {
                canvas?.drawText(line, MARGIN_X + labelWidth, cursorY + index * lineHeight, bodyPaint)
            }
            cursorY += wrapped.size * lineHeight + 3f
        }

        fun drawBullet(text: String) {
            val indent = 12f
            val wrapped = wrapText(text, bodyPaint, CONTENT_WIDTH - indent)
            val lineHeight = 14f
            ensureSpace(wrapped.size * lineHeight + 4f)

            canvas?.drawText("•", MARGIN_X, cursorY, bodyPaint)
            for ((index, line) in wrapped.withIndex()) {
                canvas?.drawText(line, MARGIN_X + indent, cursorY + index * lineHeight, bodyPaint)
            }
            cursorY += wrapped.size * lineHeight + 3f
        }

        private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            if (text.isBlank()) return listOf("—")
            val words = text.split(" ")
            val lines = mutableListOf<String>()
            var current = StringBuilder()

            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) {
                        lines.add(current.toString())
                    }
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) {
                lines.add(current.toString())
            }
            return lines.ifEmpty { listOf("—") }
        }
    }
}
