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
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.DeviceState
import com.iku.backgroundlab.work.HeavyWorker
import com.iku.backgroundlab.work.PrimeCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// Aynı ağır hesaplamayı 3 farklı yolla çalıştırıp karşılaştırıyoruz:
//  1) Ana thread      -> YANLIŞ: ekran donar, dokununca ANR hatası çıkar
//  2) Coroutine       -> ekran donmaz ama ekrandan çıkınca / Home'a basınca iptal olur
//  3) WorkManager     -> DOĞRU: uygulamadan çıksan da devam eder, bildirimde görünür
class HeavyViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application
    private val repository = TaskRepository(AppDatabase.getDatabase(application).taskLogDao())

    // Seçilen büyüklük (üç yöntem için de)
    var limit by mutableStateOf(LIMITS[0])

    // WorkManager kısıtları
    var onlyCharging by mutableStateOf(false)
    var onlyBatteryNotLow by mutableStateOf(false)

    // Coroutine yönteminin durumu
    var coroutineProgress by mutableStateOf(0)
        private set
    var coroutineRunning by mutableStateOf(false)
        private set
    private var coroutineJob: Job? = null

    // Ana thread ve coroutine sonuçları
    var resultText by mutableStateOf("")
        private set

    // WorkManager yönteminin durumu ve ilerlemesi WorkInfo'dan geliyor
    val workInfo: Flow<WorkInfo?> = WorkManager.getInstance(application)
        .getWorkInfosForUniqueWorkFlow(HeavyWorker.WORK_NAME)
        .map { list -> list.lastOrNull() }

    // 1) YANLIŞ YOL: hesaplama ana (UI) thread'de.
    // Bitene kadar ekran çizilemez, butonlar çalışmaz.
    // Bu sırada kullanıcı ekrana dokunursa ve 5 sn içinde cevap verilemezse
    // Android "BackgroundLab yanıt vermiyor" (ANR) hata penceresini gösterir.
    // Seçili büyüklük (10 / 100 / 200 milyon) kullanılıyor ki donma ANR'ye yetecek kadar uzun sürsün.
    fun runOnMainThread() {
        val target = limit
        val startTime = System.currentTimeMillis()
        val count = PrimeCalculator.countPrimes(1, target)
        val durationMs = System.currentTimeMillis() - startTime
        val seconds = secondsSince(startTime)

        resultText = "Ana thread: $target'a kadar $count asal, $seconds sn. Bu sürede ekran dondu!"
        viewModelScope.launch {
            repository.addLog(
                method = "Ana thread",
                message = "Ağır hesaplama: $count asal, $seconds sn",
                durationMs = durationMs,
                deviceState = DeviceState.now(context)
            )
        }
    }

    // 2) Coroutine: hesaplama Dispatchers.Default'ta (arka plan thread havuzu), ekran donmaz.
    // Ama viewModelScope'a bağlı: bu ekrandan çıkınca veya uygulama kapanınca iptal olur.
    fun runWithCoroutine() {
        if (coroutineRunning) return
        val target = limit

        coroutineJob = viewModelScope.launch {
            coroutineRunning = true
            coroutineProgress = 0
            val startTime = System.currentTimeMillis()
            try {
                val count = withContext(Dispatchers.Default) {
                    PrimeCalculator.countPrimesWithProgress(target) { percent ->
                        // İlerlemeyi ekrana yazmak için ana thread'e dön
                        withContext(Dispatchers.Main) { coroutineProgress = percent }
                    }
                }
                val durationMs = System.currentTimeMillis() - startTime
                val seconds = secondsSince(startTime)
                resultText = "Coroutine: $target'a kadar $count asal, $seconds sn. Ekran donmadı."
                repository.addLog(
                    method = "Coroutine",
                    message = "Ağır hesaplama: $count asal, $seconds sn",
                    durationMs = durationMs,
                    deviceState = DeviceState.now(context)
                )
            } finally {
                // Bitince de, iptal edilince de çalışır
                coroutineRunning = false
            }
        }
    }

    // Ekrandan çıkınca ya da uygulama arka plana geçince (Home tuşu) ekran bunu çağırıyor
    fun cancelCoroutine() {
        if (!coroutineRunning) return
        coroutineJob?.cancel()
        coroutineProgress = 0
        resultText = "Coroutine iptal edildi."
    }

    // 3) WorkManager + foreground bildirim
    fun runWithWorkManager() {
        HeavyWorker.enqueue(context, limit, onlyCharging, onlyBatteryNotLow)
    }

    fun cancelWork() {
        HeavyWorker.cancel(context)
    }

    private fun secondsSince(startTime: Long): String {
        val seconds = (System.currentTimeMillis() - startTime) / 1000.0
        return String.format(Locale.US, "%.1f", seconds)
    }

    companion object {
        // Seçilebilir büyüklükler (süre emülatöre göre değişir; 200 milyon birkaç dakika sürebilir)
        val LIMITS = listOf(10_000_000, 100_000_000, 200_000_000)
    }
}
