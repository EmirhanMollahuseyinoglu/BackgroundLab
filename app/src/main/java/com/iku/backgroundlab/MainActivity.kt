package com.iku.backgroundlab

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.iku.backgroundlab.notification.NotificationHelper
import com.iku.backgroundlab.ui.navigation.AppNavigation
import com.iku.backgroundlab.ui.theme.BackgroundLabTheme

class MainActivity : ComponentActivity() {

    // Bildirim izni penceresi. Sonuç (izin verildi mi) buraya gelir.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Log.d("MainActivity", "Bildirim izni verildi mi: $granted")
            if (!granted) {
                // İzin reddedildi: uygulama çalışmaya devam eder, sadece bildirim gösteremez.
                // Kullanıcı nedenini bilsin diye mesaj gösteriyoruz.
                Toast.makeText(
                    this,
                    "Bildirim izni verilmedi. İşler yine çalışır ama bildirim gösterilmez.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        askNotificationPermission()

        setContent {
            BackgroundLabTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Ekranlar arası geçişi AppNavigation yönetiyor
                    AppNavigation(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }

    // Android 13+ : POST_NOTIFICATIONS izni çalışma anında istenmeli
    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
