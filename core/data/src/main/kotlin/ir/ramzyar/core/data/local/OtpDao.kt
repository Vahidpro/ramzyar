package ir.ramzyar.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OtpDao {

    @Query(
        """
        SELECT * FROM otp_messages
        WHERE retainUntilMillis > :nowMillis
        ORDER BY receivedAtMillis DESC
        """
    )
    fun observeActive(nowMillis: Long): Flow<List<OtpEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: OtpEntity): Long

    @Query(
        """
        SELECT * FROM otp_messages
        WHERE code = :code
          AND sender = :sender
          AND receivedAtMillis >= :sinceMillis
        ORDER BY receivedAtMillis DESC
        LIMIT 1
        """
    )
    suspend fun findRecentDuplicate(
        code: String,
        sender: String,
        sinceMillis: Long
    ): OtpEntity?

    @Query(
        """
        SELECT * FROM otp_messages
        WHERE code = :code
          AND receivedAtMillis >= :sinceMillis
        ORDER BY receivedAtMillis DESC
        LIMIT 1
        """
    )
    suspend fun findRecentDuplicateByCode(
        code: String,
        sinceMillis: Long
    ): OtpEntity?

    @Query(
        """
        SELECT * FROM otp_messages
        WHERE retainUntilMillis > :nowMillis
        ORDER BY receivedAtMillis DESC
        LIMIT 1
        """
    )
    suspend fun getLatestActive(nowMillis: Long): OtpEntity?

    @Query("UPDATE otp_messages SET isCopied = 1 WHERE id = :id")
    suspend fun markCopied(id: Long)

    @Query("DELETE FROM otp_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM otp_messages")
    suspend fun clearAll()

    @Query("DELETE FROM otp_messages WHERE retainUntilMillis <= :nowMillis")
    suspend fun purgeExpired(nowMillis: Long)
}
