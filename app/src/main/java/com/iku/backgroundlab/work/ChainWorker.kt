package com.iku.backgroundlab.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.DeviceState
import kotlinx.coroutines.delay

// Zincirdeki her adım (A, B) bu worker'ı kullanıyor.
class ChainWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val startTime = System.currentTimeMillis()
        val step = inputData.getString(KEY_STEP) ?: "?"
        // Önceki adımın çıktısı buraya girdi olarak gelir (A için yok)
        val previous = inputData.getString(KEY_PREVIOUS) ?: "yok"

        delay(2_000) // gerçek bir iş yapıyormuş gibi 2 saniye bekle

        val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskLogDao())
        repository.addLog(
            method = "WorkManager",
            message = "Zincir: $step adımı bitti (önceki adım: $previous)",
            durationMs = System.currentTimeMillis() - startTime,
            deviceState = DeviceState.now(applicationContext)
        )

        // Bu çıktı zincirdeki bir sonraki işe input olarak geçer
        return Result.success(workDataOf(KEY_PREVIOUS to step))
    }

    companion object {
        const val KEY_STEP = "step"
        const val KEY_PREVIOUS = "previous"
    }
}
