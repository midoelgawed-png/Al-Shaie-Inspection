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
import com.example.data.CompanyInfoEntity
import com.example.data.InspectionReport
import com.example.data.MaintenanceCardEntity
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
    private val marginH = 28f
    private val contentWidth = pageWidth - marginH * 2

    private val headerHeight = 96f
    private val footerHeight = 76f
    private val contentTopStart = headerHeight + 12f
    private val contentBottomLimit = pageHeight - footerHeight - 10f

    private val navyColor = Color.parseColor("#0B1F3A")
    private val navyAccent = Color.parseColor("#1D6FB8")
    private val skyLight = Color.parseColor("#E0F2FE")
    private val skyBorder = Color.parseColor("#38BDF8")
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

    /**
     * Fixed corporate bilingual letterhead:
     * - Far LEFT: Company Logo (from local saved file)
     * - LEFT (LTR): English company name, description, CR No., VAT No.
     * - RIGHT (RTL, right-aligned): Arabic company name, description, CR No., VAT No.
     * Arrangement stays identical regardless of the selected report language.
     */
    private fun drawCorporateHeader(
        canvas: Canvas,
        info: CompanyInfoEntity,
        logoBmp: Bitmap?,
        baseTypeface: Typeface,
        boldTypeface: Typeface
    ) {
        // Subtle crisp white letterhead background with navy/sky bottom divider
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), headerHeight, Paint().apply { color = white })
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 5f, Paint().apply { color = navyColor })
        canvas.drawRect(marginH, headerHeight - 4f, pageWidth - marginH, headerHeight - 2f, Paint().apply { color = navyColor })
        canvas.drawRect(marginH, headerHeight - 2f, pageWidth - marginH, headerHeight, Paint().apply { color = skyBorder })

        // Far Left: Logo Box (68x68 pt)
        val logoSize = 64f
        val logoX = marginH
        val logoY = 18f
        val logoRect = RectF(logoX, logoY, logoX + logoSize, logoY + logoSize)
        if (logoBmp != null) {
            val ratio = minOf(logoSize / logoBmp.width, logoSize / logoBmp.height)
            val dw = logoBmp.width * ratio
            val dh = logoBmp.height * ratio
            val dst = RectF(
                logoRect.centerX() - dw / 2f,
                logoRect.centerY() - dh / 2f,
                logoRect.centerX() + dw / 2f,
                logoRect.centerY() + dh / 2f
            )
            canvas.drawBitmap(logoBmp, null, dst, null)
        } else {
            canvas.drawRoundRect(logoRect, 6f, 6f, Paint().apply { color = rowAlt })
            canvas.drawRoundRect(logoRect, 6f, 6f, Paint().apply {
                color = cardBorder
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            })
            val phPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = navyColor
                textSize = 9f
                typeface = boldTypeface
            }
            val lay = buildLayout("LOGO", logoSize.toInt(), phPaint, isRtl = false, alignment = Layout.Alignment.ALIGN_CENTER)
            canvas.save()
            canvas.translate(logoX, logoY + (logoSize - lay.height) / 2f)
            lay.draw(canvas)
            canvas.restore()
        }

        // Left Column (LTR English)
        val enX = logoX + logoSize + 10f
        val enW = 225f
        val arW = pageWidth - marginH - (enX + enW + 8f)
        val arX = pageWidth - marginH - arW

        val nameEnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyColor; textSize = 9.5f; typeface = boldTypeface
        }
        val descEnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyAccent; textSize = 8f; typeface = baseTypeface
        }
        val metaEnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted; textSize = 7.4f; typeface = baseTypeface
        }

        var ly = 14f
        val enNameLay = buildLayout(info.nameEn.ifBlank { " " }, enW.toInt(), nameEnPaint, isRtl = false)
        drawLayout(canvas, enNameLay, enX, ly); ly += enNameLay.height + 2f
        val enDescLay = buildLayout(info.descriptionEn.ifBlank { " " }, enW.toInt(), descEnPaint, isRtl = false)
        drawLayout(canvas, enDescLay, enX, ly); ly += enDescLay.height + 3f
        val enMeta = buildString {
            if (info.crNumberEn.isNotBlank()) append("CR: ${info.crNumberEn}")
            if (info.crNumberEn.isNotBlank() && info.vatNumberEn.isNotBlank()) append("  |  ")
            if (info.vatNumberEn.isNotBlank()) append("VAT: ${info.vatNumberEn}")
        }
        if (enMeta.isNotBlank()) {
            drawLayout(canvas, buildLayout(enMeta, enW.toInt(), metaEnPaint, isRtl = false), enX, ly)
        }

        // Right Column (RTL Arabic, right-aligned)
        val nameArPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyColor; textSize = 10.5f; typeface = boldTypeface
        }
        val descArPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyAccent; textSize = 8.4f; typeface = baseTypeface
        }
        val metaArPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted; textSize = 7.6f; typeface = baseTypeface
        }

        var ry = 13f
        val arNameLay = buildLayout(info.nameAr.ifBlank { " " }, arW.toInt(), nameArPaint, isRtl = true)
        drawLayout(canvas, arNameLay, arX, ry); ry += arNameLay.height + 1f
        val arDescLay = buildLayout(info.descriptionAr.ifBlank { " " }, arW.toInt(), descArPaint, isRtl = true)
        drawLayout(canvas, arDescLay, arX, ry); ry += arDescLay.height + 2f
        val arMeta = buildString {
            if (info.crNumberAr.isNotBlank()) append("السجل التجاري: ${info.crNumberAr}")
            if (info.crNumberAr.isNotBlank() && info.vatNumberAr.isNotBlank()) append("  |  ")
            if (info.vatNumberAr.isNotBlank()) append("الضريبي: ${info.vatNumberAr}")
        }
        if (arMeta.isNotBlank()) {
            drawLayout(canvas, buildLayout(arMeta, arW.toInt(), metaArPaint, isRtl = true), arX, ry)
        }
    }

    /**
     * Fixed bilingual footer:
     * - LEFT (LTR): English address, telephone, mobile, email, social media labels
     * - RIGHT (RTL): Arabic address, telephone, mobile, email, social media labels
     */
    private fun drawCorporateFooter(
        canvas: Canvas,
        info: CompanyInfoEntity,
        pageNumber: Int,
        docRef: String,
        baseTypeface: Typeface,
        boldTypeface: Typeface
    ) {
        val topY = pageHeight - footerHeight
        canvas.drawRect(0f, topY, pageWidth.toFloat(), pageHeight.toFloat(), Paint().apply { color = rowAlt })
        canvas.drawRect(marginH, topY, pageWidth - marginH, topY + 1.5f, Paint().apply { color = navyColor })

        val colGap = 14f
        val colW = (contentWidth - colGap) / 2f
        val leftX = marginH
        val rightX = marginH + colW + colGap

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark; textSize = 6.9f; typeface = baseTypeface
        }
        val boldSmall = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyColor; textSize = 6.9f; typeface = boldTypeface
        }

        // Left: English Footer (LTR)
        val enLines = buildString {
            if (info.addressEn.isNotBlank()) appendLine(info.addressEn)
            val phones = listOfNotNull(
                info.phoneEn.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
                info.mobileEn.takeIf { it.isNotBlank() }?.let { "Mob: $it" }
            ).joinToString("  |  ")
            if (phones.isNotBlank()) appendLine(phones)
            if (info.emailEn.isNotBlank()) appendLine("Email: ${info.emailEn}")
            if (info.socialHandleEn.isNotBlank()) append("Facebook • X • Instagram: ${info.socialHandleEn}")
        }.trim()
        drawLayout(canvas, buildLayout(enLines, colW.toInt(), textPaint, isRtl = false), leftX, topY + 6f)

        // Vertical subtle divider
        canvas.drawLine(marginH + colW + colGap / 2f, topY + 7f, marginH + colW + colGap / 2f, pageHeight - 20f, Paint().apply {
            color = cardBorder; strokeWidth = 0.6f
        })

        // Right: Arabic Footer (RTL)
        val arLines = buildString {
            if (info.addressAr.isNotBlank()) appendLine(info.addressAr)
            val phones = listOfNotNull(
                info.phoneAr.takeIf { it.isNotBlank() }?.let { "هاتف: $it" },
                info.mobileAr.takeIf { it.isNotBlank() }?.let { "جوال: $it" }
            ).joinToString("  |  ")
            if (phones.isNotBlank()) appendLine(phones)
            if (info.emailAr.isNotBlank()) appendLine("البريد: ${info.emailAr}")
            if (info.socialHandleAr.isNotBlank()) append("فيسبوك • إكس • إنستغرام: ${info.socialHandleAr}")
        }.trim()
        drawLayout(canvas, buildLayout(arLines, colW.toInt(), textPaint, isRtl = true), rightX, topY + 5f)

        // Page indicator strip
        val stripY = pageHeight - 15f
        drawSingleLine(
            canvas,
            "$docRef   •   Page $pageNumber",
            marginH,
            stripY,
            contentWidth,
            boldSmall,
            isRtl = false,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
    }

    suspend fun exportReportPdf(
        report: InspectionReport,
        companyInfo: CompanyInfoEntity,
        language: AppLanguage,
        includePhotos: Boolean
    ): File = withContext(Dispatchers.IO) {
        val s = stringsFor(language)
        val isRtl = s.isRtl
        val baseTypeface = loadCairoTypeface()
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
        val logoBmp = companyInfo.localLogoPath?.let { mediaStorage.loadScaledBitmap(it, 260, 260) }

        val makeStr = report.displayMake(language)
        val customerStr = report.displayCustomer(language)
        val typeStr = report.displayVehicleType(language)
        val issueDateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        drawCorporateHeader(canvas, companyInfo, logoBmp, baseTypeface, boldTypeface)
        var cursorY = contentTopStart

        fun startNextPage() {
            drawCorporateFooter(canvas, companyInfo, pageNumber, report.reportNumber, baseTypeface, boldTypeface)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            drawCorporateHeader(canvas, companyInfo, logoBmp, baseTypeface, boldTypeface)
            cursorY = contentTopStart
        }

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > contentBottomLimit) startNextPage()
        }

        fun drawReportTitleBar() {
            val barH = 44f
            canvas.drawRoundRect(RectF(marginH, cursorY, pageWidth - marginH, cursorY + barH), 6f, 6f, Paint().apply { color = navyColor })
            drawSingleLine(
                canvas,
                s.appTitle,
                marginH + 12f,
                cursorY + 6f,
                contentWidth - 24f,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = white; textSize = 13f; typeface = boldTypeface },
                isRtl
            )
            drawSingleLine(
                canvas,
                "${s.reportNumberLabel}: ${report.reportNumber}   •   ${s.issuedDateLabel}: $issueDateStr   •   ${s.plateNumber}: ${report.plateNumber.ifBlank { "—" }}",
                marginH + 12f,
                cursorY + 25f,
                contentWidth - 24f,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#BAE6FD"); textSize = 8.4f; typeface = baseTypeface },
                isRtl
            )
            cursorY += barH + 10f
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(32f)
            val rect = RectF(marginH, cursorY, pageWidth - marginH, cursorY + 22f)
            canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = skyLight })
            val barPaint = Paint().apply { color = navyAccent }
            if (isRtl) canvas.drawRect(pageWidth - marginH - 4f, cursorY, pageWidth - marginH, cursorY + 22f, barPaint)
            else canvas.drawRect(marginH, cursorY, marginH + 4f, cursorY + 22f, barPaint)
            drawSingleLine(
                canvas,
                title,
                marginH + 10f,
                cursorY + 4.5f,
                contentWidth - 20f,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = navyColor; textSize = 10f; typeface = boldTypeface },
                isRtl
            )
            cursorY += 27f
        }

        fun drawKeyValueGrid(pairs: List<Pair<String, String>>, columns: Int = 2) {
            val gap = 7f
            val colW = (contentWidth - gap * (columns - 1)) / columns
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = 7.6f; typeface = boldTypeface }
            val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 9f; typeface = baseTypeface }
            pairs.chunked(columns).forEach { row ->
                var rowH = 28f
                val layouts = row.map { (k, v) ->
                    val kl = buildLayout(k, (colW - 12f).toInt().coerceAtLeast(20), labelPaint, isRtl)
                    val vl = buildLayout(v.ifBlank { "—" }, (colW - 12f).toInt().coerceAtLeast(20), valPaint, isRtl)
                    rowH = maxOf(rowH, kl.height + vl.height + 9f)
                    kl to vl
                }
                ensureSpace(rowH + 4f)
                row.forEachIndexed { idx, _ ->
                    val visualIdx = if (isRtl) (columns - 1 - idx) else idx
                    val x = marginH + visualIdx * (colW + gap)
                    val rect = RectF(x, cursorY, x + colW, cursorY + rowH)
                    canvas.drawRoundRect(rect, 3f, 3f, Paint().apply { color = rowAlt })
                    canvas.drawRoundRect(rect, 3f, 3f, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.6f })
                    val (kl, vl) = layouts[idx]
                    drawLayout(canvas, kl, x + 6f, cursorY + 3.5f)
                    drawLayout(canvas, vl, x + 6f, cursorY + 3.5f + kl.height + 1.5f)
                }
                cursorY += rowH + 4f
            }
            cursorY += 4f
        }

        fun drawTextBlock(label: String, value: String) {
            if (value.isBlank()) return
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = navyAccent; textSize = 8.2f; typeface = boldTypeface }
            val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 9f; typeface = baseTypeface }
            val innerW = (contentWidth - 16f).toInt().coerceAtLeast(20)
            val kl = buildLayout(label, innerW, labelPaint, isRtl)
            val vl = buildLayout(value, innerW, valPaint, isRtl)
            val boxH = kl.height + vl.height + 12f
            ensureSpace(boxH + 5f)
            val rect = RectF(marginH, cursorY, pageWidth - marginH, cursorY + boxH)
            canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = white })
            canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.7f })
            drawLayout(canvas, kl, marginH + 8f, cursorY + 4.5f)
            drawLayout(canvas, vl, marginH + 8f, cursorY + 4.5f + kl.height + 2.5f)
            cursorY += boxH + 5f
        }

        fun drawTable(headers: List<String>, rows: List<List<String>>, weights: List<Float>) {
            if (rows.isEmpty()) return
            val totalWeight = weights.sum()
            val colWidths = weights.map { contentWidth * (it / totalWeight) }
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = white; textSize = 8f; typeface = boldTypeface }
            val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.4f; typeface = baseTypeface }

            fun drawHeaderRow() {
                val h = 20f
                canvas.drawRect(marginH, cursorY, pageWidth - marginH, cursorY + h, Paint().apply { color = navyColor })
                var cx = marginH
                val ordered = if (isRtl) headers.indices.reversed() else headers.indices.toList()
                ordered.forEach { idx ->
                    val w = colWidths[idx]
                    val lay = buildLayout(headers[idx], (w - 8f).toInt().coerceAtLeast(16), headerPaint, isRtl)
                    drawLayout(canvas, lay, cx + 4f, cursorY + (h - lay.height) / 2f)
                    cx += w
                }
                cursorY += h
            }

            ensureSpace(42f)
            drawHeaderRow()

            rows.forEachIndexed { rIdx, r ->
                val layouts = r.mapIndexed { idx, txt ->
                    buildLayout(txt.ifBlank { "—" }, (colWidths[idx] - 8f).toInt().coerceAtLeast(16), cellPaint, isRtl)
                }
                val rowH = maxOf(19f, (layouts.maxOfOrNull { it.height } ?: 12) + 8f)
                if (cursorY + rowH > contentBottomLimit) {
                    startNextPage()
                    drawHeaderRow()
                }
                canvas.drawRect(marginH, cursorY, pageWidth - marginH, cursorY + rowH, Paint().apply { color = if (rIdx % 2 == 0) white else rowAlt })
                canvas.drawRect(marginH, cursorY, pageWidth - marginH, cursorY + rowH, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.5f })
                var cx = marginH
                val ordered = if (isRtl) r.indices.reversed() else r.indices.toList()
                ordered.forEach { idx ->
                    val w = colWidths[idx]
                    drawLayout(canvas, layouts[idx], cx + 4f, cursorY + 4f)
                    cx += w
                }
                cursorY += rowH
            }
            cursorY += 7f
        }

        // Start content
        drawReportTitleBar()

        // Section 1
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

        // Section 2
        if (report.customerComplaint.isNotBlank() || report.initialSymptoms.isNotBlank() || report.vehicleConditionOnArrival.isNotBlank()) {
            drawSectionHeader(s.section2Title)
            drawTextBlock(s.customerComplaint, report.customerComplaint)
            drawTextBlock(s.initialSymptoms, report.initialSymptoms)
            drawTextBlock(s.vehicleConditionOnArrival, report.vehicleConditionOnArrival)
        }

        // Section 3
        val hasDiag = report.faultCodes.isNotEmpty() || report.diagnosticProcedures.isNotEmpty() ||
            report.actualTestResults.isNotBlank() || report.measurements.isNotBlank() || report.confirmedRootCause.isNotBlank()
        if (hasDiag) {
            drawSectionHeader(s.section3Title)
            if (report.faultCodes.isNotEmpty()) {
                drawTable(listOf(s.faultCodeLabel, s.faultDescLabel), report.faultCodes.map { listOf(it.code, it.description) }, listOf(1.2f, 3.2f))
            }
            if (report.diagnosticProcedures.isNotEmpty()) {
                drawTable(listOf(s.procedureStepLabel, s.procedureResultLabel), report.diagnosticProcedures.map { listOf(it.step, it.result) }, listOf(2.4f, 2.0f))
            }
            drawTextBlock(s.actualTestResults, report.actualTestResults)
            drawTextBlock(s.measurements, report.measurements)
            drawTextBlock(s.confirmedRootCause, report.confirmedRootCause)
        }

        // Section 4
        val workItems = if (report.repairWorkItems.isNotEmpty()) report.repairWorkItems else report.repairWorks.map { com.example.data.RepairWorkItem(description = it, completed = true) }
        if (workItems.isNotEmpty() || report.partsReplaced.isNotEmpty() || report.additionalTechnicalNotes.isNotBlank()) {
            drawSectionHeader(s.section4Title)
            if (workItems.isNotEmpty()) {
                val formatted = workItems.mapIndexed { i, item ->
                    val statusTag = if (item.completed) "[✓ ${s.repairCompletedLabel}]" else "[• ${s.repairPendingLabel}]"
                    "${i + 1}. ${item.description}  $statusTag"
                }.joinToString("\n")
                drawTextBlock(s.repairWorkTitle, formatted)
            }
            if (report.partsReplaced.isNotEmpty()) {
                drawTable(listOf(s.partNameLabel, s.partNumberLabel, s.quantityLabel), report.partsReplaced.map { listOf(it.name, it.partNumber, it.quantity) }, listOf(2.5f, 1.5f, 0.7f))
            }
            drawTextBlock(s.additionalTechnicalNotes, report.additionalTechnicalNotes)
        }

        // Section 5
        drawSectionHeader(s.section5Title)
        drawTextBlock(s.finalInspectionResults, report.finalInspectionResults)
        drawTextBlock(s.operationalTest, report.operationalTest)
        drawTextBlock(s.roadTestResults, report.roadTestResults)
        ensureSpace(26f)
        val (badgeBg, badgeFg) = when (report.faultResolvedStatus) {
            ResolvedStatus.YES -> greenBg to greenText
            ResolvedStatus.PARTIALLY -> amberBg to amberText
            ResolvedStatus.NO -> redBg to redText
        }
        canvas.drawRoundRect(RectF(marginH, cursorY, pageWidth - marginH, cursorY + 22f), 4f, 4f, Paint().apply { color = badgeBg })
        drawSingleLine(
            canvas,
            "${s.faultResolvedQuestion}  ${s.resolvedLabel(report.faultResolvedStatus)}",
            marginH + 10f,
            cursorY + 4.5f,
            contentWidth - 20f,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeFg; textSize = 9.2f; typeface = boldTypeface },
            isRtl
        )
        cursorY += 30f

        // Section 6
        if (report.technicalRecommendations.isNotBlank() || report.similarFaultRecommendations.isNotBlank()) {
            drawSectionHeader(s.section6Title)
            drawTextBlock(s.technicalRecommendations, report.technicalRecommendations)
            drawTextBlock(s.similarFaultRecommendations, report.similarFaultRecommendations)
        }

        // Section 7: Technicians + Preparer + Workshop Manager Signatures
        drawSectionHeader("7. ${s.participatingTechniciansTitle}")
        if (report.technicians.isNotEmpty()) {
            drawTechSignatureTable(
                canvasRef = { canvas },
                startNextPage = ::startNextPage,
                getCursorY = { cursorY },
                setCursorY = { cursorY = it },
                technicians = report.technicians,
                language = language,
                isRtl = isRtl,
                baseTypeface = baseTypeface,
                boldTypeface = boldTypeface
            )
        }

        // Report Preparer & Workshop Manager side-by-side signature cards
        ensureSpace(92f)
        val sigGap = 10f
        val sigCardW = (contentWidth - sigGap) / 2f
        val sigCardH = 82f
        val prepSigBmp = report.preparedBySignaturePath?.let { mediaStorage.loadScaledBitmap(it, 340, 110) }
        val mgrSigBmp = report.effectiveSupervisorSignature()?.let { mediaStorage.loadScaledBitmap(it, 340, 110) }

        val prepX = if (isRtl) marginH + sigCardW + sigGap else marginH
        val mgrX = if (isRtl) marginH else marginH + sigCardW + sigGap

        drawSignatureCard(canvas, prepX, cursorY, sigCardW, sigCardH, s.preparedByLabel, report.preparedBy, prepSigBmp, s.unsignedBadge, isRtl, baseTypeface, boldTypeface)
        drawSignatureCard(canvas, mgrX, cursorY, sigCardW, sigCardH, s.technicalSupervisorLabel, report.technicalSupervisor, mgrSigBmp, s.unsignedBadge, isRtl, baseTypeface, boldTypeface)
        prepSigBmp?.recycle()
        mgrSigBmp?.recycle()
        cursorY += sigCardH + 10f

        // Section 8: Photos
        if (includePhotos && report.photos.isNotEmpty()) {
            drawSectionHeader(s.sectionPhotosTitle)
            val gap = 10f
            val cardW = (contentWidth - gap) / 2f
            val imgH = 128f
            val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8f; typeface = baseTypeface }
            val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = navyAccent; textSize = 7.2f; typeface = boldTypeface }

            report.photos.chunked(2).forEach { pair ->
                val blockH = imgH + 38f
                ensureSpace(blockH + 8f)
                pair.forEachIndexed { idx, photo ->
                    val visualIdx = if (isRtl) (1 - idx) else idx
                    val x = marginH + visualIdx * (cardW + gap)
                    val cardRect = RectF(x, cursorY, x + cardW, cursorY + blockH)
                    canvas.drawRoundRect(cardRect, 4f, 4f, Paint().apply { color = rowAlt })
                    canvas.drawRoundRect(cardRect, 4f, 4f, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.7f })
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
                    drawLayout(canvas, buildLayout(photo.caption.ifBlank { "—" }, (cardW - 12f).toInt().coerceAtLeast(20), capPaint, isRtl), x + 6f, cursorY + imgH + 17f)
                }
                cursorY += blockH + 8f
            }
        }

        drawCorporateFooter(canvas, companyInfo, pageNumber, report.reportNumber, baseTypeface, boldTypeface)
        document.finishPage(page)
        logoBmp?.recycle()

        val safeName = report.reportNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(mediaStorage.exportsDir, "AlShaie_Report_${safeName}.pdf")
        FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
        document.close()
        outFile
    }

    /**
     * Generates a professional printable Maintenance Card / Driver Acknowledgment PDF
     * using the exact same bilingual corporate letterhead and footer.
     */
    suspend fun exportMaintenanceCardPdf(
        report: InspectionReport,
        card: MaintenanceCardEntity,
        companyInfo: CompanyInfoEntity,
        language: AppLanguage
    ): File = withContext(Dispatchers.IO) {
        val s = stringsFor(language)
        val isRtl = s.isRtl
        val baseTypeface = loadCairoTypeface()
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
        val logoBmp = companyInfo.localLogoPath?.let { mediaStorage.loadScaledBitmap(it, 260, 260) }

        val completedWorks = report.completedRepairWorkDescriptions()
        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        drawCorporateHeader(canvas, companyInfo, logoBmp, baseTypeface, boldTypeface)
        var cursorY = contentTopStart

        fun startNextPage() {
            drawCorporateFooter(canvas, companyInfo, pageNumber, "MC-${report.reportNumber}", baseTypeface, boldTypeface)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            drawCorporateHeader(canvas, companyInfo, logoBmp, baseTypeface, boldTypeface)
            cursorY = contentTopStart
        }

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > contentBottomLimit) startNextPage()
        }

        // Title Banner
        val bannerH = 42f
        canvas.drawRoundRect(RectF(marginH, cursorY, pageWidth - marginH, cursorY + bannerH), 6f, 6f, Paint().apply { color = navyColor })
        drawSingleLine(
            canvas,
            "كارت الصيانة  •  MAINTENANCE CARD",
            marginH + 12f,
            cursorY + 6f,
            contentWidth - 24f,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = white; textSize = 13f; typeface = boldTypeface },
            isRtl = false,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        drawSingleLine(
            canvas,
            "${s.reportNumberLabel}: ${report.reportNumber}   •   ${s.maintenanceDateLabel}: ${report.dateOfRepair}",
            marginH + 12f,
            cursorY + 24f,
            contentWidth - 24f,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#BAE6FD"); textSize = 8.4f; typeface = baseTypeface },
            isRtl = isRtl,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        cursorY += bannerH + 10f

        // Section A: Vehicle Information
        fun drawSecHeader(text: String) {
            ensureSpace(30f)
            canvas.drawRoundRect(RectF(marginH, cursorY, pageWidth - marginH, cursorY + 21f), 4f, 4f, Paint().apply { color = skyLight })
            val barPaint = Paint().apply { color = navyAccent }
            if (isRtl) canvas.drawRect(pageWidth - marginH - 4f, cursorY, pageWidth - marginH, cursorY + 21f, barPaint)
            else canvas.drawRect(marginH, cursorY, marginH + 4f, cursorY + 21f, barPaint)
            drawSingleLine(
                canvas,
                text,
                marginH + 10f,
                cursorY + 4f,
                contentWidth - 20f,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = navyColor; textSize = 9.8f; typeface = boldTypeface },
                isRtl
            )
            cursorY += 26f
        }

        drawSecHeader(s.section1Title)
        val pairs = listOf(
            s.vehicleMake to report.displayMake(language),
            s.vehicleModel to report.vehicleModel,
            s.manufacturingYear to report.vehicleYear,
            s.plateNumber to report.plateNumber,
            s.vinNumber to report.vin,
            s.odometerReading to if (report.odometerReading.isNotBlank()) "${report.odometerReading} ${s.kmUnit}" else "",
            s.customerLabel to report.displayCustomer(language),
            s.reportNumberLabel to report.reportNumber,
            s.maintenanceDateLabel to report.dateOfRepair
        )
        val gap = 6f
        val colW = (contentWidth - gap * 2) / 3f
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = 7.4f; typeface = boldTypeface }
        val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.6f; typeface = baseTypeface }
        pairs.chunked(3).forEach { row ->
            var rowH = 28f
            val lays = row.map { (k, v) ->
                val kl = buildLayout(k, (colW - 10f).toInt().coerceAtLeast(16), labelPaint, isRtl)
                val vl = buildLayout(v.ifBlank { "—" }, (colW - 10f).toInt().coerceAtLeast(16), valPaint, isRtl)
                rowH = maxOf(rowH, kl.height + vl.height + 9f)
                kl to vl
            }
            ensureSpace(rowH + 4f)
            row.forEachIndexed { idx, _ ->
                val visualIdx = if (isRtl) (2 - idx) else idx
                val x = marginH + visualIdx * (colW + gap)
                val rect = RectF(x, cursorY, x + colW, cursorY + rowH)
                canvas.drawRoundRect(rect, 3f, 3f, Paint().apply { color = rowAlt })
                canvas.drawRoundRect(rect, 3f, 3f, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.6f })
                drawLayout(canvas, lays[idx].first, x + 5f, cursorY + 3f)
                drawLayout(canvas, lays[idx].second, x + 5f, cursorY + 4.5f + lays[idx].first.height)
            }
            cursorY += rowH + 4f
        }
        cursorY += 4f

        // Section B: Completed Maintenance Work ONLY
        drawSecHeader(s.completedWorkOnlyTitle)
        if (completedWorks.isEmpty()) {
            ensureSpace(26f)
            drawSingleLine(canvas, s.noCompletedWorkMsg, marginH + 8f, cursorY + 4f, contentWidth - 16f, valPaint, isRtl)
            cursorY += 26f
        } else {
            val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 9f; typeface = baseTypeface }
            completedWorks.forEachIndexed { idx, desc ->
                val text = "${idx + 1}.  $desc"
                val lay = buildLayout(text, (contentWidth - 20f).toInt().coerceAtLeast(20), itemPaint, isRtl)
                val rowH = maxOf(21f, lay.height + 8f)
                ensureSpace(rowH + 2f)
                val rect = RectF(marginH, cursorY, pageWidth - marginH, cursorY + rowH)
                canvas.drawRect(rect, Paint().apply { color = if (idx % 2 == 0) white else rowAlt })
                canvas.drawRect(rect, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.5f })
                drawLayout(canvas, lay, marginH + 10f, cursorY + 4f)
                cursorY += rowH
            }
            cursorY += 8f
        }

        // Section C: Technicians and their saved snapshot signatures
        if (report.technicians.isNotEmpty()) {
            drawSecHeader(s.participatingTechniciansTitle)
            drawTechSignatureTable(
                canvasRef = { canvas },
                startNextPage = ::startNextPage,
                getCursorY = { cursorY },
                setCursorY = { cursorY = it },
                technicians = report.technicians,
                language = language,
                isRtl = isRtl,
                baseTypeface = baseTypeface,
                boldTypeface = boldTypeface
            )
        }

        // Section D: Bilingual Acknowledgment Statements
        ensureSpace(78f)
        drawSecHeader("${s.acknowledgmentTitle} / Acknowledgment")
        val ackBoxAr = buildLayout(s.acknowledgmentTextAr, (contentWidth - 18f).toInt(), TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.8f; typeface = baseTypeface }, isRtl = true)
        val ackBoxEn = buildLayout(s.acknowledgmentTextEn, (contentWidth - 18f).toInt(), TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.4f; typeface = baseTypeface }, isRtl = false)
        val ackH = ackBoxAr.height + ackBoxEn.height + 18f
        ensureSpace(ackH + 6f)
        val ackRect = RectF(marginH, cursorY, pageWidth - marginH, cursorY + ackH)
        canvas.drawRoundRect(ackRect, 4f, 4f, Paint().apply { color = rowAlt })
        canvas.drawRoundRect(ackRect, 4f, 4f, Paint().apply { color = navyAccent; style = Paint.Style.STROKE; strokeWidth = 0.8f })
        drawLayout(canvas, ackBoxAr, marginH + 9f, cursorY + 6f)
        drawLayout(canvas, ackBoxEn, marginH + 9f, cursorY + 11f + ackBoxAr.height)
        cursorY += ackH + 10f

        // Section E: Driver Information & Signature
        ensureSpace(100f)
        drawSecHeader(s.driverSectionTitle)
        val dBoxW = (contentWidth - 10f) / 2f
        val dBoxH = 82f
        val infoX = if (isRtl) marginH + dBoxW + 10f else marginH
        val sigX = if (isRtl) marginH else marginH + dBoxW + 10f

        val infoRect = RectF(infoX, cursorY, infoX + dBoxW, cursorY + dBoxH)
        canvas.drawRoundRect(infoRect, 4f, 4f, Paint().apply { color = white })
        canvas.drawRoundRect(infoRect, 4f, 4f, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.8f })
        drawSingleLine(canvas, s.driverFullNameLabel, infoX + 10f, cursorY + 10f, dBoxW - 20f, labelPaint, isRtl)
        drawSingleLine(canvas, card.driverName.ifBlank { "—" }, infoX + 10f, cursorY + 23f, dBoxW - 20f, TextPaint(valPaint).apply { typeface = boldTypeface; textSize = 10f }, isRtl)
        drawSingleLine(canvas, s.driverMobileLabel, infoX + 10f, cursorY + 46f, dBoxW - 20f, labelPaint, isRtl)
        drawSingleLine(canvas, card.driverMobile.ifBlank { "—" }, infoX + 10f, cursorY + 59f, dBoxW - 20f, TextPaint(valPaint).apply { typeface = boldTypeface; textSize = 10f }, isRtl)

        val drvSigBmp = card.driverSignaturePath?.let { mediaStorage.loadScaledBitmap(it, 340, 110) }
        drawSignatureCard(canvas, sigX, cursorY, dBoxW, dBoxH, s.driverSignatureLabel, card.driverName, drvSigBmp, s.unsignedBadge, isRtl, baseTypeface, boldTypeface)
        drvSigBmp?.recycle()

        drawCorporateFooter(canvas, companyInfo, pageNumber, "MC-${report.reportNumber}", baseTypeface, boldTypeface)
        document.finishPage(page)
        logoBmp?.recycle()

        val safeName = report.reportNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(mediaStorage.exportsDir, "AlShaie_MaintenanceCard_${safeName}.pdf")
        FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
        document.close()
        outFile
    }

    private fun drawTechSignatureTable(
        canvasRef: () -> Canvas,
        startNextPage: () -> Unit,
        getCursorY: () -> Float,
        setCursorY: (Float) -> Unit,
        technicians: List<com.example.data.TechnicianItem>,
        language: AppLanguage,
        isRtl: Boolean,
        baseTypeface: Typeface,
        boldTypeface: Typeface
    ) {
        val s = stringsFor(language)
        val weights = listOf(1.6f, 1.5f, 1.9f)
        val totalWeight = weights.sum()
        val colWidths = weights.map { contentWidth * (it / totalWeight) }
        val headers = listOf(s.technicianNameLabel, s.jobTitleLabel, s.technicianSignatureLabel)
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = white; textSize = 8f; typeface = boldTypeface }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.5f; typeface = baseTypeface }

        fun drawHeader() {
            val c = canvasRef()
            val y = getCursorY()
            val h = 20f
            c.drawRect(marginH, y, pageWidth - marginH, y + h, Paint().apply { color = navyColor })
            var cx = marginH
            val ordered = if (isRtl) headers.indices.reversed() else headers.indices.toList()
            ordered.forEach { idx ->
                val w = colWidths[idx]
                val lay = buildLayout(headers[idx], (w - 8f).toInt().coerceAtLeast(16), headerPaint, isRtl)
                drawLayout(c, lay, cx + 4f, y + (h - lay.height) / 2f)
                cx += w
            }
            setCursorY(y + h)
        }

        if (getCursorY() + 64f > contentBottomLimit) startNextPage()
        drawHeader()

        technicians.forEachIndexed { idx, tech ->
            val sigBmp = tech.signaturePath?.let { mediaStorage.loadScaledBitmap(it, 280, 96) }
            val rowH = if (sigBmp != null) 46f else 26f
            if (getCursorY() + rowH > contentBottomLimit) {
                startNextPage()
                drawHeader()
            }
            val c = canvasRef()
            val y = getCursorY()
            c.drawRect(marginH, y, pageWidth - marginH, y + rowH, Paint().apply { color = if (idx % 2 == 0) white else rowAlt })
            c.drawRect(marginH, y, pageWidth - marginH, y + rowH, Paint().apply { color = cardBorder; style = Paint.Style.STROKE; strokeWidth = 0.5f })
            val ordered = if (isRtl) listOf(2, 1, 0) else listOf(0, 1, 2)
            var cx = marginH
            ordered.forEach { colIdx ->
                val w = colWidths[colIdx]
                when (colIdx) {
                    0 -> {
                        val lay = buildLayout(tech.displayName(language).ifBlank { "—" }, (w - 8f).toInt().coerceAtLeast(16), cellPaint, isRtl)
                        drawLayout(c, lay, cx + 4f, y + (rowH - lay.height) / 2f)
                    }
                    1 -> {
                        val lay = buildLayout(tech.displayJobTitle(language).ifBlank { "—" }, (w - 8f).toInt().coerceAtLeast(16), cellPaint, isRtl)
                        drawLayout(c, lay, cx + 4f, y + (rowH - lay.height) / 2f)
                    }
                    2 -> {
                        if (sigBmp != null) {
                            val pad = 4f
                            val ratio = minOf((w - pad * 2) / sigBmp.width, (rowH - pad * 2) / sigBmp.height)
                            val dw = sigBmp.width * ratio
                            val dh = sigBmp.height * ratio
                            val dst = RectF(cx + (w - dw) / 2f, y + (rowH - dh) / 2f, cx + (w + dw) / 2f, y + (rowH + dh) / 2f)
                            c.drawBitmap(sigBmp, null, dst, null)
                        } else {
                            val lay = buildLayout(s.unsignedBadge, (w - 8f).toInt().coerceAtLeast(16), TextPaint(cellPaint).apply { color = textMuted; textSize = 7.5f }, isRtl, Layout.Alignment.ALIGN_CENTER)
                            drawLayout(c, lay, cx + 4f, y + (rowH - lay.height) / 2f)
                        }
                    }
                }
                cx += w
            }
            sigBmp?.recycle()
            setCursorY(y + rowH)
        }
        setCursorY(getCursorY() + 8f)
    }

    private fun drawSignatureCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        title: String,
        personName: String,
        sigBitmap: Bitmap?,
        unsignedLabel: String,
        isRtl: Boolean,
        baseTypeface: Typeface,
        boldTypeface: Typeface
    ) {
        val box = RectF(x, y, x + width, y + height)
        canvas.drawRoundRect(box, 4f, 4f, Paint().apply { color = white })
        canvas.drawRoundRect(box, 4f, 4f, Paint().apply { color = navyAccent; style = Paint.Style.STROKE; strokeWidth = 0.8f })
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = navyColor; textSize = 7.8f; typeface = boldTypeface }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.4f; typeface = baseTypeface }
        drawSingleLine(canvas, title, x + 8f, y + 4f, width - 16f, titlePaint, isRtl)
        drawSingleLine(canvas, personName.ifBlank { "—" }, x + 8f, y + 16f, width - 16f, namePaint, isRtl)
        if (sigBitmap != null) {
            val topArea = y + 30f
            val availH = height - 35f
            val ratio = minOf((width - 20f) / sigBitmap.width, availH / sigBitmap.height)
            val dw = sigBitmap.width * ratio
            val dh = sigBitmap.height * ratio
            val dst = RectF(x + (width - dw) / 2f, topArea + (availH - dh) / 2f, x + (width + dw) / 2f, topArea + (availH - dh) / 2f + dh)
            canvas.drawBitmap(sigBitmap, null, dst, null)
        } else {
            val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = 7.6f; typeface = baseTypeface }
            drawSingleLine(canvas, unsignedLabel, x + 8f, y + 48f, width - 16f, emptyPaint, isRtl, Layout.Alignment.ALIGN_CENTER)
        }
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

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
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
        drawLayout(canvas, lay, x, y)
    }
}
