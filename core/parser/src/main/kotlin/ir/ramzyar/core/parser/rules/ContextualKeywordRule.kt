package ir.ramzyar.core.parser.rules

import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.parser.FalsePositiveFilter
import ir.ramzyar.core.parser.OtpParserRule
import ir.ramzyar.core.parser.RuleMatch

class ContextualKeywordRule : OtpParserRule {

    override val priority: Int = 80
    override val name: String = "ContextualKeywordRule"

    private data class KeywordSpec(
        val regex: Regex,
        val weight: Int,
        val category: OtpCategory,
        val rejectIfFollowedBy: Regex? = null,
        val rejectIfPrecededBy: Regex? = null
    )

    private data class KeywordHit(
        val range: IntRange,
        val weight: Int,
        val category: OtpCategory
    )

    private data class Candidate(
        val code: String,
        val range: IntRange
    )

    override fun parse(
        normalizedBody: String,
        normalizedSender: String,
        originalBody: String
    ): RuleMatch? {
        val maskedBody = FalsePositiveFilter.maskNonOtpNumbers(normalizedBody)
        val keywords = findKeywords(maskedBody)
        if (keywords.isEmpty()) return null

        val candidates = findCandidates(maskedBody)
        if (candidates.isEmpty()) return null

        var bestCandidate: Candidate? = null
        var bestKeyword: KeywordHit? = null
        var bestScore = Int.MIN_VALUE

        for (candidate in candidates) {
            for (keyword in keywords) {
                val score = scorePair(maskedBody, candidate, keyword)
                if (score > bestScore) {
                    bestScore = score
                    bestCandidate = candidate
                    bestKeyword = keyword
                }
            }
        }

        if (bestCandidate == null || bestKeyword == null || bestScore < MIN_ACCEPTABLE_SCORE) {
            return null
        }

        val category = resolveCategory(bestKeyword.category, maskedBody)
        val confidence = bestScore.coerceIn(50, 92)
        return RuleMatch(
            code = bestCandidate.code,
            category = category,
            confidence = confidence
        )
    }

    private fun findKeywords(text: String): List<KeywordHit> {
        val hits = mutableListOf<KeywordHit>()
        for (spec in KEYWORD_SPECS) {
            for (match in spec.regex.findAll(text)) {
                if (spec.rejectIfFollowedBy != null) {
                    val after = text.substring(match.range.last + 1, minOf(text.length, match.range.last + 25))
                    if (spec.rejectIfFollowedBy.containsMatchIn(after)) continue
                }
                if (spec.rejectIfPrecededBy != null) {
                    val before = text.substring(maxOf(0, match.range.first - 25), match.range.first)
                    if (spec.rejectIfPrecededBy.containsMatchIn(before)) continue
                }
                hits.add(KeywordHit(match.range, spec.weight, spec.category))
            }
        }
        return hits
    }

    private fun findCandidates(text: String): List<Candidate> {
        val results = mutableListOf<Candidate>()
        val usedRanges = mutableListOf<IntRange>()

        // Hyphenated 6-digit codes such as "123-456" (WhatsApp, Microsoft, etc.)
        for (match in HYPHENATED_6_REGEX.findAll(text)) {
            val code = match.groupValues[1] + match.groupValues[2]
            results.add(Candidate(code = code, range = match.range))
            usedRanges.add(match.range)
        }

        // Standard 4 to 8 digit codes
        for (match in DIGIT_4_TO_8_REGEX.findAll(text)) {
            if (usedRanges.any { it.first <= match.range.first && match.range.last <= it.last }) {
                continue
            }
            val code = match.groupValues[1]
            // Skip explicit year references like "سال 1404"
            val before = text.substring(maxOf(0, match.range.first - 10), match.range.first)
            if (code.length == 4 && YEAR_PREFIX_REGEX.containsMatchIn(before)) {
                continue
            }
            results.add(Candidate(code = code, range = match.range))
        }

        return results
    }

