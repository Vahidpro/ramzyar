package ir.ramzyar.core.data.clipboard

import ir.ramzyar.core.model.AppSettings

interface ClipboardHelper {
    fun copyOtp(code: String, settings: AppSettings): Boolean
}
