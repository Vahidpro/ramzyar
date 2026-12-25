package ir.ramzyar.core.data.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.core.content.ContextCompat
import ir.ramzyar.core.model.AppSettings
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ClipboardManagerHelper(
    private val context: Context,
    private val applicationScope: CoroutineScope
) : ClipboardHelper {

    private val pendingClearJob = AtomicReference<Job?>(null)

    override fun copyOtp(code: String, settings: AppSettings): Boolean {
        val cleanCode = code.trim()
        if (cleanCode.isEmpty()) return false

        val clipboardManager = ContextCompat.getSystemService(context, ClipboardManager::class.java)
            ?: return false

        val clip = ClipData.newPlainText(CLIP_LABEL, cleanCode).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }

        val copied = runCatching {
            clipboardManager.setPrimaryClip(clip)
            true
        }.getOrDefault(false)

        if (!copied) return false

        val newJob = if (settings.autoClearClipboardEnabled && settings.clipboardClearDelaySeconds > 0) {
            val delayMillis = settings.clipboardClearDelaySeconds.toLong() * 1_000L
            applicationScope.launch {
                delay(delayMillis)
                clearClipboardIfMatching(clipboardManager, cleanCode)
            }
        } else {
            null
        }

        pendingClearJob.getAndSet(newJob)?.cancel()
        return true
    }

    private fun clearClipboardIfMatching(
        clipboardManager: ClipboardManager,
        expectedCode: String
    ) {
        runCatching {
            val primaryClip = clipboardManager.primaryClip ?: return
            if (primaryClip.itemCount <= 0) return

            val currentText = primaryClip.getItemAt(0)?.coerceToText(context)?.toString()
            if (currentText != expectedCode) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboardManager.clearPrimaryClip()
            } else {
                clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    companion object {
        const val CLIP_LABEL: String = "Ramzyar OTP"
    }
}
