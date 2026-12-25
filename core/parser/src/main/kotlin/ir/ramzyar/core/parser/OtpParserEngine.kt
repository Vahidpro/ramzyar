package ir.ramzyar.core.parser

import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.CustomOtpRule
import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind
import ir.ramzyar.core.parser.rules.BankDynamicPasswordRule
import ir.ramzyar.core.parser.rules.ContextualKeywordRule
import ir.ramzyar.core.parser.rules.PrefixedCodeRule
import ir.ramzyar.core.parser.rules.UserCustomRuleAdapter
import ir.ramzyar.core.parser.rules.toCustomServiceInfo

class OtpParserEngine(
    private val rules: List<OtpParserRule> = defaultRules(),
    private val serviceCatalog: ServiceCatalog = ServiceCatalog,
    private val amountExtractor: AmountExtractor = AmountExtractor,
    private val falsePositiveFilter: FalsePositiveFilter = FalsePositiveFilter
) {

    private val sortedRules: List<OtpParserRule> = rules.sortedByDescending { it.priority }

    fun parse(
        input: RawMessageInput,
        customRules: List<CustomOtpRule> = emptyList(),
        ignoredSenders: Set<String> = emptySet(),
        highAmountThresholdToman: Long = AppSettings.DEFAULT_HIGH_AMOUNT_THRESHOLD_TOMAN
    ): OtpMessage? {
        if (input.body.isBlank()) return null

        val normalizedBody = DigitNormalizer.normalize(input.body)
        val normalizedSender = DigitNormalizer.normalize(input.sender)

        if (isIgnoredSender(normalizedSender, ignoredSenders)) {
            return null
        }

        var matchedCustomRule: CustomOtpRule? = null
        var ruleMatch: RuleMatch? = null

        for (customRule in customRules) {
            if (!customRule.isEnabled) continue
            val match = UserCustomRuleAdapter(customRule).parse(
                normalizedBody = normalizedBody,
                normalizedSender = normalizedSender,
                originalBody = input.body
            )
            if (match != null) {
                ruleMatch = match
                matchedCustomRule = customRule
                break
            }
        }

        if (ruleMatch == null) {
            if (falsePositiveFilter.isLikelyNonOtp(normalizedBody)) {
                return null
            }

            ruleMatch = sortedRules.firstNotNullOfOrNull { rule ->
                rule.parse(
                    normalizedBody = normalizedBody,
                    normalizedSender = normalizedSender,
                    originalBody = input.body
                )
            } ?: return null
        }

        val resolvedService = serviceCatalog.resolve(
            normalizedSender = normalizedSender,
            normalizedBody = normalizedBody
        )
        val service = if (matchedCustomRule != null && resolvedService == ServiceInfo.Generic) {
            matchedCustomRule.toCustomServiceInfo()
        } else {
            resolvedService
        }

        val amount = amountExtractor.extract(normalizedBody)
        val amountValueToman = amountExtractor.extractAmountInToman(normalizedBody)

        val category = if (
            service.kind == ServiceKind.BANK &&
            amount != null &&
            ruleMatch.category == OtpCategory.GENERAL
        ) {
            OtpCategory.DYNAMIC_PASSWORD
        } else {
            ruleMatch.category
        }

        val riskLevel = TransactionRiskAnalyzer.analyze(
            normalizedBody = normalizedBody,
            category = category,
            amountValueToman = amountValueToman,
            highAmountThresholdToman = highAmountThresholdToman
        )

        val ttlMillis = if (category == OtpCategory.DYNAMIC_PASSWORD) {
            DYNAMIC_PASSWORD_TTL_MILLIS
        } else {
            DEFAULT_OTP_TTL_MILLIS
        }

        return OtpMessage(
            code = ruleMatch.code,
            sender = input.sender.trim(),
            rawBody = input.body,
            service = service,
            category = category,
            amount = amount,
            amountValueToman = amountValueToman,
            riskLevel = riskLevel,
            source = input.source,
            receivedAtMillis = input.receivedAtMillis,
            expiresAtMillis = input.receivedAtMillis + ttlMillis
        )
    }

    fun parseRaw(
        sender: String,
        body: String,
        receivedAtMillis: Long,
        source: OtpSourceType = OtpSourceType.SMS,
        customRules: List<CustomOtpRule> = emptyList(),
        ignoredSenders: Set<String> = emptySet(),
        highAmountThresholdToman: Long = AppSettings.DEFAULT_HIGH_AMOUNT_THRESHOLD_TOMAN
    ): OtpMessage? = parse(
        input = RawMessageInput(
            sender = sender,
            body = body,
            receivedAtMillis = receivedAtMillis,
            source = source
        ),
        customRules = customRules,
        ignoredSenders = ignoredSenders,
        highAmountThresholdToman = highAmountThresholdToman
    )

    private fun isIgnoredSender(normalizedSender: String, ignoredSenders: Set<String>): Boolean {
        if (ignoredSenders.isEmpty() || normalizedSender.isBlank()) return false
        val trimmedSender = normalizedSender.trim()
        return ignoredSenders.any { rawPattern ->
            val pattern = DigitNormalizer.normalize(rawPattern).trim()
            pattern.isNotEmpty() && (
                trimmedSender.equals(pattern, ignoreCase = true) ||
                    trimmedSender.contains(pattern, ignoreCase = true)
                )
        }
    }

    companion object {
        const val DYNAMIC_PASSWORD_TTL_MILLIS: Long = 120_000L
        const val DEFAULT_OTP_TTL_MILLIS: Long = 180_000L

        fun defaultRules(): List<OtpParserRule> = listOf(
            BankDynamicPasswordRule(),
            PrefixedCodeRule(),
            ContextualKeywordRule()
        )
    }
}
