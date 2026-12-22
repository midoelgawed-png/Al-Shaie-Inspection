package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.CompanyInfoEntity
import com.example.data.CustomerEntity
import com.example.data.DuplicateCheckResult
import com.example.data.InspectionReport
import com.example.data.InspectionRepository
import com.example.data.MaintenanceCardEntity
import com.example.data.ManufacturerEntity
import com.example.data.MasterTechnicianEntity
import com.example.data.MediaStorageManager
import com.example.data.ReportPreparerEntity
import com.example.data.ThemeMode
import com.example.data.VehicleEntity
import com.example.data.VehicleTypeEntity
import com.example.data.WorkshopManagerEntity
import com.example.export.BackupManager
import com.example.export.ExcelExporter
import com.example.export.ParsedBackup
import com.example.export.PdfExporter
import com.example.export.PrintHelper
import com.example.export.RestoreResult
import com.example.export.ShareHelper
import com.example.export.ShareTarget
import com.example.i18n.stringsFor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DashboardStats(
    val totalReports: Int = 0,
    val totalTrucks: Int = 0,
    val reportsToday: Int = 0,
    val recentlyUpdated: Int = 0,
    val backupDue: Boolean = false
)

sealed class ExportUiState {
    data object Idle : ExportUiState()
    data object Generating : ExportUiState()
    data class Ready(val file: File, val mimeType: String, val title: String) : ExportUiState()
    data class Error(val message: String) : ExportUiState()
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val database = AppDatabase.getInstance(context)
    val mediaStorage = MediaStorageManager(context)
    val prefs = AppPreferences(context)
    private val repository = InspectionRepository(
        manufacturerDao = database.manufacturerDao(),
        customerDao = database.customerDao(),
        vehicleTypeDao = database.vehicleTypeDao(),
        masterTechnicianDao = database.masterTechnicianDao(),
        reportPreparerDao = database.reportPreparerDao(),
        workshopManagerDao = database.workshopManagerDao(),
        companyInfoDao = database.companyInfoDao(),
        maintenanceCardDao = database.maintenanceCardDao(),
        vehicleDao = database.vehicleDao(),
        reportDao = database.reportDao(),
        mediaStorage = mediaStorage
    )
    private val pdfExporter = PdfExporter(context, mediaStorage)
    private val excelExporter = ExcelExporter(mediaStorage)
    private val backupManager = BackupManager(context, repository, mediaStorage, prefs)

    val hasSelectedLanguage: StateFlow<Boolean> = prefs.hasSelectedLanguage
    val language: StateFlow<AppLanguage> = prefs.language
    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
    val lastBackupTime: StateFlow<Long> = prefs.lastBackupTime
    val reminderIntervalDays: StateFlow<Int> = prefs.reminderIntervalDays

