package com.iku.backgroundlab.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Arka planda çalışan her işin kaydı: hangi yöntem, ne zaman çalıştı, ne oldu.
// Pil karşılaştırma, Doze testi ve log ekranı buradan okuyor.
@Entity(
    tableName = "task_logs",
    // workKey benzersiz olsun: aynı anahtarla ikinci kayıt eklenemez (idempotent worker için)
    indices = [Index(value = ["workKey"], unique = true)]
)
data class TaskLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val method: String,   // "WorkManager", "JobScheduler", "AlarmManager", "ForegroundService"
    val message: String,  // ne oldu? örn: "Tek seferlik iş çalıştı"
    val createdAt: Long = System.currentTimeMillis(),  // ne zaman çalıştı
    val workKey: String? = null,  // normal kayıtlarda boş (null) kalır

    // ---- Aşama 3'te eklenenler ----
    val durationMs: Long = 0,       // iş kaç milisaniye sürdü (pil karşılaştırma)
    val deviceState: String = "",   // iş çalışırken cihaz: "Ekran açık" / "Ekran kapalı" / "Doze"
    val targetAt: Long? = null,     // Doze testi: işin çalışması planlanan zaman (normal kayıtlarda null)
    val testMode: String? = null    // Doze testi: "Normal" / "Doze" / "Standby" (normal kayıtlarda null)
)
