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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomerEntity
import com.example.data.InspectionReport
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ResolvedStatusBadge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsHistoryScreen(
    reports: List<InspectionReport>,
    customers: List<CustomerEntity>,
    onNewReport: () -> Unit,
    onOpenDetail: (InspectionReport) -> Unit,
    onEditReport: (InspectionReport) -> Unit,
    onDuplicateReport: (InspectionReport) -> Unit,
    onDeleteReport: (InspectionReport) -> Unit,
    onExportAllExcel: (List<InspectionReport>) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var selectedMake by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var reportToDelete by remember { mutableStateOf<InspectionReport?>(null) }

    val availableMakes = remember(reports, lang) {
        reports.map { it.displayMake(lang).trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredReports = remember(reports, searchQuery, selectedCustomerId, selectedMake, selectedDate, lang) {
        val q = searchQuery.trim().lowercase()
        reports.filter { r ->
            val makeDisplay = r.displayMake(lang)
            val custDisplay = r.displayCustomer(lang)
            val typeDisplay = r.displayVehicleType(lang)
            val matchesQuery = q.isEmpty() ||
                r.plateNumber.lowercase().contains(q) ||
                r.reportNumber.lowercase().contains(q) ||
                makeDisplay.lowercase().contains(q) ||
                r.vehicleModel.lowercase().contains(q) ||
                custDisplay.lowercase().contains(q) ||
                typeDisplay.lowercase().contains(q) ||
                r.customerNameAr.lowercase().contains(q) ||
                r.customerNameEn.lowercase().contains(q) ||
                r.dateOfRepair.contains(q)
            val matchesCustomer = selectedCustomerId == null || r.customerId == selectedCustomerId
            val matchesMake = selectedMake == null || makeDisplay.equals(selectedMake, ignoreCase = true)
            val matchesDate = selectedDate == null || r.dateOfRepair == selectedDate
            matchesQuery && matchesCustomer && matchesMake && matchesDate
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewReport,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("history_new_report_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = s.newReportBtn)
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.reportsHistoryTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (filteredReports.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onExportAllExcel(filteredReports) },
                            modifier = Modifier.testTag("export_all_excel_button")
                        ) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.exportAllExcel, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.searchReportsHint) },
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
                    modifier = Modifier.fillMaxWidth().testTag("search_reports_input")
                )

                // Date + Make Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedDate != null,
                        onClick = { if (selectedDate != null) selectedDate = null else showDatePicker = true },
                        label = { Text(selectedDate ?: s.filterByDate) },
                        leadingIcon = {
                            Icon(
                                if (selectedDate != null) Icons.Outlined.Close else Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = selectedMake == null,
                        onClick = { selectedMake = null },
                        label = { Text(s.filterAllMakes) }
                    )
                    availableMakes.forEach { make ->
                        FilterChip(
                            selected = selectedMake == make,
                            onClick = { selectedMake = if (selectedMake == make) null else make },
                            label = { Text(make) }
                        )
                    }
                }

                // Customer Filter Row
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
                if (filteredReports.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Description,
                            title = if (reports.isEmpty()) s.noReportsYetTitle else s.noMatchingReports,
                            subtitle = if (reports.isEmpty()) s.noReportsYetDesc else null,
                            actionLabel = if (reports.isEmpty()) s.newReportBtn else null,
                            onAction = if (reports.isEmpty()) onNewReport else null
                        )
                    }
                } else {
                    items(filteredReports, key = { it.id }) { report ->
                        val leadTech = report.technicians.firstOrNull()?.displayName(lang)?.ifBlank { report.preparedBy } ?: report.preparedBy
                        val customerDisplay = report.displayCustomer(lang)
                        val typeDisplay = report.displayVehicleType(lang)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(report) }
                                .testTag("history_report_card_${report.id}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = report.reportNumber,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    ResolvedStatusBadge(status = report.faultResolvedStatus)
                                }
                                Text(
                                    text = "${report.displayMake(lang)} ${report.vehicleModel}  •  ${report.plateNumber}".trim(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (customerDisplay.isNotBlank() || typeDisplay.isNotBlank()) {
                                    val line = listOfNotNull(
                                        customerDisplay.takeIf { it.isNotBlank() },
                                        typeDisplay.takeIf { it.isNotBlank() }
                                    ).joinToString("  •  ")
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val summary = report.confirmedRootCause.ifBlank { report.customerComplaint }
                                if (summary.isNotBlank()) {
                                    Text(
                                        text = "${s.faultSummaryLabel}: $summary",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = report.dateOfRepair,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (leadTech.isNotBlank()) {
                                            Text(
                                                text = "${s.leadTechLabel}: $leadTech",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { onEditReport(report) }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = s.edit, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { onDuplicateReport(report) }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = s.duplicate, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { reportToDelete = report }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = s.delete,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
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
    }

    if (showDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        selectedDate = sdf.format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text(s.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(s.cancel) }
            }
        ) { DatePicker(state = state) }
    }

    val pendingDelete = reportToDelete
    if (pendingDelete != null) {
        ConfirmActionDialog(
            title = s.deleteReportConfirmTitle,
            message = s.deleteReportConfirmMsg,
            confirmText = s.delete,
            cancelText = s.cancel,
            isDestructive = true,
            onConfirm = {
                reportToDelete = null
                onDeleteReport(pendingDelete)
            },
            onDismiss = { reportToDelete = null }
        )
    }
}
