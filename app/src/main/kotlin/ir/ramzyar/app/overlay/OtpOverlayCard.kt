package ir.ramzyar.app.overlay

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.designsystem.components.OtpCodeText
import ir.ramzyar.core.designsystem.components.ServiceAvatar
import ir.ramzyar.core.designsystem.theme.RamzyarThemeDefaults
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OverlayPosition
import ir.ramzyar.core.model.localizeDigits
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OtpOverlayCard(
    otp: OtpMessage,
    settings: AppSettings,
    autoCopied: Boolean,
    onCopyClick: () -> Unit,
    onTransformUpdate: ((offsetX: Float, offsetY: Float, alpha: Float) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val strings = remember(settings.language) { AppStrings.forLanguage(settings.language) }
    val semanticColors = RamzyarThemeDefaults.semanticColors
    val overlayPosition = settings.overlayPosition

    val rawAccent = remember(otp.service.accentColorHex) { Color(otp.service.accentColorHex) }
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.25f
    val serviceAccent = remember(rawAccent, isDarkSurface) {
        if (isDarkSurface && rawAccent.luminance() < 0.28f) {
            lerp(rawAccent, Color.White, 0.48f)
        } else {
            rawAccent
        }
    }
    val themeAccent = MaterialTheme.colorScheme.primary

    val currentOnCopyClick by rememberUpdatedState(onCopyClick)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnTransformUpdate by rememberUpdatedState(onTransformUpdate)

    val entranceProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val dragOffsetX = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }

    var isManuallyCopied by remember(otp.id, otp.receivedAtMillis) { mutableStateOf(false) }
    var isDismissing by remember(otp.id, otp.receivedAtMillis) { mutableStateOf(false) }

    val totalDurationMillis = remember(settings.overlayDurationSeconds) {
        settings.overlayDurationSeconds.coerceAtLeast(5) * 1_000L
    }
    var progress by remember(otp.id, otp.receivedAtMillis, totalDurationMillis) {
        mutableFloatStateOf(1f)
    }
    var remainingSeconds by remember(otp.id, otp.receivedAtMillis, totalDurationMillis) {
        mutableLongStateOf(totalDurationMillis / 1_000L)
    }

    val verticalDismissThresholdPx = with(density) { 42.dp.toPx() }
    val horizontalDismissThresholdPx = with(density) { 84.dp.toPx() }
    val entrySlideOffsetPx = with(density) { 80.dp.toPx() }
    val maxRubberBandDragPx = with(density) { 18.dp.toPx() }

    val defaultDismissOffsetY = when (overlayPosition) {
        OverlayPosition.TOP -> -entrySlideOffsetPx
        OverlayPosition.CENTER -> 0f
        OverlayPosition.BOTTOM -> entrySlideOffsetPx
    }

    fun dismissAnimated(
        targetOffsetX: Float = 0f,
        targetOffsetY: Float = defaultDismissOffsetY
    ) {
        if (isDismissing) return
        isDismissing = true
        coroutineScope.launch {
            val slideXJob = launch {
                if (targetOffsetX != 0f) {
                    dragOffsetX.animateTo(targetOffsetX, tween(durationMillis = 170))
                }
            }
            val slideYJob = launch {
                if (targetOffsetY != 0f) {
                    dragOffsetY.animateTo(targetOffsetY, tween(durationMillis = 170))
                }
            }
            val fadeJob = launch {
                exitAlpha.animateTo(0f, tween(durationMillis = 160))
            }
            slideXJob.join()
            slideYJob.join()
            fadeJob.join()
            currentOnDismiss()
        }
    }

    LaunchedEffect(otp.id, otp.receivedAtMillis) {
        entranceProgress.snapTo(0f)
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    // Efficient 250ms ticker (interpolated smoothly by animateFloatAsState)
    LaunchedEffect(otp.id, otp.receivedAtMillis, totalDurationMillis) {
        val startElapsed = SystemClock.elapsedRealtime()
        while (!isDismissing) {
            val elapsed = SystemClock.elapsedRealtime() - startElapsed
            val remaining = (totalDurationMillis - elapsed).coerceAtLeast(0L)
            progress = remaining.toFloat() / totalDurationMillis.toFloat()
            remainingSeconds = (remaining + 999L) / 1_000L
            if (remaining <= 0L) {
                dismissAnimated()
                break
            }
            delay(250L)
        }
    }

    LaunchedEffect(isManuallyCopied) {
        if (isManuallyCopied) {
            delay(680L)
            dismissAnimated()
        }
    }

    val dragFadeFraction = run {
        val horizFraction = (abs(dragOffsetX.value) / (horizontalDismissThresholdPx * 2.2f))
            .coerceIn(0f, 0.55f)
        val verticalDragMagnitude = when (overlayPosition) {
            OverlayPosition.TOP -> (-dragOffsetY.value).coerceAtLeast(0f)
            OverlayPosition.BOTTOM -> dragOffsetY.value.coerceAtLeast(0f)
            OverlayPosition.CENTER -> abs(dragOffsetY.value)
        }
        val vertFraction = (verticalDragMagnitude / (verticalDismissThresholdPx * 2.4f))
            .coerceIn(0f, 0.55f)
        1f - maxOf(horizFraction, vertFraction)
    }

    val entranceOffsetY = when (overlayPosition) {
        OverlayPosition.TOP -> (1f - entranceProgress.value) * -entrySlideOffsetPx
        OverlayPosition.CENTER -> 0f
        OverlayPosition.BOTTOM -> (1f - entranceProgress.value) * entrySlideOffsetPx
    }
    val currentOffsetX = dragOffsetX.value
    val currentOffsetY = entranceOffsetY + dragOffsetY.value
    val currentAlpha = (entranceProgress.value * exitAlpha.value * dragFadeFraction).coerceIn(0f, 1f)

    LaunchedEffect(currentOffsetX, currentOffsetY, currentAlpha) {
        currentOnTransformUpdate?.invoke(currentOffsetX, currentOffsetY, currentAlpha)
    }

    val cardShape = RoundedCornerShape(OverlayWindowController.CARD_CORNER_RADIUS_DP.dp)

    // Borderless frosted satin-glass gradient (rich depth without raw bleed-through)
    val glassSurfaceBrush = remember(isDarkSurface) {
        if (isDarkSurface) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1A282E).copy(alpha = 0.86f),
                    Color(0xFF10191E).copy(alpha = 0.92f),
                    Color(0xFF0D1519).copy(alpha = 0.95f)
                ),
                start = Offset(0f, 0f),
                end = Offset(600f, 500f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.92f),
                    Color(0xFFF3F8F9).copy(alpha = 0.94f),
                    Color(0xFFEAF2F4).copy(alpha = 0.95f)
                ),
                start = Offset(0f, 0f),
                end = Offset(600f, 500f)
            )
        }
    }

    val copyStartColor by animateColorAsState(
        targetValue = if (isManuallyCopied) {
            semanticColors.success
        } else {
            themeAccent
        },
        animationSpec = tween(durationMillis = 180),
        label = "copyBtnStart"
    )
    val copyEndColor by animateColorAsState(
        targetValue = if (isManuallyCopied) {
            lerp(semanticColors.success, Color.Black, 0.14f)
        } else {
            lerp(themeAccent, Color.Black, if (isDarkSurface) 0.12f else 0.16f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "copyBtnEnd"
    )
    val copyContentColor by animateColorAsState(
        targetValue = if (isManuallyCopied) {
            Color.White
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = tween(durationMillis = 180),
        label = "copyBtnContent"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 240),
        label = "liquidBarProgress"
    )

    val compactCopyLabel = remember(settings.language, isManuallyCopied) {
        if (isManuallyCopied) {
            strings.copied
        } else {
            when (settings.language) {
                AppLanguage.PERSIAN -> "کپی"
                AppLanguage.ENGLISH -> "Copy"
            }
        }
    }

    val amountInline = remember(otp.amount, settings.showTransactionAmount, settings.language) {
        if (settings.showTransactionAmount && !otp.amount.isNullOrBlank()) {
            otp.amount.orEmpty().localizeDigits(settings.language)
        } else {
            null
        }
    }

    val riskWarningText = remember(settings.securityGuardEnabled, otp.riskLevel, settings.language) {
        if (settings.securityGuardEnabled && otp.riskLevel.isHighRisk) {
            strings.riskWarningLabel(otp.riskLevel)
        } else {
            null
        }
    }

    val subtleScale = when (overlayPosition) {
        OverlayPosition.CENTER -> {
            val enterScale = 0.88f + (0.12f * entranceProgress.value)
            val exitScale = 0.92f + (0.08f * exitAlpha.value)
            enterScale * exitScale
        }
        OverlayPosition.TOP, OverlayPosition.BOTTOM -> 0.95f + (0.05f * entranceProgress.value)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = subtleScale
                scaleY = subtleScale
                if (currentOnTransformUpdate == null) {
                    translationX = currentOffsetX
                    translationY = currentOffsetY
                    alpha = currentAlpha
                }
            }
            .clip(cardShape)
            .background(glassSurfaceBrush)
            .drawBehind {
                // Soft bank-tinted ambient liquid aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            serviceAccent.copy(alpha = if (isDarkSurface) 0.22f else 0.13f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.width * 0.52f
                    ),
                    radius = size.width * 0.52f,
                    center = Offset(size.width * 0.88f, size.height * 0.08f)
                )
                // Gentle upper glass sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDarkSurface) 0.08f else 0.45f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f
                    )
                )
            }
            .pointerInput(otp.id, otp.receivedAtMillis, overlayPosition) {
                var dragAxis: DragAxis = DragAxis.NONE
                detectDragGestures(
                    onDragStart = { dragAxis = DragAxis.NONE },
                    onDragCancel = {
                        if (!isDismissing) {
                            coroutineScope.launch {
                                launch { dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                                launch { dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                            }
                        }
                    },
                    onDragEnd = {
                        if (isDismissing) return@detectDragGestures
                        val verticalDismissed = when (overlayPosition) {
                            OverlayPosition.TOP -> dragOffsetY.value < -verticalDismissThresholdPx
                            OverlayPosition.BOTTOM -> dragOffsetY.value > verticalDismissThresholdPx
                            OverlayPosition.CENTER -> abs(dragOffsetY.value) > verticalDismissThresholdPx
                        }
                        when {
                            verticalDismissed -> {
                                val direction = when (overlayPosition) {
                                    OverlayPosition.TOP -> -1f
                                    OverlayPosition.BOTTOM -> 1f
                                    OverlayPosition.CENTER -> sign(dragOffsetY.value).takeIf { it != 0f } ?: -1f
                                }
                                dismissAnimated(
                                    targetOffsetX = 0f,
                                    targetOffsetY = direction * entrySlideOffsetPx * 1.5f
                                )
                            }
                            abs(dragOffsetX.value) > horizontalDismissThresholdPx -> {
                                val direction = sign(dragOffsetX.value).takeIf { it != 0f } ?: 1f
                                dismissAnimated(
                                    targetOffsetX = direction * horizontalDismissThresholdPx * 4f,
                                    targetOffsetY = 0f
                                )
                            }
                            else -> {
                                coroutineScope.launch {
                                    launch {
                                        dragOffsetX.animateTo(
                                            0f,
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                    launch {
                                        dragOffsetY.animateTo(
                                            0f,
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (isDismissing) return@detectDragGestures
                        change.consume()
                        if (dragAxis == DragAxis.NONE) {
                            dragAxis = if (abs(dragAmount.x) >= abs(dragAmount.y)) {
                                DragAxis.HORIZONTAL
                            } else {
                                DragAxis.VERTICAL
                            }
                        }
                        coroutineScope.launch {
                            when (dragAxis) {
                                DragAxis.HORIZONTAL -> dragOffsetX.snapTo(dragOffsetX.value + dragAmount.x)
                                DragAxis.VERTICAL -> {
                                    val rawNextY = dragOffsetY.value + dragAmount.y
                                    val nextY = when (overlayPosition) {
                                        OverlayPosition.TOP -> rawNextY.coerceAtMost(maxRubberBandDragPx)
                                        OverlayPosition.BOTTOM -> rawNextY.coerceAtLeast(-maxRubberBandDragPx)
                                        OverlayPosition.CENTER -> rawNextY
                                    }
                                    dragOffsetY.snapTo(nextY)
                                }
                                DragAxis.NONE -> Unit
                            }
                        }
                    }
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Compact Single-Line Meta Strip (Avatar + Bank + Category/Amount + Timer + Close)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServiceAvatar(
                        service = otp.service,
                        size = 28.dp
                    )

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = otp.service.displayName(settings.language),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        val subtitleText = buildString {
                            append("• ")
                            append(
                                if (autoCopied && !isManuallyCopied) {
                                    strings.autoCopiedBadge
                                } else {
                                    strings.categoryLabel(otp.category)
                                }
                            )
                            if (amountInline != null) {
                                append(" • ")
                                append(amountInline)
                            }
                        }

                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoCopied && !isManuallyCopied) {
                                semanticColors.success
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Text(
                        text = strings.secondsLeftFormat(remainingSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1
                    )

                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = if (isDarkSurface) 0.08f else 0.06f
                                )
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { dismissAnimated() }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.dismiss,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Security Guard: Sleek compact borderless amber warning strip for transfers / high amounts
                if (riskWarningText != null) {
                    val amberAccent = Color(0xFFD97706)
                    val amberTintBg = amberAccent.copy(alpha = if (isDarkSurface) 0.20f else 0.12f)
                    val amberContent = if (isDarkSurface) Color(0xFFFBBF24) else Color(0xFFB45309)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(amberTintBg)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = amberContent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = riskWarningText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = amberContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Row 2: Borderless Hero Code (Left) + Right-Sized Pill Copy Button (Right)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OtpCodeText(
                            code = otp.code,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        // Right-sized borderless pill Copy button on the physical right side
                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(copyStartColor, copyEndColor)
                                    )
                                )
                                .clickable {
                                    if (!isManuallyCopied) {
                                        isManuallyCopied = true
                                        if (settings.hapticFeedbackEnabled) {
                                            triggerCopyHaptic(context)
                                        }
                                        currentOnCopyClick()
                                    }
                                }
                                .padding(horizontal = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isManuallyCopied) {
                                        Icons.Rounded.Check
                                    } else {
                                        Icons.Rounded.ContentCopy
                                    },
                                    contentDescription = null,
                                    tint = copyContentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = compactCopyLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = copyContentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Ultra-thin edge-integrated liquid progress bar using bank/service brand color
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(serviceAccent.copy(alpha = if (isDarkSurface) 0.16f else 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    serviceAccent.copy(alpha = 0.75f),
                                    serviceAccent
                                )
                            )
                        )
                )
            }
        }
    }
}

private enum class DragAxis {
    NONE,
    HORIZONTAL,
    VERTICAL
}

@Suppress("DEPRECATION")
private fun triggerCopyHaptic(context: Context) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return

        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        } else {
            VibrationEffect.createOneShot(24L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vibrator.vibrate(effect)
    }
}
