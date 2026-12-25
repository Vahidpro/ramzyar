package ir.ramzyar.core.parser.rules

import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.parser.FalsePositiveFilter
import ir.ramzyar.core.parser.OtpParserRule
import ir.ramzyar.core.parser.RuleMatch

class BankDynamicPasswordRule : OtpParserRule {

    override val priority: Int = 100
    override val name: String = "BankDynamicPasswordRule"

    override fun parse(
        normalizedBody: String,
        normalizedSender: String,
        originalBody: String
    ): RuleMatch? {
        val maskedBody = FalsePositiveFilter.maskNonOtpNumbers(normalizedBody)

        // 1. Primary dynamic password phrases (forward search, then backward search)
        for (keywordMatch in PRIMARY_KEYWORD_REGEX.findAll(maskedBody)) {
            findCodeAfter(maskedBody, keywordMatch.range.last + 1, maxChars = 70, maxNewlines = 2)?.let { code ->
                return RuleMatch(
                    code = code,
                    category = OtpCategory.DYNAMIC_PASSWORD,
                    confidence = 98
                )
            }
            findCodeBefore(maskedBody, keywordMatch.range.first, maxChars = 40, maxNewlines = 1)?.let { code ->
                return RuleMatch(
                    code = code,
                    category = OtpCategory.DYNAMIC_PASSWORD,
                    confidence = 94
                )
            }
        }

        // 2. Standalone "پویا" keyword (tight window)
        for (puyaMatch in STANDALONE_PUYA_REGEX.findAll(maskedBody)) {
            findCodeAfter(maskedBody, puyaMatch.range.last + 1, maxChars = 35, maxNewlines = 1)?.let { code ->
                return RuleMatch(
                    code = code,
                    category = OtpCategory.DYNAMIC_PASSWORD,
                    confidence = 92
                )
            }
            findCodeBefore(maskedBody, puyaMatch.range.first, maxChars = 25, maxNewlines = 1)?.let { code ->
                return RuleMatch(
                    code = code,
                    category = OtpCategory.DYNAMIC_PASSWORD,
                    confidence = 88
                )
            }
        }

        // 3. Bare "رمز:" / "رمز-" followed by 5-8 digits (excluding "رمز ورود:" / "رمز عبور:")
        BARE_RAMZ_COLON_REGEX.find(maskedBody)?.let { match ->
            val lineStart = maskedBody.lastIndexOf('\n', startIndex = (match.range.first - 1).coerceAtLeast(0))
                .let { if (it < 0) 0 else it + 1 }
            val lineEnd = maskedBody.indexOf('\n', startIndex = match.range.last)
                .let { if (it < 0) maskedBody.length else it }
            val line = maskedBody.substring(lineStart, lineEnd)
            if (!LOGIN_RAMZ_EXCLUSION_REGEX.containsMatchIn(line)) {
                return RuleMatch(
                    code = match.groupValues[1],
                    category = OtpCategory.DYNAMIC_PASSWORD,
                    confidence = 88
                )
            }
        }

        return null
    }

    private fun findCodeAfter(
        text: String,
        startIndex: Int,
        maxChars: Int,
        maxNewlines: Int
    ): String? {
        if (startIndex >= text.length) return null
        val endIndex = minOf(text.length, startIndex + maxChars)
        val window = text.substring(startIndex, endIndex)
        for (digitMatch in CODE_5_TO_8_REGEX.findAll(window)) {
            val between = window.substring(0, digitMatch.range.first)
            if (countNewlines(between) > maxNewlines) break
            if (STOP_LABEL_REGEX.containsMatchIn(between)) break
            return digitMatch.groupValues[1]
        }
        return null
    }

    private fun findCodeBefore(
        text: String,
        endIndex: Int,
        maxChars: Int,
        maxNewlines: Int
    ): String? {
        if (endIndex <= 0) return null
        val startIndex = maxOf(0, endIndex - maxChars)
        val window = text.substring(startIndex, endIndex)
        val matches = CODE_5_TO_8_REGEX.findAll(window).toList()
        for (digitMatch in matches.asReversed()) {
            val between = window.substring(digitMatch.range.last + 1)
            if (countNewlines(between) > maxNewlines) continue
            if (STOP_LABEL_REGEX.containsMatchIn(between)) continue
            return digitMatch.groupValues[1]
        }
        return null
    }

    private fun countNewlines(s: String): Int {
        var count = 0
        for (ch in s) {
            if (ch == '\n') count++
        }
        return count
    }

    companion object {
        private val PRIMARY_KEYWORD_REGEX = Regex(
            pattern = """(?:رمز[\s\u200C]*(?:دوم[\s\u200C]*پویا|دوم[\s\u200C]*یک[\s\u200C]*بار[\s\u200C]*مصرف|پویا|دوم|یک[\s\u200C]*بار[\s\u200C]*مصرف|اینترنتی|کارت|تراکنش|خرید|پرداخت)|(?<![a-zA-Z])(?:dynamic\s+password|second\s+password)(?![a-zA-Z]))""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        private val STANDALONE_PUYA_REGEX = Regex(
            pattern = """(?<![آ-ی])پویا(?![آ-ی])"""
        )

        private val BARE_RAMZ_COLON_REGEX = Regex(
            pattern = """(?<![آ-ی])رمز[ \t]*[:\-=][ \t]*\n?[ \t]*(\d{5,8})(?!\d)"""
        )

        private val LOGIN_RAMZ_EXCLUSION_REGEX = Regex(
            pattern = """(?:ورود|عبور|ثبت[\s\u200C]*نام)"""
        )

        private val STOP_LABEL_REGEX = Regex(
            pattern = """(?:مبلغ|مانده|موجودی|تاریخ|تلفن|پشتیبانی)"""
        )

        private val CODE_5_TO_8_REGEX = Regex(
            pattern = """(?<!\d)(\d{5,8})(?!\d)"""
        )
    }
}
