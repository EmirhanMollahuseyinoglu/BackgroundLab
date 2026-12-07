package com.iku.backgroundlab.data.repository

import android.util.Log
import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.data.local.TaskLogDao
import com.iku.backgroundlab.util.formatTime
import kotlinx.coroutines.flow.Flow

// Ekranlar ve worker'lar veritabanına doğrudan değil, bu sınıf üzerinden erişir.
class TaskRepository(private val dao: TaskLogDao) {

    val allLogs: Flow<List<TaskLog>> = dao.getAll()

    // durationMs ve deviceState: Pil Karşılaştırma ekranı bunları kullanıyor.
    // targetAt ve testMode: sadece Doze testi kayıtlarında dolu, diğerlerinde boş kalır.
    suspend fun addLog(
        method: String,
        message: String,
        durationMs: Long = 0,
        deviceState: String = "",
        targetAt: Long? = null,
        testMode: String? = null
    ) {
        val log = TaskLog(
            method = method,
            message = message,
            durationMs = durationMs,
            deviceState = deviceState,
            targetAt = targetAt,
            testMode = testMode
        )
        dao.insert(log)

        // Doze testi kaydıysa Logcat'e de yazıyoruz.
        // scripts/doze_test.bat bu satırları (DozeTest etiketi) okuyup dosyaya kaydediyor.
        if (targetAt != null) {
            val delaySeconds = (log.createdAt - targetAt) / 1000
            Log.d(
                DOZE_TAG,
                "$method | test=$testMode | hedef=${formatTime(targetAt)} | " +
                    "calisti=${formatTime(log.createdAt)} | gecikme=$delaySeconds sn | cihaz=$deviceState"
            )
        }
    }

    // Aynı workKey ile daha önce kayıt eklendiyse tekrar eklemez.
    // true = yeni eklendi, false = zaten vardı
    suspend fun addLogOnce(method: String, message: String, workKey: String): Boolean {
        val rowId = dao.insertOnce(TaskLog(method = method, message = message, workKey = workKey))
        return rowId != -1L
    }

    suspend fun clearLogs() {
        dao.deleteAll()
    }

    companion object {
        private const val DOZE_TAG = "DozeTest"
    }
}
