package com.iku.backgroundlab.util

import java.util.Locale

// Power profile ile tahmini pil tüketimi (F4.4)
//
// Android pil tüketimini doğrudan ölçmez, tahmin eder: her parçanın çektiği akımı (mA)
// o parçanın açık kaldığı süreyle çarpar.
//
//     tüketim (mAh) = akım (mA) × süre (saat)
//
// Akım değerleri her telefonun power_profile.xml dosyasında yazar. Emülatörün dosyasındaki
// değerler bilerek konmuş 0,1 mA'lık yer tutucular, o yüzden Android'in dokümanındaki
// tipik telefon değerlerini kullanıyoruz:
// https://source.android.com/docs/core/power/values
object PowerProfile {

    // Tipik akım değerleri (mA)
    const val CPU_AWAKE_MA = 50.0    // cpu.awake  : cihaz uyanık tutuluyor (wake lock)
    const val CPU_ACTIVE_MA = 100.0  // cpu.active : işlemci kod çalıştırıyor (en düşük hız)
    const val AUDIO_MA = 10.0        // audio      : ses çalıyor

    // Örnek pil kapasitesi (battery.capacity). Yüzde hesabı için.
    const val BATTERY_CAPACITY_MAH = 3000.0

    // 1 saat = 3 600 000 ms
    private const val MS_PER_HOUR = 3_600_000.0

    // Bir yöntem çalışırken telefonun hangi parçaları açık, toplam kaç mA çekiyor?
    fun currentMa(method: String): Double {
        return when (method) {
            // Müzik çalar: cihaz uyanık tutuluyor + ses çalıyor
            "ForegroundService" -> CPU_AWAKE_MA + AUDIO_MA
            // Diğerleri (WorkManager, JobScheduler, AlarmManager, Ana thread, Coroutine):
            // cihaz uyanık + işlemci kod çalıştırıyor
            else -> CPU_AWAKE_MA + CPU_ACTIVE_MA
        }
    }

    // tüketim (mAh) = akım (mA) × süre (saat)
    fun estimatedMah(method: String, durationMs: Long): Double {
        return currentMa(method) * durationMs / MS_PER_HOUR
    }

    // Tüketim, pilin yüzde kaçı?
    fun percentOfBattery(mah: Double): Double {
        return mah / BATTERY_CAPACITY_MAH * 100
    }

    // Günlük tahmin: 15 dakikada bir çalışan iş günde kaç kez çalışır? 24 saat × 4 = 96
    const val RUNS_PER_DAY = 96

    // Günlük tüketim = bir işin tüketimi × günde 96 kez
    fun dailyMah(perRunMah: Double): Double {
        return perRunMah * RUNS_PER_DAY
    }
}

// mAh değerini ekranda göstermek için. Küçük değerler için daha çok basamak.
// (Tek bir iş çok küçük olabiliyor: 150 mA × 1 ms = 0,000042 mAh)
fun formatMah(mah: Double): String {
    return when {
        mah == 0.0 -> "0"
        mah >= 1.0 -> String.format(Locale.US, "%.2f", mah)
        mah >= 0.01 -> String.format(Locale.US, "%.3f", mah)
        mah >= 0.0001 -> String.format(Locale.US, "%.4f", mah)
        else -> String.format(Locale.US, "%.6f", mah)
    }
}
