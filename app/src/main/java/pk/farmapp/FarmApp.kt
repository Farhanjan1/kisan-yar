package pk.farmapp

import android.app.Application
import pk.farmapp.data.ReminderScheduler

/**
 * Application class. Farm data is stored encrypted on device
 * (EncryptedFile + Android Keystore master key, see Store.kt);
 * reminders fire through exact alarms (see ReminderScheduler).
 */
class FarmApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.createChannel(this)
    }
}
