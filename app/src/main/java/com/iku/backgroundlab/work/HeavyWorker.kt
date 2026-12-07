package com.iku.backgroundlab.work

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.iku.backgroundlab.R
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.notification.NotificationHelper
import com.iku.backgroundlab.util.DeviceState
import java.util.Locale

// Arka planda ağır hesaplama yapan worker.
//  - CoroutineWorker zaten Dispatchers.Default'ta (arka plan thread'leri) çalışır, ekran donmaz.
//  - setProgress() ile ilerlemeyi ekrana bildirir.
//  - setForeground() ile "uzun süren iş" olur: bildirimde ilerleme çubuğu görünür ve
//    sistem işi kolay kolay öldürmez (normal worker'lara 10 dakika sınır var).
class HeavyWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val limit = inputData.getInt(KEY_LIMIT, 10_000_000)
        val startTime = System.currentTimeMillis()

        showProgressNotification(0)

        val count = PrimeCalculator.countPrimesWithProgress(limit) { percent ->
            // Ekrandaki ilerleme çubuğu bunu WorkInfo üzerinden okuyor
            setProgress(workDataOf(KEY_PROGRESS to percent))
            // Bildirimi her %5'te bir güncelle (her %1'de güncellemek gereksiz yük)
            if (percent % 5 == 0) showProgressNotification(percent)
        }

        val durationMs = System.currentTimeMillis() - startTime
        val seconds = durationMs / 1000.0
        val result = "$limit'a kadar $count asal, ${String.format(Locale.US, "%.1f", seconds)} sn"

        val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskLogDao())
        repository.addLog(
            method = "WorkManager",
            message = "Ağır hesaplama bitti: $result",
            durationMs = durationMs,
            deviceState = DeviceState.now(applicationContext)
        )
        NotificationHelper.show(
            applicationContext,
            NotificationHelper.CHANNEL_HEAVY,
            RESULT_NOTIFICATION_ID,
            "Ağır hesaplama bitti",
            result
        )

        return Result.success(workDataOf(KEY_RESULT to result))
    }

    private suspend fun showProgressNotification(percent: Int) {
        // Bildirimdeki "İptal" butonu: WorkManager'ın hazır iptal PendingIntent'i
        val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)

        val notification = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_HEAVY)
            .setSmallIcon(R.drawable.ic_notif_heavy)
            .setContentTitle("Ağır hesaplama")
            .setContentText("Asal sayılar sayılıyor: %$percent")
            .setProgress(100, percent, false)
            .setOngoing(true)        // kullanıcı kaydırıp silemesin
            .setOnlyAlertOnce(true)  // her güncellemede ses/titreşim olmasın
            .addAction(R.drawable.ic_notif_cancel, "İptal", cancelIntent)
            .build()

        // Android 10+ : foreground servisin tipi belirtilmeli.
        // Hesaplama için tam uyan bir tip yok; Android "yerel dosya işleme" gibi işleri
        // dataSync'e koyuyor, biz de onu seçtik. (Manifest'te de aynı tip yazılı.)
        val foregroundInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(PROGRESS_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(PROGRESS_NOTIFICATION_ID, notification)
        }

        try {
            setForeground(foregroundInfo)
        } catch (e: IllegalStateException) {
            // Android 12+ : iş uygulama arka plandayken başladıysa (örn. şarj kısıtı sonradan
            // sağlandı) sistem foreground'a izin vermeyebilir. Hesaplama yine de devam eder.
            Log.w(TAG, "Foreground başlatılamadı: ${e.message}")
        }
    }

    companion object {
        const val WORK_NAME = "heavy"
        const val KEY_LIMIT = "limit"
        const val KEY_PROGRESS = "progress"
        const val KEY_RESULT = "result"
        private const val PROGRESS_NOTIFICATION_ID = 4001
        private const val RESULT_NOTIFICATION_ID = 4002
        private const val TAG = "HeavyWorker"

        // Pil dostu ağır iş: istenirse sadece şarjdayken / pil düşük değilken çalışır.
        // Gerçek uygulamada acil olmayan ağır işler için .setRequiresDeviceIdle(true) de eklenebilir.
        fun enqueue(context: Context, limit: Int, onlyCharging: Boolean, onlyBatteryNotLow: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiresCharging(onlyCharging)
                .setRequiresBatteryNotLow(onlyBatteryNotLow)
                .build()

            val request = OneTimeWorkRequestBuilder<HeavyWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_LIMIT to limit))
                .build()

            // KEEP: aynı anda sadece bir ağır hesaplama çalışsın
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
