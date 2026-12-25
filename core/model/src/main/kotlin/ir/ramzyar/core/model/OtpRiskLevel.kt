package ir.ramzyar.core.model

enum class OtpRiskLevel {
    NORMAL,
    TRANSFER,
    HIGH_AMOUNT,
    TRANSFER_AND_HIGH_AMOUNT;

    val isHighRisk: Boolean get() = this != NORMAL
}
