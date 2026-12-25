package ir.ramzyar.core.parser.rules

import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.parser.OtpParserRule
import ir.ramzyar.core.parser.RuleMatch

class PrefixedCodeRule : OtpParserRule {

    override val priority: Int = 90
    override val name: String = "PrefixedCodeRule"

    override fun parse(
        normalizedBody: String,
        normalizedSender: String,
        originalBody: String
    ): RuleMatch? {
        // 1. WebOTP standard format: "@example.com #123456"
        WEB_OTP_REGEX.find(normalizedBody)?.let { match ->
            return RuleMatch(
                code = match.groupValues[1],
                category = inferCategory(normalizedBody),
                confidence = 96
            )
        }

        // 2. Service-prefixed codes: "G-123456", "WA-123456", "FB-123456", "IG-123456", etc.
        // Extract only the numeric part so users can paste cleanly into form fields that already supply the prefix.
        PREFIXED_CODE_REGEX.find(normalizedBody)?.let { match ->
            return RuleMatch(
                code = match.groupValues[2],
                category = inferCategory(normalizedBody),
                confidence = 95
            )
        }

        return null
    }

    private fun inferCategory(normalizedBody: String): OtpCategory = when {
        DYNAMIC_HINT_REGEX.containsMatchIn(normalizedBody) -> OtpCategory.DYNAMIC_PASSWORD
        LOGIN_HINT_REGEX.containsMatchIn(normalizedBody) -> OtpCategory.LOGIN_CODE
        else -> OtpCategory.VERIFICATION
    }

    companion object {
        private val WEB_OTP_REGEX = Regex(
            pattern = """@[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)+[ \t]+#(\d{4,8})(?!\d)"""
        )

        private val PREFIXED_CODE_REGEX = Regex(
            pattern = """(?<![A-Za-z0-9])(G|WA|FB|IG|TG|MS|GH)-(\d{4,8})(?!\d)"""
        )

        private val DYNAMIC_HINT_REGEX = Regex(
            pattern = """(?:رمز[\s\u200C]*پویا|رمز[\s\u200C]*دوم|dynamic\s+password)""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        private val LOGIN_HINT_REGEX = Regex(
            pattern = """(?:کد[\s\u200C]*ورود|رمز[\s\u200C]*ورود|ورود\s+به|(?<![a-zA-Z])(?:login|log\s+in|sign[-\s]?in)(?![a-zA-Z]))""",
            options = setOf(RegexOption.IGNORE_CASE)
        )
    }
}
