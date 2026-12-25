package ir.ramzyar.core.data.repository

import ir.ramzyar.core.data.local.CustomRuleDao
import ir.ramzyar.core.data.local.IgnoredSenderDao
import ir.ramzyar.core.data.local.IgnoredSenderEntity
import ir.ramzyar.core.data.local.toEntity
import ir.ramzyar.core.model.CustomOtpRule
import ir.ramzyar.core.model.IgnoredSender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RuleRepositoryImpl(
    private val customRuleDao: CustomRuleDao,
    private val ignoredSenderDao: IgnoredSenderDao,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : RuleRepository {

    override fun observeCustomRules(): Flow<List<CustomOtpRule>> =
        customRuleDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getEnabledCustomRules(): List<CustomOtpRule> =
        customRuleDao.getEnabled().map { it.toDomain() }

    override suspend fun saveCustomRule(rule: CustomOtpRule): Long {
        val createdAt = if (rule.createdAtMillis > 0L) rule.createdAtMillis else clock()
        return customRuleDao.upsert(rule.copy(createdAtMillis = createdAt).toEntity())
    }

    override suspend fun setRuleEnabled(id: Long, enabled: Boolean) {
        if (id <= 0L) return
        customRuleDao.setEnabled(id = id, enabled = enabled)
    }

    override suspend fun deleteCustomRule(id: Long) {
        if (id <= 0L) return
        customRuleDao.deleteById(id)
    }

    override fun observeIgnoredSenders(): Flow<List<IgnoredSender>> =
        ignoredSenderDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getIgnoredSenderPatterns(): Set<String> =
        ignoredSenderDao.getAllPatterns()
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    override suspend fun addIgnoredSender(pattern: String, label: String): Long {
        val normalizedPattern = pattern.trim()
        if (normalizedPattern.isEmpty()) return 0L
        return ignoredSenderDao.insert(
            IgnoredSenderEntity(
                pattern = normalizedPattern,
                label = label.trim(),
                createdAtMillis = clock()
            )
        )
    }

    override suspend fun removeIgnoredSender(id: Long) {
        if (id <= 0L) return
        ignoredSenderDao.deleteById(id)
    }
}
