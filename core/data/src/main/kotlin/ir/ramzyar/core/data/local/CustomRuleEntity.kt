package ir.ramzyar.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ir.ramzyar.core.model.CustomOtpRule

@Entity(tableName = "custom_rules")
data class CustomRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val senderPattern: String,
    val keywordBefore: String,
    val minDigits: Int,
    val maxDigits: Int,
    val regexPattern: String,
    val isRegexMode: Boolean,
    val isEnabled: Boolean,
    val createdAtMillis: Long
) {
    fun toDomain(): CustomOtpRule = CustomOtpRule(
        id = id,
        name = name,
        senderPattern = senderPattern,
        keywordBefore = keywordBefore,
        minDigits = minDigits,
        maxDigits = maxDigits,
        regexPattern = regexPattern,
        isRegexMode = isRegexMode,
        isEnabled = isEnabled,
        createdAtMillis = createdAtMillis
    )
}

fun CustomOtpRule.toEntity(): CustomRuleEntity = CustomRuleEntity(
    id = id,
    name = name,
    senderPattern = senderPattern,
    keywordBefore = keywordBefore,
    minDigits = minDigits,
    maxDigits = maxDigits,
    regexPattern = regexPattern,
    isRegexMode = isRegexMode,
    isEnabled = isEnabled,
    createdAtMillis = createdAtMillis
)
