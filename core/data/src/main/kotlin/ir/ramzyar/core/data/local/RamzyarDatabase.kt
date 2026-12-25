package ir.ramzyar.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        OtpEntity::class,
        CustomRuleEntity::class,
        IgnoredSenderEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class RamzyarDatabase : RoomDatabase() {
    abstract fun otpDao(): OtpDao
    abstract fun customRuleDao(): CustomRuleDao
    abstract fun ignoredSenderDao(): IgnoredSenderDao

    companion object {
        const val DATABASE_NAME: String = "ramzyar.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `otp_messages` ADD COLUMN `amountValueToman` INTEGER"
                )
                db.execSQL(
                    "ALTER TABLE `otp_messages` ADD COLUMN `riskLevel` TEXT NOT NULL DEFAULT 'NORMAL'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `senderPattern` TEXT NOT NULL,
                        `keywordBefore` TEXT NOT NULL,
                        `minDigits` INTEGER NOT NULL,
                        `maxDigits` INTEGER NOT NULL,
                        `regexPattern` TEXT NOT NULL,
                        `isRegexMode` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ignored_senders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `pattern` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_ignored_senders_pattern`
                    ON `ignored_senders` (`pattern`)
                    """.trimIndent()
                )
            }
        }
    }
}
