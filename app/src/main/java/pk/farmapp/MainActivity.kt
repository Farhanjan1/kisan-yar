package pk.farmapp

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.farmapp.data.FarmViewModel
import pk.farmapp.ui.FarmAppScreen
import pk.farmapp.ui.theme.FarmAppTheme

/**
 * Entry point — launches the real Farm App UI:
 * Home/Dashboard, Sabziyan, Udhar Khata, Tubewell, Calendar, Reminders,
 * Mazdoor, Tractor, Stock, Bikri, Zameen, Family, Mandi, Fasal Doctor,
 * Reports and Settings. VIP green+gold theme, PKR, 4 languages.
 * FragmentActivity (not ComponentActivity) so BiometricPrompt can run
 * for the fingerprint unlock on the PIN screen.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: FarmViewModel = viewModel()
            val state by vm.state.collectAsState()
            FarmAppTheme(
                darkTheme = state.settings.darkMode,
                themeName = state.settings.theme
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FarmAppScreen(vm)
                }
            }
        }
    }
}
