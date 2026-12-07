package com.iku.backgroundlab

import android.content.Context
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.iku.backgroundlab.work.IdempotentWorker
import com.iku.backgroundlab.work.RetryWorker
import com.iku.backgroundlab.work.TestWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.concurrent.TimeUnit

// Instrumented test: WorkManager işleri (work-testing kütüphanesi).
// TestDriver ile "kısıt sağlandı" ve "bekleme süresi doldu" durumlarını taklit ediyoruz;
// böylece gerçekten interneti açıp kapatmaya veya beklemeye gerek kalmıyor.
// Not: worker'lar log yazdığı için bu testler uygulamanın Loglar ekranına birkaç kayıt ekler.
@RunWith(AndroidJUnit4::class)
class WorkerTest {

    private lateinit var context: Context
    private lateinit var workManager: WorkManager

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext

        // WorkManager'ı test modunda başlat
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)

        workManager = WorkManager.getInstance(context)
    }

    // ---- TestDriver testleri ----

    @Test
    fun kisitliIs_kisitSaglanincaCalisir() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<TestWorker>()
            .setConstraints(constraints)
            .build()
        val testDriver = WorkManagerTestInitHelper.getTestDriver(context)!!

        workManager.enqueue(request).result.get()
        // Kısıt henüz sağlanmadı -> iş sırada beklemeli
        assertEquals(WorkInfo.State.ENQUEUED, stateOf(request.id))

        // "İnternet bağlandı" durumunu taklit et
        testDriver.setAllConstraintsMet(request.id)

        assertEquals(WorkInfo.State.SUCCEEDED, waitUntilFinished(request.id))
    }

    @Test
    fun gecikmeliIs_sureDolmadanCalismaz() {
        val request = OneTimeWorkRequestBuilder<TestWorker>()
            .setInitialDelay(1, TimeUnit.HOURS)
            .build()
        val testDriver = WorkManagerTestInitHelper.getTestDriver(context)!!

        workManager.enqueue(request).result.get()
        // 1 saat dolmadı -> iş sırada beklemeli
        assertEquals(WorkInfo.State.ENQUEUED, stateOf(request.id))

        // "Bekleme süresi doldu" durumunu taklit et
        testDriver.setInitialDelayMet(request.id)

        assertEquals(WorkInfo.State.SUCCEEDED, waitUntilFinished(request.id))
    }

    // ---- Result.retry / Result.failure testleri ----

    @Test
    fun retryWorker_ilkDenemede_retryDoner() {
        // runAttemptCount = 0 -> ilk deneme
        val worker = TestListenableWorkerBuilder<RetryWorker>(context)
            .setRunAttemptCount(0)
            .build()

        val result = runBlocking { worker.doWork() }

        assertEquals(ListenableWorker.Result.retry(), result)
    }

    @Test
    fun retryWorker_ucuncuDenemede_basariliOlur() {
        // runAttemptCount = 2 -> üçüncü deneme
        val worker = TestListenableWorkerBuilder<RetryWorker>(context)
            .setRunAttemptCount(2)
            .build()

        val result = runBlocking { worker.doWork() }

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun idempotentWorker_anahtarYoksa_failureDoner() {
        // Input data verilmedi -> anahtar yok -> iş yapılamaz
        val worker = TestListenableWorkerBuilder<IdempotentWorker>(context).build()

        val result = runBlocking { worker.doWork() }

        assertEquals(ListenableWorker.Result.failure(), result)
    }

    // ---- Yardımcı fonksiyonlar ----

    private fun stateOf(id: UUID): WorkInfo.State? {
        return workManager.getWorkInfoById(id).get()?.state
    }

    // CoroutineWorker başka bir thread'de çalışabildiği için iş bitene kadar (en fazla 5 sn) bekliyoruz
    private fun waitUntilFinished(id: UUID): WorkInfo.State? {
        repeat(50) {
            val state = stateOf(id)
            if (state != null && state.isFinished) return state
            Thread.sleep(100)
        }
        return stateOf(id)
    }
}
