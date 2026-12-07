package com.iku.backgroundlab.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// WorkManager'a iş ekleyen tüm fonksiyonlar burada.
object WorkHelper {

    // Scheduler ekranından eklenen tüm işler bu etiketi taşır.
    // Ekrandaki görev listesi bu etikete göre WorkManager'dan okunuyor.
    const val TAG = "scheduler"

    // Görev listesinde görünecek isim de etiket olarak saklanıyor: "label:Retry" gibi
    private const val LABEL_PREFIX = "label:"

    private const val PERIODIC_WORK_NAME = "periodic_test"
    private const val DOZE_TEST_WORK_NAME = "doze_test"

    // WorkInfo'nun etiketlerinden ekranda gösterilecek ismi bulur
    fun labelOf(info: WorkInfo): String {
        val labelTag = info.tags.firstOrNull { it.startsWith(LABEL_PREFIX) }
        return labelTag?.removePrefix(LABEL_PREFIX) ?: "İş"
    }

    // Ekrandaki checkbox'lara göre kısıtları (constraints) oluşturur.
    // Kısıt sağlanmazsa iş bekler, sağlanınca kendiliğinden çalışır.
    private fun buildConstraints(network: Boolean, charging: Boolean, batteryNotLow: Boolean): Constraints {
        return Constraints.Builder()
            .setRequiredNetworkType(if (network) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED)
            .setRequiresCharging(charging)
            .setRequiresBatteryNotLow(batteryNotLow)
            .build()
    }

    // 1) Tek seferlik iş (OneTimeWorkRequest)
    fun startOneTime(context: Context, network: Boolean, charging: Boolean, batteryNotLow: Boolean) {
        val request = OneTimeWorkRequestBuilder<TestWorker>()
            .setConstraints(buildConstraints(network, charging, batteryNotLow))
            .setInputData(workDataOf(TestWorker.KEY_LABEL to "Tek seferlik iş"))
            .addTag(TAG)
            .addTag(LABEL_PREFIX + "Tek seferlik iş")
            .build()

        WorkManager.getInstance(context).enqueue(request)
    }

    // 2) Periyodik iş (PeriodicWorkRequest). Android en az 15 dakika aralığa izin veriyor.
    fun startPeriodic(context: Context, network: Boolean, charging: Boolean, batteryNotLow: Boolean) {
        val request = PeriodicWorkRequestBuilder<TestWorker>(15, TimeUnit.MINUTES)
            .setConstraints(buildConstraints(network, charging, batteryNotLow))
            .setInputData(workDataOf(TestWorker.KEY_LABEL to "Periyodik iş"))
            .addTag(TAG)
            .addTag(LABEL_PREFIX + "Periyodik (15 dk)")
            .build()

        // Unique iş: butona 10 kez basılsa bile sadece 1 periyodik iş olur.
        // UPDATE: iş zaten varsa yeni kısıtlarla günceller.
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    // 3) Retry: iş Result.retry() dönerse WorkManager tekrar dener.
    // EXPONENTIAL: bekleme süresi her seferinde 2 katına çıkar -> 10 sn, 20 sn, 40 sn...
    fun startRetry(context: Context) {
        val request = OneTimeWorkRequestBuilder<RetryWorker>()
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .addTag(TAG)
            .addTag(LABEL_PREFIX + "Retry")
            .build()

        WorkManager.getInstance(context).enqueue(request)
    }

    // 4) Zincir: A başarıyla bitmeden B başlamaz. A'nın çıktısı B'ye girdi olarak geçer.
    fun startChain(context: Context) {
        val stepA = OneTimeWorkRequestBuilder<ChainWorker>()
            .setInputData(workDataOf(ChainWorker.KEY_STEP to "A"))
            .addTag(TAG)
            .addTag(LABEL_PREFIX + "Zincir - A")
            .build()
        val stepB = OneTimeWorkRequestBuilder<ChainWorker>()
            .setInputData(workDataOf(ChainWorker.KEY_STEP to "B"))
            .addTag(TAG)
            .addTag(LABEL_PREFIX + "Zincir - B")
            .build()

        WorkManager.getInstance(context)
            .beginWith(stepA)
            .then(stepB)
            .enqueue()
    }

    // 5) Aynı işi bilerek 2 kez ekliyoruz. İkisi de aynı anahtarı (key) taşıyor.
    // Worker idempotent olduğu için sonuç sadece 1 kez yazılır.
    fun startIdempotentTwice(context: Context) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val key = "gunluk-rapor-$today"

        for (i in 1..2) {
            val request = OneTimeWorkRequestBuilder<IdempotentWorker>()
                .setInputData(workDataOf(IdempotentWorker.KEY_WORK_KEY to key))
                .addTag(TAG)
                .addTag(LABEL_PREFIX + "İdempotent #$i")
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }

    // 6) Doze testi: hedef zamanda (targetAt) çalışması planlanan tek seferlik iş.
    // TestWorker çalışınca hedef zamanı da kaydediyor, böylece gecikme hesaplanabiliyor.
    fun startDozeTest(context: Context, targetAt: Long, testMode: String) {
        val delayMs = targetAt - System.currentTimeMillis()

        val request = OneTimeWorkRequestBuilder<TestWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    TestWorker.KEY_LABEL to "Doze testi işi",
                    TestWorker.KEY_TARGET_AT to targetAt,
                    TestWorker.KEY_TEST_MODE to testMode
                )
            )
            .addTag(TAG)
            .addTag(LABEL_PREFIX + "Doze testi")
            .build()

        // REPLACE: yeni test başlatılınca hâlâ bekleyen eski test işi silinir
        WorkManager.getInstance(context).enqueueUniqueWork(
            DOZE_TEST_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    // Bekleyen ve periyodik tüm WorkManager işlerini iptal eder
    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWork()
    }

    // Bitmiş (başarılı / başarısız / iptal) işleri WorkManager'ın listesinden siler
    fun clearFinished(context: Context) {
        WorkManager.getInstance(context).pruneWork()
    }
}
