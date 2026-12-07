package com.iku.backgroundlab.job

import android.app.job.JobParameters
import android.app.job.JobService
import android.util.Log
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.DeviceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

// JobScheduler kısıtlar sağlanınca bu servisi başlatır.
// Dikkat: onStartJob ana thread'de çalışır, uzun işi coroutine ile arka plana atıyoruz.
class TestJobService : JobService() {

    private val scope = CoroutineScope(Dispatchers.IO)
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val startTime = System.currentTimeMillis()
        val deviceState = DeviceState.now(applicationContext)
        Log.d(TAG, "Job başladı (id=${params.jobId})")

        // Doze testinden geldiyse hedef zaman ve test türü extras'ta olur (normal job'da 0 ve null)
        val targetAt = params.extras.getLong(JobHelper.EXTRA_TARGET_AT, 0L)
        val testMode = params.extras.getString(JobHelper.EXTRA_TEST_MODE)

        work = scope.launch {
            val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskLogDao())
            repository.addLog(
                method = "JobScheduler",
                message = "Job çalıştı (id=${params.jobId})",
                durationMs = System.currentTimeMillis() - startTime,
                deviceState = deviceState,
                targetAt = if (targetAt > 0) targetAt else null,
                testMode = testMode
            )

            // İş bitti. false = tekrar planlamaya gerek yok
            jobFinished(params, false)
        }

        // true = iş hâlâ arka planda devam ediyor, bitince jobFinished() çağıracağız
        return true
    }

    // Kısıt bozulursa (örn. şarjdan çıkarıldı, internet gitti) sistem işi durdurur
    override fun onStopJob(params: JobParameters): Boolean {
        Log.d(TAG, "Job durduruldu")
        work?.cancel()
        // true = kısıtlar tekrar sağlanınca yeniden dene
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        private const val TAG = "TestJobService"
    }
}
