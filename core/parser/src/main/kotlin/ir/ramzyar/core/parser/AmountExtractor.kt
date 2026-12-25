package ir.ramzyar.core.parser

object AmountExtractor {

    private data class ExtractedAmount(
        val cleanDigits: String,
        val normalizedUnit: String
    )

    private val LABELED_AMOUNT_BEFORE_UNIT_REGEX = Regex(
        pattern = """(?:مبلغ(?:[ \t]+(?:تراکنش|خرید|پرداخت|انتقال|قابل[ \t]+پرداخت))?|amount)[ \t]*[:\-=]?[ \t]*(\d{1,3}(?:,\d{3})+|\d{2,15})[ \t]*(ریال|ريال|تومان|تومن|irr|rials?|toman|irt)?(?![آ-یa-zA-Z0-9])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val LABELED_UNIT_IN_PARENS_REGEX = Regex(
        pattern = """(?:مبلغ|amount)[ \t]*\([ \t]*(ریال|ريال|تومان|تومن|irr|rials?|toman|irt)[ \t]*\)[ \t]*[:\-=]?[ \t]*(\d{1,3}(?:,\d{3})+|\d{2,15})(?![0-9])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val STANDALONE_AMOUNT_REGEX = Regex(
        pattern = """(?<!\d)(\d{1,3}(?:,\d{3})+|\d{3,15})[ \t]*(ریال|ريال|تومان|تومن|irr|rials?|toman|irt)(?![آ-یa-zA-Z0-9])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val NON_TRANSACTION_PREFIX_REGEX = Regex(
        pattern = """(?:مانده|موجودی|کارمزد|حداقل|حداکثر|سقف|بدهی|قسط|balance|fee|limit)\s*(?:\([^)]*\))?\s*[:\-=]?\s*[+-]?\s*$""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun extract(normalizedBody: String): String? {
        val extracted = extractInternal(normalizedBody) ?: return null
        return "${formatWithCommas(extracted.cleanDigits)} ${extracted.normalizedUnit}"
    }

    fun extractAmountInToman(normalizedBody: String): Long? {
        if (normalizedBody.isBlank()) return null
        val normalized = DigitNormalizer.normalize(normalizedBody)
        val extracted = extractInternal(normalized) ?: return null
        val numericValue = extracted.cleanDigits.toLongOrNull() ?: return null
        if (numericValue <= 0L) return null

        val tomanValue = when (extracted.normalizedUnit) {
            "تومان" -> numericValue
            "ریال" -> numericValue / 10L
            else -> return null
        }
        return tomanValue.takeIf { it > 0L }
    }

    private fun extractInternal(normalizedBody: String): ExtractedAmount? {
        if (normalizedBody.isBlank()) return null

        // 1. Check "مبلغ(ریال): 250,000" format first
        LABELED_UNIT_IN_PARENS_REGEX.find(normalizedBody)?.let { match ->
            val rawUnit = match.groupValues[1]
            val rawDigits = match.groupValues[2]
            parseAmount(rawDigits, rawUnit)?.let { return it }
        }

        // 2. Check explicit "مبلغ: 250,000 ریال" or "Amount: 120,000 IRR" format
        LABELED_AMOUNT_BEFORE_UNIT_REGEX.find(normalizedBody)?.let { match ->
            val rawDigits = match.groupValues[1]
            val rawUnit = match.groupValues[2]
            parseAmount(rawDigits, rawUnit.ifBlank { "ریال" })?.let { return it }
        }

        // 3. Fallback: standalone amount with explicit currency, strictly excluding balance/fee lines
        for (match in STANDALONE_AMOUNT_REGEX.findAll(normalizedBody)) {
            val lineStart = normalizedBody.lastIndexOf('\n', startIndex = (match.range.first - 1).coerceAtLeast(0))
                .let { if (it < 0) 0 else it + 1 }
            val prefixOnLine = normalizedBody.substring(lineStart, match.range.first)
            if (NON_TRANSACTION_PREFIX_REGEX.containsMatchIn(prefixOnLine)) {
                continue
            }
            val rawDigits = match.groupValues[1]
            val rawUnit = match.groupValues[2]
            parseAmount(rawDigits, rawUnit)?.let { return it }
        }

        return null
    }

    private fun parseAmount(rawNumber: String, rawUnit: String): ExtractedAmount? {
        val cleanDigits = rawNumber.replace(",", "").trimStart('0')
        if (cleanDigits.isEmpty() || cleanDigits.length > 15) return null
        val normalizedUnit = normalizeUnit(rawUnit)
        return ExtractedAmount(cleanDigits = cleanDigits, normalizedUnit = normalizedUnit)
    }

    private fun normalizeUnit(rawUnit: String): String = when (rawUnit.trim().lowercase()) {
        "تومان", "تومن", "toman", "irt" -> "تومان"
        "ریال", "ريال", "irr", "rial", "rials", "" -> "ریال"
        else -> rawUnit.trim()
    }

    private fun formatWithCommas(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        val remainder = digits.length % 3
        if (remainder > 0) {
            sb.append(digits, 0, remainder)
            sb.append(',')
        }
        var i = remainder
        while (i < digits.length) {
            if (i > remainder) sb.append(',')
            sb.append(digits, i, i + 3)
            i += 3
        }
        return sb.toString()
    }
}
