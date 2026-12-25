package ir.ramzyar.core.parser

import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpRiskLevel

object TransactionRiskAnalyzer {

    private val PERSIAN_TRANSFER_REGEX = Regex(
        pattern = """(?:(?<![آ-ی])انتقال(?:[\s\u200C]+وجه)?(?![آ-ی])|(?<![آ-ی])کارت[\s\u200C]*به(?:[\s\u200C]*کارت)?(?![آ-ی])|(?<![آ-ی])(?:پایا|ساتنا|پل|حواله|شبا)(?![آ-ی])|(?<![آ-ی])واریز[\s\u200C]+به[\s\u200C]+(?:کارت|حساب)(?![آ-ی]))"""
    )

    private val ENGLISH_TRANSFER_REGEX = Regex(
        pattern = """(?<![a-zA-Z])(?:card[\s-]+to[\s-]+card|money\s+transfer|fund\s+transfer|wire\s+transfer)(?![a-zA-Z])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun analyze(
        normalizedBody: String,
        category: OtpCategory,
        amountValueToman: Long?,
        highAmountThresholdToman: Long
    ): OtpRiskLevel {
        val isFinancialContext = category == OtpCategory.DYNAMIC_PASSWORD || amountValueToman != null
        if (!isFinancialContext) {
            return OtpRiskLevel.NORMAL
        }

        val normalized = DigitNormalizer.normalize(normalizedBody)
        val isTransfer = PERSIAN_TRANSFER_REGEX.containsMatchIn(normalized) ||
            ENGLISH_TRANSFER_REGEX.containsMatchIn(normalized)

        val isHighAmount = highAmountThresholdToman > 0L &&
            amountValueToman != null &&
            amountValueToman >= highAmountThresholdToman

        return when {
            isTransfer && isHighAmount -> OtpRiskLevel.TRANSFER_AND_HIGH_AMOUNT
            isTransfer -> OtpRiskLevel.TRANSFER
            isHighAmount -> OtpRiskLevel.HIGH_AMOUNT
            else -> OtpRiskLevel.NORMAL
        }
    }
}
