package ir.ramzyar.core.model

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun String.toPersianDigits(): String {
    if (isEmpty()) return this
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(PERSIAN_DIGITS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun Number.toPersianDigits(): String = toString().toPersianDigits()

fun String.localizeDigits(language: AppLanguage): String = when (language) {
    AppLanguage.PERSIAN -> toPersianDigits()
    AppLanguage.ENGLISH -> this
}

fun Number.localizeDigits(language: AppLanguage): String = toString().localizeDigits(language)
