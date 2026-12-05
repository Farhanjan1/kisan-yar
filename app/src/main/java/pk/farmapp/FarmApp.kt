package pk.farmapp

import android.app.Application
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import pk.farmapp.data.ReminderScheduler
import pk.farmapp.ui.UpdateChecker

/**
 * Application class. Farm data is stored encrypted on device
 * (EncryptedFile + Android Keystore master key, see Store.kt);
 * reminders fire through exact alarms (see ReminderScheduler).
 */
class FarmApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.createChannel(this)
        // Auto-update (user request 2026-12-05): when an APK download
        // started from any screen finishes, open the install prompt
        // automatically. The pending download id lives in SharedPreferences
        // (see UpdateChecker), so this works even if the user navigated
        // away from Settings while the download ran.
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
                    val pending = UpdateChecker.pendingDownload(applicationContext) ?: return
                    val doneId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                    if (doneId != pending.id) return
                    UpdateChecker.clearPendingDownload(applicationContext)
                    UpdateChecker.installDownloadedApk(applicationContext)
                }
            },
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
