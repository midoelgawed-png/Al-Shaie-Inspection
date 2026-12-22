package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.InspectionReport
import com.example.data.MediaStorageManager
import com.example.data.PhotoAttachment
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.IndustrialSectionCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LocalFileImage
import com.example.ui.components.ResolvedStatusBadge
import com.example.ui.theme.Navy900
import com.example.ui.theme.SkyAccent400
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    report: InspectionReport,
    mediaStorage: MediaStorageManager,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: (includePhotos: Boolean) -> Unit,
    onExportExcel: () -> Unit,
    onOpenMaintenanceCard: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var includePhotos by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<PhotoAttachment?>(null) }

    val makeDisplay = report.displayMake(lang)
    val customerDisplay = report.displayCustomer(lang)
    val typeDisplay = report.displayVehicleType(lang)

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(s.reportDetailsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(report.reportNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("detail_edit_button")) {
                        Icon(Icons.Outlined.Edit, contentDescription = s.edit)
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.testTag("detail_duplicate_button")) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = s.duplicate)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("detail_delete_button")) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Navy900),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(report.reportNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SkyAccent400)
                            ResolvedStatusBadge(status = report.faultResolvedStatus)
                        }
                        Text("$makeDisplay ${report.vehicleModel} ${report.vehicleYear}".trim(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                        if (customerDisplay.isNotBlank()) {
                            Text("${s.customerLabel}: $customerDisplay", style = MaterialTheme.typography.bodyMedium, color = SkyAccent400)
                        }
                        Text(
                            text = "${s.plateNumber}: ${report.plateNumber.ifBlank { "—" }}${if (typeDisplay.isNotBlank()) " • $typeDisplay" else ""} • ${report.dateOfRepair}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            // Export Controls
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (report.photos.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(s.includePhotosInPdf, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(checked = includePhotos, onCheckedChange = { includePhotos = it })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onExportPdf(includePhotos) },
                                modifier = Modifier.weight(1f).testTag("export_pdf_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.exportPdfBtn)
                            }
                            Button(
                                onClick = onExportExcel,
                                modifier = Modifier.weight(1f).testTag("export_excel_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                            ) {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.exportExcelBtn)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenMaintenanceCard,
                            modifier = Modifier.fillMaxWidth().testTag("open_maintenance_card_button")
                        ) {
                            Icon(Icons.Outlined.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.maintenanceCardBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Section 1
            item {
                IndustrialSectionCard(title = s.section1Title, icon = Icons.Outlined.DirectionsCar) {
                    KeyValueRow(s.customerLabel, customerDisplay)
                    KeyValueRow(s.vehicleTypeLabel, typeDisplay)
                    KeyValueRow(s.vehicleMake, makeDisplay)
                    KeyValueRow(s.vehicleModel, report.vehicleModel)
                    KeyValueRow(s.manufacturingYear, report.vehicleYear)
                    KeyValueRow(s.plateNumber, report.plateNumber)
                    KeyValueRow(s.vinNumber, report.vin)
                    KeyValueRow(s.odometerReading, if (report.odometerReading.isNotBlank()) "${report.odometerReading} ${s.kmUnit}" else "")
                    KeyValueRow(s.dateOfRepair, report.dateOfRepair)
                    KeyValueRow(s.workOrderNumber, report.workOrderNumber)
                    KeyValueRow(s.quotationNumber, report.quotationNumber)
                }
            }

            // Section 2
            if (report.customerComplaint.isNotBlank() || report.initialSymptoms.isNotBlank() || report.vehicleConditionOnArrival.isNotBlank()) {
                item {
                    IndustrialSectionCard(title = s.section2Title, icon = Icons.Outlined.ReportProblem) {
                        DetailParagraph(s.customerComplaint, report.customerComplaint)
                        DetailParagraph(s.initialSymptoms, report.initialSymptoms)
                        DetailParagraph(s.vehicleConditionOnArrival, report.vehicleConditionOnArrival)
                    }
                }
            }

            // Section 3
            if (report.faultCodes.isNotEmpty() || report.diagnosticProcedures.isNotEmpty() ||
                report.actualTestResults.isNotBlank() || report.measurements.isNotBlank() || report.confirmedRootCause.isNotBlank()
            ) {
                item {
                    IndustrialSectionCard(title = s.section3Title, icon = Icons.Outlined.Troubleshoot) {
                        if (report.faultCodes.isNotEmpty()) {
                            Text(s.faultCodesTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            report.faultCodes.forEach { fc ->
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(fc.code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        if (fc.description.isNotBlank()) Text(fc.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        if (report.diagnosticProcedures.isNotEmpty()) {
                            Text(s.diagnosticProceduresTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            report.diagnosticProcedures.forEachIndexed { i, proc ->
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("${i + 1}. ${proc.step}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        if (proc.result.isNotBlank()) Text(proc.result, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        DetailParagraph(s.actualTestResults, report.actualTestResults)
                        DetailParagraph(s.measurements, report.measurements)
                        DetailParagraph(s.confirmedRootCause, report.confirmedRootCause)
                    }
                }
            }

            // Section 4
            if (report.repairWorkItems.isNotEmpty() || report.repairWorks.isNotEmpty() || report.partsReplaced.isNotEmpty() || report.additionalTechnicalNotes.isNotBlank()) {
                item {
                    IndustrialSectionCard(title = s.section4Title, icon = Icons.Outlined.Build) {
                        val displayRepairItems = report.repairWorkItems.takeIf { it.isNotEmpty() }
                            ?: report.repairWorks.map { com.example.data.RepairWorkItem(description = it, completed = true) }
                        if (displayRepairItems.isNotEmpty()) {
                            Text(s.repairWorkTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            displayRepairItems.filter { it.description.isNotBlank() }.forEachIndexed { i, w ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${i + 1}. ${w.description}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (w.completed) SuccessGreenBg else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = if (w.completed) s.repairCompletedLabel else s.repairPendingLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (w.completed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (report.partsReplaced.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(s.partsReplacedTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            report.partsReplaced.forEach { p ->
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                            if (p.partNumber.isNotBlank()) Text("${s.partNumberLabel}: ${p.partNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                            Text("×${p.quantity}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                        DetailParagraph(s.additionalTechnicalNotes, report.additionalTechnicalNotes)
                    }
                }
            }

            // Section 5
            item {
                IndustrialSectionCard(title = s.section5Title, icon = Icons.Outlined.CheckCircle) {
                    DetailParagraph(s.finalInspectionResults, report.finalInspectionResults)
                    DetailParagraph(s.operationalTest, report.operationalTest)
                    DetailParagraph(s.roadTestResults, report.roadTestResults)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.faultResolvedQuestion, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        ResolvedStatusBadge(status = report.faultResolvedStatus)
                    }
                }
            }

            // Section 6
            if (report.technicalRecommendations.isNotBlank() || report.similarFaultRecommendations.isNotBlank()) {
                item {
                    IndustrialSectionCard(title = s.section6Title, icon = Icons.Outlined.Lightbulb) {
                        DetailParagraph(s.technicalRecommendations, report.technicalRecommendations)
                        DetailParagraph(s.similarFaultRecommendations, report.similarFaultRecommendations)
                    }
                }
            }

            // Section 7: Participating Technicians & Individual Signatures + Supervisor Approval Signature
            item {
                IndustrialSectionCard(title = "7. ${s.participatingTechniciansTitle}", icon = Icons.Outlined.Groups) {
                    report.technicians.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(t.displayName(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(t.displayJobTitle(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Text(
                                        text = if (!t.signaturePath.isNullOrBlank()) s.signedBadge else s.unsignedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val tSig = t.signaturePath
                                if (!tSig.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(78.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                            .padding(6.dp)
                                    ) {
                                        LocalFileImage(
                                            path = tSig,
                                            mediaStorage = mediaStorage,
                                            contentDescription = s.technicianSignatureLabel,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    KeyValueRow(s.preparedByLabel, report.preparedBy)
                    val prepSig = report.preparedBySignaturePath
                    if (!prepSig.isNullOrBlank()) {
                        Text(s.preparerSignatureLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            LocalFileImage(
                                path = prepSig,
                                mediaStorage = mediaStorage,
                                contentDescription = s.preparerSignatureLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    KeyValueRow(s.technicalSupervisorLabel, report.technicalSupervisor)
                    val supSig = report.effectiveSupervisorSignature()
                    if (!supSig.isNullOrBlank()) {
                        Text(s.managerSignatureLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            LocalFileImage(
                                path = supSig,
                                mediaStorage = mediaStorage,
                                contentDescription = s.managerSignatureLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // Photos
            if (report.photos.isNotEmpty()) {
                item {
                    IndustrialSectionCard(title = s.sectionPhotosTitle, icon = Icons.Outlined.PhotoLibrary) {
                        report.photos.forEach { photo ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LocalFileImage(
                                    path = photo.filePath,
                                    mediaStorage = mediaStorage,
                                    contentDescription = photo.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp)).clickable { previewPhoto = photo }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Text(s.photoCategoryLabelFor(photo.category), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                    if (photo.caption.isNotBlank()) Text(photo.caption, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.edit)
                    }
                    OutlinedButton(onClick = onDuplicate, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.duplicate)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = s.deleteReportConfirmTitle,
            message = s.deleteReportConfirmMsg,
            confirmText = s.delete,
            cancelText = s.cancel,
            isDestructive = true,
            onConfirm = { showDeleteConfirm = false; onDelete() },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    val activePreview = previewPhoto
    if (activePreview != null) {
        Dialog(onDismissRequest = { previewPhoto = null }) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LocalFileImage(
                        path = activePreview.filePath,
                        mediaStorage = mediaStorage,
                        contentDescription = activePreview.caption,
                        contentScale = ContentScale.Fit,
                        maxDimension = 1400,
                        modifier = Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(10.dp))
                    )
                    if (activePreview.caption.isNotBlank()) Text(activePreview.caption, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { previewPhoto = null }, modifier = Modifier.align(Alignment.End)) { Text(s.close) }
                }
            }
        }
    }
}

@Composable
private fun DetailParagraph(label: String, text: String) {
    if (text.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
