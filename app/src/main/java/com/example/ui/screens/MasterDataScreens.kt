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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CustomerEntity
import com.example.data.ManufacturerEntity
import com.example.data.MasterTechnicianEntity
import com.example.data.ReportPreparerEntity
import com.example.data.VehicleTypeEntity
import com.example.data.WorkshopManagerEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalFileImage
import com.example.ui.components.SignaturePadDialog
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.viewmodel.AppViewModel
import kotlinx.coroutines.launch

enum class MasterDataCategory {
    MANUFACTURERS,
    CUSTOMERS,
    VEHICLE_TYPES,
    TECHNICIANS,
    REPORT_PREPARERS,
    WORKSHOP_MANAGERS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterDataHubScreen(
    manufacturersCount: Int,
    customersCount: Int,
    vehicleTypesCount: Int,
    techniciansCount: Int,
    preparersCount: Int,
    managersCount: Int,
    onOpenCategory: (MasterDataCategory) -> Unit,
    onOpenCompanyInfo: () -> Unit,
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
                    icon = Icons.Outlined.Store,
                    title = s.companyInfoTitle,
                    count = s.companyInfoSubtitle,
                    tag = "master_open_company_info",
                    onClick = onOpenCompanyInfo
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
            item {
                MasterHubTile(
                    icon = Icons.Outlined.Badge,
                    title = s.reportPreparersTitle,
                    count = "$preparersCount ${s.entriesCountSuffix}",
                    tag = "master_open_preparers",
                    onClick = { onOpenCategory(MasterDataCategory.REPORT_PREPARERS) }
                )
            }
            item {
                MasterHubTile(
                    icon = Icons.Outlined.ManageAccounts,
                    title = s.workshopManagersTitle,
                    count = "$managersCount ${s.entriesCountSuffix}",
                    tag = "master_open_managers",
                    onClick = { onOpenCategory(MasterDataCategory.WORKSHOP_MANAGERS) }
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
    val signaturePath: String? = null,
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
    reportPreparers: List<ReportPreparerEntity>,
    workshopManagers: List<WorkshopManagerEntity>,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    BackHandler { onBack() }

    val screenTitle = when (category) {
        MasterDataCategory.MANUFACTURERS -> s.manufacturersTitle
        MasterDataCategory.CUSTOMERS -> s.customersTitle
        MasterDataCategory.VEHICLE_TYPES -> s.vehicleTypesTitle
        MasterDataCategory.TECHNICIANS -> s.techniciansMasterTitle
        MasterDataCategory.REPORT_PREPARERS -> s.reportPreparersTitle
        MasterDataCategory.WORKSHOP_MANAGERS -> s.workshopManagersTitle
    }
    val supportsSignature = category == MasterDataCategory.TECHNICIANS ||
        category == MasterDataCategory.REPORT_PREPARERS ||
        category == MasterDataCategory.WORKSHOP_MANAGERS
    val showJobTitle = supportsSignature

    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<GenericMasterRow?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<GenericMasterRow?>(null) }
    var blockedDeleteMessage by remember { mutableStateOf<String?>(null) }

    // Direct quick signature update target from list card
    var quickSignRowId by remember { mutableStateOf<Long?>(null) }

    val allRows = remember(category, manufacturers, customers, vehicleTypes, technicians, reportPreparers, workshopManagers) {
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
                GenericMasterRow(it.id, it.nameAr, it.nameEn, it.jobTitleAr, it.jobTitleEn, it.signaturePath, it.isActive, it.isDefault)
            }
            MasterDataCategory.REPORT_PREPARERS -> reportPreparers.map {
                GenericMasterRow(it.id, it.nameAr, it.nameEn, it.jobTitleAr, it.jobTitleEn, it.signaturePath, it.isActive, it.isDefault)
            }
            MasterDataCategory.WORKSHOP_MANAGERS -> workshopManagers.map {
                GenericMasterRow(it.id, it.nameAr, it.nameEn, it.jobTitleAr, it.jobTitleEn, it.signaturePath, it.isActive, it.isDefault)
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
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        if (showJobTitle && jobDisplay.isNotBlank()) {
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
                                                MasterDataCategory.REPORT_PREPARERS -> reportPreparers.firstOrNull { it.id == row.id }?.let(viewModel::toggleReportPreparerActive)
                                                MasterDataCategory.WORKSHOP_MANAGERS -> workshopManagers.firstOrNull { it.id == row.id }?.let(viewModel::toggleWorkshopManagerActive)
                                            }
                                        }
                                    )
                                }

