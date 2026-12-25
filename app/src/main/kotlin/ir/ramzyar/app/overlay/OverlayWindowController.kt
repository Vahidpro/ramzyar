package ir.ramzyar.app.overlay

import android.app.Dialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Display
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.ramzyar.app.R
import ir.ramzyar.core.designsystem.theme.RamzyarTheme
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OverlayPosition
import ir.ramzyar.core.model.ThemeMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class OverlayWindowController @Inject constructor(
    @ApplicationContext private val appContext: Context
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeOverlay: ActiveOverlay? = null

    /**
     * Displays a compact, borderless Liquid Glass floating OTP overlay using a
     * TYPE_APPLICATION_OVERLAY Dialog hosted via WindowContext (Android 14/15/16 safe).
     *
     * Uses high-opacity satin-frosted glass + optional Android 12+ hardware backdrop blur
     * so the card ALWAYS looks richly frosted even on OEMs (e.g. Samsung One UI) that restrict
     * cross-window blur on TYPE_APPLICATION_OVERLAY windows.
     */
    fun show(
        otp: OtpMessage,
        settings: AppSettings,
        autoCopied: Boolean,
        onCopyClick: () -> Unit,
        onDismiss: () -> Unit
    ): Boolean {
        if (!Settings.canDrawOverlays(appContext)) {
            return false
        }

        dismissActiveOverlay(expected = null)

        val overlayContext = createOverlayContext()
        val windowManager = overlayContext.getSystemService(WindowManager::class.java)
            ?: appContext.getSystemService(WindowManager::class.java)
            ?: return false

        val hardwareBlurEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
        } else {
            false
        }

        val isDarkTheme = resolveDarkTheme(settings.themeMode)
        val displayMetrics = overlayContext.resources.displayMetrics
        val density = displayMetrics.density
        val horizontalMarginPx = (16f * density).roundToInt()
        val maxCardWidthPx = (420f * density).roundToInt()
        val minCardWidthPx = (260f * density).roundToInt()
        val cardWidthPx = (displayMetrics.widthPixels - horizontalMarginPx * 2)
            .coerceIn(minCardWidthPx, maxCardWidthPx)
        val cornerRadiusPx = CARD_CORNER_RADIUS_DP * density

        val position = settings.overlayPosition
        val windowGravity = when (position) {
            OverlayPosition.TOP -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            OverlayPosition.CENTER -> Gravity.CENTER
            OverlayPosition.BOTTOM -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }
        val baseY = when (position) {
            OverlayPosition.TOP -> getStatusBarHeightPx(overlayContext, density) + (8f * density).roundToInt()
            OverlayPosition.CENTER -> 0
            OverlayPosition.BOTTOM -> getNavigationBarHeightPx(overlayContext, density) + (24f * density).roundToInt()
        }

        val lifecycleOwner = OverlayLifecycleOwner()
        val dialog = Dialog(overlayContext, R.style.Theme_Ramzyar_Overlay)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)

        val window = dialog.window ?: return false
        window.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        window.setFormat(PixelFormat.TRANSLUCENT)
        window.setWindowAnimations(0)
        window.setElevation(22f * density)

        // Rich satin-frosted base (~92–95% opaque) so background text NEVER bleeds sharply through,
        // while still letting native backdrop blur softly tint the glass where supported.
        val frostedBackdropColor = if (isDarkTheme) {
            AndroidColor.argb(236, 15, 23, 28)
        } else {
            AndroidColor.argb(244, 246, 250, 251)
        }
        val roundedBackdrop = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx
            setColor(frostedBackdropColor)
        }
        window.setBackgroundDrawable(roundedBackdrop)

        val blurRadiusPx = (32f * density).roundToInt().coerceIn(32, 96)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hardwareBlurEnabled) {
            runCatching { window.setBackgroundBlurRadius(blurRadiusPx) }
        }

        val composeView = ComposeView(overlayContext).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        }

        val entry = ActiveOverlay(
            dialog = dialog,
            lifecycleOwner = lifecycleOwner
        )

        var lastX = Int.MIN_VALUE
        var lastY = Int.MIN_VALUE
        var lastAlpha = -1f

        val updateWindowTransform: (Float, Float, Float) -> Unit = { offsetX, offsetY, alpha ->
            if (dialog.isShowing && activeOverlay === entry) {
                val targetX = offsetX.roundToInt()
                // For Gravity.BOTTOM, WindowManager.LayoutParams.y is upward distance from bottom.
                val targetY = when (position) {
                    OverlayPosition.BOTTOM -> baseY - offsetY.roundToInt()
                    OverlayPosition.TOP, OverlayPosition.CENTER -> baseY + offsetY.roundToInt()
                }
                val targetAlpha = alpha.coerceIn(0f, 1f)
                if (targetX != lastX || targetY != lastY || kotlin.math.abs(targetAlpha - lastAlpha) >= 0.01f) {
                    lastX = targetX
                    lastY = targetY
                    lastAlpha = targetAlpha
                    runCatching {
                        val lp = window.attributes
                        lp.x = targetX
                        lp.y = targetY
                        lp.alpha = targetAlpha
                        window.attributes = lp
                    }
                }
            }
        }

        composeView.setContent {
            RamzyarTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColorEnabled,
                language = settings.language
            ) {
                OtpOverlayCard(
                    otp = otp,
                    settings = settings,
                    autoCopied = autoCopied,
                    onCopyClick = onCopyClick,
                    onTransformUpdate = updateWindowTransform,
                    onDismiss = {
                        dismissActiveOverlay(expected = entry)
                        onDismiss()
                    }
                )
            }
        }

        return try {
            val decorView = window.decorView
            decorView.setViewTreeLifecycleOwner(lifecycleOwner)
            decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            decorView.setViewTreeViewModelStoreOwner(lifecycleOwner)

            lifecycleOwner.onCreate()
            dialog.setContentView(composeView)

            window.setLayout(cardWidthPx, WindowManager.LayoutParams.WRAP_CONTENT)
            val attrs = window.attributes
            attrs.gravity = windowGravity
            attrs.format = PixelFormat.TRANSLUCENT
            attrs.x = 0
            attrs.y = baseY
            attrs.alpha = 1f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                attrs.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            window.attributes = attrs

            dialog.show()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hardwareBlurEnabled) {
                runCatching { window.setBackgroundBlurRadius(blurRadiusPx) }
            }
            activeOverlay = entry
            true
        } catch (_: Throwable) {
            runCatching {
                if (dialog.isShowing) {
                    dialog.dismiss()
                }
            }
            runCatching { lifecycleOwner.onDestroy() }
            if (activeOverlay === entry) {
                activeOverlay = null
            }
            false
        }
    }

    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dismissActiveOverlay(expected = null)
        } else {
            mainHandler.post { dismissActiveOverlay(expected = null) }
        }
    }

    private fun dismissActiveOverlay(expected: ActiveOverlay?) {
        val current = activeOverlay ?: return
        if (expected != null && current !== expected) return
        activeOverlay = null

        runCatching {
            if (current.dialog.isShowing) {
                current.dialog.dismiss()
            }
        }
        runCatching { current.lifecycleOwner.onDestroy() }
    }

    private fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> {
            val nightMask = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            nightMask == Configuration.UI_MODE_NIGHT_YES
        }
    }

    private fun getStatusBarHeightPx(context: Context, density: Float): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val fromRes = if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
        return fromRes.coerceAtLeast((28f * density).roundToInt())
    }

    private fun getNavigationBarHeightPx(context: Context, density: Float): Int {
        val resId = context.resources.getIdentifier("navigation_bar_height", "dimen", "android")
        val fromRes = if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
        return fromRes.coerceAtLeast((16f * density).roundToInt())
    }

    private fun createOverlayContext(): Context {
        val baseContext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val displayManager = appContext.getSystemService(DisplayManager::class.java)
            val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            if (defaultDisplay != null) {
                appContext
                    .createDisplayContext(defaultDisplay)
                    .createWindowContext(
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        null
                    )
            } else {
                appContext
            }
        } else {
            appContext
        }
        return ContextThemeWrapper(baseContext, R.style.Theme_Ramzyar_Overlay)
    }

    private class ActiveOverlay(
        val dialog: Dialog,
        val lifecycleOwner: OverlayLifecycleOwner
    )

    companion object {
        const val CARD_CORNER_RADIUS_DP = 24f
    }
}
