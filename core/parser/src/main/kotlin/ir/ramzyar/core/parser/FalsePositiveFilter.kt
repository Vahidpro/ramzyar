package ir.ramzyar.core.parser

object FalsePositiveFilter {

    private val STRONG_OTP_SIGNAL_REGEX = Regex(
        pattern = """(?:رمز[\s\u200C]*(?:پویا|دوم|یکبار|یک[ \t]*بار|اینترنتی|کارت|عبور|ورود|تراکنش|خرید|پرداخت|شما|[:\-])|پویا[ \t]*[:\-]|کد[\s\u200C]*(?:تایید|تائید|ورود|فعال[\s\u200C]*سازی|احراز|امنیتی|یکبار|یک[ \t]*بار|اختصاصی|عبور|عضویت|ثبت[\s\u200C]*نام|موقت|دسترسی|ارسالی|شما|[:\-])|(?<![a-zA-Z])(?:otp|one[-\s]?time|verification\s+code|security\s+code|login\s+code|sign[-\s]?in\s+code|auth(?:entication)?\s+code|confirmation\s+code|activation\s+code|dynamic\s+password|passcode|2fa|mfa)(?![a-zA-Z])|(?<![A-Za-z0-9])(?:G|WA|FB|IG|TG|MS|GH)-\d{4,8}(?!\d)|@[a-zA-Z0-9.-]+[ \t]+#\d{4,8})""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val GENERIC_EN_OTP_SIGNAL_REGEX = Regex(
        pattern = """(?<![a-zA-Z])(?<!promo\s)(?<!discount\s)(?<!coupon\s)(?<!tracking\s)(?<!postal\s)(?<!zip\s)(?<!order\s)(?<!referral\s)(?<!voucher\s)(?<!gift\s)(?:verify|code|pin)(?![a-zA-Z])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val BANK_RECEIPT_REGEX = Regex(
        pattern = """(?:برداشت|واریز|مانده|موجودی|انتقال\s+وجه|حواله|پایا|ساتنا|صورتحساب|پرداخت\s+موفق|خرید\s+موفق|قسط|اقساط)"""
    )

    private val PROMO_AD_REGEX = Regex(
        pattern = """(?:کد\s*تخفیف|تخفیف|قرعه[\s\u200C]*کشی|جایزه|پیشنهاد\s+ویژه|فروش\s+ویژه|حراج|لغو\s*11|لغو\s+ارسال|(?<![a-zA-Z])(?:promo\s+code|discount\s+code|coupon|unsubscribe|special\s+offer)(?![a-zA-Z]))""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val TRACKING_REGEX = Regex(
        pattern = """(?:کد\s*رهگیری|کد\s*پیگیری|رهگیری\s+مرسوله|مرسوله\s+پستی|شماره\s*پیگیری|شماره\s*مرجع|کد\s*پستی|(?<![a-zA-Z])(?:tracking\s+(?:code|number)|postal\s+code)(?![a-zA-Z]))""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // --- Masking patterns (ordered carefully from widest/most specific to narrowest) ---

    // Full 16-digit card numbers (plain, spaced, dashed, or partially masked with *)
    private val CARD_FULL_REGEX = Regex(
        pattern = """(?<!\d)(?:\d{4}[- ]?){3}\d{4}(?!\d)|(?<!\d)\d{4,6}[- ]?\*{2,12}[- ]?\d{4}(?!\d)|(?<!\d)\d{4}[- ]?(?:\*{4}[- ]?){1,2}\d{4}(?!\d)|\*{2,}\d{4}(?!\d)|\*\d{4}(?!\d)"""
    )

    // IBAN (IR + 12..26 digits with optional horizontal spaces/dashes)
    private val IBAN_REGEX = Regex(
        pattern = """(?<![a-zA-Z])IR[ -]?\d[\d -]{10,28}\d(?!\d)""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Card or account number explicitly labeled (same-line only)
    private val LABELED_CARD_REGEX = Regex(
        pattern = """(?:شماره[ \t]+کارت|کارت[ \t]+شماره|کارت[ \t]+به[ \t]+شماره|کارت)[ \t]*[:\-]?[ \t]*\*?\d[\d*\-]{2,19}\d|\bcard[ \t]*(?:no\.?|number|#)?[ \t]*[:\-]?[ \t]*\*?\d[\d*\-]{2,18}\d""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val LABELED_ACCOUNT_REGEX = Regex(
        pattern = """(?:شماره[ \t]+حساب|حساب|سپرده|شماره[ \t]+سپرده|شبا)[ \t]*[:\-]?[ \t]*\d[\d\-./]{2,24}\d"""
    )

    // Iranian mobile (+989..., 00989..., 09...) and landlines (021..., etc.)
    private val PHONE_REGEX = Regex(
        pattern = """(?<!\d)(?:(?:\+|00)?98|0)9\d{2}[- ]?\d{3}[- ]?\d{4}(?!\d)|(?<!\d)(?:(?:\+|00)?98|0)(?:21|26|31|41|51|61|71|81|11|13|17|23|24|25|28|34|35|38|44|45|54|56|58|66|74|76|77|83|84|86|87)[- ]?\d{7,8}(?!\d)"""
    )

    private val LABELED_PHONE_REGEX = Regex(
        pattern = """(?:تلفن|تماس|پشتیبانی|مرکز[ \t]+تماس|شماره[ \t]+تماس)[ \t]*[:\-]?[ \t]*\+?\d[\d\-]{2,14}"""
    )

    // Dates: 1404/01/15, 2026-05-01, 04/12/25, 15/01/1404, 1404/01
    private val DATE_REGEX = Regex(
        pattern = """(?<!\d)(?:(?:13|14|19|20)\d{2}[/.-](?:0?[1-9]|1[0-2])[/.-](?:0?[1-9]|[12]\d|3[01])|(?:0?[1-9]|[12]\d|3[01])[/.-](?:0?[1-9]|1[0-2])[/.-](?:13|14|19|20)\d{2}|\d{2}/(?:0?[1-9]|1[0-2])/(?:0?[1-9]|[12]\d|3[01])|(?:13|14|19|20)\d{2}/(?:0?[1-9]|1[0-2]))(?!\d)"""
    )

    // Times: 14:30, 14:30:22
    private val TIME_REGEX = Regex(
        pattern = """(?<!\d)(?:[01]?\d|2[0-3]):[0-5]\d(?::[0-5]\d)?(?!\d)"""
    )

    // Monetary amounts with currency suffix (same-line only)
    private val CURRENCY_AMOUNT_REGEX = Regex(
        pattern = """(?<!\d)\d[\d,.]*[ \t]*(?:ریال|تومان|تومن|irr|rials?|toman|irt)(?![آ-یa-zA-Z0-9])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Comma-formatted numbers like 250,000 or 1,500,000
    private val COMMA_NUMBER_REGEX = Regex(
        pattern = """(?<!\d)\d{1,3}(?:,\d{3})+(?!\d)"""
    )

    // Labeled monetary or balance values (same-line only)
    private val LABELED_AMOUNT_REGEX = Regex(
        pattern = """(?:مبلغ(?:[ \t]*\([^)\n]*\))?|مانده(?:[ \t]*\([^)\n]*\))?|موجودی(?:[ \t]*\([^)\n]*\))?|حداقل|حداکثر|تراکنش|کارمزد|بدهی|قسط|برداشت|واریز|amount|balance)[ \t]*[:\-=][ \t]*[+-]?[ \t]*\d[\d,.]*|(?:مبلغ|مانده|موجودی)[ \t]+[+-]?\d[\d,.]*""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Tracking / reference / discount / terminal / merchant / postal numbers (same-line only)
    private val NON_OTP_LABELED_CODE_REGEX = Regex(
        pattern = """(?:کد[ \t]*رهگیری|کد[ \t]*پیگیری|شماره[ \t]*پیگیری|شماره[ \t]*مرجع|شماره[ \t]*سفارش|کد[ \t]*سفارش|کد[ \t]*پستی|کد[ \t]*تخفیف|کد[ \t]*ملی|کد[ \t]*شعبه|پایانه|پذیرنده|مرجع)[ \t]*[:\-]?[ \t]*\d[\d-]*"""
    )

    // Unsubscribe suffix "لغو 11" / "لغو11"
    private val UNSUBSCRIBE_11_REGEX = Regex(
        pattern = """لغو[ \t]*11(?!\d)"""
    )

    private val PRECEDING_RAMZ_REGEX = Regex(
        pattern = """(?:رمز[\s\u200C]+|کارت[\s\u200C]+به[\s\u200C]+)$"""
    )

    fun isLikelyNonOtp(normalizedBody: String): Boolean {
        if (normalizedBody.isBlank()) return true

        // If the message contains a strong OTP signal (e.g. رمز پویا, کد تایید, G-123456, WebOTP),
        // never reject it even if it also contains amounts, balance, or "لغو 11".
        if (STRONG_OTP_SIGNAL_REGEX.containsMatchIn(normalizedBody)) {
            return false
        }

        val hasGenericEnSignal = GENERIC_EN_OTP_SIGNAL_REGEX.containsMatchIn(normalizedBody)
        if (hasGenericEnSignal) {
            return false
        }

        // Pure banking transaction receipt (debit/credit/balance without any OTP keyword)
        if (BANK_RECEIPT_REGEX.containsMatchIn(normalizedBody)) {
            return true
        }

        // Pure promotional/advertising SMS
        if (PROMO_AD_REGEX.containsMatchIn(normalizedBody)) {
            return true
        }

        // Pure postal/order tracking SMS
        if (TRACKING_REGEX.containsMatchIn(normalizedBody)) {
            return true
        }

        return false
    }

    fun maskNonOtpNumbers(normalizedBody: String): String {
        if (normalizedBody.isBlank()) return normalizedBody
        var result = normalizedBody

        result = maskDigitsInMatches(result, IBAN_REGEX)
        result = maskDigitsInMatches(result, CARD_FULL_REGEX)
        result = maskLabeledCardMatches(result)
        result = maskDigitsInMatches(result, LABELED_ACCOUNT_REGEX)
        result = maskDigitsInMatches(result, PHONE_REGEX)
        result = maskDigitsInMatches(result, LABELED_PHONE_REGEX)
        result = maskDigitsInMatches(result, DATE_REGEX)
        result = maskDigitsInMatches(result, TIME_REGEX)
        result = maskDigitsInMatches(result, CURRENCY_AMOUNT_REGEX)
        result = maskDigitsInMatches(result, COMMA_NUMBER_REGEX)
        result = maskDigitsInMatches(result, LABELED_AMOUNT_REGEX)
        result = maskDigitsInMatches(result, NON_OTP_LABELED_CODE_REGEX)
        result = maskDigitsInMatches(result, UNSUBSCRIBE_11_REGEX)

        return result
    }

    private fun maskLabeledCardMatches(text: String): String {
        return LABELED_CARD_REGEX.replace(text) { match ->
            // Do not mask "رمز کارت: 583921" where "کارت" is preceded by "رمز"
            val before = text.substring(0, match.range.first)
            if (PRECEDING_RAMZ_REGEX.containsMatchIn(before)) {
                match.value
            } else {
                replaceDigitsWithUnderscore(match.value)
            }
        }
    }

    private fun maskDigitsInMatches(text: String, regex: Regex): String {
        return regex.replace(text) { match ->
            replaceDigitsWithUnderscore(match.value)
        }
    }

    private fun replaceDigitsWithUnderscore(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            sb.append(if (ch in '0'..'9') '_' else ch)
        }
        return sb.toString()
    }
}
