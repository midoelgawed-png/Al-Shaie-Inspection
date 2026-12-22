package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DiagnosticProcedureItem
import com.example.data.FaultCodeItem
import com.example.data.MediaStorageManager
import com.example.data.PartItem
import com.example.data.PhotoAttachment
import com.example.data.PhotoCategory
import com.example.data.RepairWorkItem
import com.example.data.ReportPreparerEntity
import com.example.data.TechnicianItem
import com.example.data.WorkshopManagerEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.IndustrialSectionCard
import com.example.ui.components.LocalFileImage
import com.example.ui.components.MasterDropdownField
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg

@Composable
fun DiagnosticsFormSection(
    faultCodes: SnapshotStateList<FaultCodeItem>,
    procedures: SnapshotStateList<DiagnosticProcedureItem>,
    actualTestResults: String,
    onActualTestResultsChange: (String) -> Unit,
    measurements: String,
    onMeasurementsChange: (String) -> Unit,
    confirmedRootCause: String,
    onConfirmedRootCauseChange: (String) -> Unit
) {
    val s = LocalAppStrings.current

    IndustrialSectionCard(title = s.section3Title, icon = Icons.Outlined.Troubleshoot) {
        Text(text = s.faultCodesTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        faultCodes.forEachIndexed { idx, item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = item.code,
                            onValueChange = { faultCodes[idx] = item.copy(code = it.uppercase()) },
                            label = { Text(s.faultCodeLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { faultCodes.removeAt(idx) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedTextField(
                        value = item.description,
                        onValueChange = { faultCodes[idx] = item.copy(description = it) },
                        label = { Text(s.faultDescLabel) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        OutlinedButton(
            onClick = { faultCodes.add(FaultCodeItem()) },
            modifier = Modifier.fillMaxWidth().testTag("add_fault_code_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(s.addFaultCode)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(text = s.diagnosticProceduresTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        procedures.forEachIndexed { idx, item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = item.step,
                            onValueChange = { procedures[idx] = item.copy(step = it) },
                            label = { Text(s.procedureStepLabel) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { procedures.removeAt(idx) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedTextField(
                        value = item.result,
                        onValueChange = { procedures[idx] = item.copy(result = it) },
                        label = { Text(s.procedureResultLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        OutlinedButton(
            onClick = { procedures.add(DiagnosticProcedureItem()) },
            modifier = Modifier.fillMaxWidth().testTag("add_procedure_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(s.addProcedure)
        }

        OutlinedTextField(
            value = actualTestResults,
            onValueChange = onActualTestResultsChange,
            label = { Text(s.actualTestResults) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("input_test_results")
        )
        OutlinedTextField(
            value = measurements,
            onValueChange = onMeasurementsChange,
            label = { Text(s.measurements) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("input_measurements")
        )
        OutlinedTextField(
            value = confirmedRootCause,
            onValueChange = onConfirmedRootCauseChange,
            label = { Text(s.confirmedRootCause) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("input_root_cause")
        )
    }
}

@Composable
fun RepairsFormSection(
    repairWorkItems: SnapshotStateList<RepairWorkItem>,
    partsReplaced: SnapshotStateList<PartItem>,
    additionalNotes: String,
    onAdditionalNotesChange: (String) -> Unit
) {
    val s = LocalAppStrings.current

    IndustrialSectionCard(title = s.section4Title, icon = Icons.Outlined.Build) {
        Text(text = s.repairWorkTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        repairWorkItems.forEachIndexed { idx, work ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (work.completed) SuccessGreenBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (work.completed) SuccessGreen.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = work.description,
                            onValueChange = { repairWorkItems[idx] = work.copy(description = it) },
                            label = { Text("${s.repairWorkItemHint} #${idx + 1}") },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { repairWorkItems.removeAt(idx) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { repairWorkItems[idx] = work.copy(completed = !work.completed) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = work.completed,
                                onCheckedChange = { checked -> repairWorkItems[idx] = work.copy(completed = checked) },
                                modifier = Modifier.testTag("repair_completed_checkbox_$idx")
                            )
                            Text(
                                text = if (work.completed) s.repairCompletedLabel else s.repairPendingLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (work.completed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { repairWorkItems.add(RepairWorkItem(completed = true)) },
            modifier = Modifier.fillMaxWidth().testTag("add_repair_work_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(s.addRepairWork)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(text = s.partsReplacedTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        partsReplaced.forEachIndexed { idx, part ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = part.name,
                            onValueChange = { partsReplaced[idx] = part.copy(name = it) },
                            label = { Text(s.partNameLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { partsReplaced.removeAt(idx) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = part.partNumber,
                            onValueChange = { partsReplaced[idx] = part.copy(partNumber = it) },
                            label = { Text(s.partNumberLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(0.65f)
                        )
                        OutlinedTextField(
                            value = part.quantity,
                            onValueChange = { partsReplaced[idx] = part.copy(quantity = it) },
                            label = { Text(s.quantityLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(0.35f)
                        )
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { partsReplaced.add(PartItem()) },
            modifier = Modifier.fillMaxWidth().testTag("add_part_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(s.addPart)
        }

        OutlinedTextField(
            value = additionalNotes,
            onValueChange = onAdditionalNotesChange,
            label = { Text(s.additionalTechnicalNotes) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("input_additional_notes")
        )
    }
}

@Composable
fun TechniciansAndSignatureSection(
    technicians: SnapshotStateList<TechnicianItem>,
    reportPreparers: List<ReportPreparerEntity>,
    preparedBy: String,
    onPreparedByChange: (String) -> Unit,
    onSelectPreparer: (ReportPreparerEntity) -> Unit,
    preparedBySignaturePath: String?,
    onOpenPreparerSignaturePad: () -> Unit,
    onClearPreparerSignature: () -> Unit,
    workshopManagers: List<WorkshopManagerEntity>,
    supervisor: String,
    onSupervisorChange: (String) -> Unit,
    onSelectManager: (WorkshopManagerEntity) -> Unit,
    supervisorSignaturePath: String?,
    mediaStorage: MediaStorageManager,
    onOpenTechnicianPicker: () -> Unit,
    onSignTechnician: (String) -> Unit,
    onClearTechnicianSignature: (String) -> Unit,
    onOpenSupervisorSignaturePad: () -> Unit,
    onClearSupervisorSignature: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    IndustrialSectionCard(title = "7. ${s.participatingTechniciansTitle}", icon = Icons.Outlined.Groups) {
        // Multi-select from Master Data Technicians
        OutlinedButton(
            onClick = onOpenTechnicianPicker,
            modifier = Modifier.fillMaxWidth().testTag("open_technician_picker_button")
        ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.selectTechniciansBtn)
        }

        // Selected Participating Technicians — each with Job Title + Individual Signature Pad
        technicians.forEachIndexed { idx, tech ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (tech.masterTechnicianId != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tech.displayName(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tech.displayJobTitle(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!tech.signaturePath.isNullOrBlank()) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = SuccessGreenBg) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(13.dp))
                                            Text(s.signedBadge, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                        }
                                    }
                                }
                                IconButton(onClick = { technicians.removeAt(idx) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    } else {
                        // Custom manually added technician
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = tech.name.ifBlank { tech.displayName(lang) },
                                onValueChange = {
                                    technicians[idx] = tech.copy(name = it, nameAr = it, nameEn = it)
                                },
                                label = { Text(s.technicianNameLabel) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { technicians.removeAt(idx) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        OutlinedTextField(
                            value = tech.specialization.ifBlank { tech.displayJobTitle(lang) },
                            onValueChange = {
                                technicians[idx] = tech.copy(specialization = it, jobTitleAr = it, jobTitleEn = it)
                            },
                            label = { Text(s.jobTitleLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Individual Technician Signature Preview & Actions
                    val sigPath = tech.signaturePath
                    if (!sigPath.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        ) {
                            LocalFileImage(
                                path = sigPath,
                                mediaStorage = mediaStorage,
                                contentDescription = s.technicianSignatureLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().padding(6.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSignTechnician(tech.id) },
                            modifier = Modifier.weight(1f).testTag("sign_tech_button_${idx}")
                        ) {
                            Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (sigPath.isNullOrBlank()) s.technicianSignatureLabel else s.replaceSignatureBtn)
                        }
                        if (!sigPath.isNullOrBlank()) {
                            TextButton(onClick = { onClearTechnicianSignature(tech.id) }) {
                                Text(s.clear, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Optional manual technician addition
        TextButton(
            onClick = { technicians.add(TechnicianItem()) },
            modifier = Modifier.align(Alignment.End).testTag("add_custom_technician_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(s.addCustomTechnicianBtn)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Report Preparer selection + snapshot signature
        if (reportPreparers.isNotEmpty()) {
            MasterDropdownField(
                label = s.selectPreparerPlaceholder,
                selectedText = preparedBy,
                items = reportPreparers,
                itemLabel = { it.displayName(lang) },
                onItemSelected = onSelectPreparer,
                testTag = "report_preparer_dropdown"
            )
        }
        OutlinedTextField(
            value = preparedBy,
            onValueChange = onPreparedByChange,
            label = { Text(s.preparedByLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_prepared_by")
        )
        Text(
            text = s.preparerSignatureLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (!preparedBySignaturePath.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp))
            ) {
                LocalFileImage(
                    path = preparedBySignaturePath,
                    mediaStorage = mediaStorage,
                    contentDescription = s.preparerSignatureLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onOpenPreparerSignaturePad,
                modifier = Modifier.weight(1f).testTag("draw_preparer_signature_button")
            ) {
                Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (preparedBySignaturePath.isNullOrBlank()) s.drawSignatureBtn else s.replaceSignatureBtn)
            }
            if (!preparedBySignaturePath.isNullOrBlank()) {
                TextButton(onClick = onClearPreparerSignature) {
                    Text(s.delete, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Workshop Manager / Technical Supervisor selection + snapshot signature
        if (workshopManagers.isNotEmpty()) {
            MasterDropdownField(
                label = s.selectManagerPlaceholder,
                selectedText = supervisor,
                items = workshopManagers,
                itemLabel = { it.displayName(lang) },
                onItemSelected = onSelectManager,
                testTag = "report_manager_dropdown"
            )
        }
        OutlinedTextField(
            value = supervisor,
            onValueChange = onSupervisorChange,
            label = { Text(s.technicalSupervisorLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_supervisor")
        )

        Text(
            text = s.managerSignatureLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (!supervisorSignaturePath.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp))
            ) {
                LocalFileImage(
                    path = supervisorSignaturePath,
                    mediaStorage = mediaStorage,
                    contentDescription = s.managerSignatureLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onOpenSupervisorSignaturePad,
                modifier = Modifier.weight(1f).testTag("draw_supervisor_signature_button")
            ) {
                Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (supervisorSignaturePath.isNullOrBlank()) s.drawSignatureBtn else s.replaceSignatureBtn)
            }
            if (!supervisorSignaturePath.isNullOrBlank()) {
                TextButton(onClick = onClearSupervisorSignature) {
                    Text(s.delete, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun PhotosFormSection(
    photos: SnapshotStateList<PhotoAttachment>,
    mediaStorage: MediaStorageManager,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onReplacePhoto: (String) -> Unit,
    onPreviewPhoto: (PhotoAttachment) -> Unit
) {
    val s = LocalAppStrings.current

    IndustrialSectionCard(title = s.sectionPhotosTitle, icon = Icons.Outlined.AddAPhoto) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onTakePhoto,
                modifier = Modifier.weight(1f).testTag("take_photo_button")
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.takePhotoBtn)
            }
            OutlinedButton(
                onClick = onPickGallery,
                modifier = Modifier.weight(1f).testTag("pick_gallery_button")
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.chooseFromGalleryBtn)
            }
        }

        if (photos.isEmpty()) {
            Text(
                text = s.noPhotosAttached,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
                    .padding(16.dp)
            )
        } else {
            photos.forEachIndexed { idx, photo ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LocalFileImage(
                            path = photo.filePath,
                            mediaStorage = mediaStorage,
                            contentDescription = photo.caption.ifBlank { s.photoPreviewTitle },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPreviewPhoto(photo) }
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PhotoCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = photo.category == cat,
                                    onClick = { photos[idx] = photo.copy(category = cat) },
                                    label = { Text(s.photoCategoryLabelFor(cat), maxLines = 1) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = photo.caption,
                            onValueChange = { photos[idx] = photo.copy(caption = it) },
                            label = { Text(s.photoCaptionLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onReplacePhoto(photo.id) }) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.replacePhoto)
                            }
                            TextButton(onClick = { photos.removeAt(idx) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.deletePhoto, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
