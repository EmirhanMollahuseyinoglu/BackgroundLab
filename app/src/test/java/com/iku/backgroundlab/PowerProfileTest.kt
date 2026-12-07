package com.iku.backgroundlab

import com.iku.backgroundlab.util.PowerProfile
import org.junit.Assert.assertEquals
import org.junit.Test

// Unit test: power profile ile pil tüketimi hesabı (util/PowerProfile.kt)
// Formül: tüketim (mAh) = akım (mA) × süre (saat)
class PowerProfileTest {

    private val oneHourMs = 3_600_000L  // 1 saat = 3 600 000 ms
    private val delta = 0.0001          // Double karşılaştırmada kabul edilen küçük fark

    @Test
    fun estimatedMah_isYontemi_150mA_1saat_150mAh() {
        // WorkManager: cihaz uyanık 50 mA + işlemci aktif 100 mA = 150 mA
        assertEquals(150.0, PowerProfile.estimatedMah("WorkManager", oneHourMs), delta)
    }

    @Test
    fun estimatedMah_muzik_60mA_1saat_60mAh() {
        // ForegroundService (müzik): cihaz uyanık 50 mA + ses 10 mA = 60 mA
        assertEquals(60.0, PowerProfile.estimatedMah("ForegroundService", oneHourMs), delta)
    }

    @Test
    fun estimatedMah_dokumandakiOrnek_204ms_0_0085mAh() {
        // PERFORMANCE.md Bölüm 6: 150 mA × 0,204 sn ÷ 3600 = 0,0085 mAh
        assertEquals(0.0085, PowerProfile.estimatedMah("WorkManager", 204), delta)
    }

    @Test
    fun percentOfBattery_30mAh_3000mAhPilin_yuzde1i() {
        assertEquals(1.0, PowerProfile.percentOfBattery(30.0), delta)
    }

    @Test
    fun dailyMah_isBasinaTuketim_carpi96() {
        // 15 dakikada bir = günde 96 kez: 0,01 mAh × 96 = 0,96 mAh
        assertEquals(0.96, PowerProfile.dailyMah(0.01), delta)
    }
}
