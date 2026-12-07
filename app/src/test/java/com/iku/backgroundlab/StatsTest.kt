package com.iku.backgroundlab

import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.util.DeviceState
import com.iku.backgroundlab.util.calculateMethodStats
import com.iku.backgroundlab.util.delayStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Unit test: Pil Karşılaştırma ve Doze Testi ekranlarındaki sayıların hesabı (util/Stats.kt)
class StatsTest {

    // Test için kısa yoldan log kaydı oluşturur
    private fun log(
        method: String,
        durationMs: Long = 0,
        deviceState: String = DeviceState.SCREEN_ON,
        createdAt: Long = 0,
        targetAt: Long? = null,
        testMode: String? = null
    ): TaskLog {
        return TaskLog(
            method = method,
            message = "test",
            createdAt = createdAt,
            durationMs = durationMs,
            deviceState = deviceState,
            targetAt = targetAt,
            testMode = testMode
        )
    }

    @Test
    fun calculateMethodStats_yontemBasinaSayarVeToplar() {
        val logs = listOf(
            log("WorkManager", durationMs = 100),
            log("WorkManager", durationMs = 300, deviceState = DeviceState.SCREEN_OFF),
            log("AlarmManager", durationMs = 10, deviceState = DeviceState.DOZE)
        )

        val stats = calculateMethodStats(logs)

        assertEquals(2, stats.size)

        val work = stats.first { it.method == "WorkManager" }
        assertEquals(2, work.runCount)
        assertEquals(400L, work.totalDurationMs)
        assertEquals(1, work.wakeUpCount)  // sadece ekran kapalıyken çalışan sayılır

        val alarm = stats.first { it.method == "AlarmManager" }
        assertEquals(1, alarm.runCount)
        assertEquals(10L, alarm.totalDurationMs)
        assertEquals(1, alarm.wakeUpCount)  // Doze'da çalışan da wake-up sayılır
    }

    @Test
    fun calculateMethodStats_enCokCalisanEnUstte() {
        val logs = listOf(
            log("AlarmManager"),
            log("WorkManager"),
            log("WorkManager")
        )

        val stats = calculateMethodStats(logs)

        assertEquals("WorkManager", stats[0].method)
        assertEquals("AlarmManager", stats[1].method)
    }

    @Test
    fun calculateMethodStats_mAhVeIsBasinaMAh() {
        // WorkManager 150 mA: 2 iş, toplam 1 saat -> 150 mAh; iş başına 150 ÷ 2 = 75 mAh
        val logs = listOf(
            log("WorkManager", durationMs = 1_800_000),
            log("WorkManager", durationMs = 1_800_000)
        )

        val work = calculateMethodStats(logs).first()

        assertEquals(150.0, work.estimatedMah, 0.0001)
        assertEquals(75.0, work.perRunMah, 0.0001)
    }

    @Test
    fun calculateMethodStats_kayitYoksa_bosListe() {
        assertTrue(calculateMethodStats(emptyList()).isEmpty())
    }

    @Test
    fun delayStats_ortalamaGecikmeyiHesaplar() {
        val logs = listOf(
            // hedef 1000, gerçekleşen 3000 -> gecikme 2000 ms
            log("WorkManager", createdAt = 3000, targetAt = 1000, testMode = "Doze"),
            // hedef 1000, gerçekleşen 5000 -> gecikme 4000 ms
            log("WorkManager", createdAt = 5000, targetAt = 1000, testMode = "Doze"),
            // başka test türü: Doze ortalamasına girmemeli
            log("WorkManager", createdAt = 1100, targetAt = 1000, testMode = "Normal")
        )

        val stats = delayStats(logs, "WorkManager", "Doze")

        assertEquals(2, stats?.count)
        assertEquals(3000L, stats?.averageMs)
    }

    @Test
    fun delayStats_hedefZamaniOlmayanKayitSayilmaz() {
        // Normal (Doze testi olmayan) loglarda targetAt null'dır
        val logs = listOf(log("WorkManager", createdAt = 3000))

        assertNull(delayStats(logs, "WorkManager", "Doze"))
    }
}
