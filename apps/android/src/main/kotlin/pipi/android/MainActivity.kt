package pipi.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pipi.android.crypto.KeystoreEncryptionService
import pipi.android.ui.navigation.PipiNavHost
import pipi.android.ui.theme.PipiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ensure device identity exists before any messaging or discovery advertise.
        KeystoreEncryptionService(this).ensureDeviceIdentity()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            PipiTheme {
                PipiNavHost()
            }
        }
    }
}
