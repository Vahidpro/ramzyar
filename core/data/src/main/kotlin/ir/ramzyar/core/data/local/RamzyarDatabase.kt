package ir.ramzyar.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [OtpEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RamzyarDatabase : RoomDatabase() {
    abstract fun otpDao(): OtpDao

    companion object {
        const val DATABASE_NAME: String = "ramzyar.db"
    }
}
