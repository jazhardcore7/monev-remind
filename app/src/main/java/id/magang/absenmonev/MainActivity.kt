package id.magang.absenmonev

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import id.magang.absenmonev.domain.CheckinSource
import id.magang.absenmonev.ui.AppNavigation
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Surface(Modifier.safeDrawingPadding()) { AppNavigation() }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // F1.1: membuka aplikasi = check-in (hanya tercatat pada hari aktif).
        lifecycleScope.launch {
            ServiceLocator.checkins.checkIn(CheckinSource.APP_OPEN)
            ServiceLocator.engine.run()
        }
    }
}
