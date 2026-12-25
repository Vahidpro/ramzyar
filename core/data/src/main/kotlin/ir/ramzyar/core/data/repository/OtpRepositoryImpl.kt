package ir.ramzyar.core.data.repository

import ir.ramzyar.core.data.local.OtpDao
import ir.ramzyar.core.data.local.toEntity
import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.OtpMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OtpRepositoryImpl(
    private val otpDao: OtpDao,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : OtpRepository {

    override fun observeRecentOtps(): Flow<List<OtpMessage>> {
        val initialNow = clock()
        return otpDao.observeActive(initialNow).map { entities ->
            val currentNow = clock()
            entities
                .asSequence()
                .filter { it.retainUntilMillis > currentNow }
                .map { it.toDomain() }
                .toList()
        }
    }

    override suspend fun saveOtp(otp: OtpMessage, ttl: HistoryTtl): Long {
        if (ttl == HistoryTtl.OFF) return 0L

        val now = clock()
        otpDao.purgeExpired(now)

        val dedupeSinceMillis = (otp.receivedAtMillis - DEDUPE_WINDOW_MILLIS).coerceAtLeast(0L)
        val existing = otpDao.findRecentDuplicateByCode(
            code = otp.code,
            sinceMillis = dedupeSinceMillis
        )
        if (existing != null) {
            return existing.id
        }

        val retainUntilMillis = otp.receivedAtMillis + ttl.durationMillis
        return otpDao.insert(otp.toEntity(retainUntilMillis = retainUntilMillis))
    }

    override suspend fun isRecentDuplicate(code: String, nowMillis: Long): Boolean {
        if (code.isBlank()) return false
        val cutoff = (nowMillis - DEDUPE_WINDOW_MILLIS).coerceAtLeast(0L)
        return otpDao.findRecentDuplicateByCode(code = code, sinceMillis = cutoff) != null
    }

    override suspend fun getLatestActiveOtp(nowMillis: Long): OtpMessage? =
        otpDao.getLatestActive(nowMillis)?.toDomain()

    override suspend fun markCopied(id: Long) {
        if (id <= 0L) return
        otpDao.markCopied(id)
    }

    override suspend fun deleteOtp(id: Long) {
        if (id <= 0L) return
        otpDao.deleteById(id)
    }

    override suspend fun clearAll() {
        otpDao.clearAll()
    }

    override suspend fun purgeExpired(nowMillis: Long) {
        otpDao.purgeExpired(nowMillis)
    }

    companion object {
        const val DEDUPE_WINDOW_MILLIS: Long = 15_000L
    }
}
