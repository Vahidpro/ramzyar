package ir.ramzyar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.ramzyar.core.designsystem.theme.LocalRamzyarSemanticColors
import ir.ramzyar.core.designsystem.theme.RamzyarTheme
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind
import ir.ramzyar.core.model.ThemeMode

private val PreviewBankService = ServiceInfo(
    id = "mellat",
    nameFa = "بانک ملت",
    nameEn = "Bank Mellat",
    accentColorHex = 0xFFB91C1C,
    kind = ServiceKind.BANK,
    shortBadge = "ملت"
)

private val PreviewPlatformService = ServiceInfo(
    id = "snapp",
    nameFa = "اسنپ",
    nameEn = "Snapp",
    accentColorHex = 0xFF00B14F,
    kind = ServiceKind.PLATFORM,
    shortBadge = "SNP"
)

@Composable
private fun DesignSystemPreviewContent(language: AppLanguage) {
    val semantic = LocalRamzyarSemanticColors.current
    val isPersian = language == AppLanguage.PERSIAN

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatusPill(
            text = if (isPersian) "محافظت فعال · بدون نیاز به اینترنت" else "Protection Active · Offline",
            containerColor = semantic.successContainer,
            contentColor = semantic.onSuccessContainer,
            icon = Icons.Rounded.Shield
        )

        RamzyarCard(onClick = {}) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ServiceAvatar(service = PreviewBankService)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = PreviewBankService.displayName(language),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isPersian) "هم‌اکنون · ۴۸ ثانیه باقی‌مانده" else "Just now · 48s remaining",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = if (isPersian) "رمز پویا" else "Dynamic OTP",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            OtpCodeText(code = "482910")
            Spacer(modifier = Modifier.height(10.dp))

            StatusPill(
                text = if (isPersian) "۲,۴۵۰,۰۰۰ ریال" else "2,450,000 IRR",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                icon = Icons.Rounded.Payments
            )

            Spacer(modifier = Modifier.height(12.dp))
            OtpCountdownBar(progress = 0.72f)
        }

        RamzyarCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ServiceAvatar(service = PreviewPlatformService)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = PreviewPlatformService.displayName(language),
                        style = MaterialTheme.typography.titleMedium
                    )
                    OtpCodeText(code = "48291", fontSize = 24.sp)
                }
                ServiceAvatar(service = ServiceInfo.Generic, size = 38.dp)
            }

            Spacer(modifier = Modifier.height(10.dp))
            OtpCountdownBar(progress = 0.16f)
        }
    }
}

@Preview(name = "Light · Persian (RTL)", showBackground = true, widthDp = 380)
@Composable
private fun PreviewLightRtl() {
    RamzyarTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.PERSIAN) {
        DesignSystemPreviewContent(language = AppLanguage.PERSIAN)
    }
}

@Preview(name = "Dark · Persian (RTL)", showBackground = true, widthDp = 380)
@Composable
private fun PreviewDarkRtl() {
    RamzyarTheme(themeMode = ThemeMode.DARK, language = AppLanguage.PERSIAN) {
        DesignSystemPreviewContent(language = AppLanguage.PERSIAN)
    }
}

@Preview(name = "Light · English (LTR)", showBackground = true, widthDp = 380)
@Composable
private fun PreviewLightLtr() {
    RamzyarTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.ENGLISH) {
        DesignSystemPreviewContent(language = AppLanguage.ENGLISH)
    }
}

@Preview(name = "Dark · English (LTR)", showBackground = true, widthDp = 380)
@Composable
private fun PreviewDarkLtr() {
    RamzyarTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ENGLISH) {
        DesignSystemPreviewContent(language = AppLanguage.ENGLISH)
    }
}
