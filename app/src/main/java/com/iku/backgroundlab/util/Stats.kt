package com.iku.backgroundlab.util

import com.iku.backgroundlab.data.local.TaskLog

// Log kayıtlarından sayı çıkaran fonksiyonlar.
// Android'e bağlı olmadıkları için unit test ile test edilebiliyorlar (StatsTest).

// Bir yöntemin özeti (Pil Karşılaştırma ekranı)
data class MethodStats(
    val method: String,
    val runCount: Int,          // kaç kez çalıştı
    val totalDurationMs: Long,  // toplam çalışma süresi
    val wakeUpCount: Int,       // kaç kez cihaz uykudayken (ekran kapalı / Doze) çalıştı
    val estimatedMah: Double,   // power profile ile tahmini tüketim: akım × süre (PowerProfile.kt)
    val perRunMah: Double       // iş başına tüketim = toplam mAh ÷ çalışma sayısı
)

// Kayıtları yönteme göre gruplayıp her yöntem için özet çıkarır. En çok çalışan en üstte.
fun calculateMethodStats(logs: List<TaskLog>): List<MethodStats> {
    return logs
        .groupBy { it.method }
        .map { (method, list) ->
            val totalDurationMs = list.sumOf { it.durationMs }
            val estimatedMah = PowerProfile.estimatedMah(method, totalDurationMs)
            MethodStats(
                method = method,
                runCount = list.size,
                totalDurationMs = totalDurationMs,
                wakeUpCount = list.count {
                    it.deviceState == DeviceState.SCREEN_OFF || it.deviceState == DeviceState.DOZE
                },
                estimatedMah = estimatedMah,
                perRunMah = estimatedMah / list.size  // list boş olamaz: groupBy en az 1 kayıt koyar
            )
        }
        .sortedByDescending { it.runCount }
}

// Doze testi: bir yöntemin bir test türündeki (Normal / Doze / Standby) gecikme özeti
data class DelayStats(
    val count: Int,       // kaç test kaydı var
    val averageMs: Long   // ortalama gecikme = gerçekleşen zaman - hedef zaman
)

// Kayıt yoksa null döner (ekranda "-" gösteriliyor).
fun delayStats(logs: List<TaskLog>, method: String, testMode: String): DelayStats? {
    val delays = mutableListOf<Long>()
    for (log in logs) {
        val target = log.targetAt
        if (log.method == method && log.testMode == testMode && target != null) {
            delays.add(log.createdAt - target)
        }
    }
    if (delays.isEmpty()) return null
    return DelayStats(count = delays.size, averageMs = delays.sum() / delays.size)
}
