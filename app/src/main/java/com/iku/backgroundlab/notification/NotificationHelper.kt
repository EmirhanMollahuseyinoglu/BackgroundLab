package com.iku.backgroundlab.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.iku.backgroundlab.MainActivity
import com.iku.backgroundlab.R

// Bildirim kanalları ve bildirim gösterme
object NotificationHelper {

    const val CHANNEL_ALARM = "alarm"
    const val CHANNEL_HEAVY = "heavy"
    // Not: Müzik çaların bildirimini ve kanalını Media3 kendisi oluşturuyor.

    // Android 8+ (API 26): bildirim göstermeden önce kanal oluşturmak zorunlu.
    // Kullanıcı Ayarlar'dan her kanalı ayrı ayrı kapatabilir.
    // minSdk 26 olduğu için sürüm kontrolüne gerek yok.
    fun createChannels(context: Context) {
        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "Alarmlar",
            NotificationManager.IMPORTANCE_HIGH  // ekranın üstünde açılır (heads-up)
        )
        alarmChannel.description = "AlarmManager ile kurulan zamanlı görevler"

        val heavyChannel = NotificationChannel(
            CHANNEL_HEAVY,
            "Ağır hesaplama",
            NotificationManager.IMPORTANCE_LOW  // ses çıkarmaz, sadece listede görünür
        )
        heavyChannel.description = "Arka planda çalışan uzun hesaplamaların ilerlemesi"

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannels(listOf(alarmChannel, heavyChannel))
    }

    // Android 13+ (API 33): bildirim göstermek için POST_NOTIFICATIONS izni gerekiyor
    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun show(context: Context, channelId: String, notificationId: Int, title: String, text: String) {
        // İzin yoksa bildirim gösteremeyiz, sessizce geçiyoruz (log zaten Room'a yazılıyor)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Bildirime dokununca uygulama açılsın
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        // Kendi ikonlarımız (res/drawable). Bildirim ikonu tek renk olmalı, rengi sistem veriyor.
        val icon = if (channelId == CHANNEL_ALARM) {
            R.drawable.ic_notif_alarm
        } else {
            R.drawable.ic_notif_heavy
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)  // dokununca kapansın
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
