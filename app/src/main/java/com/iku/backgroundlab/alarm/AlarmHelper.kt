package com.iku.backgroundlab.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit
import com.iku.backgroundlab.MainActivity

// AlarmManager ile tam zamanında çalışan görevler
object AlarmHelper {

    const val TYPE_EXACT = "Tam alarm"
    const val TYPE_CLOCK = "Alarm saati"
    const val TYPE_DOZE_TEST = "Doze testi alarmı"

    // İki alarm türü birbirini ezmesin diye farklı requestCode
    private const val EXACT_REQUEST_CODE = 1
    private const val CLOCK_REQUEST_CODE = 2
    private const val DOZE_TEST_REQUEST_CODE = 3

    // Test için alarmlar 1 dakika sonraya kuruluyor
    private const val DELAY_MS = 60_000L

    // AlarmManager "hangi alarmlar kurulu?" sorusuna cevap vermiyor.
    // Ekranda gösterebilmek için kurulan alarmları SharedPreferences'a not ediyoruz.
    private const val PREFS_NAME = "pending_alarms"

    // Android 12+ (API 31): tam alarm için SCHEDULE_EXACT_ALARM izni gerekiyor.
    // Bu izin pop-up ile değil, Ayarlar ekranından veriliyor. Eski sürümlerde gerekmez.
    fun hasExactPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager(context).canScheduleExactAlarms()
        } else {
            true
        }
    }

    // 1) setExactAndAllowWhileIdle: tam zamanında çalar, Doze modunda bile.
    // Ama Doze'dayken sistem bunu uygulama başına ~9 dakikada bir ile sınırlıyor.
    fun setExactAlarm(context: Context): Boolean {
        if (!hasExactPermission(context)) return false

        val triggerAt = System.currentTimeMillis() + DELAY_MS
        val pendingIntent = alarmPendingIntent(context, EXACT_REQUEST_CODE, TYPE_EXACT)

        alarmManager(context).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        savePending(context, TYPE_EXACT, triggerAt)
        return true
    }

    // 2) setAlarmClock: kullanıcıya görünen alarm (durum çubuğunda saat ikonu çıkar).
    // En güvenilir yöntem: sistem alarmdan biraz önce cihazı Doze'dan çıkarır.
    fun setAlarmClock(context: Context): Boolean {
        if (!hasExactPermission(context)) return false

        val triggerAt = System.currentTimeMillis() + DELAY_MS
        val pendingIntent = alarmPendingIntent(context, CLOCK_REQUEST_CODE, TYPE_CLOCK)

        // Kullanıcı saat ikonuna dokunursa uygulama açılsın
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val info = AlarmManager.AlarmClockInfo(triggerAt, showIntent)

        alarmManager(context).setAlarmClock(info, pendingIntent)
        savePending(context, TYPE_CLOCK, triggerAt)
        return true
    }

    // 3) Doze testi alarmı. Doze'da da çalabilmesi için "AllowWhileIdle" türleri kullanılıyor:
    //  - tam alarm izni varsa -> setExactAndAllowWhileIdle (tam zamanında)
    //  - izin yoksa           -> setAndAllowWhileIdle (izin gerektirmez ama sistem biraz geciktirebilir)
    // true = tam alarm kuruldu, false = izin olmadığı için yaklaşık alarm kuruldu
    fun setDozeTestAlarm(context: Context, targetAt: Long, testMode: String): Boolean {
        val pendingIntent = alarmPendingIntent(context, DOZE_TEST_REQUEST_CODE, TYPE_DOZE_TEST, targetAt, testMode)

        val exact = hasExactPermission(context)
        if (exact) {
            alarmManager(context).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetAt, pendingIntent)
        } else {
            alarmManager(context).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetAt, pendingIntent)
        }
        return exact
    }

    // İzin yoksa kullanıcıyı uygulamanın "Alarmlar ve hatırlatıcılar" ayarına götürür
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            )
            context.startActivity(intent)
        }
    }

    fun cancelAll(context: Context) {
        // İptal için aynı requestCode ve aynı receiver yeterli (extra'lara bakılmaz)
        alarmManager(context).cancel(alarmPendingIntent(context, EXACT_REQUEST_CODE, ""))
        alarmManager(context).cancel(alarmPendingIntent(context, CLOCK_REQUEST_CODE, ""))
        alarmManager(context).cancel(alarmPendingIntent(context, DOZE_TEST_REQUEST_CODE, ""))
        prefs(context).edit { clear() }
    }

    // ---- Bekleyen alarm listesi (Scheduler ekranındaki görev listesi için) ----

    // Alarm türü -> çalacağı zaman
    fun pendingAlarms(context: Context): Map<String, Long> {
        val result = mutableMapOf<String, Long>()
        for ((type, time) in prefs(context).all) {
            if (time is Long) result[type] = time
        }
        return result
    }

    // AlarmReceiver alarm çalınca bunu çağırır
    fun markFired(context: Context, type: String) {
        prefs(context).edit { remove(type) }
    }

    private fun savePending(context: Context, type: String, triggerAt: Long) {
        prefs(context).edit { putLong(type, triggerAt) }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    // Alarm çalınca AlarmReceiver'ı tetikleyecek PendingIntent.
    // targetAt ve testMode sadece Doze testi alarmında veriliyor.
    private fun alarmPendingIntent(
        context: Context,
        requestCode: Int,
        type: String,
        targetAt: Long = 0L,
        testMode: String? = null
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
        intent.putExtra(AlarmReceiver.EXTRA_TYPE, type)
        intent.putExtra(AlarmReceiver.EXTRA_TARGET_AT, targetAt)
        intent.putExtra(AlarmReceiver.EXTRA_TEST_MODE, testMode)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
