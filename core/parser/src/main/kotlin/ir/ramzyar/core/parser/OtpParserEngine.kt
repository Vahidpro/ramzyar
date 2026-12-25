package ir.ramzyar.core.parser

import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.model.ServiceKind
import ir.ramzyar.core.parser.rules.BankDynamicPasswordRule
import ir.ramzyar.core.parser.rules.ContextualKeywordRule
import ir.ramzyar.core.parser.rules.PrefixedCodeRule

class OtpParserEngine(
    private val rules: List<OtpParserRule> = defaultRules(),
    private val serviceCatalog: ServiceCatalog = ServiceCatalog,
    private val amountExtractor: AmountExtractor = AmountExtractor,
    private val falsePositiveFilter: FalsePositiveFilter = FalsePositiveFilter
) {

    private val sortedRules: List<OtpParserRule> = rules.sortedByDescending { it.priority }

    fun parse(input: RawMessageInput): OtpMessage? {
        if (input.body.isBlank()) return null

        val normalizedBody = DigitNormalizer.normalize(input.body)
        val normalizedSender = DigitNormalizer.normalize(input.sender)

        if (falsePositiveFilter.isLikelyNonOtp(normalizedBody)) {
            return null
        }

        val ruleMatch = sortedRules.firstNotNullOfOrNull { rule ->
            rule.parse(
                normalizedBody = normalizedBody,
                normalizedSender = normalizedSender,
                originalBody = input.body
            )
        } ?: return null

        val service = serviceCatalog.resolve(
            normalizedSender = normalizedSender,
            normalizedBody = normalizedBody
        )

        val amount = amountExtractor.extract(normalizedBody)

        val category = if (
            service.kind == ServiceKind.BANK &&
            amount != null &&
            ruleMatch.category == OtpCategory.GENERAL
        ) {
            OtpCategory.DYNAMIC_PASSWORD
        } else {
            ruleMatch.category
        }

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
            source = input.source,
            receivedAtMillis = input.receivedAtMillis,
            expiresAtMillis = input.receivedAtMillis + ttlMillis
        )
    }

    fun parseRaw(
        sender: String,
        body: String,
        receivedAtMillis: Long,
        source: OtpSourceType = OtpSourceType.SMS
    ): OtpMessage? = parse(
        RawMessageInput(
            sender = sender,
            body = body,
            receivedAtMillis = receivedAtMillis,
            source = source
        )
    )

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
