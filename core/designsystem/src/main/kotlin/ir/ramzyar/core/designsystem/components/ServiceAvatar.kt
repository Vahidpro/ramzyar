package ir.ramzyar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.ramzyar.core.designsystem.theme.EstedadFontFamily
import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind

@Composable
fun ServiceAvatar(
    service: ServiceInfo,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    preferIcon: Boolean = false
) {
    val rawAccent = Color(service.accentColorHex)
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.25f
    val foregroundColor = if (isDarkSurface && rawAccent.luminance() < 0.22f) {
        lerp(rawAccent, Color.White, 0.42f)
    } else {
        rawAccent
    }
    val containerColor = rawAccent.copy(alpha = if (isDarkSurface) 0.20f else 0.14f)
    val borderColor = foregroundColor.copy(alpha = if (isDarkSurface) 0.30f else 0.22f)
    val shape = RoundedCornerShape(14.dp)

    val badge = service.shortBadge.trim().take(3)
    val showBadge = !preferIcon &&
        badge.isNotEmpty() &&
        service.kind != ServiceKind.UNKNOWN

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        if (showBadge) {
            val isAsciiBadge = badge.all { it.code < 128 }
            val badgeFontSize = when {
                size <= 36.dp -> 10.sp
                badge.length >= 3 -> 11.sp
                else -> 13.sp
            }
            val badgeContent: @Composable () -> Unit = {
                Text(
                    text = if (isAsciiBadge) badge.uppercase() else badge,
                    color = foregroundColor,
                    fontFamily = EstedadFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = badgeFontSize,
                    lineHeight = (badgeFontSize.value * 1.2f).sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
            if (isAsciiBadge) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    badgeContent()
                }
            } else {
                badgeContent()
            }
        } else {
            Icon(
                imageVector = service.kind.toIcon(),
                contentDescription = service.nameEn,
                tint = foregroundColor,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

private fun ServiceKind.toIcon(): ImageVector = when (this) {
    ServiceKind.BANK -> Icons.Rounded.AccountBalance
    ServiceKind.PLATFORM -> Icons.Rounded.Apps
    ServiceKind.UNKNOWN -> Icons.Rounded.Key
}
