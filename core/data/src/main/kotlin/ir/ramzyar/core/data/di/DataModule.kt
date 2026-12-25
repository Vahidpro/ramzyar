package ir.ramzyar.core.data.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ir.ramzyar.core.data.clipboard.ClipboardHelper
import ir.ramzyar.core.data.clipboard.ClipboardManagerHelper
import ir.ramzyar.core.data.local.CustomRuleDao
import ir.ramzyar.core.data.local.IgnoredSenderDao
import ir.ramzyar.core.data.local.OtpDao
import ir.ramzyar.core.data.local.RamzyarDatabase
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.repository.OtpRepositoryImpl
import ir.ramzyar.core.data.repository.RuleRepository
import ir.ramzyar.core.data.repository.RuleRepositoryImpl
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.data.settings.SettingsRepositoryImpl
import ir.ramzyar.core.data.settings.ramzyarSettingsDataStore
import ir.ramzyar.core.data.sms.SmsInboxScanner
import ir.ramzyar.core.parser.OtpParserEngine
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideRamzyarDatabase(
        @ApplicationContext context: Context
    ): RamzyarDatabase = Room.databaseBuilder(
        context,
        RamzyarDatabase::class.java,
        RamzyarDatabase.DATABASE_NAME
    )
        .addMigrations(RamzyarDatabase.MIGRATION_1_2)
        .fallbackToDestructiveMigration()
        .build()

    @Provides
    @Singleton
    fun provideOtpDao(database: RamzyarDatabase): OtpDao = database.otpDao()

    @Provides
    @Singleton
    fun provideCustomRuleDao(database: RamzyarDatabase): CustomRuleDao = database.customRuleDao()

    @Provides
    @Singleton
    fun provideIgnoredSenderDao(database: RamzyarDatabase): IgnoredSenderDao =
        database.ignoredSenderDao()

    @Provides
    @Singleton
    fun provideOtpParserEngine(): OtpParserEngine = OtpParserEngine()

    @Provides
    @Singleton
    fun provideOtpRepository(otpDao: OtpDao): OtpRepository = OtpRepositoryImpl(otpDao)

    @Provides
    @Singleton
    fun provideRuleRepository(
        customRuleDao: CustomRuleDao,
        ignoredSenderDao: IgnoredSenderDao
    ): RuleRepository = RuleRepositoryImpl(customRuleDao, ignoredSenderDao)

    @Provides
    @Singleton
    fun provideSettingsRepository(
        @ApplicationContext context: Context
    ): SettingsRepository = SettingsRepositoryImpl(context.ramzyarSettingsDataStore)

    @Provides
    @Singleton
    fun provideClipboardHelper(
        @ApplicationContext context: Context,
        @ApplicationScope applicationScope: CoroutineScope
    ): ClipboardHelper = ClipboardManagerHelper(context, applicationScope)

    @Provides
    @Singleton
    fun provideSmsInboxScanner(
        @ApplicationContext context: Context,
        parserEngine: OtpParserEngine
    ): SmsInboxScanner = SmsInboxScanner(context, parserEngine)
}
