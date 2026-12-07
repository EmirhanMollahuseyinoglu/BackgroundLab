package com.iku.backgroundlab.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.DeviceState

// Bilerek ilk 2 denemede hata veren worker. Exponential backoff'u görmek için.
// Loglardaki saatlere bakınca denemeler arası ~10 sn ve ~20 sn fark görülür.
class RetryWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val startTime = System.currentTimeMillis()
        val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskLogDao())

        // runAttemptCount 0'dan başlar (0 = ilk deneme)
        val attempt = runAttemptCount + 1

        val success = attempt >= 3
        val message = if (success) {
            "Retry: $attempt. denemede başarılı"
        } else {
            "Retry: $attempt. deneme başarısız, tekrar denenecek"
        }
        repository.addLog(
            method = "WorkManager",
            message = message,
            durationMs = System.currentTimeMillis() - startTime,
            deviceState = DeviceState.now(applicationContext)
        )

        // Result.retry(): WorkManager işi backoff süresi kadar bekletip tekrar çalıştırır
        return if (success) Result.success() else Result.retry()
    }
}
