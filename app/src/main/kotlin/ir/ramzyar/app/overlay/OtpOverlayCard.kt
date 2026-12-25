package ir.ramzyar.app.overlay

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.designsystem.components.OtpCodeText
import ir.ramzyar.core.designsystem.components.OtpCountdownBar
import ir.ramzyar.core.designsystem.components.ServiceAvatar
import ir.ramzyar.core.designsystem.components.StatusPill
import ir.ramzyar.core.designsystem.theme.RamzyarThemeDefaults
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.OtpMessage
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
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val strings = remember(settings.language) { AppStrings.forLanguage(settings.language) }
    val semanticColors = RamzyarThemeDefaults.semanticColors

    val rawAccent = remember(otp.service.accentColorHex) { Color(otp.service.accentColorHex) }
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.25f
    val serviceAccent = remember(rawAccent, isDarkSurface) {
        if (isDarkSurface && rawAccent.luminance() < 0.22f) {
            lerp(rawAccent, Color.White, 0.42f)
        } else {
            rawAccent
        }
    }

    val currentOnCopyClick by rememberUpdatedState(onCopyClick)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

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

    val upDismissThresholdPx = with(density) { 48.dp.toPx() }
    val horizontalDismissThresholdPx = with(density) { 90.dp.toPx() }
    val entrySlideOffsetPx = with(density) { 120.dp.toPx() }
    val maxDownwardDragPx = with(density) { 24.dp.toPx() }

    fun dismissAnimated(targetOffsetX: Float = 0f, targetOffsetY: Float = -entrySlideOffsetPx) {
        if (isDismissing) return
        isDismissing = true
        coroutineScope.launch {
            val slideXJob = launch {
                if (targetOffsetX != 0f) {
                    dragOffsetX.animateTo(targetOffsetX, tween(durationMillis = 180))
                }
            }
            val slideYJob = launch {
                if (targetOffsetY != 0f) {
                    dragOffsetY.animateTo(targetOffsetY, tween(durationMillis = 180))
                }
            }
            val fadeJob = launch {
                exitAlpha.animateTo(0f, tween(durationMillis = 180))
            }
            slideXJob.join()
            slideYJob.join()
            fadeJob.join()
            currentOnDismiss()
        }
    }

    // Spring entrance from top
    LaunchedEffect(otp.id, otp.receivedAtMillis) {
        entranceProgress.snapTo(0f)
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.80f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // Smooth 100ms countdown tick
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
            delay(100L)
        }
    }

    // Auto-dismiss 750ms after manual copy
    LaunchedEffect(isManuallyCopied) {
        if (isManuallyCopied) {
            delay(750L)
            dismissAnimated()
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val safeTopPadding = maxOf(statusBarTop + 8.dp, 44.dp)

    val cardShape = RoundedCornerShape(24.dp)
    val borderColor = serviceAccent.copy(alpha = if (isDarkSurface) 0.34f else 0.24f)

    val copyButtonContainerColor by animateColorAsState(
        targetValue = if (isManuallyCopied) {
            semanticColors.success
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 220),
        label = "overlayCopyBtnContainer"
    )
    val copyButtonContentColor by animateColorAsState(
        targetValue = if (isManuallyCopied) {
            Color.White
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = tween(durationMillis = 220),
        label = "overlayCopyBtnContent"
    )

    val dragFadeFraction = run {
        val horizFraction = (abs(dragOffsetX.value) / (horizontalDismissThresholdPx * 2.2f))
            .coerceIn(0f, 0.55f)
        val upFraction = ((-dragOffsetY.value).coerceAtLeast(0f) / (upDismissThresholdPx * 2.4f))
            .coerceIn(0f, 0.55f)
        1f - maxOf(horizFraction, upFraction)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = safeTopPadding,
                start = 14.dp,
                end = 14.dp,
                bottom = 12.dp
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    val entryOffset = (1f - entranceProgress.value) * -entrySlideOffsetPx
                    translationX = dragOffsetX.value
                    translationY = entryOffset + dragOffsetY.value
                    alpha = (entranceProgress.value * exitAlpha.value * dragFadeFraction)
                        .coerceIn(0f, 1f)
                }
                .pointerInput(otp.id, otp.receivedAtMillis) {
                    var dragAxis: DragAxis = DragAxis.NONE
                    detectDragGestures(
                        onDragStart = {
                            dragAxis = DragAxis.NONE
                        },
                        onDragCancel = {
                            if (!isDismissing) {
                                coroutineScope.launch {
                                    launch {
                                        dragOffsetX.animateTo(
                                            0f,
                                            spring(stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    launch {
                                        dragOffsetY.animateTo(
                                            0f,
                                            spring(stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            if (isDismissing) return@detectDragGestures
                            when {
                                dragOffsetY.value < -upDismissThresholdPx -> {
                                    dismissAnimated(
                                        targetOffsetX = 0f,
                                        targetOffsetY = -entrySlideOffsetPx * 1.5f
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
                                    DragAxis.HORIZONTAL -> {
                                        dragOffsetX.snapTo(dragOffsetX.value + dragAmount.x)
                                    }
                                    DragAxis.VERTICAL -> {
                                        val nextY = (dragOffsetY.value + dragAmount.y)
                                            .coerceAtMost(maxDownwardDragPx)
                                        dragOffsetY.snapTo(nextY)
                                    }
                                    DragAxis.NONE -> Unit
                                }
                            }
                        }
                    )
                },
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 2.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(width = 1.dp, color = borderColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header Row: Service Avatar + Name + Category Pill + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServiceAvatar(
                        service = otp.service,
                        size = 40.dp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = otp.service.displayName(settings.language),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = strings.categoryLabel(otp.category),
                                containerColor = serviceAccent.copy(
                                    alpha = if (isDarkSurface) 0.18f else 0.12f
                                ),
                                contentColor = serviceAccent
                            )

                            if (autoCopied && !isManuallyCopied) {
                                StatusPill(
                                    text = strings.autoCopiedBadge,
                                    containerColor = semanticColors.successContainer,
                                    contentColor = semanticColors.onSuccessContainer,
                                    icon = Icons.Rounded.Check
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { dismissAnimated() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.dismiss,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Optional Transaction Amount Strip
                if (!otp.amount.isNullOrBlank() && settings.showTransactionAmount) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = serviceAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${strings.amountLabel}: ${otp.amount.orEmpty().localizeDigits(settings.language)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Hero Code + Primary Copy Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        OtpCodeText(
                            code = otp.code,
                            fontSize = 28.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Button(
                        onClick = {
                            if (!isManuallyCopied) {
                                isManuallyCopied = true
                                if (settings.hapticFeedbackEnabled) {
                                    triggerCopyHaptic(context)
                                }
                                currentOnCopyClick()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = copyButtonContainerColor,
                            contentColor = copyButtonContentColor
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        AnimatedContent(
                            targetState = isManuallyCopied,
                            transitionSpec = {
                                fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                            },
                            label = "overlayCopyBtnContentAnim"
                        ) { copied ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (copied) {
                                        Icons.Rounded.Check
                                    } else {
                                        Icons.Rounded.ContentCopy
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (copied) strings.copied else strings.copyCode,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Bottom Countdown Progress Bar + Subtle Remaining Seconds Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OtpCountdownBar(
                        progress = progress,
                        accentColor = serviceAccent,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = strings.secondsLeftFormat(remainingSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                // Subtle swipe hint pill
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Spacer(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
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
