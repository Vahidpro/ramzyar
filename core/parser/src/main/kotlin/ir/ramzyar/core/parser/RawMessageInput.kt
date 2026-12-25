package ir.ramzyar.core.parser

import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpSourceType

data class RawMessageInput(
    val sender: String,
    val body: String,
    val receivedAtMillis: Long,
    val source: OtpSourceType = OtpSourceType.SMS
)

data class RuleMatch(
    val code: String,
    val category: OtpCategory,
    val confidence: Int
)

interface OtpParserRule {
    val priority: Int
    val name: String

    fun parse(
        normalizedBody: String,
        normalizedSender: String,
        originalBody: String
    ): RuleMatch?
}
