package com.iku.backgroundlab.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.DeviceState

// İdempotent = kaç kez çalışırsa çalışsın sonuç aynı kalır.
// WorkManager bir işi birden fazla çalıştırabilir (retry, cihaz yeniden başlaması vs.),
// bu yüzden aynı sonucu iki kez yazmamak için benzersiz bir anahtar (workKey) kullanıyoruz.
// Kontrolü Room'daki unique index yapıyor, iki iş aynı anda çalışsa bile tek kayıt olur.
class IdempotentWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Anahtar gelmediyse iş yapılamaz. Tekrar denemek de işe yaramaz -> Result.failure()
        val key = inputData.getString(KEY_WORK_KEY) ?: return Result.failure()
        val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskLogDao())

        val added = repository.addLogOnce("WorkManager", "İdempotent: rapor kaydedildi ($key)", key)
        if (!added) {
            // Bu anahtarla kayıt zaten var -> işi tekrar yapma, sadece not düş
            repository.addLog(
                method = "WorkManager",
                message = "İdempotent: $key zaten yapılmış, atlandı",
                deviceState = DeviceState.now(applicationContext)
            )
        }

        return Result.success()
    }

    companion object {
        const val KEY_WORK_KEY = "work_key"
    }
}
