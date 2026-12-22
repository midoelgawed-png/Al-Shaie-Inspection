package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CustomerEntity
import com.example.data.ManufacturerEntity
import com.example.data.MasterTechnicianEntity
import com.example.data.VehicleTypeEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.viewmodel.AppViewModel

enum class MasterDataCategory {
    MANUFACTURERS,
    CUSTOMERS,
    VEHICLE_TYPES,
    TECHNICIANS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterDataHubScreen(
    manufacturersCount: Int,
    customersCount: Int,
    vehicleTypesCount: Int,
    techniciansCount: Int,
    onOpenCategory: (MasterDataCategory) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.masterDataTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("master_hub_back")) {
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
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = s.manageMasterDataHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                MasterHubTile(
                    icon = Icons.Outlined.LocalShipping,
                    title = s.manufacturersTitle,
                    count = "$manufacturersCount ${s.entriesCountSuffix}",
                    tag = "master_open_manufacturers",
                    onClick = { onOpenCategory(MasterDataCategory.MANUFACTURERS) }
                )
            }
            item {
                MasterHubTile(
                    icon = Icons.Outlined.Business,
                    title = s.customersTitle,
                    count = "$customersCount ${s.entriesCountSuffix}",
                    tag = "master_open_customers",
                    onClick = { onOpenCategory(MasterDataCategory.CUSTOMERS) }
                )
            }
            item {
                MasterHubTile(
                    icon = Icons.Outlined.Category,
                    title = s.vehicleTypesTitle,
                    count = "$vehicleTypesCount ${s.entriesCountSuffix}",
                    tag = "master_open_vehicle_types",
                    onClick = { onOpenCategory(MasterDataCategory.VEHICLE_TYPES) }
                )
            }
            item {
                MasterHubTile(
                    icon = Icons.Outlined.Groups,
                    title = s.techniciansMasterTitle,
                    count = "$techniciansCount ${s.entriesCountSuffix}",
                    tag = "master_open_technicians",
                    onClick = { onOpenCategory(MasterDataCategory.TECHNICIANS) }
                )
            }
        }
    }
}

