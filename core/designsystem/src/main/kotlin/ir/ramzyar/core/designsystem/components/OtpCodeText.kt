package ir.ramzyar.core.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import ir.ramzyar.core.designsystem.theme.LocalRamzyarLanguage
import ir.ramzyar.core.designsystem.theme.OtpDigitsTextStyle
import ir.ramzyar.core.model.localizeDigits

fun formatOtpCode(code: String): String {
    val trimmed = code.trim()
    if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it == '-' }) {
        return trimmed
    }
    return when (trimmed.length) {
        5 -> "${trimmed.substring(0, 2)} ${trimmed.substring(2)}"
        6 -> "${trimmed.substring(0, 3)} ${trimmed.substring(3)}"
        7 -> "${trimmed.substring(0, 3)} ${trimmed.substring(3)}"
        8 -> "${trimmed.substring(0, 4)} ${trimmed.substring(4)}"
        9 -> trimmed.chunked(3).joinToString(" ")
        else -> if (trimmed.length > 9) trimmed.chunked(4).joinToString(" ") else trimmed
    }
}

@Composable
fun OtpCodeText(
    code: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 30.sp,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val language = LocalRamzyarLanguage.current
    val displayCode = formatOtpCode(code).localizeDigits(language)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = displayCode,
            modifier = modifier,
            style = OtpDigitsTextStyle.copy(
                fontSize = fontSize,
                lineHeight = if (fontSize.isSp) (fontSize.value * 1.25f).sp else TextUnit.Unspecified,
                color = color,
                textDirection = TextDirection.Ltr
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}