    private fun scorePair(text: String, candidate: Candidate, keyword: KeywordHit): Int {
        // Overlapping range shouldn't happen, guard anyway
        if (candidate.range.first <= keyword.range.last && keyword.range.first <= candidate.range.last) {
            return Int.MIN_VALUE
        }

        val isAfter = candidate.range.first > keyword.range.last
        val distance: Int
        val between: String
        if (isAfter) {
            distance = candidate.range.first - keyword.range.last - 1
            if (distance > 120) return Int.MIN_VALUE
            between = text.substring(keyword.range.last + 1, candidate.range.first)
        } else {
            distance = keyword.range.first - candidate.range.last - 1
            if (distance > 80) return Int.MIN_VALUE
            between = text.substring(candidate.range.last + 1, keyword.range.first)
        }

        val newlines = countNewlines(between)
        if (isAfter && newlines > 2) return Int.MIN_VALUE
        if (!isAfter && newlines > 1) return Int.MIN_VALUE

        var score = keyword.weight

        if (isAfter) {
            score += maxOf(0, 55 - distance)
            score += when (newlines) {
                0 -> 22
                1 -> 12
                else -> 4
            }
            if (DIRECT_SEPARATOR_REGEX.matches(between)) {
                score += 18
            }
        } else {
            score += maxOf(0, 45 - distance)
            score += if (newlines == 0) 16 else 8
        }

        // Slight preference for typical 5-6 digit OTP lengths
        score += when (candidate.code.length) {
            5, 6 -> 8
            4, 7, 8 -> 3
            else -> 0
        }

        // Mild penalty for 4-digit year-like numbers unless directly attached to the keyword
        if (candidate.code.length == 4) {
            val numeric = candidate.code.toIntOrNull()
            val looksLikeYear = numeric != null && (numeric in 1380..1420 || numeric in 1990..2035)
            if (looksLikeYear && !(isAfter && distance <= 4 && DIRECT_SEPARATOR_REGEX.matches(between))) {
                score -= 18
            }
        }

        return score
    }

    private fun resolveCategory(keywordCategory: OtpCategory, text: String): OtpCategory {
        if (keywordCategory != OtpCategory.GENERAL) return keywordCategory
        return when {
            DYNAMIC_BODY_HINT_REGEX.containsMatchIn(text) -> OtpCategory.DYNAMIC_PASSWORD
            LOGIN_BODY_HINT_REGEX.containsMatchIn(text) -> OtpCategory.LOGIN_CODE
            VERIFY_BODY_HINT_REGEX.containsMatchIn(text) -> OtpCategory.VERIFICATION
            else -> OtpCategory.GENERAL
        }
    }

    private fun countNewlines(s: String): Int {
        var count = 0
        for (ch in s) {
            if (ch == '\n') count++
        }
        return count
    }

