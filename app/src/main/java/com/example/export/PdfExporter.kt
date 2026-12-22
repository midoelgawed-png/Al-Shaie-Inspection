package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppLanguage
import com.example.data.InspectionReport
import com.example.data.MediaStorageManager
import com.example.data.ResolvedStatus
import com.example.i18n.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfExporter(
    private val context: Context,
    private val mediaStorage: MediaStorageManager
) {
    private val pageWidth = 595 // A4 points (72 dpi)
    private val pageHeight = 842
    private val marginH = 34f
    private val marginBottom = 44f
    private val contentWidth = pageWidth - marginH * 2

    private val navyColor = Color.parseColor("#0B1F3A")
    private val navyAccent = Color.parseColor("#1D6FB8")
    private val skyLight = Color.parseColor("#E0F2FE")
    private val cardBorder = Color.parseColor("#CBD5E1")
    private val rowAlt = Color.parseColor("#F8FAFC")
    private val textDark = Color.parseColor("#0F172A")
    private val textMuted = Color.parseColor("#475569")
    private val white = Color.WHITE
    private val greenText = Color.parseColor("#15803D")
    private val greenBg = Color.parseColor("#DCFCE7")
    private val amberText = Color.parseColor("#B45309")
    private val amberBg = Color.parseColor("#FEF3C7")
    private val redText = Color.parseColor("#B91C1C")
    private val redBg = Color.parseColor("#FEE2E2")

    suspend fun exportReportPdf(
        report: InspectionReport,
        language: AppLanguage,
        includePhotos: Boolean
    ): File = withContext(Dispatchers.IO) {
        val s = stringsFor(language)
        val isRtl = s.isRtl
        val baseTypeface = loadCairoTypeface()
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

        val makeStr = report.displayMake(language)
        val customerStr = report.displayCustomer(language)
        val typeStr = report.displayVehicleType(language)

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var cursorY = 0f

        val issueDateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        fun drawFooter(targetCanvas: Canvas, pNum: Int) {
            val linePaint = Paint().apply {
                color = cardBorder
                strokeWidth = 0.7f
            }
            targetCanvas.drawLine(marginH, pageHeight - 30f, pageWidth - marginH, pageHeight - 30f, linePaint)
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 8f
                typeface = baseTypeface
            }
            drawSingleLine(
                targetCanvas,
                "${s.companyFullBanner}  •  ${report.reportNumber}  •  $pNum",
                marginH,
                pageHeight - 24f,
                contentWidth,
                footerPaint,
                isRtl,
                Layout.Alignment.ALIGN_CENTER
            )
        }

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > pageHeight - marginBottom) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                val barPaint = Paint().apply { color = navyColor }
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 28f, barPaint)
                val topPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = white
                    textSize = 8.5f
                    typeface = boldTypeface
                }
                drawSingleLine(
                    canvas,
                    "${s.companyFullBanner}  |  ${report.reportNumber}",
                    marginH,
                    8f,
                    contentWidth,
                    topPaint,
                    isRtl
                )
                cursorY = 42f
            }
        }

        fun drawHeaderBanner() {
            val bannerH = 98f
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), bannerH, Paint().apply { color = navyColor })
            canvas.drawRect(0f, bannerH - 4f, pageWidth.toFloat(), bannerH, Paint().apply { color = Color.parseColor("#38BDF8") })

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = white
                textSize = 15.5f
                typeface = boldTypeface
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#BAE6FD")
                textSize = 10f
                typeface = baseTypeface
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = white
                textSize = 8.8f
                typeface = baseTypeface
            }
            drawSingleLine(canvas, s.companyFullBanner, marginH, 14f, contentWidth, titlePaint, isRtl)
            drawSingleLine(
                canvas,
                "${s.reportNumberLabel}: ${report.reportNumber}   •   ${s.issuedDateLabel}: $issueDateStr",
                marginH,
                43f,
                contentWidth,
                subPaint,
                isRtl
            )
            val custLine = if (customerStr.isNotBlank()) "   |   ${s.customerLabel}: $customerStr" else ""
            val plateLine = "${s.plateNumber}: ${report.plateNumber.ifBlank { "—" }}   |   $makeStr ${report.vehicleModel} ${report.vehicleYear}$custLine".trim()
            drawSingleLine(canvas, plateLine, marginH, 64f, contentWidth, metaPaint, isRtl)
            cursorY = bannerH + 14f
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(34f)
            val rect = RectF(marginH, cursorY, pageWidth - marginH, cursorY + 23f)
            canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = skyLight })
            val barPaint = Paint().apply { color = navyAccent }
            if (isRtl) {
                canvas.drawRect(pageWidth - marginH - 4f, cursorY, pageWidth - marginH, cursorY + 23f, barPaint)
            } else {
                canvas.drawRect(marginH, cursorY, marginH + 4f, cursorY + 23f, barPaint)
            }
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = navyColor
                textSize = 10.5f
                typeface = boldTypeface
            }
            drawSingleLine(canvas, title, marginH + 10f, cursorY + 5f, contentWidth - 20f, paint, isRtl)
            cursorY += 29f
        }

        fun drawKeyValueGrid(pairs: List<Pair<String, String>>, columns: Int = 2) {
            val gap = 8f
            val colW = (contentWidth - gap * (columns - 1)) / columns
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 7.8f
                typeface = boldTypeface
            }
            val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.2f
                typeface = baseTypeface
            }
            pairs.chunked(columns).forEach { row ->
                var rowH = 30f
                val layouts = row.map { (k, v) ->
                    val kl = buildLayout(k, (colW - 12f).toInt().coerceAtLeast(20), labelPaint, isRtl)
                    val vl = buildLayout(v.ifBlank { "—" }, (colW - 12f).toInt().coerceAtLeast(20), valPaint, isRtl)
                    rowH = maxOf(rowH, kl.height + vl.height + 10f)
                    kl to vl
                }
                ensureSpace(rowH + 4f)
                row.forEachIndexed { idx, _ ->
                    val visualIdx = if (isRtl) (columns - 1 - idx) else idx
                    val x = marginH + visualIdx * (colW + gap)
                    val rect = RectF(x, cursorY, x + colW, cursorY + rowH)
                    canvas.drawRoundRect(rect, 3f, 3f, Paint().apply { color = rowAlt })
                    canvas.drawRoundRect(rect, 3f, 3f, Paint().apply {
                        color = cardBorder
                        style = Paint.Style.STROKE
                        strokeWidth = 0.6f
                    })
                    val (kl, vl) = layouts[idx]
                    canvas.save()
                    canvas.translate(x + 6f, cursorY + 4f)
                    kl.draw(canvas)
                    canvas.translate(0f, kl.height + 2f)
                    vl.draw(canvas)
                    canvas.restore()
                }
                cursorY += rowH + 5f
            }
            cursorY += 4f
        }

        fun drawTextBlock(label: String, value: String) {
            if (value.isBlank()) return
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = navyAccent
                textSize = 8.4f
                typeface = boldTypeface
            }
            val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.2f
                typeface = baseTypeface
            }
            val innerW = (contentWidth - 16f).toInt().coerceAtLeast(20)
            val kl = buildLayout(label, innerW, labelPaint, isRtl)
            val vl = buildLayout(value, innerW, valPaint, isRtl)
            val boxH = kl.height + vl.height + 14f
            ensureSpace(boxH + 6f)
            val rect = RectF(marginH, cursorY, pageWidth - marginH, cursorY + boxH)
            canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = white })
            canvas.drawRoundRect(rect, 4f, 4f, Paint().apply {
                color = cardBorder
                style = Paint.Style.STROKE
                strokeWidth = 0.7f
            })
            canvas.save()
            canvas.translate(marginH + 8f, cursorY + 5f)
            kl.draw(canvas)
            canvas.translate(0f, kl.height + 3f)
            vl.draw(canvas)
            canvas.restore()
            cursorY += boxH + 6f
        }

        fun drawTable(headers: List<String>, rows: List<List<String>>, weights: List<Float>) {
            if (rows.isEmpty()) return
            val totalWeight = weights.sum()
            val colWidths = weights.map { contentWidth * (it / totalWeight) }
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = white
                textSize = 8.2f
                typeface = boldTypeface
            }
            val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 8.5f
                typeface = baseTypeface
            }

            fun drawHeaderRow() {
                val h = 21f
                canvas.drawRect(marginH, cursorY, pageWidth - marginH, cursorY + h, Paint().apply { color = navyColor })
                var cx = marginH
                val ordered = if (isRtl) headers.indices.reversed() else headers.indices.toList()
                ordered.forEach { idx ->
                    val w = colWidths[idx]
                    val lay = buildLayout(headers[idx], (w - 8f).toInt().coerceAtLeast(16), headerPaint, isRtl)
                    canvas.save()
                    canvas.translate(cx + 4f, cursorY + (h - lay.height) / 2f)
                    lay.draw(canvas)
                    canvas.restore()
                    cx += w
                }
                cursorY += h
            }

            ensureSpace(44f)
            drawHeaderRow()

            rows.forEachIndexed { rIdx, r ->
                val layouts = r.mapIndexed { idx, txt ->
                    buildLayout(txt.ifBlank { "—" }, (colWidths[idx] - 8f).toInt().coerceAtLeast(16), cellPaint, isRtl)
                }
                val rowH = maxOf(20f, (layouts.maxOfOrNull { it.height } ?: 12) + 9f)
                if (cursorY + rowH > pageHeight - marginBottom) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    cursorY = 34f
                    drawHeaderRow()
                }
                canvas.drawRect(
                    marginH,
                    cursorY,
                    pageWidth - marginH,
                    cursorY + rowH,
                    Paint().apply { color = if (rIdx % 2 == 0) white else rowAlt }
                )
                canvas.drawRect(
                    marginH,
                    cursorY,
                    pageWidth - marginH,
                    cursorY + rowH,
                    Paint().apply {
                        color = cardBorder
                        style = Paint.Style.STROKE
                        strokeWidth = 0.5f
                    }
                )
                var cx = marginH
                val ordered = if (isRtl) r.indices.reversed() else r.indices.toList()
                ordered.forEach { idx ->
                    val w = colWidths[idx]
                    canvas.save()
                    canvas.translate(cx + 4f, cursorY + 4.5f)
                    layouts[idx].draw(canvas)
                    canvas.restore()
                    cx += w
                }
                cursorY += rowH
            }
            cursorY += 8f
        }

        // Start Drawing Report
        drawHeaderBanner()

        // Section 1: Vehicle Details + Customer + Vehicle Type
        drawSectionHeader(s.section1Title)
        drawKeyValueGrid(
            listOf(
                s.customerLabel to customerStr,
                s.vehicleTypeLabel to typeStr,
                s.vehicleMake to makeStr,
                s.vehicleModel to report.vehicleModel,
                s.manufacturingYear to report.vehicleYear,
                s.plateNumber to report.plateNumber,
                s.vinNumber to report.vin,
                s.odometerReading to if (report.odometerReading.isNotBlank()) "${report.odometerReading} ${s.kmUnit}" else "",
                s.dateOfRepair to report.dateOfRepair,
                s.workOrderNumber to report.workOrderNumber,
                s.quotationNumber to report.quotationNumber,
                s.reportNumberLabel to report.reportNumber
            ),
            columns = 2
        )

        // Section 2: Complaint
        if (report.customerComplaint.isNotBlank() || report.initialSymptoms.isNotBlank() || report.vehicleConditionOnArrival.isNotBlank()) {
            drawSectionHeader(s.section2Title)
            drawTextBlock(s.customerComplaint, report.customerComplaint)
            drawTextBlock(s.initialSymptoms, report.initialSymptoms)
            drawTextBlock(s.vehicleConditionOnArrival, report.vehicleConditionOnArrival)
        }

        // Section 3: Diagnostics
        val hasDiag = report.faultCodes.isNotEmpty() || report.diagnosticProcedures.isNotEmpty() ||
            report.actualTestResults.isNotBlank() || report.measurements.isNotBlank() || report.confirmedRootCause.isNotBlank()
        if (hasDiag) {
            drawSectionHeader(s.section3Title)
            if (report.faultCodes.isNotEmpty()) {
                drawTable(
                    headers = listOf(s.faultCodeLabel, s.faultDescLabel),
                    rows = report.faultCodes.map { listOf(it.code, it.description) },
                    weights = listOf(1.2f, 3.2f)
                )
            }
            if (report.diagnosticProcedures.isNotEmpty()) {
                drawTable(
                    headers = listOf(s.procedureStepLabel, s.procedureResultLabel),
                    rows = report.diagnosticProcedures.map { listOf(it.step, it.result) },
                    weights = listOf(2.4f, 2.0f)
                )
            }
            drawTextBlock(s.actualTestResults, report.actualTestResults)
            drawTextBlock(s.measurements, report.measurements)
            drawTextBlock(s.confirmedRootCause, report.confirmedRootCause)
        }

        // Section 4: Repairs & Parts
        val hasRepair = report.repairWorks.isNotEmpty() || report.partsReplaced.isNotEmpty() || report.additionalTechnicalNotes.isNotBlank()
        if (hasRepair) {
            drawSectionHeader(s.section4Title)
            if (report.repairWorks.isNotEmpty()) {
                drawTextBlock(
                    s.repairWorkTitle,
                    report.repairWorks.mapIndexed { i, item -> "${i + 1}. $item" }.joinToString("\n")
                )
            }
            if (report.partsReplaced.isNotEmpty()) {
                drawTable(
                    headers = listOf(s.partNameLabel, s.partNumberLabel, s.quantityLabel),
                    rows = report.partsReplaced.map { listOf(it.name, it.partNumber, it.quantity) },
                    weights = listOf(2.5f, 1.5f, 0.7f)
                )
            }
            drawTextBlock(s.additionalTechnicalNotes, report.additionalTechnicalNotes)
        }

        // Section 5: Final Inspection
        drawSectionHeader(s.section5Title)
        drawTextBlock(s.finalInspectionResults, report.finalInspectionResults)
        drawTextBlock(s.operationalTest, report.operationalTest)
        drawTextBlock(s.roadTestResults, report.roadTestResults)
        ensureSpace(28f)
        val (badgeBg, badgeFg) = when (report.faultResolvedStatus) {
            ResolvedStatus.YES -> greenBg to greenText
            ResolvedStatus.PARTIALLY -> amberBg to amberText
            ResolvedStatus.NO -> redBg to redText
        }
        canvas.drawRoundRect(RectF(marginH, cursorY, pageWidth - marginH, cursorY + 24f), 4f, 4f, Paint().apply { color = badgeBg })
        drawSingleLine(
            canvas,
            "${s.faultResolvedQuestion}  ${s.resolvedLabel(report.faultResolvedStatus)}",
            marginH + 10f,
            cursorY + 5f,
            contentWidth - 20f,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeFg; textSize = 9.5f; typeface = boldTypeface },
            isRtl
        )
        cursorY += 32f

        // Section 6: Recommendations
        if (report.technicalRecommendations.isNotBlank() || report.similarFaultRecommendations.isNotBlank()) {
            drawSectionHeader(s.section6Title)
            drawTextBlock(s.technicalRecommendations, report.technicalRecommendations)
            drawTextBlock(s.similarFaultRecommendations, report.similarFaultRecommendations)
        }

        // Section 7: Participating Technicians & Individual Signatures + Supervisor Approval Signature
        drawSectionHeader("7. ${s.participatingTechniciansTitle}")
        if (report.technicians.isNotEmpty()) {
            val weights = listOf(1.6f, 1.6f, 1.8f)
            val totalWeight = weights.sum()
            val colWidths = weights.map { contentWidth * (it / totalWeight) }
            val headers = listOf(s.technicianNameLabel, s.jobTitleLabel, s.technicianSignatureLabel)
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = white; textSize = 8.2f; typeface = boldTypeface }
            val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.6f; typeface = baseTypeface }

            fun drawTechHeader() {
                val h = 21f
                canvas.drawRect(marginH, cursorY, pageWidth - marginH, cursorY + h, Paint().apply { color = navyColor })
                var cx = marginH
                val ordered = if (isRtl) headers.indices.reversed() else headers.indices.toList()
                ordered.forEach { idx ->
                    val w = colWidths[idx]
                    val lay = buildLayout(headers[idx], (w - 8f).toInt().coerceAtLeast(16), headerPaint, isRtl)
                    canvas.save()
                    canvas.translate(cx + 4f, cursorY + (h - lay.height) / 2f)
                    lay.draw(canvas)
                    canvas.restore()
                    cx += w
                }
                cursorY += h
            }

            ensureSpace(64f)
            drawTechHeader()

            report.technicians.forEachIndexed { idx, tech ->
                val sigBmp: Bitmap? = tech.signaturePath?.let { mediaStorage.loadScaledBitmap(it, 280, 96) }
                val rowH = if (sigBmp != null) 48f else 28f
                if (cursorY + rowH > pageHeight - marginBottom) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    cursorY = 34f
                    drawTechHeader()
                }
                canvas.drawRect(marginH, cursorY, pageWidth - marginH, cursorY + rowH, Paint().apply { color = if (idx % 2 == 0) white else rowAlt })
                canvas.drawRect(marginH, cursorY, pageWidth - marginH, cursorY + rowH, Paint().apply {
                    color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.5f
                })
                val ordered = if (isRtl) listOf(2, 1, 0) else listOf(0, 1, 2)
                var cx = marginH
                ordered.forEach { colIdx ->
                    val w = colWidths[colIdx]
                    when (colIdx) {
                        0 -> {
                            val lay = buildLayout(tech.displayName(language).ifBlank { "—" }, (w - 8f).toInt().coerceAtLeast(16), cellPaint, isRtl)
                            canvas.save()
                            canvas.translate(cx + 4f, cursorY + (rowH - lay.height) / 2f)
                            lay.draw(canvas)
                            canvas.restore()
                        }
                        1 -> {
                            val lay = buildLayout(tech.displayJobTitle(language).ifBlank { "—" }, (w - 8f).toInt().coerceAtLeast(16), cellPaint, isRtl)
                            canvas.save()
                            canvas.translate(cx + 4f, cursorY + (rowH - lay.height) / 2f)
                            lay.draw(canvas)
                            canvas.restore()
                        }
                        2 -> {
                            if (sigBmp != null) {
                                val pad = 4f
                                val ratio = minOf((w - pad * 2) / sigBmp.width, (rowH - pad * 2) / sigBmp.height)
                                val dw = sigBmp.width * ratio
                                val dh = sigBmp.height * ratio
                                val dst = RectF(cx + (w - dw) / 2f, cursorY + (rowH - dh) / 2f, cx + (w + dw) / 2f, cursorY + (rowH + dh) / 2f)
                                canvas.drawBitmap(sigBmp, null, dst, null)
                            } else {
                                val lay = buildLayout(s.unsignedBadge, (w - 8f).toInt().coerceAtLeast(16), TextPaint(cellPaint).apply { color = textMuted; textSize = 7.6f }, isRtl, Layout.Alignment.ALIGN_CENTER)
                                canvas.save()
                                canvas.translate(cx + 4f, cursorY + (rowH - lay.height) / 2f)
                                lay.draw(canvas)
                                canvas.restore()
                            }
                        }
                    }
                    cx += w
                }
                sigBmp?.recycle()
                cursorY += rowH
            }
            cursorY += 10f
        }

        drawKeyValueGrid(
            listOf(
                s.preparedByLabel to report.preparedBy,
                s.technicalSupervisorLabel to report.technicalSupervisor
            ),
            columns = 2
        )

        val supSigBitmap: Bitmap? = report.effectiveSupervisorSignature()?.let { mediaStorage.loadScaledBitmap(it, 360, 120) }
        if (supSigBitmap != null) {
            ensureSpace(90f)
            val boxW = 240f
            val sigBox = if (isRtl) RectF(pageWidth - marginH - boxW, cursorY, pageWidth - marginH, cursorY + 76f)
            else RectF(marginH, cursorY, marginH + boxW, cursorY + 76f)
            canvas.drawRoundRect(sigBox, 4f, 4f, Paint().apply { color = white })
            canvas.drawRoundRect(sigBox, 4f, 4f, Paint().apply {
                color = navyAccent
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            })
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = navyColor; textSize = 8f; typeface = boldTypeface }
            drawSingleLine(canvas, s.supervisorSignatureLabel, sigBox.left + 8f, sigBox.top + 4f, boxW - 16f, labelPaint, isRtl)
            val ratio = minOf((boxW - 24f) / supSigBitmap.width, 46f / supSigBitmap.height)
            val dw = supSigBitmap.width * ratio
            val dh = supSigBitmap.height * ratio
            val destRect = RectF(
                sigBox.centerX() - dw / 2f,
                sigBox.top + 22f + (46f - dh) / 2f,
                sigBox.centerX() + dw / 2f,
                sigBox.top + 22f + (46f - dh) / 2f + dh
            )
            canvas.drawBitmap(supSigBitmap, null, destRect, null)
            supSigBitmap.recycle()
            cursorY += 86f
        }

        // Photos Section
        if (includePhotos && report.photos.isNotEmpty()) {
            drawSectionHeader(s.sectionPhotosTitle)
            val gap = 10f
            val cardW = (contentWidth - gap) / 2f
            val imgH = 135f
            val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.2f; typeface = baseTypeface }
            val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = navyAccent; textSize = 7.4f; typeface = boldTypeface }

            report.photos.chunked(2).forEach { pair ->
                val blockH = imgH + 40f
                ensureSpace(blockH + 8f)
                pair.forEachIndexed { idx, photo ->
                    val visualIdx = if (isRtl) (1 - idx) else idx
                    val x = marginH + visualIdx * (cardW + gap)
                    val cardRect = RectF(x, cursorY, x + cardW, cursorY + blockH)
                    canvas.drawRoundRect(cardRect, 4f, 4f, Paint().apply { color = rowAlt })
                    canvas.drawRoundRect(cardRect, 4f, 4f, Paint().apply {
                        color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.7f
                    })
                    val bmp = mediaStorage.loadScaledBitmap(photo.filePath, 640, 480)
                    if (bmp != null) {
                        val ratio = minOf((cardW - 8f) / bmp.width, (imgH - 6f) / bmp.height)
                        val dw = bmp.width * ratio
                        val dh = bmp.height * ratio
                        val dst = RectF(
                            x + (cardW - dw) / 2f,
                            cursorY + 4f + (imgH - 6f - dh) / 2f,
                            x + (cardW + dw) / 2f,
                            cursorY + 4f + (imgH - 6f - dh) / 2f + dh
                        )
                        canvas.drawBitmap(bmp, null, dst, null)
                        bmp.recycle()
                    }
                    drawSingleLine(canvas, s.photoCategoryLabelFor(photo.category), x + 6f, cursorY + imgH + 4f, cardW - 12f, catPaint, isRtl)
                    val capLay = buildLayout(photo.caption.ifBlank { "—" }, (cardW - 12f).toInt().coerceAtLeast(20), capPaint, isRtl)
                    canvas.save()
                    canvas.translate(x + 6f, cursorY + imgH + 17f)
                    capLay.draw(canvas)
                    canvas.restore()
                }
                cursorY += blockH + 10f
            }
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        val safeName = report.reportNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(mediaStorage.exportsDir, "AlShaie_Report_${safeName}.pdf")
        FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
        document.close()
        outFile
    }

    private fun loadCairoTypeface(): Typeface = runCatching {
        ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.SANS_SERIF
    }.getOrDefault(Typeface.SANS_SERIF)

    private fun buildLayout(
        text: String,
        width: Int,
        paint: TextPaint,
        isRtl: Boolean,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        val dir = if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(alignment)
            .setTextDirection(dir)
            .setLineSpacing(1f, 1.08f)
            .setIncludePad(false)
            .build()
    }

    private fun drawSingleLine(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        paint: TextPaint,
        isRtl: Boolean,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ) {
        val lay = buildLayout(text, width.toInt().coerceAtLeast(10), paint, isRtl, alignment)
        canvas.save()
        canvas.translate(x, y)
        lay.draw(canvas)
        canvas.restore()
    }
}
