package com.iku.backgroundlab.job

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle

// JobScheduler ile iş planlama (JobInfo.Builder)
object JobHelper {

    // WorkManager da arkada JobScheduler kullanıyor ve kendi işlerine 0'dan başlayan id veriyor.
    // Çakışmasın diye bizim job'a büyük bir sabit id verdik.
    private const val JOB_ID = 999_001
    private const val DOZE_TEST_JOB_ID = 999_002

    // Doze testi job'ına eklenen bilgiler (TestJobService okuyor)
    const val EXTRA_TARGET_AT = "target_at"
    const val EXTRA_TEST_MODE = "test_mode"

    // Plandaki gibi iki kısıt: ağ ve şarj
    fun schedule(context: Context, network: Boolean, charging: Boolean): Boolean {
        val component = ComponentName(context, TestJobService::class.java)

        val builder = JobInfo.Builder(JOB_ID, component)
            // En erken 1 sn sonra çalışsın.
            // Ayrıca JobScheduler hiç kısıtı olmayan işi kabul etmiyor, bu satır onu da çözüyor.
            .setMinimumLatency(1_000)
            .setRequiresCharging(charging)

        if (network) {
            builder.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        }

        val result = jobScheduler(context).schedule(builder.build())
        return result == JobScheduler.RESULT_SUCCESS
    }

    // Doze testi: hedef zamandan (targetAt) önce çalışmayacak bir job planlar.
    // Hedef zaman ve test türü extras ile servise taşınıyor.
    fun scheduleDozeTest(context: Context, targetAt: Long, testMode: String): Boolean {
        val component = ComponentName(context, TestJobService::class.java)

        val extras = PersistableBundle()
        extras.putLong(EXTRA_TARGET_AT, targetAt)
        extras.putString(EXTRA_TEST_MODE, testMode)

        val job = JobInfo.Builder(DOZE_TEST_JOB_ID, component)
            .setMinimumLatency(targetAt - System.currentTimeMillis())
            .setExtras(extras)
            .build()

        return jobScheduler(context).schedule(job) == JobScheduler.RESULT_SUCCESS
    }

    // Job hâlâ sırada mı? (Scheduler ekranındaki görev listesi için)
    fun isPending(context: Context): Boolean {
        return jobScheduler(context).getPendingJob(JOB_ID) != null
    }

    fun cancel(context: Context) {
        jobScheduler(context).cancel(JOB_ID)
        jobScheduler(context).cancel(DOZE_TEST_JOB_ID)
    }

    private fun jobScheduler(context: Context) =
        context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
}
