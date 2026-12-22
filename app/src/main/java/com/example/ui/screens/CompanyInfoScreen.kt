package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContactMail
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.CompanyInfoEntity
import com.example.i18n.LocalAppStrings
import com.example.ui.components.IndustrialSectionCard
import com.example.ui.components.LocalFileImage
import com.example.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyInfoScreen(
    companyInfo: CompanyInfoEntity,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    BackHandler { onBack() }

    var logoUrl by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.logoUrl) }
    var localLogoPath by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.localLogoPath) }
    var isDownloadingLogo by remember { mutableStateOf(false) }

    var nameEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.nameEn) }
    var descEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.descriptionEn) }
    var crEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.crNumberEn) }
    var vatEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.vatNumberEn) }

    var nameAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.nameAr) }
    var descAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.descriptionAr) }
    var crAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.crNumberAr) }
    var vatAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.vatNumberAr) }

    var addressAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.addressAr) }
    var phoneAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.phoneAr) }
    var mobileAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.mobileAr) }
    var emailAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.emailAr) }
    var socialAr by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.socialHandleAr) }

    var addressEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.addressEn) }
    var phoneEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.phoneEn) }
    var mobileEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.mobileEn) }
    var emailEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.emailEn) }
    var socialEn by remember(companyInfo.updatedAt) { mutableStateOf(companyInfo.socialHandleEn) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = viewModel.saveLogoFromUri(uri)
                if (saved != null) {
                    localLogoPath = saved
                    viewModel.showMessage(s.logoSavedMsg)
                }
            }
        }
    }

    fun persist() {
        viewModel.saveCompanyInfo(
            CompanyInfoEntity(
                id = 1L,
                logoUrl = logoUrl.trim(),
                localLogoPath = localLogoPath,
                nameEn = nameEn.trim(),
                descriptionEn = descEn.trim(),
                crNumberEn = crEn.trim(),
                vatNumberEn = vatEn.trim(),
                nameAr = nameAr.trim(),
                descriptionAr = descAr.trim(),
                crNumberAr = crAr.trim(),
                vatNumberAr = vatAr.trim(),
                addressAr = addressAr.trim(),
                phoneAr = phoneAr.trim(),
                mobileAr = mobileAr.trim(),
                emailAr = emailAr.trim(),
                socialHandleAr = socialAr.trim(),
                addressEn = addressEn.trim(),
                phoneEn = phoneEn.trim(),
                mobileEn = mobileEn.trim(),
                emailEn = emailEn.trim(),
                socialHandleEn = socialEn.trim()
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.companyInfoTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("company_info_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val d = CompanyInfoEntity()
                            logoUrl = d.logoUrl
                            nameEn = d.nameEn; descEn = d.descriptionEn; crEn = d.crNumberEn; vatEn = d.vatNumberEn
                            nameAr = d.nameAr; descAr = d.descriptionAr; crAr = d.crNumberAr; vatAr = d.vatNumberAr
                            addressAr = d.addressAr; phoneAr = d.phoneAr; mobileAr = d.mobileAr; emailAr = d.emailAr; socialAr = d.socialHandleAr
                            addressEn = d.addressEn; phoneEn = d.phoneEn; mobileEn = d.mobileEn; emailEn = d.emailEn; socialEn = d.socialHandleEn
                        }
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.resetDefaultsBtn)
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Logo & Offline Cache
            item {
                IndustrialSectionCard(title = s.logoPreviewLabel, icon = Icons.Outlined.Image) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val lp = localLogoPath
                        if (!lp.isNullOrBlank()) {
                            LocalFileImage(
                                path = lp,
                                mediaStorage = viewModel.mediaStorage,
                                contentDescription = s.logoPreviewLabel,
                                contentScale = ContentScale.Fit,
                                maxDimension = 512,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = s.noLogoSelected,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = logoUrl,
                        onValueChange = { logoUrl = it },
                        label = { Text(s.logoUrlLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("company_logo_url_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (isDownloadingLogo || logoUrl.isBlank()) return@Button
                                isDownloadingLogo = true
                                scope.launch {
                                    val saved = viewModel.downloadLogoFromUrl(logoUrl)
                                    isDownloadingLogo = false
                                    if (saved != null) {
                                        localLogoPath = saved
                                        viewModel.showMessage(s.logoSavedMsg)
                                    } else {
                                        viewModel.showMessage(s.logoDownloadFailedMsg)
                                    }
                                }
                            },
                            enabled = !isDownloadingLogo && logoUrl.isNotBlank(),
                            modifier = Modifier.weight(1f).testTag("company_logo_download_btn")
                        ) {
                            if (isDownloadingLogo) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isDownloadingLogo) s.downloadingMsg else s.downloadLogoBtn, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                logoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f).testTag("company_logo_pick_btn")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.pickLogoFromDeviceBtn, maxLines = 1)
                        }
                    }

                    if (!localLogoPath.isNullOrBlank()) {
                        TextButton(
                            onClick = { localLogoPath = null },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.removeLogoBtn, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Upper Header – English (Left) & Arabic (Right)
            item {
                IndustrialSectionCard(title = s.upperHeaderSectionTitle, icon = Icons.Outlined.Business) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.leftEnglishSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(s.companyNameEnLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text(s.companyDescEnLabel) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = crEn, onValueChange = { crEn = it }, label = { Text(s.crNumberLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = vatEn, onValueChange = { vatEn = it }, label = { Text(s.vatNumberLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.rightArabicSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(s.companyNameArLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = descAr, onValueChange = { descAr = it }, label = { Text(s.companyDescArLabel) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = crAr, onValueChange = { crAr = it }, label = { Text(s.crNumberLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = vatAr, onValueChange = { vatAr = it }, label = { Text(s.vatNumberLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            }

            // Lower Footer – Contact Information (Arabic Right + English Left)
            item {
                IndustrialSectionCard(title = s.lowerFooterSectionTitle, icon = Icons.Outlined.ContactMail) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.rightArabicSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedTextField(value = addressAr, onValueChange = { addressAr = it }, label = { Text(s.addressLabel) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = phoneAr, onValueChange = { phoneAr = it }, label = { Text(s.telephoneLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mobileAr, onValueChange = { mobileAr = it }, label = { Text(s.mobileLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = emailAr, onValueChange = { emailAr = it }, label = { Text(s.emailLabel) }, singleLine = true, modifier = Modifier.weight(1.3f))
                        OutlinedTextField(value = socialAr, onValueChange = { socialAr = it }, label = { Text(s.socialMediaLabel) }, singleLine = true, modifier = Modifier.weight(0.9f))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.leftEnglishSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedTextField(value = addressEn, onValueChange = { addressEn = it }, label = { Text(s.addressLabel) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = phoneEn, onValueChange = { phoneEn = it }, label = { Text(s.telephoneLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mobileEn, onValueChange = { mobileEn = it }, label = { Text(s.mobileLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = emailEn, onValueChange = { emailEn = it }, label = { Text(s.emailLabel) }, singleLine = true, modifier = Modifier.weight(1.3f))
                        OutlinedTextField(value = socialEn, onValueChange = { socialEn = it }, label = { Text(s.socialMediaLabel) }, singleLine = true, modifier = Modifier.weight(0.9f))
                    }
                }
            }

            item {
                Button(
                    onClick = { persist() },
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("company_info_save_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.save, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
