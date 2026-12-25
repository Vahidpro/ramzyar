package ir.ramzyar.core.model

enum class ServiceKind {
    BANK,
    PLATFORM,
    UNKNOWN
}

data class ServiceInfo(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val accentColorHex: Long,
    val kind: ServiceKind,
    val shortBadge: String
) {
    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.PERSIAN -> nameFa
        AppLanguage.ENGLISH -> nameEn
    }

    companion object {
        val Generic = ServiceInfo(
            id = "generic",
            nameFa = "پیامک رمز",
            nameEn = "OTP SMS",
            accentColorHex = 0xFF0E7C66,
            kind = ServiceKind.UNKNOWN,
            shortBadge = "OTP"
        )
    }
}
