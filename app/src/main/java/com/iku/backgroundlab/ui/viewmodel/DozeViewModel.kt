package com.iku.backgroundlab.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iku.backgroundlab.alarm.AlarmHelper
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.job.JobHelper
import com.iku.backgroundlab.util.DeviceState
import com.iku.backgroundlab.util.formatTime
import com.iku.backgroundlab.work.WorkHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Doze Testi ekranının ViewModel'i.
// Test: aynı hedef zamana 3 görev planlanır (WorkManager, JobScheduler, AlarmManager).
// Her görev çalışınca hedef zamanı ve gerçek zamanı log'a yazar; fark = gecikme.
// Aynı test önce normal modda, sonra Doze'da (adb ile) yapılıp gecikmeler karşılaştırılır.
class DozeViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application
    private val repository = TaskRepository(AppDatabase.getDatabase(application).taskLogDao())

    // Son testin hedef zamanı ve türü uygulama kapansa da kaybolmasın diye SharedPreferences'ta
    private val prefs = application.getSharedPreferences("doze_test", Context.MODE_PRIVATE)

    // Ekranda seçilen test türü
    var testMode by mutableStateOf(MODE_NORMAL)

    var lastTargetAt by mutableStateOf(prefs.getLong(KEY_LAST_TARGET, 0L))
        private set
    var lastTestMode by mutableStateOf(prefs.getString(KEY_LAST_MODE, null) ?: MODE_NORMAL)
        private set

    var status by mutableStateOf("Test türünü seç ve 'Testi başlat'a bas.")
        private set

    // Cihaz şu an Doze'da mı? (adb komutunun işe yaradığını görmek için)
    var isDozing by mutableStateOf(false)
        private set

    // Sadece Doze testi kayıtları (hedef zamanı olan loglar)
    val testLogs: Flow<List<TaskLog>> = repository.allLogs.map { logs ->
        logs.filter { it.targetAt != null }
    }

    init {
        // Doze durumu Flow vermiyor, saniyede bir kontrol ediyoruz
        viewModelScope.launch {
            while (true) {
                isDozing = DeviceState.now(context) == DeviceState.DOZE
                delay(1_000)
            }
        }
    }

    fun startTest() {
        val targetAt = System.currentTimeMillis() + DELAY_MS

        // Üç yöntemin de hedefi aynı an
        WorkHelper.startDozeTest(context, targetAt, testMode)
        val jobPlanned = JobHelper.scheduleDozeTest(context, targetAt, testMode)
        val exactAlarm = AlarmHelper.setDozeTestAlarm(context, targetAt, testMode)

        prefs.edit {
            putLong(KEY_LAST_TARGET, targetAt)
            putString(KEY_LAST_MODE, testMode)
        }
        lastTargetAt = targetAt
        lastTestMode = testMode

        status = "3 görev ${formatTime(targetAt)} için planlandı."
        if (testMode != MODE_NORMAL) {
            status += " Şimdi bilgisayardan adb komutlarını çalıştır."
        }
        if (!jobPlanned) {
            status += " Uyarı: job planlanamadı!"
        }
        if (!exactAlarm) {
            status += " Not: tam alarm izni yok, alarm yaklaşık kuruldu (birkaç saniye gecikebilir)."
        }
    }

    companion object {
        const val MODE_NORMAL = "Normal"
        const val MODE_DOZE = "Doze"
        const val MODE_STANDBY = "Standby"
        val MODES = listOf(MODE_NORMAL, MODE_DOZE, MODE_STANDBY)

        // Testte karşılaştırılan yöntemler (log kayıtlarındaki method değerleri)
        val METHODS = listOf("WorkManager", "JobScheduler", "AlarmManager")

        // Görevler 1 dakika sonraya planlanır: adb komutlarını çalıştırmaya zaman kalsın
        private const val DELAY_MS = 60_000L

        private const val KEY_LAST_TARGET = "last_target"
        private const val KEY_LAST_MODE = "last_mode"
    }
}
