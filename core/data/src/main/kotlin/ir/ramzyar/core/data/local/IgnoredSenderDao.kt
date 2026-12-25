package ir.ramzyar.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface IgnoredSenderDao {

    @Query("SELECT * FROM ignored_senders ORDER BY createdAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<IgnoredSenderEntity>>

    @Query("SELECT pattern FROM ignored_senders")
    suspend fun getAllPatterns(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: IgnoredSenderEntity): Long

    @Query("DELETE FROM ignored_senders WHERE id = :id")
    suspend fun deleteById(id: Long)
}
