package ir.ramzyar.core.data.repository

import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.OtpMessage
import kotlinx.coroutines.flow.Flow

interface OtpRepository {
    fun observeRecentOtps(): Flow<List<OtpMessage>>
    suspend fun saveOtp(otp: OtpMessage, ttl: HistoryTtl): Long
    suspend fun isRecentDuplicate(code: String, nowMillis: Long = System.currentTimeMillis()): Boolean
    suspend fun getLatestActiveOtp(nowMillis: Long = System.currentTimeMillis()): OtpMessage?
    suspend fun markCopied(id: Long)
    suspend fun deleteOtp(id: Long)
    suspend fun clearAll()
    suspend fun purgeExpired(nowMillis: Long = System.currentTimeMillis())
}