    // Master Data StateFlows
    val manufacturers: StateFlow<List<ManufacturerEntity>> = repository.manufacturers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vehicleTypes: StateFlow<List<VehicleTypeEntity>> = repository.vehicleTypes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val masterTechnicians: StateFlow<List<MasterTechnicianEntity>> = repository.masterTechnicians
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportPreparers: StateFlow<List<ReportPreparerEntity>> = repository.reportPreparers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workshopManagers: StateFlow<List<WorkshopManagerEntity>> = repository.workshopManagers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val companyInfo: StateFlow<CompanyInfoEntity> = repository.companyInfo
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanyInfoEntity())

    val maintenanceCards: StateFlow<List<MaintenanceCardEntity>> = repository.maintenanceCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Core Data StateFlows
    val vehicles: StateFlow<List<VehicleEntity>> = repository.vehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<InspectionReport>> = repository.reports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<DashboardStats> = combine(
        reports,
        vehicles,
        lastBackupTime,
        reminderIntervalDays
    ) { reportList, vehicleList, _, _ ->
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val weekAgoMs = System.currentTimeMillis() - 7L * 86_400_000L
        val todayCount = reportList.count { r ->
            r.dateOfRepair == todayStr ||
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(r.createdAt)) == todayStr
        }
        val recentCount = reportList.count { it.updatedAt >= weekAgoMs }
        DashboardStats(
            totalReports = reportList.size,
            totalTrucks = vehicleList.size,
            reportsToday = todayCount,
            recentlyUpdated = recentCount,
            backupDue = prefs.isBackupReminderDue(reportList.size)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _pendingBackup = MutableStateFlow<ParsedBackup?>(null)
    val pendingBackup: StateFlow<ParsedBackup?> = _pendingBackup.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        // Initialize default master data strictly once
        viewModelScope.launch {
            repository.ensureDefaultMasterDataSeeded(prefs)
        }
    }

    private fun currentStrings() = stringsFor(language.value)

    fun setLanguage(lang: AppLanguage, markSelected: Boolean = true) = prefs.setLanguage(lang, markSelected)
    fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    fun setReminderIntervalDays(days: Int) = prefs.setReminderIntervalDays(days)
    fun showMessage(msg: String) { _messages.tryEmit(msg) }

    // ==========================================
    // Master Data Management Operations
    // ==========================================

    fun saveManufacturer(item: ManufacturerEntity) {
        viewModelScope.launch {
            repository.saveManufacturer(item)
            _messages.tryEmit(currentStrings().entrySavedMsg)
        }
    }

    fun toggleManufacturerActive(item: ManufacturerEntity) {
        viewModelScope.launch {
            repository.saveManufacturer(item.copy(isActive = !item.isActive))
        }
    }

    fun tryDeleteManufacturer(item: ManufacturerEntity, onBlocked: (String) -> Unit) {
        viewModelScope.launch {
            if (repository.canDeleteManufacturer(item.id)) {
                repository.deleteManufacturer(item)
                _messages.tryEmit(currentStrings().entryDeletedMsg)
            } else {
                onBlocked(currentStrings().cannotDeleteLinkedMsg)
            }
        }
    }

    fun saveCustomer(item: CustomerEntity) {
        viewModelScope.launch {
            repository.saveCustomer(item)
            _messages.tryEmit(currentStrings().entrySavedMsg)
        }
    }

    fun toggleCustomerActive(item: CustomerEntity) {
        viewModelScope.launch {
            repository.saveCustomer(item.copy(isActive = !item.isActive))
        }
    }

    fun tryDeleteCustomer(item: CustomerEntity, onBlocked: (String) -> Unit) {
        viewModelScope.launch {
            if (repository.canDeleteCustomer(item.id)) {
                repository.deleteCustomer(item)
                _messages.tryEmit(currentStrings().entryDeletedMsg)
            } else {
                onBlocked(currentStrings().cannotDeleteLinkedMsg)
            }
        }
    }

    fun saveVehicleType(item: VehicleTypeEntity) {
        viewModelScope.launch {
            repository.saveVehicleType(item)
            _messages.tryEmit(currentStrings().entrySavedMsg)
        }
    }

    fun toggleVehicleTypeActive(item: VehicleTypeEntity) {
        viewModelScope.launch {
            repository.saveVehicleType(item.copy(isActive = !item.isActive))
        }
    }

    fun tryDeleteVehicleType(item: VehicleTypeEntity, onBlocked: (String) -> Unit) {
        viewModelScope.launch {
            if (repository.canDeleteVehicleType(item.id)) {
                repository.deleteVehicleType(item)
                _messages.tryEmit(currentStrings().entryDeletedMsg)
            } else {
                onBlocked(currentStrings().cannotDeleteLinkedMsg)
            }
        }
    }

    fun saveMasterTechnician(item: MasterTechnicianEntity) {
        viewModelScope.launch {
            repository.saveMasterTechnician(item)
            _messages.tryEmit(currentStrings().entrySavedMsg)
        }
    }

    fun toggleMasterTechnicianActive(item: MasterTechnicianEntity) {
        viewModelScope.launch {
            repository.saveMasterTechnician(item.copy(isActive = !item.isActive))
        }
    }

    fun tryDeleteMasterTechnician(item: MasterTechnicianEntity, onBlocked: (String) -> Unit) {
        viewModelScope.launch {
            if (repository.canDeleteMasterTechnician(item.id)) {
                repository.deleteMasterTechnician(item)
                _messages.tryEmit(currentStrings().entryDeletedMsg)
            } else {
                onBlocked(currentStrings().cannotDeleteTechLinkedMsg)
            }
        }
    }

    fun saveReportPreparer(item: ReportPreparerEntity) {
        viewModelScope.launch {
            repository.saveReportPreparer(item)
            _messages.tryEmit(currentStrings().entrySavedMsg)
        }
    }

    fun toggleReportPreparerActive(item: ReportPreparerEntity) {
        viewModelScope.launch {
            repository.saveReportPreparer(item.copy(isActive = !item.isActive))
        }
    }

    fun tryDeleteReportPreparer(item: ReportPreparerEntity, onBlocked: (String) -> Unit) {
        viewModelScope.launch {
            if (repository.canDeleteReportPreparer(item.id)) {
                repository.deleteReportPreparer(item)
                _messages.tryEmit(currentStrings().entryDeletedMsg)
            } else {
                onBlocked(currentStrings().cannotDeletePersonnelLinkedMsg)
            }
        }
    }

    fun saveWorkshopManager(item: WorkshopManagerEntity) {
        viewModelScope.launch {
            repository.saveWorkshopManager(item)
            _messages.tryEmit(currentStrings().entrySavedMsg)
        }
    }

    fun toggleWorkshopManagerActive(item: WorkshopManagerEntity) {
        viewModelScope.launch {
            repository.saveWorkshopManager(item.copy(isActive = !item.isActive))
        }
    }

    fun tryDeleteWorkshopManager(item: WorkshopManagerEntity, onBlocked: (String) -> Unit) {
        viewModelScope.launch {
            if (repository.canDeleteWorkshopManager(item.id)) {
                repository.deleteWorkshopManager(item)
                _messages.tryEmit(currentStrings().entryDeletedMsg)
            } else {
                onBlocked(currentStrings().cannotDeletePersonnelLinkedMsg)
            }
        }
    }

    // Company Info & Logo
    fun saveCompanyInfo(info: CompanyInfoEntity) {
        viewModelScope.launch {
            repository.saveCompanyInfo(info)
            _messages.tryEmit(currentStrings().companyInfoSavedMsg)
        }
    }

    suspend fun saveLogoFromUri(uri: Uri): String? = mediaStorage.saveLogoFromUri(uri)
    suspend fun downloadLogoFromUrl(rawUrl: String): String? = mediaStorage.downloadAndSaveLogo(rawUrl)

    // Maintenance Card
    suspend fun saveMaintenanceCard(card: MaintenanceCardEntity, showToast: Boolean = true): Long {
        val id = repository.saveMaintenanceCard(card)
        if (showToast) {
            _messages.tryEmit(currentStrings().driverInfoSavedMsg)
        }
        return id
    }

    // ==========================================
    // Vehicles
    // ==========================================

    suspend fun checkVehicleDuplicate(plate: String, vin: String, excludeId: Long = 0L): DuplicateCheckResult =
        repository.checkVehicleDuplicate(plate, vin, excludeId)

    suspend fun saveVehicle(vehicle: VehicleEntity): Long {
        val id = repository.saveVehicle(vehicle)
        _messages.tryEmit(currentStrings().truckSavedMsg)
        return id
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            repository.deleteVehicle(vehicle)
            _messages.tryEmit(currentStrings().truckDeletedMsg)
        }
    }

    // ==========================================
    // Reports
    // ==========================================

    suspend fun nextReportNumber(): String = repository.generateNextReportNumber()

    suspend fun saveReport(report: InspectionReport): Long {
        val id = repository.saveReport(report)
        _messages.tryEmit(currentStrings().reportSavedMsg)
        return id
    }

    fun duplicateReport(report: InspectionReport, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val newId = repository.duplicateReport(report)
            _messages.tryEmit(currentStrings().reportDuplicatedMsg)
            onCreated(newId)
        }
    }

    fun deleteReport(report: InspectionReport, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteReport(report)
            _messages.tryEmit(currentStrings().reportDeletedMsg)
            onDeleted()
        }
    }

    // Media
    suspend fun savePhotoFromUri(uri: Uri): String? = mediaStorage.saveImageFromUri(uri)
    suspend fun saveSignature(bitmap: Bitmap): String? = mediaStorage.saveSignatureBitmap(bitmap)
    suspend fun copySignatureSnapshot(sourcePath: String?): String? {
        if (sourcePath.isNullOrBlank()) return null
        return mediaStorage.copyFile(sourcePath, isSignature = true)
    }
    fun createCameraCaptureFile(): File = mediaStorage.createCameraCaptureFile()

    // Exports & PDF Preview
    fun resetExportState() { _exportState.value = ExportUiState.Idle }

    fun generateReportPdf(
        report: InspectionReport,
        includePhotos: Boolean,
        onReady: (File, String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val info = repository.getCompanyInfo()
                val file = pdfExporter.exportReportPdf(report, info, language.value, includePhotos)
                val title = "${currentStrings().appTitle} - ${report.reportNumber}"
                onReady(file, title)
            }.onFailure {
                _messages.tryEmit(currentStrings().exportFailedMsg)
            }
        }
    }

    fun generateMaintenanceCardPdf(
        report: InspectionReport,
        card: MaintenanceCardEntity,
        onReady: (File, String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val info = repository.getCompanyInfo()
                val file = pdfExporter.exportMaintenanceCardPdf(report, card, info, language.value)
                val title = "${currentStrings().maintenanceCardTitle} - ${report.reportNumber}"
                onReady(file, title)
            }.onFailure {
                _messages.tryEmit(currentStrings().exportFailedMsg)
            }
        }
    }

    fun openPdfInShareSheet(file: File, title: String) {
        _exportState.value = ExportUiState.Ready(file, ShareHelper.MIME_PDF, title)
    }

    fun savePdfFileToUri(file: File, destinationUri: Uri) {
        viewModelScope.launch {
            val ok = ShareHelper.copyFileToUri(context, file, destinationUri)
            _messages.tryEmit(if (ok) currentStrings().fileSavedMsg else currentStrings().exportFailedMsg)
        }
    }

    fun printPdfFile(file: File, jobName: String) {
        val ok = PrintHelper.printPdfFile(context, file, jobName)
        if (!ok) {
            _messages.tryEmit(currentStrings().printFailedMsg)
        }
    }

    fun exportReportPdf(report: InspectionReport, includePhotos: Boolean) {
        viewModelScope.launch {
            _exportState.value = ExportUiState.Generating
            runCatching {
                val info = repository.getCompanyInfo()
                val file = pdfExporter.exportReportPdf(report, info, language.value, includePhotos)
                val title = "${currentStrings().appTitle} - ${report.reportNumber}"
                _exportState.value = ExportUiState.Ready(file, ShareHelper.MIME_PDF, title)
            }.onFailure {
                _exportState.value = ExportUiState.Error(currentStrings().exportFailedMsg)
                _messages.tryEmit(currentStrings().exportFailedMsg)
            }
        }
    }

    fun exportSingleReportExcel(report: InspectionReport) {
        viewModelScope.launch {
            _exportState.value = ExportUiState.Generating
            runCatching {
                val file = excelExporter.exportSingleReport(report, language.value)
                val title = "${currentStrings().appTitle} - ${report.reportNumber}"
                _exportState.value = ExportUiState.Ready(file, ShareHelper.MIME_XLSX, title)
            }.onFailure {
                _exportState.value = ExportUiState.Error(currentStrings().exportFailedMsg)
                _messages.tryEmit(currentStrings().exportFailedMsg)
            }
        }
    }

    fun exportMultipleReportsExcel(reportList: List<InspectionReport>) {
        if (reportList.isEmpty()) return
        viewModelScope.launch {
            _exportState.value = ExportUiState.Generating
            runCatching {
                val file = excelExporter.exportMultipleReports(reportList, language.value)
                val title = currentStrings().companyFullBanner
                _exportState.value = ExportUiState.Ready(file, ShareHelper.MIME_XLSX, title)
            }.onFailure {
                _exportState.value = ExportUiState.Error(currentStrings().exportFailedMsg)
                _messages.tryEmit(currentStrings().exportFailedMsg)
            }
        }
    }

    fun shareExportedFile(target: ShareTarget) {
        val state = _exportState.value
        if (state !is ExportUiState.Ready) return
        val s = currentStrings()
        val launchedDirect = ShareHelper.shareFile(
            context = context,
            file = state.file,
            mimeType = state.mimeType,
            title = state.title,
            target = target,
            chooserTitle = s.exportShareSheetTitle
        )
        if (!launchedDirect && target != ShareTarget.OTHER) {
            _messages.tryEmit(s.appNotInstalledMsg)
        }
    }

    fun saveExportedFileToUri(destinationUri: Uri) {
        val state = _exportState.value
        if (state !is ExportUiState.Ready) return
        viewModelScope.launch {
            val ok = ShareHelper.copyFileToUri(context, state.file, destinationUri)
            _messages.tryEmit(if (ok) currentStrings().fileSavedMsg else currentStrings().exportFailedMsg)
        }
    }

    // Backup & Restore
    fun createBackupForExport(onReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val file = backupManager.createBackupFile()
                onReady(file)
            }.onFailure {
                _messages.tryEmit(currentStrings().backupFailedMsg)
            }
        }
    }

    fun saveBackupFileToUri(file: File, destinationUri: Uri) {
        viewModelScope.launch {
            val ok = ShareHelper.copyFileToUri(context, file, destinationUri)
            _messages.tryEmit(if (ok) currentStrings().backupCreatedMsg else currentStrings().backupFailedMsg)
        }
    }

    fun shareBackupFile(file: File) {
        val s = currentStrings()
        ShareHelper.shareFile(
            context = context,
            file = file,
            mimeType = ShareHelper.MIME_JSON,
            title = s.exportBackupBtn,
            target = ShareTarget.OTHER,
            chooserTitle = s.exportBackupBtn
        )
    }

    fun inspectBackupUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = backupManager.parseAndValidateBackup(uri)
            if (parsed == null) {
                _messages.tryEmit(currentStrings().restoreInvalidMsg)
            } else {
                _pendingBackup.value = parsed
            }
        }
    }

    fun dismissPendingRestore() { _pendingBackup.value = null }

    fun confirmRestoreBackup() {
        val backup = _pendingBackup.value ?: return
        _pendingBackup.value = null
        viewModelScope.launch {
            when (backupManager.applyRestore(backup)) {
                is RestoreResult.Success -> _messages.tryEmit(currentStrings().restoreSuccessMsg)
                RestoreResult.InvalidFile -> _messages.tryEmit(currentStrings().restoreInvalidMsg)
            }
        }
    }

    fun formatDateTime(timestamp: Long): String {
        if (timestamp <= 0L) return currentStrings().neverBackedUp
        return SimpleDateFormat("yyyy-MM-dd  HH:mm", Locale.US).format(Date(timestamp))
    }

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
