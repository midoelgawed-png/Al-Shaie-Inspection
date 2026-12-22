package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.data.VehicleEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ExportShareBottomSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.MasterDataCategory
import com.example.ui.screens.MasterDataHubScreen
import com.example.ui.screens.MasterDataListScreen
import com.example.ui.screens.ReportDetailScreen
import com.example.ui.screens.ReportFormScreen
import com.example.ui.screens.ReportsHistoryScreen
import com.example.ui.screens.SettingsBackupScreen
import com.example.ui.screens.VehicleRegistryScreen
import com.example.ui.theme.ShaieInspectTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ExportUiState
import java.io.File

private enum class MainTab { DASHBOARD, REPORTS, VEHICLES, SETTINGS }

private sealed class AppRoute {
    data class Tabs(val tab: MainTab) : AppRoute()
    data class ReportDetail(val reportId: Long) : AppRoute()
    data class ReportForm(val reportId: Long? = null, val preselectedVehicle: VehicleEntity? = null) : AppRoute()
    data object MasterDataHub : AppRoute()
    data class MasterDataList(val category: MasterDataCategory) : AppRoute()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShaieInspectApp()
        }
    }
}

@Composable
private fun ShaieInspectApp(viewModel: AppViewModel = viewModel()) {
    val hasSelectedLang by viewModel.hasSelectedLanguage.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    // Master Data StateFlows
    val manufacturers by viewModel.manufacturers.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val vehicleTypes by viewModel.vehicleTypes.collectAsStateWithLifecycle()
    val masterTechnicians by viewModel.masterTechnicians.collectAsStateWithLifecycle()

    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
    val reminderDays by viewModel.reminderIntervalDays.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val pendingBackup by viewModel.pendingBackup.collectAsStateWithLifecycle()

    val strings = remember(language) { stringsFor(language) }
    val layoutDir = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    var route by remember { mutableStateOf<AppRoute>(AppRoute.Tabs(MainTab.DASHBOARD)) }
    var lastTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var pendingBackupFileForSave by remember { mutableStateOf<File?>(null) }

    val saveExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null) viewModel.saveExportedFileToUri(uri)
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val f = pendingBackupFileForSave
        pendingBackupFileForSave = null
        if (uri != null && f != null) viewModel.saveBackupFileToUri(f, uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.inspectBackupUri(uri)
    }

    ShaieInspectTheme(themeMode = themeMode) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalAppLanguage provides language,
            LocalLayoutDirection provides layoutDir
        ) {
            if (!hasSelectedLang) {
                LanguageSelectionScreen(
                    initialLanguage = language,
                    onConfirmLanguage = { chosen -> viewModel.setLanguage(chosen, markSelected = true) }
                )
            } else {
                when (val current = route) {
                    AppRoute.MasterDataHub -> {
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing
                        ) { _ ->
                            MasterDataHubScreen(
                                manufacturersCount = manufacturers.size,
                                customersCount = customers.size,
                                vehicleTypesCount = vehicleTypes.size,
                                techniciansCount = masterTechnicians.size,
                                onOpenCategory = { cat -> route = AppRoute.MasterDataList(cat) },
                                onBack = { route = AppRoute.Tabs(MainTab.SETTINGS) }
                            )
                        }
                    }

                    is AppRoute.MasterDataList -> {
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing
                        ) { _ ->
                            MasterDataListScreen(
                                category = current.category,
                                manufacturers = manufacturers,
                                customers = customers,
                                vehicleTypes = vehicleTypes,
                                technicians = masterTechnicians,
                                viewModel = viewModel,
                                onBack = { route = AppRoute.MasterDataHub }
                            )
                        }
                    }

                    is AppRoute.ReportForm -> {
                        val existing = current.reportId?.let { id -> reports.firstOrNull { it.id == id } }
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing
                        ) { _ ->
                            ReportFormScreen(
                                existingReport = existing,
                                preselectedVehicle = current.preselectedVehicle,
                                vehicles = vehicles,
                                manufacturers = manufacturers,
                                customers = customers,
                                vehicleTypes = vehicleTypes,
                                masterTechnicians = masterTechnicians,
                                currentLanguage = language,
                                viewModel = viewModel,
                                onSaved = { savedId -> route = AppRoute.ReportDetail(savedId) },
                                onBack = {
                                    route = if (existing != null) AppRoute.ReportDetail(existing.id)
                                    else AppRoute.Tabs(lastTab)
                                }
                            )
                        }
                    }

                    is AppRoute.ReportDetail -> {
                        val report = reports.firstOrNull { it.id == current.reportId }
                        if (report == null) {
                            route = AppRoute.Tabs(lastTab)
                        } else {
                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets.safeDrawing
                            ) { _ ->
                                ReportDetailScreen(
                                    report = report,
                                    mediaStorage = viewModel.mediaStorage,
                                    onEdit = { route = AppRoute.ReportForm(reportId = report.id) },
                                    onDuplicate = {
                                        viewModel.duplicateReport(report) { newId -> route = AppRoute.ReportDetail(newId) }
                                    },
                                    onDelete = {
                                        viewModel.deleteReport(report) { route = AppRoute.Tabs(lastTab) }
                                    },
                                    onExportPdf = { includePhotos -> viewModel.exportReportPdf(report, includePhotos) },
                                    onExportExcel = { viewModel.exportSingleReportExcel(report) },
                                    onBack = { route = AppRoute.Tabs(lastTab) }
                                )
                            }
                        }
                    }

                    is AppRoute.Tabs -> {
                        val activeTab = current.tab
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp
                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets.safeDrawing,
                                bottomBar = {
                                    if (!useRail) {
                                        NavigationBar {
                                            MainTab.entries.forEach { tab ->
                                                val selected = activeTab == tab
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { lastTab = tab; route = AppRoute.Tabs(tab) },
                                                    icon = { Icon(tabIcon(tab, selected), contentDescription = tabLabel(tab, strings)) },
                                                    label = { Text(tabLabel(tab, strings), maxLines = 1) },
                                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { padding ->
                                Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                                    if (useRail) {
                                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                            MainTab.entries.forEach { tab ->
                                                val selected = activeTab == tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { lastTab = tab; route = AppRoute.Tabs(tab) },
                                                    icon = { Icon(tabIcon(tab, selected), contentDescription = tabLabel(tab, strings)) },
                                                    label = { Text(tabLabel(tab, strings)) }
                                                )
                                            }
                                        }
                                    }

                                    when (activeTab) {
                                        MainTab.DASHBOARD -> DashboardScreen(
                                            stats = stats,
                                            recentReports = reports,
                                            onNewReport = { lastTab = MainTab.DASHBOARD; route = AppRoute.ReportForm() },
                                            onOpenReportsHistory = { lastTab = MainTab.REPORTS; route = AppRoute.Tabs(MainTab.REPORTS) },
                                            onOpenVehicles = { lastTab = MainTab.VEHICLES; route = AppRoute.Tabs(MainTab.VEHICLES) },
                                            onOpenSettings = { lastTab = MainTab.SETTINGS; route = AppRoute.Tabs(MainTab.SETTINGS) },
                                            onOpenReportDetail = { r -> lastTab = MainTab.DASHBOARD; route = AppRoute.ReportDetail(r.id) }
                                        )

                                        MainTab.REPORTS -> ReportsHistoryScreen(
                                            reports = reports,
                                            customers = customers,
                                            onNewReport = { lastTab = MainTab.REPORTS; route = AppRoute.ReportForm() },
                                            onOpenDetail = { r -> lastTab = MainTab.REPORTS; route = AppRoute.ReportDetail(r.id) },
                                            onEditReport = { r -> lastTab = MainTab.REPORTS; route = AppRoute.ReportForm(reportId = r.id) },
                                            onDuplicateReport = { r ->
                                                viewModel.duplicateReport(r) { newId -> route = AppRoute.ReportDetail(newId) }
                                            },
                                            onDeleteReport = { r -> viewModel.deleteReport(r) },
                                            onExportAllExcel = { list -> viewModel.exportMultipleReportsExcel(list) }
                                        )

                                        MainTab.VEHICLES -> VehicleRegistryScreen(
                                            vehicles = vehicles,
                                            reports = reports,
                                            manufacturers = manufacturers,
                                            customers = customers,
                                            vehicleTypes = vehicleTypes,
                                            viewModel = viewModel,
                                            onOpenReport = { r -> lastTab = MainTab.VEHICLES; route = AppRoute.ReportDetail(r.id) },
                                            onCreateReportForTruck = { v -> lastTab = MainTab.VEHICLES; route = AppRoute.ReportForm(preselectedVehicle = v) }
                                        )

                                        MainTab.SETTINGS -> SettingsBackupScreen(
                                            currentLanguage = language,
                                            themeMode = themeMode,
                                            lastBackupFormatted = viewModel.formatDateTime(lastBackupTime),
                                            reminderDays = reminderDays,
                                            onOpenMasterData = { lastTab = MainTab.SETTINGS; route = AppRoute.MasterDataHub },
                                            onLanguageChange = { viewModel.setLanguage(it, markSelected = true) },
                                            onThemeModeChange = { viewModel.setThemeMode(it) },
                                            onReminderDaysChange = { viewModel.setReminderIntervalDays(it) },
                                            onExportBackupSave = {
                                                viewModel.createBackupForExport { file ->
                                                    pendingBackupFileForSave = file
                                                    saveBackupLauncher.launch(file.name)
                                                }
                                            },
                                            onExportBackupShare = {
                                                viewModel.createBackupForExport { file -> viewModel.shareBackupFile(file) }
                                            },
                                            onImportBackup = {
                                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (exportState !is ExportUiState.Idle) {
                ExportShareBottomSheet(
                    exportState = exportState,
                    onShareTarget = { target -> viewModel.shareExportedFile(target) },
                    onSaveToDevice = {
                        val ready = exportState as? ExportUiState.Ready
                        if (ready != null) saveExportLauncher.launch(ready.file.name)
                    },
                    onDismiss = { viewModel.resetExportState() }
                )
            }

            if (pendingBackup != null) {
                ConfirmActionDialog(
                    title = strings.restoreConfirmTitle,
                    message = strings.restoreConfirmMsg,
                    confirmText = strings.confirm,
                    cancelText = strings.cancel,
                    isDestructive = true,
                    onConfirm = { viewModel.confirmRestoreBackup() },
                    onDismiss = { viewModel.dismissPendingRestore() }
                )
            }
        }
    }
}

private fun tabLabel(tab: MainTab, s: com.example.i18n.AppStrings): String = when (tab) {
    MainTab.DASHBOARD -> s.navDashboard
    MainTab.REPORTS -> s.navReports
    MainTab.VEHICLES -> s.navVehicles
    MainTab.SETTINGS -> s.navSettings
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    MainTab.REPORTS -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
    MainTab.VEHICLES -> if (selected) Icons.Filled.LocalShipping else Icons.Outlined.LocalShipping
    MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
