package ir.ramzyar.app.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Display
import android.view.Gravity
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
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OverlayWindowController @Inject constructor(
    @ApplicationContext private val appContext: Context
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeOverlay: ActiveOverlay? = null

    /**
     * Displays the floating OTP overlay card directly via [WindowManager] without starting
     * any foreground service (Android 14/15 background-start safe).
     *
     * Must be invoked on the main thread (e.g. `Dispatchers.Main.immediate`).
     * Returns `true` if the overlay was attached successfully, or `false` if permission is missing
     * or the system/OEM rejected adding the overlay window so the caller can fall back.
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

        // Cleanly tear down any currently visible overlay before showing the new one.
        dismissActiveOverlay(expected = null)

        val overlayContext = createOverlayContext()
        val windowManager = overlayContext.getSystemService(WindowManager::class.java)
            ?: appContext.getSystemService(WindowManager::class.java)
            ?: return false

        val lifecycleOwner = OverlayLifecycleOwner()
        val composeView = ComposeView(overlayContext).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        }

        val entry = ActiveOverlay(
            view = composeView,
            windowManager = windowManager,
            lifecycleOwner = lifecycleOwner
        )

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
                    onDismiss = {
                        dismissActiveOverlay(expected = entry)
                        onDismiss()
                    }
                )
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        return try {
            lifecycleOwner.onCreate()
            windowManager.addView(composeView, layoutParams)
            activeOverlay = entry
            true
        } catch (_: Throwable) {
            runCatching {
                if (composeView.isAttachedToWindow) {
                    windowManager.removeViewImmediate(composeView)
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
            if (current.view.isAttachedToWindow) {
                current.windowManager.removeViewImmediate(current.view)
            }
        }.onFailure {
            runCatching { current.windowManager.removeView(current.view) }
        }
        runCatching { current.lifecycleOwner.onDestroy() }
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
        return ContextThemeWrapper(baseContext, R.style.Theme_Ramzyar)
    }

    private class ActiveOverlay(
        val view: ComposeView,
        val windowManager: WindowManager,
        val lifecycleOwner: OverlayLifecycleOwner
    )
}