@Composable
private fun MasterHubTile(
    icon: ImageVector,
    title: String,
    count: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(count, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class GenericMasterRow(
    val id: Long,
    val nameAr: String,
    val nameEn: String,
    val jobTitleAr: String = "",
    val jobTitleEn: String = "",
    val isActive: Boolean,
    val isDefault: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterDataListScreen(
    category: MasterDataCategory,
    manufacturers: List<ManufacturerEntity>,
    customers: List<CustomerEntity>,
    vehicleTypes: List<VehicleTypeEntity>,
    technicians: List<MasterTechnicianEntity>,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    BackHandler { onBack() }

    val screenTitle = when (category) {
        MasterDataCategory.MANUFACTURERS -> s.manufacturersTitle
        MasterDataCategory.CUSTOMERS -> s.customersTitle
        MasterDataCategory.VEHICLE_TYPES -> s.vehicleTypesTitle
        MasterDataCategory.TECHNICIANS -> s.techniciansMasterTitle
    }
    val isTech = category == MasterDataCategory.TECHNICIANS

    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<GenericMasterRow?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<GenericMasterRow?>(null) }
    var blockedDeleteMessage by remember { mutableStateOf<String?>(null) }

    val allRows = remember(category, manufacturers, customers, vehicleTypes, technicians) {
        when (category) {
            MasterDataCategory.MANUFACTURERS -> manufacturers.map {
                GenericMasterRow(it.id, it.nameAr, it.nameEn, isActive = it.isActive, isDefault = it.isDefault)
            }
            MasterDataCategory.CUSTOMERS -> customers.map {
                GenericMasterRow(it.id, it.nameAr, it.nameEn, isActive = it.isActive, isDefault = it.isDefault)
            }
            MasterDataCategory.VEHICLE_TYPES -> vehicleTypes.map {
                GenericMasterRow(it.id, it.nameAr, it.nameEn, isActive = it.isActive, isDefault = it.isDefault)
            }
            MasterDataCategory.TECHNICIANS -> technicians.map {
                GenericMasterRow(it.id, it.nameAr, it.nameEn, it.jobTitleAr, it.jobTitleEn, it.isActive, it.isDefault)
            }
        }
    }

    val filteredRows = remember(allRows, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allRows.filter { r ->
            q.isEmpty() ||
                r.nameAr.lowercase().contains(q) ||
                r.nameEn.lowercase().contains(q) ||
                r.jobTitleAr.lowercase().contains(q) ||
                r.jobTitleEn.lowercase().contains(q)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("master_list_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("master_add_entry_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = s.addEntryBtn)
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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.search) },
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
                    modifier = Modifier.fillMaxWidth().testTag("master_search_input")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredRows.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Category,
                            title = s.noEntriesFound,
                            actionLabel = s.addEntryBtn,
                            onAction = { editingItem = null; showFormDialog = true }
                        )
                    }
                } else {
                    items(filteredRows, key = { it.id }) { row ->
                        val primaryName = if (lang == AppLanguage.ARABIC) row.nameAr.ifBlank { row.nameEn } else row.nameEn.ifBlank { row.nameAr }
                        val secondaryName = if (lang == AppLanguage.ARABIC) row.nameEn else row.nameAr
                        val jobDisplay = if (lang == AppLanguage.ARABIC) row.jobTitleAr.ifBlank { row.jobTitleEn } else row.jobTitleEn.ifBlank { row.jobTitleAr }

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(primaryName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (secondaryName.isNotBlank() && secondaryName != primaryName) {
                                            Text(secondaryName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (isTech && jobDisplay.isNotBlank()) {
                                            Text(
                                                text = jobDisplay,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = row.isActive,
                                        onCheckedChange = {
                                            when (category) {
                                                MasterDataCategory.MANUFACTURERS -> manufacturers.firstOrNull { it.id == row.id }?.let(viewModel::toggleManufacturerActive)
                                                MasterDataCategory.CUSTOMERS -> customers.firstOrNull { it.id == row.id }?.let(viewModel::toggleCustomerActive)
                                                MasterDataCategory.VEHICLE_TYPES -> vehicleTypes.firstOrNull { it.id == row.id }?.let(viewModel::toggleVehicleTypeActive)
                                                MasterDataCategory.TECHNICIANS -> technicians.firstOrNull { it.id == row.id }?.let(viewModel::toggleMasterTechnicianActive)
                                            }
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (row.isActive) SuccessGreenBg else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (row.isActive) s.activeLabel else s.inactiveLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (row.isActive) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (row.isDefault) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = s.defaultBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { editingItem = row; showFormDialog = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = s.edit, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { pendingDelete = row }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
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
        val current = editingItem
        MasterEntryFormDialog(
            isTechnician = isTech,
            existing = current,
            onSave = { nameAr, nameEn, jobAr, jobEn ->
                when (category) {
                    MasterDataCategory.MANUFACTURERS -> {
                        val orig = current?.let { c -> manufacturers.firstOrNull { it.id == c.id } }
                        viewModel.saveManufacturer(
                            (orig ?: ManufacturerEntity(nameAr = nameAr, nameEn = nameEn)).copy(nameAr = nameAr, nameEn = nameEn)
                        )
                    }
                    MasterDataCategory.CUSTOMERS -> {
                        val orig = current?.let { c -> customers.firstOrNull { it.id == c.id } }
                        viewModel.saveCustomer(
                            (orig ?: CustomerEntity(nameAr = nameAr, nameEn = nameEn)).copy(nameAr = nameAr, nameEn = nameEn)
                        )
                    }
                    MasterDataCategory.VEHICLE_TYPES -> {
                        val orig = current?.let { c -> vehicleTypes.firstOrNull { it.id == c.id } }
                        viewModel.saveVehicleType(
                            (orig ?: VehicleTypeEntity(nameAr = nameAr, nameEn = nameEn)).copy(nameAr = nameAr, nameEn = nameEn)
                        )
                    }
                    MasterDataCategory.TECHNICIANS -> {
                        val orig = current?.let { c -> technicians.firstOrNull { it.id == c.id } }
                        viewModel.saveMasterTechnician(
                            (orig ?: MasterTechnicianEntity(nameAr = nameAr, nameEn = nameEn, jobTitleAr = jobAr, jobTitleEn = jobEn))
                                .copy(nameAr = nameAr, nameEn = nameEn, jobTitleAr = jobAr, jobTitleEn = jobEn)
                        )
                    }
                }
                showFormDialog = false
            },
            onDismiss = { showFormDialog = false }
        )
    }

    val del = pendingDelete
    if (del != null) {
        ConfirmActionDialog(
            title = s.deleteEntryConfirmTitle,
            message = s.deleteEntryConfirmMsg,
            confirmText = s.delete,
            cancelText = s.cancel,
            isDestructive = true,
            onConfirm = {
                pendingDelete = null
                when (category) {
                    MasterDataCategory.MANUFACTURERS -> manufacturers.firstOrNull { it.id == del.id }?.let {
                        viewModel.tryDeleteManufacturer(it) { msg -> blockedDeleteMessage = msg }
                    }
                    MasterDataCategory.CUSTOMERS -> customers.firstOrNull { it.id == del.id }?.let {
                        viewModel.tryDeleteCustomer(it) { msg -> blockedDeleteMessage = msg }
                    }
                    MasterDataCategory.VEHICLE_TYPES -> vehicleTypes.firstOrNull { it.id == del.id }?.let {
                        viewModel.tryDeleteVehicleType(it) { msg -> blockedDeleteMessage = msg }
                    }
                    MasterDataCategory.TECHNICIANS -> technicians.firstOrNull { it.id == del.id }?.let {
                        viewModel.tryDeleteMasterTechnician(it) { msg -> blockedDeleteMessage = msg }
                    }
                }
            },
            onDismiss = { pendingDelete = null }
        )
    }

    val blockedMsg = blockedDeleteMessage
    if (blockedMsg != null) {
        AlertDialog(
            onDismissRequest = { blockedDeleteMessage = null },
            title = { Text(s.deleteEntryConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(blockedMsg) },
            confirmButton = {
                Button(onClick = { blockedDeleteMessage = null }) { Text(s.done) }
            }
        )
    }
}

@Composable
private fun MasterEntryFormDialog(
    isTechnician: Boolean,
    existing: GenericMasterRow?,
    onSave: (nameAr: String, nameEn: String, jobAr: String, jobEn: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var nameAr by remember { mutableStateOf(existing?.nameAr ?: "") }
    var nameEn by remember { mutableStateOf(existing?.nameEn ?: "") }
    var jobAr by remember { mutableStateOf(existing?.jobTitleAr ?: "") }
    var jobEn by remember { mutableStateOf(existing?.jobTitleEn ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) s.newEntryTitle else s.editEntryTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it; errorMsg = null },
                    label = { Text(s.nameArLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("master_name_ar_input")
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it; errorMsg = null },
                    label = { Text(s.nameEnLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("master_name_en_input")
                )
                if (isTechnician) {
                    OutlinedTextField(
                        value = jobAr,
                        onValueChange = { jobAr = it },
                        label = { Text(s.jobTitleArLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("master_job_ar_input")
                    )
                    OutlinedTextField(
                        value = jobEn,
                        onValueChange = { jobEn = it },
                        label = { Text(s.jobTitleEnLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("master_job_en_input")
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameAr.isBlank() && nameEn.isBlank()) {
                        errorMsg = s.entryNameRequiredMsg
                        return@Button
                    }
                    onSave(nameAr, nameEn, jobAr, jobEn)
                },
                modifier = Modifier.testTag("master_save_entry_button")
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
