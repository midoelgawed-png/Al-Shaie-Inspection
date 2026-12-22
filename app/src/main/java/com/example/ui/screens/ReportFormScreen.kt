package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.AppLanguage
import com.example.data.CustomerEntity
import com.example.data.DiagnosticProcedureItem
import com.example.data.FaultCodeItem
import com.example.data.InspectionReport
import com.example.data.ManufacturerEntity
import com.example.data.MasterTechnicianEntity
import com.example.data.PartItem
import com.example.data.PhotoAttachment
import com.example.data.PhotoCategory
import com.example.data.RepairWorkItem
import com.example.data.ReportPreparerEntity
import com.example.data.ResolvedStatus
import com.example.data.TechnicianItem
import com.example.data.VehicleEntity
import com.example.data.VehicleTypeEntity
import com.example.data.WorkshopManagerEntity
import com.example.export.ShareHelper
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DatePickerField
import com.example.ui.components.IndustrialSectionCard
import com.example.ui.components.LocalFileImage
import com.example.ui.components.MasterDropdownField
import com.example.ui.components.SignaturePadDialog
import com.example.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportFormScreen(
    existingReport: InspectionReport?,
    preselectedVehicle: VehicleEntity?,
    vehicles: List<VehicleEntity>,
    manufacturers: List<ManufacturerEntity>,
    customers: List<CustomerEntity>,
    vehicleTypes: List<VehicleTypeEntity>,
    masterTechnicians: List<MasterTechnicianEntity>,
    reportPreparers: List<ReportPreparerEntity>,
    workshopManagers: List<WorkshopManagerEntity>,
    currentLanguage: AppLanguage,
    viewModel: AppViewModel,
    onSaved: (Long) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BackHandler { onBack() }

    val isEditing = existingReport != null

    var reportNumber by remember { mutableStateOf(existingReport?.reportNumber ?: "") }
    LaunchedEffect(Unit) {
        if (reportNumber.isBlank()) reportNumber = viewModel.nextReportNumber()
    }

    // Active Master Data Options (preserving current historical selection even if later deactivated)
    val activeManufacturers = remember(manufacturers, existingReport, preselectedVehicle) {
        val currentId = existingReport?.manufacturerId ?: preselectedVehicle?.manufacturerId
        manufacturers.filter { it.isActive || it.id == currentId }
    }
    val activeCustomers = remember(customers, existingReport, preselectedVehicle) {
        val currentId = existingReport?.customerId ?: preselectedVehicle?.customerId
        customers.filter { it.isActive || it.id == currentId }
    }
    val activeTypes = remember(vehicleTypes, existingReport, preselectedVehicle) {
        val currentId = existingReport?.vehicleTypeId ?: preselectedVehicle?.vehicleTypeId
        vehicleTypes.filter { it.isActive || it.id == currentId }
    }
    val activeMasterTechs = remember(masterTechnicians) {
        masterTechnicians.filter { it.isActive }
    }
    val activePreparers = remember(reportPreparers, existingReport) {
        val currentId = existingReport?.preparerId
        reportPreparers.filter { it.isActive || it.id == currentId }
    }
    val activeManagers = remember(workshopManagers, existingReport) {
        val currentId = existingReport?.managerId
        workshopManagers.filter { it.isActive || it.id == currentId }
    }

    // Section 1: Vehicle Details + Master Data links & bilingual snapshots
    var linkedVehicleId by remember { mutableStateOf(existingReport?.vehicleId ?: preselectedVehicle?.id) }
    var manufacturerId by remember { mutableStateOf(existingReport?.manufacturerId ?: preselectedVehicle?.manufacturerId) }
    var makeAr by remember { mutableStateOf(existingReport?.vehicleMakeAr ?: preselectedVehicle?.makeAr ?: "") }
    var makeEn by remember { mutableStateOf(existingReport?.vehicleMakeEn ?: preselectedVehicle?.makeEn ?: "") }
    var make by remember { mutableStateOf(existingReport?.vehicleMake ?: preselectedVehicle?.make ?: "") }
    var model by remember { mutableStateOf(existingReport?.vehicleModel ?: preselectedVehicle?.model ?: "") }
    var year by remember { mutableStateOf(existingReport?.vehicleYear ?: preselectedVehicle?.year ?: "") }
    var plate by remember { mutableStateOf(existingReport?.plateNumber ?: preselectedVehicle?.plateNumber ?: "") }
    var vin by remember { mutableStateOf(existingReport?.vin ?: preselectedVehicle?.vin ?: "") }
    var odometer by remember { mutableStateOf(existingReport?.odometerReading ?: preselectedVehicle?.odometerReading ?: "") }
    var customerId by remember { mutableStateOf(existingReport?.customerId ?: preselectedVehicle?.customerId) }
    var customerNameAr by remember { mutableStateOf(existingReport?.customerNameAr ?: preselectedVehicle?.customerNameAr ?: "") }
    var customerNameEn by remember { mutableStateOf(existingReport?.customerNameEn ?: preselectedVehicle?.customerNameEn ?: "") }
    var customerName by remember { mutableStateOf(existingReport?.customerName ?: preselectedVehicle?.customerName ?: "") }
    var vehicleTypeId by remember { mutableStateOf(existingReport?.vehicleTypeId ?: preselectedVehicle?.vehicleTypeId) }
    var vehicleTypeNameAr by remember { mutableStateOf(existingReport?.vehicleTypeNameAr ?: preselectedVehicle?.vehicleTypeNameAr ?: "") }
    var vehicleTypeNameEn by remember { mutableStateOf(existingReport?.vehicleTypeNameEn ?: preselectedVehicle?.vehicleTypeNameEn ?: "") }
    var vehicleTypeName by remember { mutableStateOf(existingReport?.vehicleTypeName ?: preselectedVehicle?.vehicleTypeName ?: "") }
    var dateOfRepair by remember { mutableStateOf(existingReport?.dateOfRepair?.ifBlank { viewModel.todayIso() } ?: viewModel.todayIso()) }
    var workOrder by remember { mutableStateOf(existingReport?.workOrderNumber ?: "") }
    var quotation by remember { mutableStateOf(existingReport?.quotationNumber ?: "") }

    // Section 2
    var customerComplaint by remember { mutableStateOf(existingReport?.customerComplaint ?: "") }
    var initialSymptoms by remember { mutableStateOf(existingReport?.initialSymptoms ?: "") }
    var arrivalCondition by remember { mutableStateOf(existingReport?.vehicleConditionOnArrival ?: "") }

    // Section 3
    val faultCodes = remember { mutableStateListOf<FaultCodeItem>().apply { addAll(existingReport?.faultCodes ?: emptyList()) } }
    val procedures = remember { mutableStateListOf<DiagnosticProcedureItem>().apply { addAll(existingReport?.diagnosticProcedures ?: emptyList()) } }
    var actualTestResults by remember { mutableStateOf(existingReport?.actualTestResults ?: "") }
    var measurements by remember { mutableStateOf(existingReport?.measurements ?: "") }
    var confirmedRootCause by remember { mutableStateOf(existingReport?.confirmedRootCause ?: "") }

    // Section 4
    val repairWorkItems = remember {
        mutableStateListOf<RepairWorkItem>().apply {
            val initial = existingReport?.repairWorkItems?.takeIf { it.isNotEmpty() }
                ?: existingReport?.repairWorks?.map { RepairWorkItem(description = it, completed = true) }
                ?: emptyList()
            addAll(initial)
        }
    }
    val partsReplaced = remember { mutableStateListOf<PartItem>().apply { addAll(existingReport?.partsReplaced ?: emptyList()) } }
    var additionalNotes by remember { mutableStateOf(existingReport?.additionalTechnicalNotes ?: "") }

    // Section 5
    var finalInspectionResults by remember { mutableStateOf(existingReport?.finalInspectionResults ?: "") }
    var operationalTest by remember { mutableStateOf(existingReport?.operationalTest ?: "") }
    var roadTestResults by remember { mutableStateOf(existingReport?.roadTestResults ?: "") }
    var resolvedStatus by remember { mutableStateOf(existingReport?.faultResolvedStatus ?: ResolvedStatus.YES) }

    // Section 6
    var techRecommendations by remember { mutableStateOf(existingReport?.technicalRecommendations ?: "") }
    var similarRecommendations by remember { mutableStateOf(existingReport?.similarFaultRecommendations ?: "") }

    // Section 7: Participating Technicians + Report Preparer + Workshop Manager snapshot signatures
    val technicians = remember { mutableStateListOf<TechnicianItem>().apply { addAll(existingReport?.technicians ?: emptyList()) } }
    var preparerId by remember { mutableStateOf(existingReport?.preparerId) }
    var preparedBy by remember { mutableStateOf(existingReport?.preparedBy ?: "") }
    var preparedBySignaturePath by remember { mutableStateOf(existingReport?.preparedBySignaturePath) }
    var managerId by remember { mutableStateOf(existingReport?.managerId) }
    var supervisor by remember { mutableStateOf(existingReport?.technicalSupervisor ?: "") }
    var supervisorSignaturePath by remember { mutableStateOf(existingReport?.effectiveSupervisorSignature()) }

    // Photos
    val photos = remember { mutableStateListOf<PhotoAttachment>().apply { addAll(existingReport?.photos ?: emptyList()) } }

    // Pickers & Signature Pad Target
    var showTruckPicker by remember { mutableStateOf(false) }
    var showTechPicker by remember { mutableStateOf(false) }
    // null = hidden, "PREPARER" = report preparer, "SUPERVISOR" = workshop manager, else = technicianItem.id
    var signatureTargetId by remember { mutableStateOf<String?>(null) }
    var previewPhoto by remember { mutableStateOf<PhotoAttachment?>(null) }
    var replacingPhotoId by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = viewModel.savePhotoFromUri(uri)
                if (savedPath != null) {
                    val replaceId = replacingPhotoId
                    if (replaceId != null) {
                        val idx = photos.indexOfFirst { it.id == replaceId }
                        if (idx >= 0) photos[idx] = photos[idx].copy(filePath = savedPath)
                        replacingPhotoId = null
                    } else {
                        photos.add(PhotoAttachment(filePath = savedPath, category = PhotoCategory.DAMAGED))
                    }
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            scope.launch {
                val savedPath = viewModel.savePhotoFromUri(uri)
                if (savedPath != null) {
                    val replaceId = replacingPhotoId
                    if (replaceId != null) {
                        val idx = photos.indexOfFirst { it.id == replaceId }
                        if (idx >= 0) photos[idx] = photos[idx].copy(filePath = savedPath)
                        replacingPhotoId = null
                    } else {
                        photos.add(PhotoAttachment(filePath = savedPath, category = PhotoCategory.DAMAGED))
                    }
                }
            }
        }
    }

    fun launchCameraInternal() {
        val file = viewModel.createCameraCaptureFile()
        val uri = ShareHelper.getShareUri(context, file)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCameraInternal()
        else viewModel.showMessage(s.cameraPermissionDenied)
    }

    fun requestCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCameraInternal()
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    fun displayLocalized(ar: String, en: String, fallback: String): String {
        val p = if (lang == AppLanguage.ARABIC) ar.ifBlank { en } else en.ifBlank { ar }
        return p.ifBlank { fallback }
    }

    fun handleSave() {
        val finalMake = displayLocalized(makeAr, makeEn, make)
        if (finalMake.isBlank() || plate.isBlank()) {
            viewModel.showMessage(s.validationMissingPlateOrMake)
            return
        }
        if (isSaving) return
        isSaving = true
        scope.launch {
            val report = InspectionReport(
                id = existingReport?.id ?: 0L,
                reportNumber = reportNumber,
                vehicleId = linkedVehicleId,
                manufacturerId = manufacturerId,
                vehicleMake = finalMake,
                vehicleMakeAr = makeAr,
                vehicleMakeEn = makeEn,
                vehicleModel = model,
                vehicleYear = year,
                plateNumber = plate,
                vin = vin,
                odometerReading = odometer,
                customerId = customerId,
                customerName = displayLocalized(customerNameAr, customerNameEn, customerName),
                customerNameAr = customerNameAr,
                customerNameEn = customerNameEn,
                vehicleTypeId = vehicleTypeId,
                vehicleTypeName = displayLocalized(vehicleTypeNameAr, vehicleTypeNameEn, vehicleTypeName),
                vehicleTypeNameAr = vehicleTypeNameAr,
                vehicleTypeNameEn = vehicleTypeNameEn,
                dateOfRepair = dateOfRepair,
                workOrderNumber = workOrder,
                quotationNumber = quotation,
                customerComplaint = customerComplaint,
                initialSymptoms = initialSymptoms,
                vehicleConditionOnArrival = arrivalCondition,
                faultCodes = faultCodes.toList(),
                diagnosticProcedures = procedures.toList(),
                actualTestResults = actualTestResults,
                measurements = measurements,
                confirmedRootCause = confirmedRootCause,
                repairWorks = repairWorkItems.map { it.description }.filter { it.isNotBlank() },
                repairWorkItems = repairWorkItems.toList(),
                partsReplaced = partsReplaced.toList(),
                additionalTechnicalNotes = additionalNotes,
                finalInspectionResults = finalInspectionResults,
                operationalTest = operationalTest,
                roadTestResults = roadTestResults,
                faultResolvedStatus = resolvedStatus,
                technicalRecommendations = techRecommendations,
                similarFaultRecommendations = similarRecommendations,
                technicians = technicians.toList(),
                preparerId = preparerId,
                preparedBy = preparedBy,
                preparedBySignaturePath = preparedBySignaturePath,
                managerId = managerId,
                technicalSupervisor = supervisor,
                signaturePath = supervisorSignaturePath,
                supervisorSignaturePath = supervisorSignaturePath,
                photos = photos.toList(),
                reportLanguage = existingReport?.reportLanguage ?: currentLanguage,
                createdAt = existingReport?.createdAt ?: System.currentTimeMillis()
            )
            val savedId = viewModel.saveReport(report)
            isSaving = false
            onSaved(savedId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEditing) s.editReportTitle else s.newReportTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = reportNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("form_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    Button(
                        onClick = { handleSave() },
                        enabled = !isSaving,
                        modifier = Modifier.padding(end = 8.dp).testTag("save_report_top_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.save)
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
            // Section 1: Vehicle Details + Master Data Dropdowns
            item {
                IndustrialSectionCard(
                    title = s.section1Title,
                    icon = Icons.Outlined.DirectionsCar,
                    trailing = {
                        if (linkedVehicleId != null) {
                            TextButton(onClick = { linkedVehicleId = null }) { Text(s.clearVehicleSelection) }
                        }
                    }
                ) {
                    OutlinedButton(
                        onClick = { showTruckPicker = true },
                        modifier = Modifier.fillMaxWidth().testTag("select_registered_truck_button")
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.selectRegisteredTruck)
                    }

                    // Dynamic Customer Dropdown
                    MasterDropdownField(
                        label = "${s.customerLabel} *",
                        selectedText = displayLocalized(customerNameAr, customerNameEn, customerName),
                        items = activeCustomers,
                        itemLabel = { it.displayName(lang) },
                        onItemSelected = { c ->
                            customerId = c.id
                            customerNameAr = c.nameAr
                            customerNameEn = c.nameEn
                            customerName = c.displayName(lang)
                        },
                        testTag = "report_customer_dropdown"
                    )

                    // Dynamic Manufacturer Dropdown
                    MasterDropdownField(
                        label = "${s.vehicleMake} *",
                        selectedText = displayLocalized(makeAr, makeEn, make),
                        items = activeManufacturers,
                        itemLabel = { it.displayName(lang) },
                        onItemSelected = { m ->
                            manufacturerId = m.id
                            makeAr = m.nameAr
                            makeEn = m.nameEn
                            make = m.displayName(lang)
                        },
                        testTag = "report_make_dropdown"
                    )

                    // Dynamic Vehicle Type Dropdown
                    MasterDropdownField(
                        label = "${s.vehicleTypeLabel} *",
                        selectedText = displayLocalized(vehicleTypeNameAr, vehicleTypeNameEn, vehicleTypeName),
                        items = activeTypes,
                        itemLabel = { it.displayName(lang) },
                        onItemSelected = { t ->
                            vehicleTypeId = t.id
                            vehicleTypeNameAr = t.nameAr
                            vehicleTypeNameEn = t.nameEn
                            vehicleTypeName = t.displayName(lang)
                        },
                        testTag = "report_type_dropdown"
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text(s.vehicleModel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_model")
                        )
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it },
                            label = { Text(s.manufacturingYear) },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f).testTag("input_year")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = plate,
                            onValueChange = { plate = it },
                            label = { Text("${s.plateNumber} *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_plate")
                        )
                        OutlinedTextField(
                            value = odometer,
                            onValueChange = { odometer = it },
                            label = { Text("${s.odometerReading} (${s.kmUnit})") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_odometer")
                        )
                    }
                    OutlinedTextField(
                        value = vin,
                        onValueChange = { vin = it.uppercase() },
                        label = { Text(s.vinNumber) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_vin")
                    )
                    DatePickerField(
                        label = s.dateOfRepair,
                        value = dateOfRepair,
                        onDateSelected = { dateOfRepair = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = workOrder,
                            onValueChange = { workOrder = it },
                            label = { Text(s.workOrderNumber) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_work_order")
                        )
                        OutlinedTextField(
                            value = quotation,
                            onValueChange = { quotation = it },
                            label = { Text(s.quotationNumber) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_quotation")
                        )
                    }
                }
            }

            // Section 2
            item {
                IndustrialSectionCard(title = s.section2Title, icon = Icons.Outlined.ReportProblem) {
                    OutlinedTextField(
                        value = customerComplaint,
                        onValueChange = { customerComplaint = it },
                        label = { Text(s.customerComplaint) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("input_complaint")
                    )
                    OutlinedTextField(
                        value = initialSymptoms,
                        onValueChange = { initialSymptoms = it },
                        label = { Text(s.initialSymptoms) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("input_symptoms")
                    )
                    OutlinedTextField(
                        value = arrivalCondition,
                        onValueChange = { arrivalCondition = it },
                        label = { Text(s.vehicleConditionOnArrival) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("input_arrival_condition")
                    )
                }
            }

            // Section 3
            item {
                DiagnosticsFormSection(
                    faultCodes = faultCodes,
                    procedures = procedures,
                    actualTestResults = actualTestResults,
                    onActualTestResultsChange = { actualTestResults = it },
                    measurements = measurements,
                    onMeasurementsChange = { measurements = it },
                    confirmedRootCause = confirmedRootCause,
                    onConfirmedRootCauseChange = { confirmedRootCause = it }
                )
            }

            // Section 4
            item {
                RepairsFormSection(
                    repairWorkItems = repairWorkItems,
                    partsReplaced = partsReplaced,
                    additionalNotes = additionalNotes,
                    onAdditionalNotesChange = { additionalNotes = it }
                )
            }

            // Section 5
            item {
                IndustrialSectionCard(title = s.section5Title, icon = Icons.Outlined.CheckCircle) {
                    OutlinedTextField(
                        value = finalInspectionResults,
                        onValueChange = { finalInspectionResults = it },
                        label = { Text(s.finalInspectionResults) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("input_final_inspection")
                    )
                    OutlinedTextField(
                        value = operationalTest,
                        onValueChange = { operationalTest = it },
                        label = { Text(s.operationalTest) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("input_operational_test")
                    )
                    OutlinedTextField(
                        value = roadTestResults,
                        onValueChange = { roadTestResults = it },
                        label = { Text(s.roadTestResults) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("input_road_test")
                    )
                    Text(s.faultResolvedQuestion, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResolvedStatus.entries.forEach { status ->
                            FilterChip(
                                selected = resolvedStatus == status,
                                onClick = { resolvedStatus = status },
                                label = { Text(s.resolvedLabel(status)) },
                                modifier = Modifier.weight(1f).testTag("resolved_chip_${status.code.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Section 6
            item {
                IndustrialSectionCard(title = s.section6Title, icon = Icons.Outlined.Lightbulb) {
                    OutlinedTextField(
                        value = techRecommendations,
                        onValueChange = { techRecommendations = it },
                        label = { Text(s.technicalRecommendations) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("input_tech_recommendations")
                    )
                    OutlinedTextField(
                        value = similarRecommendations,
                        onValueChange = { similarRecommendations = it },
                        label = { Text(s.similarFaultRecommendations) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("input_similar_recommendations")
                    )
                }
            }

            // Section 7: Participating Technicians, Report Preparer, Workshop Manager & Snapshot Signatures
            item {
                TechniciansAndSignatureSection(
                    technicians = technicians,
                    reportPreparers = activePreparers,
                    preparedBy = preparedBy,
                    onPreparedByChange = {
                        preparedBy = it
                        if (it.isBlank()) preparerId = null
                    },
                    onSelectPreparer = { prep ->
                        preparerId = prep.id
                        preparedBy = prep.displayName(lang)
                        scope.launch {
                            val copied = viewModel.copySignatureSnapshot(prep.signaturePath)
                            if (copied != null) {
                                preparedBySignaturePath = copied
                                viewModel.showMessage(s.autoSignatureAppliedHint)
                            } else {
                                preparedBySignaturePath = null
                            }
                        }
                    },
                    preparedBySignaturePath = preparedBySignaturePath,
                    onOpenPreparerSignaturePad = { signatureTargetId = "PREPARER" },
                    onClearPreparerSignature = { preparedBySignaturePath = null },
                    workshopManagers = activeManagers,
                    supervisor = supervisor,
                    onSupervisorChange = {
                        supervisor = it
                        if (it.isBlank()) managerId = null
                    },
                    onSelectManager = { mgr ->
                        managerId = mgr.id
                        supervisor = mgr.displayName(lang)
                        scope.launch {
                            val copied = viewModel.copySignatureSnapshot(mgr.signaturePath)
                            if (copied != null) {
                                supervisorSignaturePath = copied
                                viewModel.showMessage(s.autoSignatureAppliedHint)
                            } else {
                                supervisorSignaturePath = null
                            }
                        }
                    },
                    supervisorSignaturePath = supervisorSignaturePath,
                    mediaStorage = viewModel.mediaStorage,
                    onOpenTechnicianPicker = { showTechPicker = true },
                    onSignTechnician = { techId -> signatureTargetId = techId },
                    onClearTechnicianSignature = { techId ->
                        val idx = technicians.indexOfFirst { it.id == techId }
                        if (idx >= 0) technicians[idx] = technicians[idx].copy(signaturePath = null)
                    },
                    onOpenSupervisorSignaturePad = { signatureTargetId = "SUPERVISOR" },
                    onClearSupervisorSignature = { supervisorSignaturePath = null }
                )
            }

            // Section 8: Photos
            item {
                PhotosFormSection(
                    photos = photos,
                    mediaStorage = viewModel.mediaStorage,
                    onTakePhoto = { replacingPhotoId = null; requestCamera() },
                    onPickGallery = {
                        replacingPhotoId = null
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onReplacePhoto = { id ->
                        replacingPhotoId = id
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPreviewPhoto = { previewPhoto = it }
                )
            }

            item {
                Button(
                    onClick = { handleSave() },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_report_bottom_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.save, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Registered Truck Auto-Fill Sheet
    if (showTruckPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showTruckPicker = false }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(s.selectRegisteredTruck, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (vehicles.isEmpty()) {
                    Text(s.noRegisteredTrucks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    vehicles.forEach { v ->
                        Surface(
                            onClick = {
                                linkedVehicleId = v.id
                                manufacturerId = v.manufacturerId
                                makeAr = v.makeAr
                                makeEn = v.makeEn
                                make = v.displayMake(lang)
                                model = v.model
                                year = v.year
                                plate = v.plateNumber
                                vin = v.vin
                                if (v.odometerReading.isNotBlank()) odometer = v.odometerReading
                                customerId = v.customerId
                                customerNameAr = v.customerNameAr
                                customerNameEn = v.customerNameEn
                                customerName = v.displayCustomer(lang)
                                vehicleTypeId = v.vehicleTypeId
                                vehicleTypeNameAr = v.vehicleTypeNameAr
                                vehicleTypeNameEn = v.vehicleTypeNameEn
                                vehicleTypeName = v.displayVehicleType(lang)
                                showTruckPicker = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${v.displayMake(lang)} ${v.model} (${v.year})".trim(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (v.displayCustomer(lang).isNotBlank()) {
                                    Text("${s.customerLabel}: ${v.displayCustomer(lang)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text("${s.plateNumber}: ${v.plateNumber} • ${v.displayVehicleType(lang)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    // Multi-Select Participating Technicians Sheet
    if (showTechPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showTechPicker = false }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.selectTechniciansBtn, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showTechPicker = false }) { Text(s.done) }
                }
                activeMasterTechs.forEach { mt ->
                    val existingIdx = technicians.indexOfFirst { it.masterTechnicianId == mt.id }
                    val isSelected = existingIdx >= 0
                    fun toggleMasterTech(wantSelected: Boolean) {
                        val idxNow = technicians.indexOfFirst { it.masterTechnicianId == mt.id }
                        if (wantSelected && idxNow < 0) {
                            val newItem = TechnicianItem(
                                masterTechnicianId = mt.id,
                                name = mt.displayName(lang),
                                nameAr = mt.nameAr,
                                nameEn = mt.nameEn,
                                specialization = mt.displayJobTitle(lang),
                                jobTitleAr = mt.jobTitleAr,
                                jobTitleEn = mt.jobTitleEn
                            )
                            technicians.add(newItem)
                            if (!mt.signaturePath.isNullOrBlank()) {
                                scope.launch {
                                    val snapshot = viewModel.copySignatureSnapshot(mt.signaturePath)
                                    if (snapshot != null) {
                                        val targetIdx = technicians.indexOfFirst { it.id == newItem.id }
                                        if (targetIdx >= 0) {
                                            technicians[targetIdx] = technicians[targetIdx].copy(signaturePath = snapshot)
                                        }
                                    }
                                }
                            }
                        } else if (!wantSelected && idxNow >= 0) {
                            technicians.removeAt(idxNow)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggleMasterTech(!isSelected) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked -> toggleMasterTech(checked) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mt.displayName(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(mt.displayJobTitle(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (!mt.signaturePath.isNullOrBlank()) {
                                    Text(
                                        text = s.savedSignatureBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Shared Signature Pad Dialog (routes to technician, report preparer, or workshop manager)
    val activeSigTarget = signatureTargetId
    if (activeSigTarget != null) {
        SignaturePadDialog(
            onSave = { bmp ->
                signatureTargetId = null
                scope.launch {
                    val savedPath = viewModel.saveSignature(bmp)
                    bmp.recycle()
                    if (savedPath != null) {
                        when (activeSigTarget) {
                            "PREPARER" -> preparedBySignaturePath = savedPath
                            "SUPERVISOR" -> supervisorSignaturePath = savedPath
                            else -> {
                                val idx = technicians.indexOfFirst { it.id == activeSigTarget }
                                if (idx >= 0) technicians[idx] = technicians[idx].copy(signaturePath = savedPath)
                            }
                        }
                    }
                }
            },
            onDismiss = { signatureTargetId = null }
        )
    }

    val activePreview = previewPhoto
    if (activePreview != null) {
        Dialog(onDismissRequest = { previewPhoto = null }) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.photoPreviewTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LocalFileImage(
                        path = activePreview.filePath,
                        mediaStorage = viewModel.mediaStorage,
                        contentDescription = activePreview.caption,
                        contentScale = ContentScale.Fit,
                        maxDimension = 1280,
                        modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(10.dp))
                    )
                    if (activePreview.caption.isNotBlank()) Text(activePreview.caption, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { previewPhoto = null }, modifier = Modifier.align(Alignment.End)) { Text(s.close) }
                }
            }
        }
    }
}
