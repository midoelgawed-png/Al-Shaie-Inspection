package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InspectionReport
import com.example.data.MaintenanceCardEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.IndustrialSectionCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LocalFileImage
import com.example.ui.components.SignaturePadDialog
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceCardScreen(
    report: InspectionReport,
    existingCard: MaintenanceCardEntity?,
    viewModel: AppViewModel,
    onPreviewPdf: (MaintenanceCardEntity) -> Unit,
    onSavePdfDirect: (MaintenanceCardEntity) -> Unit,
    onPrintDirect: (MaintenanceCardEntity) -> Unit,
    onShareDirect: (MaintenanceCardEntity) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    BackHandler { onBack() }

    var driverName by remember(existingCard?.id, report.id) { mutableStateOf(existingCard?.driverName ?: "") }
    var driverMobile by remember(existingCard?.id, report.id) { mutableStateOf(existingCard?.driverMobile ?: "") }
    var driverSigPath by remember(existingCard?.id, report.id) { mutableStateOf(existingCard?.driverSignaturePath) }
    var showDriverSigPad by remember { mutableStateOf(false) }

    val completedWorks = remember(report) { report.completedRepairWorkDescriptions() }

    fun currentCardEntity(): MaintenanceCardEntity = MaintenanceCardEntity(
        id = existingCard?.id ?: 0L,
        reportId = report.id,
        driverName = driverName.trim(),
        driverMobile = driverMobile.trim(),
        driverSignaturePath = driverSigPath
    )

    fun saveCardAndThen(afterSave: ((MaintenanceCardEntity) -> Unit)? = null) {
        if (afterSave == null && (driverName.isBlank() || driverMobile.isBlank())) {
            viewModel.showMessage(s.driverFieldsRequiredMsg)
            return
        }
        val entity = currentCardEntity()
        scope.launch {
            val savedId = viewModel.saveMaintenanceCard(entity, showToast = afterSave == null)
            afterSave?.invoke(entity.copy(id = if (entity.id != 0L) entity.id else savedId))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(s.maintenanceCardTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(report.reportNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("mc_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section A: Vehicle Details (Auto-populated from report)
            item {
                IndustrialSectionCard(title = s.section1Title, icon = Icons.Outlined.DirectionsCar) {
                    KeyValueRow(s.vehicleMake, report.displayMake(lang))
                    KeyValueRow(s.vehicleModel, report.vehicleModel)
                    KeyValueRow(s.manufacturingYear, report.vehicleYear)
                    KeyValueRow(s.plateNumber, report.plateNumber)
                    KeyValueRow(s.vinNumber, report.vin)
                    KeyValueRow(s.odometerReading, if (report.odometerReading.isNotBlank()) "${report.odometerReading} ${s.kmUnit}" else "")
                    KeyValueRow(s.customerLabel, report.displayCustomer(lang))
                    KeyValueRow(s.reportNumberLabel, report.reportNumber)
                    KeyValueRow(s.maintenanceDateLabel, report.dateOfRepair)
                }
            }

            // Section B: Completed Maintenance Work ONLY
            item {
                IndustrialSectionCard(title = s.completedWorkOnlyTitle, icon = Icons.Outlined.CheckCircle) {
                    if (completedWorks.isEmpty()) {
                        Text(s.noCompletedWorkMsg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        completedWorks.forEachIndexed { idx, work ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SuccessGreenBg.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${idx + 1}.  $work",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Section C: Participating Technicians & Snapshot Signatures
            if (report.technicians.isNotEmpty()) {
                item {
                    IndustrialSectionCard(title = s.participatingTechniciansTitle, icon = Icons.Outlined.Groups) {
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
                                                .height(68.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .padding(6.dp)
                                        ) {
                                            LocalFileImage(
                                                path = tSig,
                                                mediaStorage = viewModel.mediaStorage,
                                                contentDescription = s.technicianSignatureLabel,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section D: Bilingual Acknowledgment Statement
            item {
                IndustrialSectionCard(title = s.acknowledgmentTitle, icon = Icons.Outlined.AssignmentTurnedIn) {
                    Text(s.acknowledgmentTextAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(s.acknowledgmentTextEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Section E: Driver Information & Signature
            item {
                IndustrialSectionCard(title = s.driverSectionTitle, icon = Icons.Outlined.Person) {
                    OutlinedTextField(
                        value = driverName,
                        onValueChange = { driverName = it },
                        label = { Text("${s.driverFullNameLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mc_driver_name_input")
                    )
                    OutlinedTextField(
                        value = driverMobile,
                        onValueChange = { driverMobile = it },
                        label = { Text("${s.driverMobileLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mc_driver_mobile_input")
                    )

                    Text(s.driverSignatureLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val dSig = driverSigPath
                    if (!dSig.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            LocalFileImage(
                                path = dSig,
                                mediaStorage = viewModel.mediaStorage,
                                contentDescription = s.driverSignatureLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showDriverSigPad = true },
                            modifier = Modifier.weight(1f).testTag("mc_driver_sign_btn")
                        ) {
                            Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (dSig.isNullOrBlank()) s.addSignatureBtn else s.updateSignatureBtn)
                        }
                        if (!dSig.isNullOrBlank()) {
                            TextButton(onClick = { driverSigPath = null }) {
                                Text(s.clear, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Button(
                        onClick = { saveCardAndThen(null) },
                        modifier = Modifier.fillMaxWidth().testTag("mc_save_driver_btn")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.saveDriverInfoBtn)
                    }
                }
            }

            // Section F: Maintenance Card Actions (Preview, Save PDF, Print, Share)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { saveCardAndThen(onPreviewPdf) },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("mc_preview_pdf_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.previewMaintenanceCardBtn, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { saveCardAndThen(onSavePdfDirect) },
                            modifier = Modifier.weight(1f).testTag("mc_save_pdf_btn")
                        ) {
                            Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.savePdfBtn, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { saveCardAndThen(onPrintDirect) },
                            modifier = Modifier.weight(1f).testTag("mc_print_btn")
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.printPdfBtn, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { saveCardAndThen(onShareDirect) },
                            modifier = Modifier.weight(1f).testTag("mc_share_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.shareBtn, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showDriverSigPad) {
        SignaturePadDialog(
            onSave = { bmp ->
                showDriverSigPad = false
                scope.launch {
                    val savedPath = viewModel.saveSignature(bmp)
                    bmp.recycle()
                    if (savedPath != null) driverSigPath = savedPath
                }
            },
            onDismiss = { showDriverSigPad = false }
        )
    }
}
