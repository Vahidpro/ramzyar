package ir.ramzyar.core.model

enum class OtpCategory {
    DYNAMIC_PASSWORD,
    LOGIN_CODE,
    VERIFICATION,
    GENERAL
}

enum class OtpSourceType {
    SMS,
    INBOX_SCAN,
    SIMULATED,
    NOTIFICATION
}

data class OtpMessage(
    val id: Long = 0L,
    val code: String,
    val sender: String,
    val rawBody: String,
    val service: ServiceInfo,
    val category: OtpCategory,
    val amount: String? = null,
    val amountValueToman: Long? = null,
    val riskLevel: OtpRiskLevel = OtpRiskLevel.NORMAL,
    val source: OtpSourceType = OtpSourceType.SMS,
    val receivedAtMillis: Long,
    val expiresAtMillis: Long,
    val isCopied: Boolean = false
) {
    fun isExpired(nowMillis: Long): Boolean = nowMillis >= expiresAtMillis

    fun remainingMillis(nowMillis: Long): Long = (expiresAtMillis - nowMillis).coerceAtLeast(0L)
}