                                // Saved Signature Preview for Technicians, Preparers & Workshop Managers
                                if (supportsSignature) {
                                    val sigPath = row.signaturePath
                                    if (!sigPath.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(66.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .padding(4.dp)
                                        ) {
                                            LocalFileImage(
                                                path = sigPath,
                                                mediaStorage = viewModel.mediaStorage,
                                                contentDescription = s.signatureLabel,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                                        if (supportsSignature) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (!row.signaturePath.isNullOrBlank()) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = if (!row.signaturePath.isNullOrBlank()) s.savedSignatureBadge else s.noSavedSignatureHint,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        } else if (row.isDefault) {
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
                                        if (supportsSignature) {
                                            IconButton(onClick = { quickSignRowId = row.id }) {
                                                Icon(
                                                    Icons.Outlined.Draw,
                                                    contentDescription = if (row.signaturePath.isNullOrBlank()) s.addSignatureBtn else s.updateSignatureBtn,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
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

    // Quick Signature Pad directly from a personnel card
    val qId = quickSignRowId
    if (qId != null) {
        SignaturePadDialog(
            onSave = { bmp ->
                quickSignRowId = null
                scope.launch {
                    val savedPath = viewModel.saveSignature(bmp)
                    bmp.recycle()
                    if (savedPath != null) {
                        when (category) {
                            MasterDataCategory.TECHNICIANS -> technicians.firstOrNull { it.id == qId }?.let {
                                viewModel.saveMasterTechnician(it.copy(signaturePath = savedPath))
                            }
                            MasterDataCategory.REPORT_PREPARERS -> reportPreparers.firstOrNull { it.id == qId }?.let {
                                viewModel.saveReportPreparer(it.copy(signaturePath = savedPath))
                            }
                            MasterDataCategory.WORKSHOP_MANAGERS -> workshopManagers.firstOrNull { it.id == qId }?.let {
                                viewModel.saveWorkshopManager(it.copy(signaturePath = savedPath))
                            }
                            else -> Unit
                        }
                    }
                }
            },
            onDismiss = { quickSignRowId = null }
        )
    }

    if (showFormDialog) {
        val current = editingItem
        MasterEntryFormDialog(
            showJobTitle = showJobTitle,
            supportsSignature = supportsSignature,
            viewModel = viewModel,
            existing = current,
            onSave = { nameAr, nameEn, jobAr, jobEn, sigPath ->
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
                                .copy(nameAr = nameAr, nameEn = nameEn, jobTitleAr = jobAr, jobTitleEn = jobEn, signaturePath = sigPath)
                        )
                    }
                    MasterDataCategory.REPORT_PREPARERS -> {
                        val orig = current?.let { c -> reportPreparers.firstOrNull { it.id == c.id } }
                        viewModel.saveReportPreparer(
                            (orig ?: ReportPreparerEntity(nameAr = nameAr, nameEn = nameEn, jobTitleAr = jobAr, jobTitleEn = jobEn))
                                .copy(nameAr = nameAr, nameEn = nameEn, jobTitleAr = jobAr, jobTitleEn = jobEn, signaturePath = sigPath)
                        )
                    }
                    MasterDataCategory.WORKSHOP_MANAGERS -> {
                        val orig = current?.let { c -> workshopManagers.firstOrNull { it.id == c.id } }
                        viewModel.saveWorkshopManager(
                            (orig ?: WorkshopManagerEntity(nameAr = nameAr, nameEn = nameEn, jobTitleAr = jobAr, jobTitleEn = jobEn))
                                .copy(nameAr = nameAr, nameEn = nameEn, jobTitleAr = jobAr, jobTitleEn = jobEn, signaturePath = sigPath)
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
                    MasterDataCategory.REPORT_PREPARERS -> reportPreparers.firstOrNull { it.id == del.id }?.let {
                        viewModel.tryDeleteReportPreparer(it) { msg -> blockedDeleteMessage = msg }
                    }
                    MasterDataCategory.WORKSHOP_MANAGERS -> workshopManagers.firstOrNull { it.id == del.id }?.let {
                        viewModel.tryDeleteWorkshopManager(it) { msg -> blockedDeleteMessage = msg }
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
    showJobTitle: Boolean,
    supportsSignature: Boolean,
    viewModel: AppViewModel,
    existing: GenericMasterRow?,
    onSave: (nameAr: String, nameEn: String, jobAr: String, jobEn: String, signaturePath: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var nameAr by remember { mutableStateOf(existing?.nameAr ?: "") }
    var nameEn by remember { mutableStateOf(existing?.nameEn ?: "") }
    var jobAr by remember { mutableStateOf(existing?.jobTitleAr ?: "") }
    var jobEn by remember { mutableStateOf(existing?.jobTitleEn ?: "") }
    var signaturePath by remember { mutableStateOf(existing?.signaturePath) }
    var showSigPad by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) s.newEntryTitle else s.editEntryTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                if (showJobTitle) {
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

                if (supportsSignature) {
                    Text(s.signatureLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    val sp = signaturePath
                    if (!sp.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .padding(6.dp)
                        ) {
                            LocalFileImage(
                                path = sp,
                                mediaStorage = viewModel.mediaStorage,
                                contentDescription = s.signatureLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showSigPad = true },
                            modifier = Modifier.weight(1f).testTag("master_dialog_sign_button")
                        ) {
                            Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (sp.isNullOrBlank()) s.addSignatureBtn else s.updateSignatureBtn, maxLines = 1)
                        }
                        if (!sp.isNullOrBlank()) {
                            TextButton(onClick = { signaturePath = null }) {
                                Text(s.clear, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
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
                    onSave(nameAr, nameEn, jobAr, jobEn, signaturePath)
                },
                modifier = Modifier.testTag("master_save_entry_button")
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )

    if (showSigPad) {
        SignaturePadDialog(
            onSave = { bmp ->
                showSigPad = false
                scope.launch {
                    val savedPath = viewModel.saveSignature(bmp)
                    bmp.recycle()
                    if (savedPath != null) signaturePath = savedPath
                }
            },
            onDismiss = { showSigPad = false }
        )
    }
}
