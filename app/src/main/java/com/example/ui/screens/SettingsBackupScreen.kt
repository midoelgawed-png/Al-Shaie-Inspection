package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ThemeMode
import com.example.i18n.LocalAppStrings
import com.example.ui.components.IndustrialSectionCard
import com.example.ui.components.KeyValueRow

@Composable
fun SettingsBackupScreen(
    currentLanguage: AppLanguage,
    themeMode: ThemeMode,
    lastBackupFormatted: String,
    reminderDays: Int,
    onOpenMasterData: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onReminderDaysChange: (Int) -> Unit,
    onExportBackupSave: () -> Unit,
    onExportBackupShare: () -> Unit,
    onImportBackup: () -> Unit
) {
    val s = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = s.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Master Data Management Section
        item {
            IndustrialSectionCard(title = s.masterDataTitle, icon = Icons.Outlined.ListAlt) {
                Text(
                    text = s.masterDataSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenMasterData,
                    modifier = Modifier.fillMaxWidth().testTag("open_master_data_button")
                ) {
                    Icon(Icons.Outlined.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.masterDataTitle)
                }
            }
        }

        // Language
        item {
            IndustrialSectionCard(title = s.languageSection, icon = Icons.Outlined.Language) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = currentLanguage == AppLanguage.ARABIC,
                        onClick = { onLanguageChange(AppLanguage.ARABIC) },
                        label = { Text(s.arabicLabel) },
                        modifier = Modifier.weight(1f).testTag("settings_lang_ar")
                    )
                    FilterChip(
                        selected = currentLanguage == AppLanguage.ENGLISH,
                        onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                        label = { Text(s.englishLabel) },
                        modifier = Modifier.weight(1f).testTag("settings_lang_en")
                    )
                }
            }
        }

        // Appearance
        item {
            IndustrialSectionCard(title = s.appearanceSection, icon = Icons.Outlined.DarkMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                        label = { Text(s.themeLight) },
                        modifier = Modifier.weight(1f).testTag("settings_theme_light")
                    )
                    FilterChip(
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { onThemeModeChange(ThemeMode.DARK) },
                        label = { Text(s.themeDark) },
                        modifier = Modifier.weight(1f).testTag("settings_theme_dark")
                    )
                    FilterChip(
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text(s.themeSystem) },
                        modifier = Modifier.weight(1f).testTag("settings_theme_system")
                    )
                }
            }
        }

        // Backup & Restore
        item {
            IndustrialSectionCard(title = s.backupSection, icon = Icons.Outlined.Backup) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KeyValueRow(s.lastBackupLabel, lastBackupFormatted)
                        Text(
                            text = s.backupScopeInfoV2,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Button(
                    onClick = onExportBackupSave,
                    modifier = Modifier.fillMaxWidth().testTag("export_backup_save_button")
                ) {
                    Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.exportBackupBtn)
                }
                OutlinedButton(
                    onClick = onExportBackupShare,
                    modifier = Modifier.fillMaxWidth().testTag("export_backup_share_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.shareOtherApps)
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.fillMaxWidth().testTag("import_backup_button")
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.importBackupBtn)
                }

                Text(
                    text = s.reminderIntervalLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to s.reminderOff, 3 to s.reminderEveryDays(3), 7 to s.reminderEveryDays(7), 30 to s.reminderEveryDays(30))
                        .forEach { (days, label) ->
                            FilterChip(
                                selected = reminderDays == days,
                                onClick = { onReminderDaysChange(days) },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                }
            }
        }

        // About
        item {
            IndustrialSectionCard(title = s.aboutSection, icon = Icons.Outlined.Info) {
                Text(
                    text = s.companyFullBanner,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = s.offlineStorageNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = s.versionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
