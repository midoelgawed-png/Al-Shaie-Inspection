package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.SkyAccent400
import com.example.ui.theme.SteelBlue600

@Composable
fun LanguageSelectionScreen(
    initialLanguage: AppLanguage,
    onConfirmLanguage: (AppLanguage) -> Unit
) {
    var selected by remember { mutableStateOf(initialLanguage) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy950)
    ) {
        // Atmospheric Workshop Hero Image
        Image(
            painter = painterResource(id = R.drawable.img_fleet_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Navy950.copy(alpha = 0.40f),
                            Navy950.copy(alpha = 0.85f),
                            Navy950,
                            Navy950
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Brand Emblem
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Navy900,
                border = BorderStroke(1.5.dp, SkyAccent400.copy(alpha = 0.55f)),
                shadowElevation = 10.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_shaie_truck_fg),
                    contentDescription = "Al Shaie Company Emblem",
                    modifier = Modifier
                        .size(88.dp)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "تقارير الفحص الفني",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "شاحنات شركة الشائع",
                    style = MaterialTheme.typography.titleMedium,
                    color = SkyAccent400,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Al Shaie Company – Technical Inspection Reports",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Offline Badge
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = SteelBlue600.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, SkyAccent400.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = SkyAccent400,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (selected == AppLanguage.ARABIC)
                            "يعمل بدون إنترنت • حفظ محلي على الجهاز"
                        else
                            "Works offline • Local device storage",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (selected == AppLanguage.ARABIC) "اختر لغة التطبيق / Select Language" else "Select Language / اختر لغة التطبيق",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }

            LanguageChoiceCard(
                title = "العربية",
                subtitle = "واجهة من اليمين إلى اليسار (RTL)",
                codeBadge = "AR",
                selected = selected == AppLanguage.ARABIC,
                tag = "select_arabic_button",
                onClick = { selected = AppLanguage.ARABIC }
            )

            LanguageChoiceCard(
                title = "English",
                subtitle = "Left-to-right interface (LTR)",
                codeBadge = "EN",
                selected = selected == AppLanguage.ENGLISH,
                tag = "select_english_button",
                onClick = { selected = AppLanguage.ENGLISH }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = { onConfirmLanguage(selected) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("continue_language_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SkyAccent400,
                    contentColor = Navy950
                )
            ) {
                Text(
                    text = if (selected == AppLanguage.ARABIC) "متابعة" else "Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LanguageChoiceCard(
    title: String,
    subtitle: String,
    codeBadge: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Color(0xFF132D52) else Color(0xFF0B1F3A).copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) SkyAccent400 else Color(0xFF334155)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (selected) SkyAccent400 else Color(0xFF1E293B)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = codeBadge,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Navy950 else Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = SkyAccent400,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
