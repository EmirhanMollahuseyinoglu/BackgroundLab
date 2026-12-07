package com.iku.backgroundlab.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.iku.backgroundlab.alarm.AlarmHelper
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.job.JobHelper
import com.iku.backgroundlab.ui.theme.Tone
import com.iku.backgroundlab.ui.theme.toneOf
import com.iku.backgroundlab.util.formatTime
import com.iku.backgroundlab.work.WorkHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Ekranda seçilebilen yöntemler
enum class Method(val title: String) {
    WORK_MANAGER("WorkManager"),
    JOB_SCHEDULER("JobScheduler"),
    ALARM("AlarmManager")
}

// Her yöntemin görev tipleri.
// usesConstraints = true ise ekranda kısıt checkbox'ları gösterilir.
enum class TaskType(val method: Method, val title: String, val usesConstraints: Boolean) {
    ONE_TIME(Method.WORK_MANAGER, "Tek seferlik (OneTime)", true),
    PERIODIC(Method.WORK_MANAGER, "Periyodik (15 dk)", true),
    RETRY(Method.WORK_MANAGER, "Retry (exponential backoff)", false),
    CHAIN(Method.WORK_MANAGER, "Zincir A → B", false),
    IDEMPOTENT(Method.WORK_MANAGER, "İdempotent (2 kez ekle)", false),
    JOB(Method.JOB_SCHEDULER, "Kısıtlı job", true),
    EXACT_ALARM(Method.ALARM, "Tam alarm (setExactAndAllowWhileIdle)", false),
    ALARM_CLOCK(Method.ALARM, "Alarm saati (setAlarmClock)", false)
}

// Görev listesindeki bir satır. tone = durum etiketinin rengi
data class TaskItem(val method: String, val name: String, val status: String, val tone: Tone)

// Görev Zamanlayıcı ekranının ViewModel'i
class SchedulerViewModel(application: Application) : AndroidViewModel(application) {

    // Application context, Activity gibi sızıntı (leak) yapmaz
    private val context: Context = application
    private val repository = TaskRepository(AppDatabase.getDatabase(application).taskLogDao())

    // ---- Ekrandaki seçimler ----
    var method by mutableStateOf(Method.WORK_MANAGER)
        private set
    var taskType by mutableStateOf(TaskType.ONE_TIME)
        private set
    var needNetwork by mutableStateOf(false)
    var needCharging by mutableStateOf(false)
    var needBatteryNotLow by mutableStateOf(false)

    // Son yapılan işlemin sonucu
    var status by mutableStateOf("Yöntem ve görev seçip 'Planla'ya bas.")
        private set

    // Tam alarm izni var mı? (Ayarlar'dan dönünce kendiliğinden güncellensin diye aşağıda kontrol ediliyor)
    var exactAlarmAllowed by mutableStateOf(true)
        private set

    // ---- Görev listesi ----

    // WorkManager işleri: WorkManager'ın kendi veritabanından Flow ile geliyor
    val workTasks: Flow<List<TaskItem>> = WorkManager.getInstance(application)
        .getWorkInfosByTagFlow(WorkHelper.TAG)
        .map { infos ->
            infos
                .sortedBy { it.state.isFinished }  // bekleyen/çalışanlar üstte
                .map { info ->
                    TaskItem("WorkManager", WorkHelper.labelOf(info), workStatusText(info), toneOf(info.state))
                }
        }

    // JobScheduler ve AlarmManager Flow vermiyor, saniyede bir kontrol ediyoruz
    var otherTasks by mutableStateOf<List<TaskItem>>(emptyList())
        private set

    // Son 5 log (işlerin gerçekten çalıştığını görmek için)
    val recentLogs: Flow<List<TaskLog>> = repository.allLogs.map { it.take(5) }

    init {
        // ViewModel silinince (ekrandan çıkınca) bu döngü de kendiliğinden durur
        viewModelScope.launch {
            while (true) {
                otherTasks = loadOtherTasks()
                exactAlarmAllowed = AlarmHelper.hasExactPermission(context)
                delay(1_000)
            }
        }
    }

    fun selectMethod(newMethod: Method) {
        method = newMethod
        // Yöntem değişince o yöntemin ilk görevini seç
        taskType = TaskType.entries.first { it.method == newMethod }
    }

    fun selectTaskType(type: TaskType) {
        taskType = type
    }

    fun schedule() {
        status = when (taskType) {
            TaskType.ONE_TIME -> {
                WorkHelper.startOneTime(context, needNetwork, needCharging, needBatteryNotLow)
                "Tek seferlik iş eklendi. Kısıtlar sağlanınca çalışacak."
            }
            TaskType.PERIODIC -> {
                WorkHelper.startPeriodic(context, needNetwork, needCharging, needBatteryNotLow)
                "Periyodik iş eklendi (15 dakikada bir)."
            }
            TaskType.RETRY -> {
                WorkHelper.startRetry(context)
                "Retry işi eklendi: 2 kez hata verip 3. denemede başarılı olacak."
            }
            TaskType.CHAIN -> {
                WorkHelper.startChain(context)
                "Zincir eklendi: A bitince B başlayacak."
            }
            TaskType.IDEMPOTENT -> {
                WorkHelper.startIdempotentTwice(context)
                "Aynı iş 2 kez eklendi. Sadece biri rapor kaydı yazacak."
            }
            TaskType.JOB -> {
                val success = JobHelper.schedule(context, needNetwork, needCharging)
                if (success) "Job planlandı." else "Job planlanamadı!"
            }
            TaskType.EXACT_ALARM -> {
                if (AlarmHelper.setExactAlarm(context)) "Tam alarm 1 dk sonraya kuruldu." else NO_PERMISSION_TEXT
            }
            TaskType.ALARM_CLOCK -> {
                if (AlarmHelper.setAlarmClock(context)) "Alarm saati 1 dk sonraya kuruldu." else NO_PERMISSION_TEXT
            }
        }
    }

    fun cancelAll() {
        WorkHelper.cancelAll(context)
        JobHelper.cancel(context)
        AlarmHelper.cancelAll(context)
        status = "Tüm işler iptal edildi."
    }

    fun clearFinished() {
        WorkHelper.clearFinished(context)
        status = "Biten işler listeden silindi."
    }

    private fun loadOtherTasks(): List<TaskItem> {
        val list = mutableListOf<TaskItem>()
        if (JobHelper.isPending(context)) {
            list.add(TaskItem("JobScheduler", "Kısıtlı job", "Bekliyor", Tone.WARNING))
        }
        for ((type, time) in AlarmHelper.pendingAlarms(context)) {
            list.add(TaskItem("AlarmManager", type, "${formatTime(time)}'de çalacak", Tone.WARNING))
        }
        return list
    }

    private fun workStatusText(info: WorkInfo): String {
        return when (info.state) {
            WorkInfo.State.ENQUEUED ->
                if (info.runAttemptCount > 0) "Tekrar denenecek (${info.runAttemptCount} deneme oldu)"
                else "Bekliyor"
            WorkInfo.State.RUNNING -> "Çalışıyor"
            WorkInfo.State.SUCCEEDED -> "Bitti"
            WorkInfo.State.FAILED -> "Başarısız"
            WorkInfo.State.BLOCKED -> "Önceki adımı bekliyor"
            WorkInfo.State.CANCELLED -> "İptal edildi"
        }
    }

    companion object {
        private const val NO_PERMISSION_TEXT = "Tam alarm izni yok! Önce izni aç."
    }
}
