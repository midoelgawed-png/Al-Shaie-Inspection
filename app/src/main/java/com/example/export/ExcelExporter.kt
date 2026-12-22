package com.example.export

import com.example.data.AppLanguage
import com.example.data.InspectionReport
import com.example.data.MediaStorageManager
import com.example.i18n.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExcelExporter(private val mediaStorage: MediaStorageManager) {

    private data class Cell(val value: String, val styleId: Int = 0)
    private data class Row(val cells: List<Cell>, val height: Double? = null)
    private data class Merge(val startCol: Int, val startRow: Int, val endCol: Int, val endRow: Int)

    private val STYLE_NORMAL = 0
    private val STYLE_BANNER = 1
    private val STYLE_SECTION = 2
    private val STYLE_LABEL = 3
    private val STYLE_TABLE_HEADER = 4
    private val STYLE_BODY_ALT = 5

    suspend fun exportSingleReport(
        report: InspectionReport,
        language: AppLanguage
    ): File = withContext(Dispatchers.IO) {
        val s = stringsFor(language)
        val rows = mutableListOf<Row>()
        val merges = mutableListOf<Merge>()

        fun addBanner(text: String) {
            val rIdx = rows.size + 1
            rows.add(Row(listOf(Cell(text, STYLE_BANNER), Cell("", STYLE_BANNER), Cell("", STYLE_BANNER), Cell("", STYLE_BANNER)), height = 34.0))
            merges.add(Merge(0, rIdx, 3, rIdx))
        }

        fun addSection(title: String) {
            val rIdx = rows.size + 1
            rows.add(Row(listOf(Cell(title, STYLE_SECTION), Cell("", STYLE_SECTION), Cell("", STYLE_SECTION), Cell("", STYLE_SECTION)), height = 24.0))
            merges.add(Merge(0, rIdx, 3, rIdx))
        }

        fun addFieldRow(k1: String, v1: String, k2: String = "", v2: String = "") {
            if (k2.isEmpty()) {
                val rIdx = rows.size + 1
                rows.add(Row(listOf(Cell(k1, STYLE_LABEL), Cell(v1.ifBlank { "—" }, STYLE_NORMAL), Cell("", STYLE_NORMAL), Cell("", STYLE_NORMAL))))
                merges.add(Merge(1, rIdx, 3, rIdx))
            } else {
                rows.add(Row(listOf(Cell(k1, STYLE_LABEL), Cell(v1.ifBlank { "—" }, STYLE_NORMAL), Cell(k2, STYLE_LABEL), Cell(v2.ifBlank { "—" }, STYLE_NORMAL))))
            }
        }

        fun addBlank() = rows.add(Row(emptyList(), height = 8.0))

        val issueDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        addBanner(s.companyFullBanner)
        addFieldRow(s.reportNumberLabel, report.reportNumber, s.issuedDateLabel, issueDate)
        addBlank()

        // Section 1: Vehicle + Customer + Vehicle Type
        addSection(s.section1Title)
        addFieldRow(s.customerLabel, report.displayCustomer(language), s.vehicleTypeLabel, report.displayVehicleType(language))
        addFieldRow(s.vehicleMake, report.displayMake(language), s.vehicleModel, report.vehicleModel)
        addFieldRow(s.manufacturingYear, report.vehicleYear, s.plateNumber, report.plateNumber)
        addFieldRow(s.vinNumber, report.vin, s.odometerReading, if (report.odometerReading.isNotBlank()) "${report.odometerReading} ${s.kmUnit}" else "")
        addFieldRow(s.dateOfRepair, report.dateOfRepair, s.workOrderNumber, report.workOrderNumber)
        addFieldRow(s.quotationNumber, report.quotationNumber)
        addBlank()

        // Section 2
        addSection(s.section2Title)
        addFieldRow(s.customerComplaint, report.customerComplaint)
        addFieldRow(s.initialSymptoms, report.initialSymptoms)
        addFieldRow(s.vehicleConditionOnArrival, report.vehicleConditionOnArrival)
        addBlank()

        // Section 3
        addSection(s.section3Title)
        if (report.faultCodes.isNotEmpty()) {
            val rIdx = rows.size + 1
            rows.add(Row(listOf(Cell(s.faultCodeLabel, STYLE_TABLE_HEADER), Cell(s.faultDescLabel, STYLE_TABLE_HEADER), Cell("", STYLE_TABLE_HEADER), Cell("", STYLE_TABLE_HEADER))))
            merges.add(Merge(1, rIdx, 3, rIdx))
            report.faultCodes.forEachIndexed { i, fc ->
                val st = if (i % 2 == 0) STYLE_NORMAL else STYLE_BODY_ALT
                val rr = rows.size + 1
                rows.add(Row(listOf(Cell(fc.code, st), Cell(fc.description, st), Cell("", st), Cell("", st))))
                merges.add(Merge(1, rr, 3, rr))
            }
        }
        if (report.diagnosticProcedures.isNotEmpty()) {
            val rIdx = rows.size + 1
            rows.add(Row(listOf(Cell(s.procedureStepLabel, STYLE_TABLE_HEADER), Cell("", STYLE_TABLE_HEADER), Cell(s.procedureResultLabel, STYLE_TABLE_HEADER), Cell("", STYLE_TABLE_HEADER))))
            merges.add(Merge(0, rIdx, 1, rIdx))
            merges.add(Merge(2, rIdx, 3, rIdx))
            report.diagnosticProcedures.forEachIndexed { i, dp ->
                val st = if (i % 2 == 0) STYLE_NORMAL else STYLE_BODY_ALT
                val rr = rows.size + 1
                rows.add(Row(listOf(Cell(dp.step, st), Cell("", st), Cell(dp.result, st), Cell("", st))))
                merges.add(Merge(0, rr, 1, rr))
                merges.add(Merge(2, rr, 3, rr))
            }
        }
        addFieldRow(s.actualTestResults, report.actualTestResults)
        addFieldRow(s.measurements, report.measurements)
        addFieldRow(s.confirmedRootCause, report.confirmedRootCause)
        addBlank()

        // Section 4
        addSection(s.section4Title)
        if (report.repairWorks.isNotEmpty()) {
            addFieldRow(s.repairWorkTitle, report.repairWorks.mapIndexed { idx, w -> "${idx + 1}. $w" }.joinToString("\n"))
        }
        if (report.partsReplaced.isNotEmpty()) {
            val rIdx = rows.size + 1
            rows.add(Row(listOf(Cell(s.partNameLabel, STYLE_TABLE_HEADER), Cell("", STYLE_TABLE_HEADER), Cell(s.partNumberLabel, STYLE_TABLE_HEADER), Cell(s.quantityLabel, STYLE_TABLE_HEADER))))
            merges.add(Merge(0, rIdx, 1, rIdx))
            report.partsReplaced.forEachIndexed { i, part ->
                val st = if (i % 2 == 0) STYLE_NORMAL else STYLE_BODY_ALT
                val rr = rows.size + 1
                rows.add(Row(listOf(Cell(part.name, st), Cell("", st), Cell(part.partNumber, st), Cell(part.quantity, st))))
                merges.add(Merge(0, rr, 1, rr))
            }
        }
        addFieldRow(s.additionalTechnicalNotes, report.additionalTechnicalNotes)
        addBlank()

        // Section 5
        addSection(s.section5Title)
        addFieldRow(s.finalInspectionResults, report.finalInspectionResults)
        addFieldRow(s.operationalTest, report.operationalTest)
        addFieldRow(s.roadTestResults, report.roadTestResults)
        addFieldRow(s.faultResolvedQuestion, s.resolvedLabel(report.faultResolvedStatus))
        addBlank()

        // Section 6
        addSection(s.section6Title)
        addFieldRow(s.technicalRecommendations, report.technicalRecommendations)
        addFieldRow(s.similarFaultRecommendations, report.similarFaultRecommendations)
        addBlank()

        // Section 7: Technicians, Job Titles & Signatures + Supervisor
        addSection("7. ${s.participatingTechniciansTitle}")
        if (report.technicians.isNotEmpty()) {
            val rIdx = rows.size + 1
            rows.add(Row(listOf(Cell(s.technicianNameLabel, STYLE_TABLE_HEADER), Cell(s.jobTitleLabel, STYLE_TABLE_HEADER), Cell("", STYLE_TABLE_HEADER), Cell(s.technicianSignatureLabel, STYLE_TABLE_HEADER))))
            merges.add(Merge(1, rIdx, 2, rIdx))
            report.technicians.forEachIndexed { i, t ->
                val st = if (i % 2 == 0) STYLE_NORMAL else STYLE_BODY_ALT
                val rr = rows.size + 1
                val sigStatus = if (!t.signaturePath.isNullOrBlank()) s.signedBadge else s.unsignedBadge
                rows.add(Row(listOf(Cell(t.displayName(language), st), Cell(t.displayJobTitle(language), st), Cell("", st), Cell(sigStatus, st))))
                merges.add(Merge(1, rr, 2, rr))
            }
        }
        addFieldRow(s.preparedByLabel, report.preparedBy, s.technicalSupervisorLabel, report.technicalSupervisor)
        addFieldRow(
            s.supervisorSignatureLabel,
            if (!report.effectiveSupervisorSignature().isNullOrBlank()) s.signedBadge else s.unsignedBadge,
            s.sectionPhotosTitle,
            report.photos.size.toString()
        )

        val safeName = report.reportNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(mediaStorage.exportsDir, "AlShaie_Report_${safeName}.xlsx")
        writeWorkbook(
            outFile = outFile,
            sheetName = if (s.isRtl) "تقرير الفحص" else "Inspection Report",
            isRtl = s.isRtl,
            colWidths = listOf(26.0, 32.0, 24.0, 26.0),
            rows = rows,
            merges = merges
        )
        outFile
    }

    suspend fun exportMultipleReports(
        reports: List<InspectionReport>,
        language: AppLanguage
    ): File = withContext(Dispatchers.IO) {
        val s = stringsFor(language)
        val rows = mutableListOf<Row>()
        val merges = mutableListOf<Merge>()

        val colCount = 15
        rows.add(
            Row(
                listOf(Cell(s.companyFullBanner, STYLE_BANNER)) + List(colCount - 1) { Cell("", STYLE_BANNER) },
                height = 34.0
            )
        )
        merges.add(Merge(0, 1, colCount - 1, 1))

        val headers = listOf(
            s.reportNumberLabel,
            s.dateOfRepair,
            s.customerLabel,
            s.vehicleTypeLabel,
            s.vehicleMake,
            s.vehicleModel,
            s.manufacturingYear,
            s.plateNumber,
            s.vinNumber,
            s.odometerReading,
            s.workOrderNumber,
            s.customerComplaint,
            s.confirmedRootCause,
            s.faultResolvedQuestion,
            s.participatingTechniciansTitle
        )
        rows.add(Row(headers.map { Cell(it, STYLE_TABLE_HEADER) }, height = 24.0))

        reports.forEachIndexed { idx, r ->
            val st = if (idx % 2 == 0) STYLE_NORMAL else STYLE_BODY_ALT
            val techList = r.technicians.joinToString(", ") { t ->
                val title = t.displayJobTitle(language)
                if (title.isNotBlank()) "${t.displayName(language)} ($title)" else t.displayName(language)
            }.ifBlank { r.preparedBy }
            rows.add(
                Row(
                    listOf(
                        Cell(r.reportNumber, st),
                        Cell(r.dateOfRepair, st),
                        Cell(r.displayCustomer(language), st),
                        Cell(r.displayVehicleType(language), st),
                        Cell(r.displayMake(language), st),
                        Cell(r.vehicleModel, st),
                        Cell(r.vehicleYear, st),
                        Cell(r.plateNumber, st),
                        Cell(r.vin, st),
                        Cell(r.odometerReading, st),
                        Cell(r.workOrderNumber, st),
                        Cell(r.customerComplaint, st),
                        Cell(r.confirmedRootCause, st),
                        Cell(s.resolvedLabel(r.faultResolvedStatus), st),
                        Cell(techList, st)
                    )
                )
            )
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val outFile = File(mediaStorage.exportsDir, "AlShaie_Reports_${stamp}.xlsx")
        writeWorkbook(
            outFile = outFile,
            sheetName = if (s.isRtl) "سجل التقارير" else "Reports History",
            isRtl = s.isRtl,
            colWidths = listOf(18.0, 14.0, 24.0, 18.0, 20.0, 16.0, 10.0, 16.0, 22.0, 14.0, 16.0, 30.0, 30.0, 14.0, 34.0),
            rows = rows,
            merges = merges
        )
        outFile
    }

    private fun writeWorkbook(
        outFile: File,
        sheetName: String,
        isRtl: Boolean,
        colWidths: List<Double>,
        rows: List<Row>,
        merges: List<Merge>
    ) {
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putEntry(zos, "[Content_Types].xml", contentTypesXml())
            putEntry(zos, "_rels/.rels", rootRelsXml())
            putEntry(zos, "xl/workbook.xml", workbookXml(sheetName))
            putEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            putEntry(zos, "xl/styles.xml", stylesXml(isRtl))
            putEntry(zos, "xl/worksheets/sheet1.xml", sheetXml(isRtl, colWidths, rows, merges))
        }
    }

    private fun putEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun colRef(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            n--
            sb.append(('A' + (n % 26)))
            n /= 26
        }
        return sb.reverse().toString()
    }

    private fun xmlEsc(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
            .filter { it == '\n' || it == '\r' || it == '\t' || it.code >= 0x20 }

    private fun sheetXml(isRtl: Boolean, colWidths: List<Double>, rows: List<Row>, merges: List<Merge>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"${if (isRtl) """ rightToLeft="1"""" else ""}/></sheetViews>""")
        sb.append("<cols>")
        colWidths.forEachIndexed { idx, w ->
            sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols><sheetData>")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            val hAttr = if (row.height != null) """ ht="${row.height}" customHeight="1"""" else ""
            sb.append("""<row r="$rNum"$hAttr>""")
            row.cells.forEachIndexed { cIdx, cell ->
                val ref = "${colRef(cIdx)}$rNum"
                sb.append("""<c r="$ref" t="inlineStr" s="${cell.styleId}"><is><t xml:space="preserve">${xmlEsc(cell.value)}</t></is></c>""")
            }
            sb.append("</row>")
        }
        sb.append("</sheetData>")
        if (merges.isNotEmpty()) {
            sb.append("""<mergeCells count="${merges.size}">""")
            merges.forEach { m ->
                sb.append("""<mergeCell ref="${colRef(m.startCol)}${m.startRow}:${colRef(m.endCol)}${m.endRow}"/>""")
            }
            sb.append("</mergeCells>")
        }
        sb.append("""<pageMargins left="0.4" right="0.4" top="0.5" bottom="0.5" header="0.3" footer="0.3"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun stylesXml(isRtl: Boolean): String {
        val alignHoriz = if (isRtl) "right" else "left"
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="10"/><color rgb="FF0F172A"/><name val="Arial"/></font>
    <font><b/><sz val="14"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>
    <font><b/><sz val="11"/><color rgb="FF0B1F3A"/><name val="Arial"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>
  </fonts>
  <fills count="6">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0B1F3A"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE0F2FE"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1D6FB8"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="6">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1"><alignment horizontal="$alignHoriz" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="$alignHoriz" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="$alignHoriz" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="5" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="4" borderId="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="$alignHoriz" vertical="center" wrapText="1"/></xf>
  </cellXfs>
</styleSheet>"""
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(sheetName: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${xmlEsc(sheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
}
