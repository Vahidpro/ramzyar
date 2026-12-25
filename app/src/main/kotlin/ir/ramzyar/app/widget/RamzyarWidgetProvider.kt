package ir.ramzyar.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import dagger.hilt.android.AndroidEntryPoint
import ir.ramzyar.app.MainActivity
import ir.ramzyar.app.R
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.data.clipboard.ClipboardHelper
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.designsystem.components.formatOtpCode
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.localizeDigits
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class RamzyarWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var otpRepository: OtpRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var clipboardHelper: ClipboardHelper

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_COPY_LAST) {
            handleCopyLast(context)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        scope.launch {
            try {
                val settings = settingsRepository.getCurrentSettings()
                val latestOtp = otpRepository.getLatestActiveOtp()
                val views = buildRemoteViews(appContext, latestOtp, settings)
                for (widgetId in appWidgetIds) {
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep widget updates resilient against transient errors.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleCopyLast(context: Context) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        scope.launch {
            try {
                val settings = settingsRepository.getCurrentSettings()
                val strings = AppStrings.forLanguage(settings.language)
                val latestOtp = otpRepository.getLatestActiveOtp()

                if (latestOtp != null) {
                    val copied = withContext(Dispatchers.Main.immediate) {
                        clipboardHelper.copyOtp(latestOtp.code, settings)
                    }
                    if (copied) {
                        if (latestOtp.id > 0L) {
                            otpRepository.markCopied(latestOtp.id)
                        }
                        withContext(Dispatchers.Main.immediate) {
                            Toast.makeText(
                                appContext,
                                strings.copiedToast(latestOtp.code),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main.immediate) {
                        Toast.makeText(
                            appContext,
                            strings.noActiveOtpToast,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                // Refresh all widgets to reflect current active/expired state.
                val appWidgetManager = AppWidgetManager.getInstance(appContext)
                val widgetIds = appWidgetManager.getAppWidgetIds(
                    ComponentName(appContext, RamzyarWidgetProvider::class.java)
                )
                if (widgetIds.isNotEmpty()) {
                    val views = buildRemoteViews(appContext, latestOtp, settings)
                    for (widgetId in widgetIds) {
                        appWidgetManager.updateAppWidget(widgetId, views)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep broadcast resilient against transient system/clipboard failures.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(
        context: Context,
        otp: OtpMessage?,
        settings: AppSettings
    ): RemoteViews {
        val strings = AppStrings.forLanguage(settings.language)
        val views = RemoteViews(context.packageName, R.layout.widget_ramzyar)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

        val copyIntent = Intent(context, RamzyarWidgetProvider::class.java).apply {
            action = ACTION_COPY_LAST
        }
        val copyPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_COPY_LAST,
            copyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_copy_btn, copyPendingIntent)

        if (otp != null) {
            val serviceName = otp.service.displayName(settings.language)
            val category = strings.categoryLabel(otp.category)
            val header = buildString {
                append(serviceName)
                append(" • ")
                append(category)
                if (settings.showTransactionAmount && !otp.amount.isNullOrBlank()) {
                    append(" • ")
                    append(otp.amount.orEmpty().localizeDigits(settings.language))
                }
            }

            val displayCode = if (settings.maskCodesInHistory) {
                MASKED_CODE
            } else {
                "\u2066${formatOtpCode(otp.code).localizeDigits(settings.language)}\u2069"
            }

            views.setTextViewText(R.id.widget_service_name, header)
            views.setViewVisibility(R.id.widget_empty_subtitle, View.GONE)
            views.setViewVisibility(R.id.widget_code_row, View.VISIBLE)
            views.setTextViewText(R.id.widget_code, displayCode)
            views.setTextViewText(R.id.widget_copy_btn, strings.copyShort)
        } else {
            views.setTextViewText(R.id.widget_service_name, strings.widgetEmptyTitle)
            views.setTextViewText(R.id.widget_empty_subtitle, strings.widgetEmptySubtitle)
            views.setViewVisibility(R.id.widget_empty_subtitle, View.VISIBLE)
            views.setViewVisibility(R.id.widget_code_row, View.GONE)
        }

        return views
    }

    companion object {
        const val ACTION_COPY_LAST: String = "ir.ramzyar.app.widget.ACTION_COPY_LAST"

        private const val MASKED_CODE: String = "••••••"
        private const val REQUEST_CODE_OPEN_APP: Int = 100
        private const val REQUEST_CODE_COPY_LAST: Int = 101

        fun requestUpdate(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val appWidgetManager = AppWidgetManager.getInstance(appContext)
                val componentName = ComponentName(appContext, RamzyarWidgetProvider::class.java)
                val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
                if (widgetIds.isEmpty()) return

                val updateIntent = Intent(appContext, RamzyarWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds)
                }
                appContext.sendBroadcast(updateIntent)
            }
        }
    }
}
