package com.iku.backgroundlab

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import com.iku.backgroundlab.notification.NotificationHelper

// Uygulama başlarken (ekran açılmadan da) ilk çalışan sınıf.
// Manifest'te android:name=".BackgroundLabApp" ile tanıtıldı.
class BackgroundLabApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Kanalları en başta oluşturuyoruz. Worker veya alarm, uygulama ekranı hiç
        // açılmadan bildirim gösterebilir; kanal o an hazır olmalı.
        NotificationHelper.createChannels(this)

        enableStrictMode()
    }

    // StrictMode: ana thread'de dosya / ağ işlemi yapılırsa veya kapatılmayan bir kaynak
    // kalırsa Logcat'e "StrictMode" etiketiyle uyarı yazar. Sadece debug sürümde açık,
    // sadece log yazıyor (uygulamayı durdurmuyor).
    private fun enableStrictMode() {
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!isDebug) return

        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectAll()
                .penaltyLog()
                .build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .penaltyLog()
                .build()
        )
    }
}
