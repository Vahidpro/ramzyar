package ir.ramzyar.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import ir.ramzyar.app.notification.OtpNotificationManager
import javax.inject.Inject

@HiltAndroidApp
class RamzyarApplication : Application() {

    @Inject
    lateinit var notificationManager: OtpNotificationManager

    override fun onCreate() {
        super.onCreate()
        notificationManager.ensureChannel()
    }
}
