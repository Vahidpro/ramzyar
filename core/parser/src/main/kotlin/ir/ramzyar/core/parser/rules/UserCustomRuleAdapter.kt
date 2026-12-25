package ir.ramzyar.core.parser.rules

import ir.ramzyar.core.model.CustomOtpRule
import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind
import ir.ramzyar.core.parser.DigitNormalizer
import ir.ramzyar.core.parser.OtpParserRule
import ir.ramzyar.core.parser.RuleMatch

class UserCustomRuleAdapter(
    private val customRule: CustomOtpRule
) : OtpParserRule {

    override val priority: Int = 120
    override val name: String = "custom:${customRule.name}"

    override fun parse(
        normalizedBody: String,
        normalizedSender: String,
        originalBody: String
    ): RuleMatch? {
        if (!customRule.isEnabled) return null

        val rawSenderPattern = customRule.senderPattern.trim()
        if (rawSenderPattern.isNotBlank()) {
            val normalizedPattern = DigitNormalizer.normalize(rawSenderPattern)
            val senderMatches = normalizedSender.contains(normalizedPattern, ignoreCase = true) ||
                normalizedBody.contains(normalizedPattern, ignoreCase = true)
            if (!senderMatches) return null
        }

        return if (customRule.isRegexMode) {
            parseWithRegex(normalizedBody)
        } else {
            parseSimple(normalizedBody)
        }
    }

    private fun parseWithRegex(normalizedBody: String): RuleMatch? {
        val pattern = customRule.regexPattern.trim()
        if (pattern.isEmpty()) return null

        val match = runCatching {
            Regex(pattern).find(normalizedBody)
        }.getOrNull() ?: return null

        val rawCode = match.groupValues.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: match.value
        val normalizedCode = DigitNormalizer.normalize(rawCode).trim()
        if (normalizedCode.isBlank() || normalizedCode.length !in MIN_CODE_LENGTH..MAX_CODE_LENGTH) {
            return null
        }

        return RuleMatch(
            code = normalizedCode,
            category = OtpCategory.VERIFICATION,
            confidence = CUSTOM_RULE_CONFIDENCE
        )
    }

    private fun parseSimple(normalizedBody: String): RuleMatch? {
        val minDigits = customRule.minDigits.coerceIn(MIN_CODE_LENGTH, MAX_CODE_LENGTH)
        val maxDigits = customRule.maxDigits.coerceIn(minDigits, MAX_CODE_LENGTH)
        val keyword = DigitNormalizer.normalize(customRule.keywordBefore.trim())

        val matcher = runCatching {
            if (keyword.isNotEmpty()) {
                Regex(
                    pattern = """${Regex.escape(keyword)}[\s\S]{0,$MAX_KEYWORD_GAP}?(?<!\d)(\d{$minDigits,$maxDigits})(?!\d)""",
                    options = setOf(RegexOption.IGNORE_CASE)
                )
            } else {
                Regex("""(?<!\d)(\d{$minDigits,$maxDigits})(?!\d)""")
            }
        }.getOrNull() ?: return null

        val match = matcher.find(normalizedBody) ?: return null
        val code = DigitNormalizer.normalize(match.groupValues[1]).trim()
        if (code.isBlank() || code.length !in MIN_CODE_LENGTH..MAX_CODE_LENGTH) {
            return null
        }

        return RuleMatch(
            code = code,
            category = OtpCategory.VERIFICATION,
            confidence = CUSTOM_RULE_CONFIDENCE
        )
    }

    companion object {
        private const val MIN_CODE_LENGTH = 3
        private const val MAX_CODE_LENGTH = 12
        private const val MAX_KEYWORD_GAP = 35
        private const val CUSTOM_RULE_CONFIDENCE = 98
    }
}

fun CustomOtpRule.toCustomServiceInfo(): ServiceInfo {
    val displayName = name.trim().ifBlank { "Custom" }
    val badge = displayName
        .filter { !it.isWhitespace() }
        .take(3)
        .uppercase()
        .ifBlank { "CUS" }
    return ServiceInfo(
        id = "custom_$id",
        nameFa = displayName,
        nameEn = displayName,
        accentColorHex = 0xFF0E7C66L,
        kind = ServiceKind.PLATFORM,
        shortBadge = badge
    )
}
