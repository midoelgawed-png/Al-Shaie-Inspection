package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CustomerEntity
import com.example.data.DuplicateCheckResult
import com.example.data.InspectionReport
import com.example.data.ManufacturerEntity
import com.example.data.VehicleEntity
import com.example.data.VehicleTypeEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MasterDropdownField
import com.example.ui.components.ResolvedStatusBadge
import com.example.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleRegistryScreen(
    vehicles: List<VehicleEntity>,
    reports: List<InspectionReport>,
    manufacturers: List<ManufacturerEntity>,
    customers: List<CustomerEntity>,
    vehicleTypes: List<VehicleTypeEntity>,
    viewModel: AppViewModel,
    onOpenReport: (InspectionReport) -> Unit,
    onCreateReportForTruck: (VehicleEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var viewingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var deletingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }

    val filteredVehicles = remember(vehicles, searchQuery, selectedCustomerId, lang) {
        val q = searchQuery.trim().lowercase()
        vehicles.filter { v ->
            val matchesQuery = q.isEmpty() ||
                v.plateNumber.lowercase().contains(q) ||
                v.vin.lowercase().contains(q) ||
                v.make.lowercase().contains(q) ||
                v.makeAr.lowercase().contains(q) ||
                v.makeEn.lowercase().contains(q) ||
                v.model.lowercase().contains(q) ||
                v.customerNameAr.lowercase().contains(q) ||
                v.customerNameEn.lowercase().contains(q) ||
                v.customerName.lowercase().contains(q) ||
                v.vehicleTypeNameAr.lowercase().contains(q) ||
                v.vehicleTypeNameEn.lowercase().contains(q)
            val matchesCustomer = selectedCustomerId == null || v.customerId == selectedCustomerId
            matchesQuery && matchesCustomer
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingVehicle = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_truck_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = s.addTruckBtn)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = s.vehiclesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.searchVehiclesHint) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = s.clear)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("search_vehicles_input")
                )

                // Customer Filter Chips
                if (customers.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCustomerId == null,
                            onClick = { selectedCustomerId = null },
                            label = { Text(s.filterAllCustomers) }
                        )
                        customers.forEach { c ->
                            FilterChip(
                                selected = selectedCustomerId == c.id,
                                onClick = { selectedCustomerId = if (selectedCustomerId == c.id) null else c.id },
                                label = { Text(c.displayName(lang), maxLines = 1) }
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredVehicles.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.LocalShipping,
                            title = s.noTrucksFound,
                            actionLabel = s.addTruckBtn,
                            onAction = {
                                editingVehicle = null
                                showFormDialog = true
                            }
                        )
                    }
                } else {
                    items(filteredVehicles, key = { it.id }) { vehicle ->
                        val truckReportCount = reports.count {
                            it.vehicleId == vehicle.id ||
                                (it.plateNumber.isNotBlank() && it.plateNumber.equals(vehicle.plateNumber, ignoreCase = true))
                        }
                        val makeDisplay = vehicle.displayMake(lang)
                        val customerDisplay = vehicle.displayCustomer(lang)
                        val typeDisplay = vehicle.displayVehicleType(lang)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewingVehicle = vehicle }
                                .testTag("vehicle_card_${vehicle.id}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "$makeDisplay ${vehicle.model} ${vehicle.year}".trim(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${s.plateNumber}: ${vehicle.plateNumber}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (customerDisplay.isNotBlank()) {
                                        Text(
                                            text = "${s.customerLabel}: $customerDisplay",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (typeDisplay.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = typeDisplay,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "$truckReportCount ${s.reportsCountSuffix}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (vehicle.vin.isNotBlank()) {
                                        Text(
                                            text = "VIN: ${vehicle.vin}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingVehicle = vehicle
                                        showFormDialog = true
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = s.edit)
                                    }
                                    IconButton(onClick = { deletingVehicle = vehicle }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = s.delete,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        VehicleFormDialog(
            existing = editingVehicle,
            manufacturers = manufacturers,
            customers = customers,
            vehicleTypes = vehicleTypes,
            onSave = { entity, onError ->
                scope.launch {
                    when (viewModel.checkVehicleDuplicate(entity.plateNumber, entity.vin, entity.id)) {
                        is DuplicateCheckResult.DuplicatePlate -> onError(s.duplicatePlateError)
                        is DuplicateCheckResult.DuplicateVin -> onError(s.duplicateVinError)
                        DuplicateCheckResult.Unique -> {
                            viewModel.saveVehicle(entity)
                            showFormDialog = false
                        }
                    }
                }
            },
            onDismiss = { showFormDialog = false }
        )
    }

    val activeVehicle = viewingVehicle
    if (activeVehicle != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val relatedReports = remember(reports, activeVehicle) {
            reports.filter {
                it.vehicleId == activeVehicle.id ||
                    (it.plateNumber.isNotBlank() && it.plateNumber.equals(activeVehicle.plateNumber, ignoreCase = true))
            }
        }
        ModalBottomSheet(
            onDismissRequest = { viewingVehicle = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${activeVehicle.displayMake(lang)} ${activeVehicle.model} (${activeVehicle.year})".trim(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (activeVehicle.displayCustomer(lang).isNotBlank()) {
                    Text(
                        text = "${s.customerLabel}: ${activeVehicle.displayCustomer(lang)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                val typeTxt = activeVehicle.displayVehicleType(lang)
                val odoTxt = if (activeVehicle.odometerReading.isNotBlank()) " • ${activeVehicle.odometerReading} ${s.kmUnit}" else ""
                Text(
                    text = "${s.plateNumber}: ${activeVehicle.plateNumber}${if (typeTxt.isNotBlank()) " • $typeTxt" else ""}$odoTxt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (activeVehicle.vin.isNotBlank()) {
                    Text("VIN: ${activeVehicle.vin}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (activeVehicle.additionalNotes.isNotBlank()) {
                    Text(activeVehicle.additionalNotes, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val v = activeVehicle
                        viewingVehicle = null
                        onCreateReportForTruck(v)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.createReportForTruck)
                }
                HorizontalDivider()
                Text(
                    text = "${s.truckReportsTitle} (${relatedReports.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (relatedReports.isEmpty()) {
                    Text(
                        text = s.noReportsYetTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    relatedReports.forEach { r ->
                        Surface(
                            onClick = {
                                viewingVehicle = null
                                onOpenReport(r)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.reportNumber, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(r.dateOfRepair, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                ResolvedStatusBadge(status = r.faultResolvedStatus)
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = deletingVehicle
    if (pendingDelete != null) {
        ConfirmActionDialog(
            title = s.deleteTruckConfirmTitle,
            message = s.deleteTruckConfirmMsg,
            confirmText = s.delete,
            cancelText = s.cancel,
            isDestructive = true,
            onConfirm = {
                deletingVehicle = null
                viewModel.deleteVehicle(pendingDelete)
            },
            onDismiss = { deletingVehicle = null }
        )
    }
}

@Composable
private fun VehicleFormDialog(
    existing: VehicleEntity?,
    manufacturers: List<ManufacturerEntity>,
    customers: List<CustomerEntity>,
    vehicleTypes: List<VehicleTypeEntity>,
    onSave: (VehicleEntity, onError: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val activeManufacturers = remember(manufacturers, existing) {
        manufacturers.filter { it.isActive || it.id == existing?.manufacturerId }
    }
    val activeCustomers = remember(customers, existing) {
        customers.filter { it.isActive || it.id == existing?.customerId }
    }
    val activeTypes = remember(vehicleTypes, existing) {
        vehicleTypes.filter { it.isActive || it.id == existing?.vehicleTypeId }
    }

    var selectedManufacturer by remember {
        mutableStateOf(
            activeManufacturers.firstOrNull { it.id == existing?.manufacturerId }
                ?: activeManufacturers.firstOrNull { existing != null && (it.nameAr == existing.make || it.nameEn == existing.make) }
        )
    }
    var selectedCustomer by remember {
        mutableStateOf(activeCustomers.firstOrNull { it.id == existing?.customerId })
    }
    var selectedType by remember {
        mutableStateOf(activeTypes.firstOrNull { it.id == existing?.vehicleTypeId })
    }

    var model by remember { mutableStateOf(existing?.model ?: "") }
    var year by remember { mutableStateOf(existing?.year ?: "") }
    var plate by remember { mutableStateOf(existing?.plateNumber ?: "") }
    var vin by remember { mutableStateOf(existing?.vin ?: "") }
    var odometer by remember { mutableStateOf(existing?.odometerReading ?: "") }
    var notes by remember { mutableStateOf(existing?.additionalNotes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) s.newTruckTitle else s.editTruckTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Vehicle Manufacturer (Master Data Dropdown)
                MasterDropdownField(
                    label = "${s.vehicleMake} *",
                    selectedText = selectedManufacturer?.displayName(lang) ?: existing?.displayMake(lang) ?: "",
                    items = activeManufacturers,
                    itemLabel = { it.displayName(lang) },
                    onItemSelected = { selectedManufacturer = it; errorMsg = null },
                    testTag = "truck_make_dropdown"
                )
                // 2. Model
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it; errorMsg = null },
                    label = { Text("${s.vehicleModel} *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("truck_model_input")
                )
                // 3. Year & 4. Plate Number
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it },
                        label = { Text(s.manufacturingYear) },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                    OutlinedTextField(
                        value = plate,
                        onValueChange = { plate = it; errorMsg = null },
                        label = { Text("${s.plateNumber} *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f).testTag("truck_plate_input")
                    )
                }
                // 5. VIN
                OutlinedTextField(
                    value = vin,
                    onValueChange = { vin = it.uppercase(); errorMsg = null },
                    label = { Text(s.vinNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("truck_vin_input")
                )
                // 6. Odometer Reading
                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it },
                    label = { Text("${s.odometerReading} (${s.kmUnit})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("truck_odometer_input")
                )
                // 7. Customer (Master Data Dropdown)
                MasterDropdownField(
                    label = "${s.customerLabel} *",
                    selectedText = selectedCustomer?.displayName(lang) ?: existing?.displayCustomer(lang) ?: "",
                    items = activeCustomers,
                    itemLabel = { it.displayName(lang) },
                    onItemSelected = { selectedCustomer = it; errorMsg = null },
                    testTag = "truck_customer_dropdown"
                )
                // 8. Vehicle Type (Master Data Dropdown)
                MasterDropdownField(
                    label = "${s.vehicleTypeLabel} *",
                    selectedText = selectedType?.displayName(lang) ?: existing?.displayVehicleType(lang) ?: "",
                    items = activeTypes,
                    itemLabel = { it.displayName(lang) },
                    onItemSelected = { selectedType = it; errorMsg = null },
                    testTag = "truck_type_dropdown"
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.additionalNotes) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val m = selectedManufacturer
                    val c = selectedCustomer
                    val t = selectedType
                    val hasMake = m != null || !existing?.make.isNullOrBlank()
                    val hasCustomer = c != null || !existing?.customerName.isNullOrBlank()
                    val hasType = t != null || !existing?.vehicleTypeName.isNullOrBlank()
                    if (!hasMake || !hasCustomer || !hasType || model.isBlank() || plate.isBlank()) {
                        errorMsg = s.validationSelectMasterFields
                        return@Button
                    }
                    val entity = VehicleEntity(
                        id = existing?.id ?: 0L,
                        manufacturerId = m?.id ?: existing?.manufacturerId,
                        make = m?.displayName(lang) ?: existing?.make ?: "",
                        makeAr = m?.nameAr ?: existing?.makeAr ?: "",
                        makeEn = m?.nameEn ?: existing?.makeEn ?: "",
                        model = model,
                        year = year,
                        plateNumber = plate,
                        vin = vin,
                        odometerReading = odometer,
                        customerId = c?.id ?: existing?.customerId,
                        customerName = c?.displayName(lang) ?: existing?.customerName ?: "",
                        customerNameAr = c?.nameAr ?: existing?.customerNameAr ?: "",
                        customerNameEn = c?.nameEn ?: existing?.customerNameEn ?: "",
                        vehicleTypeId = t?.id ?: existing?.vehicleTypeId,
                        vehicleTypeName = t?.displayName(lang) ?: existing?.vehicleTypeName ?: "",
                        vehicleTypeNameAr = t?.nameAr ?: existing?.vehicleTypeNameAr ?: "",
                        vehicleTypeNameEn = t?.nameEn ?: existing?.vehicleTypeNameEn ?: "",
                        additionalNotes = notes,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis()
                    )
                    onSave(entity) { msg -> errorMsg = msg }
                },
                modifier = Modifier.testTag("save_truck_button")
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
