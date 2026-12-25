package ir.ramzyar.core.data.repository

import ir.ramzyar.core.model.CustomOtpRule
import ir.ramzyar.core.model.IgnoredSender
import kotlinx.coroutines.flow.Flow

interface RuleRepository {
    fun observeCustomRules(): Flow<List<CustomOtpRule>>
    suspend fun getEnabledCustomRules(): List<CustomOtpRule>
    suspend fun saveCustomRule(rule: CustomOtpRule): Long
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)
    suspend fun deleteCustomRule(id: Long)
    fun observeIgnoredSenders(): Flow<List<IgnoredSender>>
    suspend fun getIgnoredSenderPatterns(): Set<String>
    suspend fun addIgnoredSender(pattern: String, label: String = ""): Long
    suspend fun removeIgnoredSender(id: Long)
}
