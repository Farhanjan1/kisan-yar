package pk.farmapp

import android.app.Application

/**
 * Application class. Initialises encrypted storage (see docs/SECURITY_PLAN.md):
 * the Room/SQLCipher database key lives in EncryptedSharedPreferences backed
 * by the Android Keystore, so no plaintext key ever sits on disk.
 */
class FarmApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // TODO: init EncryptedStorage + WorkManager reminders when UI lands.
    }
}
