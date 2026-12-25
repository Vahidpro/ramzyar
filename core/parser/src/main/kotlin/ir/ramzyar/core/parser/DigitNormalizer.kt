package ir.ramzyar.core.parser

object DigitNormalizer {

    fun normalize(text: String): String {
        if (text.isEmpty()) return text
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                // Persian digits ۰-۹ -> 0-9
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                // Arabic-Indic digits ٠-٩ -> 0-9
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                // Arabic Yeh / Alef Maksura -> Persian Yeh
                '\u064A', '\u0649' -> sb.append('\u06CC')
                // Arabic Kaf -> Persian Keheh
                '\u0643' -> sb.append('\u06A9')
                // Arabic Teh Marbuta -> Heh
                '\u0629' -> sb.append('\u0647')
                // Arabic Alef with Hamza above/below -> bare Alef (e.g., تأیید -> تایید)
                '\u0623', '\u0625' -> sb.append('\u0627')
                // Arabic thousands separator -> ASCII comma
                '\u066C' -> sb.append(',')
                // Non-breaking space -> normal space
                '\u00A0' -> sb.append(' ')
                // Strip zero-width direction marks, isolates, BOM, and zero-width space
                '\u200B',
                '\u200E',
                '\u200F',
                '\uFEFF',
                in '\u202A'..'\u202E',
                in '\u2066'..'\u2069' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun digitsOnly(text: String): String {
        if (text.isEmpty()) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
            }
        }
        return sb.toString()
    }
}
