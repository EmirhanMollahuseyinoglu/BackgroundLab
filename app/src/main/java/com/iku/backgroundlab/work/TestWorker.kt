package com.iku.backgroundlab.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.DeviceState

// Basit worker: çalışınca Logcat'e yazar ve Room'a bir kayıt ekler.
// Tek seferlik iş, periyodik iş ve Doze testi işi bu worker'ı kullanıyor.
// CoroutineWorker olduğu için doWork() içinde suspend fonksiyon çağırabiliyoruz.
class TestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val startTime = System.currentTimeMillis()

        // Hangi butondan geldiğini input data'dan okuyoruz
        val label = inputData.getString(KEY_LABEL) ?: "Test işi"
        // Doze testinden geldiyse hedef zaman ve test türü de gelir (normal işlerde 0 ve null)
        val targetAt = inputData.getLong(KEY_TARGET_AT, 0L)
        val testMode = inputData.getString(KEY_TEST_MODE)
        Log.d(TAG, "$label çalıştı")

        val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskLogDao())
        repository.addLog(
            method = "WorkManager",
            message = "$label çalıştı",
            durationMs = System.currentTimeMillis() - startTime,
            deviceState = DeviceState.now(applicationContext),
            targetAt = if (targetAt > 0) targetAt else null,
            testMode = testMode
        )

        return Result.success()
    }

    companion object {
        const val KEY_LABEL = "label"
        const val KEY_TARGET_AT = "target_at"
        const val KEY_TEST_MODE = "test_mode"
        private const val TAG = "TestWorker"
    }
}