    companion object {
        private const val MIN_ACCEPTABLE_SCORE = 35

        private val DIGIT_4_TO_8_REGEX = Regex("""(?<!\d)(\d{4,8})(?!\d)""")
        private val HYPHENATED_6_REGEX = Regex("""(?<!\d)(\d{3})-(\d{3})(?!\d)""")
        private val DIRECT_SEPARATOR_REGEX = Regex("""^[ \t]*[:\-=،]?[ \t]*\n?[ \t]*$""")
        private val YEAR_PREFIX_REGEX = Regex("""سال[ \t]*$""")

        private val NON_OTP_FA_CODE_SUFFIX = Regex(
            pattern = """^[ \t]*(?:رهگیری|پیگیری|تخفیف|پستی|ملی|سفارش|اقتصادی|شعبه|کالا|پرسنلی)"""
        )

        private val NON_OTP_EN_CODE_PREFIX = Regex(
            pattern = """(?:promo|discount|coupon|tracking|postal|zip|order|referral|voucher|gift|error|status|area|country)[ \t]+$""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        private val DYNAMIC_BODY_HINT_REGEX = Regex(
            pattern = """(?:رمز[\s\u200C]*پویا|رمز[\s\u200C]*دوم|dynamic\s+password)""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        private val LOGIN_BODY_HINT_REGEX = Regex(
            pattern = """(?:ورود|(?<![a-zA-Z])(?:login|log\s+in|sign[-\s]?in)(?![a-zA-Z]))""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        private val VERIFY_BODY_HINT_REGEX = Regex(
            pattern = """(?:تایید|تائید|فعال[\s\u200C]*سازی|احراز|امنیتی|(?<![a-zA-Z])(?:verify|verification|confirm|confirmation|activate|activation|security|authenticate|otp|one[-\s]?time|passcode)(?![a-zA-Z]))""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        private val KEYWORD_SPECS: List<KeywordSpec> = listOf(
            // Persian dynamic password keywords
            KeywordSpec(
                regex = Regex("""رمز[\s\u200C]*(?:دوم[\s\u200C]*پویا|پویا|دوم|اینترنتی)"""),
                weight = 42,
                category = OtpCategory.DYNAMIC_PASSWORD
            ),
            // Persian login keywords
            KeywordSpec(
                regex = Regex("""(?:کد[\s\u200C]*ورود|رمز[\s\u200C]*ورود|رمز[\s\u200C]*عبور)"""),
                weight = 40,
                category = OtpCategory.LOGIN_CODE
            ),
            // Persian verification keywords
            KeywordSpec(
                regex = Regex("""کد[\s\u200C]*(?:تایید|تائید|فعال[\s\u200C]*سازی|احراز(?:\s+هویت)?|امنیتی|یک[\s\u200C]*بار[\s\u200C]*مصرف|عضویت|ثبت[\s\u200C]*نام|اختصاصی|موقت|ارسالی)"""),
                weight = 40,
                category = OtpCategory.VERIFICATION
            ),
            // English dynamic / login / verification keywords
            KeywordSpec(
                regex = Regex("""(?<![a-zA-Z])dynamic\s+password(?![a-zA-Z])""", RegexOption.IGNORE_CASE),
                weight = 42,
                category = OtpCategory.DYNAMIC_PASSWORD
            ),
            KeywordSpec(
                regex = Regex("""(?<![a-zA-Z])(?:login|log\s+in|sign[-\s]?in)\s+code(?![a-zA-Z])""", RegexOption.IGNORE_CASE),
                weight = 40,
                category = OtpCategory.LOGIN_CODE
            ),
            KeywordSpec(
                regex = Regex(
                    """(?<![a-zA-Z])(?:verification\s+code|security\s+code|confirmation\s+code|activation\s+code|auth(?:entication)?\s+code|one[-\s]?time\s+(?:password|passcode|code)|one[-\s]?time|passcode|otp)(?![a-zA-Z])""",
                    RegexOption.IGNORE_CASE
                ),
                weight = 38,
                category = OtpCategory.VERIFICATION
            ),
            KeywordSpec(
                regex = Regex("""(?<![a-zA-Z])verify(?![a-zA-Z])""", RegexOption.IGNORE_CASE),
                weight = 24,
                category = OtpCategory.VERIFICATION
            ),
            // General Persian keywords (filtered against non-OTP compounds)
            KeywordSpec(
                regex = Regex("""(?<![آ-ی])رمز(?![آ-ی])"""),
                weight = 24,
                category = OtpCategory.GENERAL
            ),
            KeywordSpec(
                regex = Regex("""(?<![آ-ی])کد(?![آ-ی])"""),
                weight = 22,
                category = OtpCategory.GENERAL,
                rejectIfFollowedBy = NON_OTP_FA_CODE_SUFFIX
            ),
            // General English keywords (filtered against promo/tracking compounds)
            KeywordSpec(
                regex = Regex("""(?<![a-zA-Z])(?:code|pin)(?![a-zA-Z])""", RegexOption.IGNORE_CASE),
                weight = 22,
                category = OtpCategory.GENERAL,
                rejectIfPrecededBy = NON_OTP_EN_CODE_PREFIX
            )
        )
    }
}
