package ir.ramzyar.core.model

data class CustomOtpRule(
    val id: Long = 0L,
    val name: String,
    val senderPattern: String = "",
    val keywordBefore: String = "",
    val minDigits: Int = 4,
    val maxDigits: Int = 8,
    val regexPattern: String = "",
    val isRegexMode: Boolean = false,
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = 0L
)

data class IgnoredSender(
    val id: Long = 0L,
    val pattern: String,
    val label: String = "",
    val createdAtMillis: Long = 0L
)
