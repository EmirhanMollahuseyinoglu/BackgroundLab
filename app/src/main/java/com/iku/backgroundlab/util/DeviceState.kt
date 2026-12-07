package com.iku.backgroundlab.util

import android.content.Context
import android.os.PowerManager

// Bir iş çalıştığı anda cihazın durumu. Her log kaydına yazılıyor.
// "Ekran kapalı" ve "Doze" durumlarında çalışan işler cihazı uykudan uyandırmış demektir (wake-up).
object DeviceState {

    const val SCREEN_ON = "Ekran açık"
    const val SCREEN_OFF = "Ekran kapalı"
    const val DOZE = "Doze"

    fun now(context: Context): String {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return when {
            powerManager.isDeviceIdleMode -> DOZE       // cihaz Doze modunda
            !powerManager.isInteractive -> SCREEN_OFF   // ekran kapalı
            else -> SCREEN_ON
        }
    }
}
