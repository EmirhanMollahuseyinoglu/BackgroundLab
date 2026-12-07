package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iku.backgroundlab.ui.viewmodel.BatteryViewModel
import com.iku.backgroundlab.util.MethodStats
import com.iku.backgroundlab.util.PowerProfile
import com.iku.backgroundlab.util.formatDuration
import com.iku.backgroundlab.util.formatMah
import java.util.Locale

// F4 - Pil karşılaştırma: yöntem başına çalışma sayısı, süre, wake-up sayısı
// ve power profile ile tahmini tüketim (mAh): toplam, iş başına ve günlük tahmin
@Composable
fun BatteryScreen(onBack: () -> Unit, viewModel: BatteryViewModel = viewModel()) {
    val stats by viewModel.stats.collectAsState(initial = emptyList())

    ScreenScaffold(
        title = "Pil Karşılaştırma",
        subtitle = "Yöntem başına çalışma · süre · wake-up · mAh",
        onBack = onBack
    ) {
        SectionCard("ℹ️ Bu ekran ne gösteriyor?") {
            HintText(
                "Sayılar Loglar'daki kayıtlardan hesaplanıyor: her yöntem kaç kez çalıştı, " +
                    "toplam ne kadar sürdü ve kaç kez cihaz uykudayken (ekran kapalı veya Doze) çalıştı."
            )
            HintText(
                "Tahmini tüketim power profile yöntemiyle hesaplanıyor: tüketim (mAh) = akım (mA) × süre (saat). " +
                    "Akımlar Android'in tipik telefon değerleri: cihaz uyanık ${PowerProfile.CPU_AWAKE_MA.toInt()} mA, " +
                    "işlemci aktif ${PowerProfile.CPU_ACTIVE_MA.toInt()} mA, ses ${PowerProfile.AUDIO_MA.toInt()} mA."
            )
            HintText(
                "Emülatörde gerçek pil olmadığı için bu bir tahmindir. Ayrıntılar: docs/PERFORMANCE.md"
            )
        }

        if (stats.isEmpty()) {
            SectionCard("Henüz kayıt yok") {
                HintText("Önce Görev Zamanlayıcı'dan birkaç iş çalıştır veya Müzik Çalar'da müzik çal.")
            }
        } else {
            SectionCard("Tablo") {
                TableRow("Yöntem", "Çalışma", "Süre", "Wake-up", "mAh", header = true)
                for (item in stats) {
                    TableRow(
                        method = item.method,
                        runs = "${item.runCount}",
                        duration = formatDuration(item.totalDurationMs),
                        wakeUps = "${item.wakeUpCount}",
                        mah = formatMah(item.estimatedMah)
                    )
                }
                HintText("Süre = toplam çalışma süresi. Wake-up = cihaz uykudayken çalışma sayısı. mAh = tahmini tüketim.")
                HintText("Hesap sadece işin çalıştığı süreye bakıyor; telefonu uykudan uyandırmanın ek maliyeti Wake-up sütununda görülüyor.")
            }

            // Toplam tahmini tüketim ve pilin yüzde kaçı olduğu
            val totalMah = stats.sumOf { it.estimatedMah }
            val percent = PowerProfile.percentOfBattery(totalMah)
            SectionCard("🔋 Toplam tahmini tüketim") {
                Text(
                    text = "${formatMah(totalMah)} mAh",
                    style = MaterialTheme.typography.headlineSmall
                )
                HintText(
                    "${PowerProfile.BATTERY_CAPACITY_MAH.toInt()} mAh'lik örnek pildeki payı: %" +
                        String.format(Locale.US, "%.3f", percent)
                )
            }

            ChartCard(
                title = "📊 Çalışma sayısı",
                stats = stats,
                valueOf = { it.runCount.toFloat() },
                textOf = { "${it.runCount}" }
            )
            ChartCard(
                title = "📊 Toplam süre",
                stats = stats,
                valueOf = { it.totalDurationMs.toFloat() },
                textOf = { formatDuration(it.totalDurationMs) }
            )
            ChartCard(
                title = "📊 Wake-up sayısı",
                stats = stats,
                valueOf = { it.wakeUpCount.toFloat() },
                textOf = { "${it.wakeUpCount}" }
            )
            ChartCard(
                title = "🔋 Tahmini tüketim (mAh)",
                stats = stats,
                valueOf = { it.estimatedMah.toFloat() },
                textOf = { formatMah(it.estimatedMah) }
            )
            ChartCard(
                title = "🔋 İş başına tüketim (mAh)",
                stats = stats,
                valueOf = { it.perRunMah.toFloat() },
                textOf = { formatMah(it.perRunMah) },
                hint = "İş başına = toplam mAh ÷ çalışma sayısı. Toplam, çok çalışan yöntemi büyük gösterir; " +
                    "iş başına değer yöntemleri adil karşılaştırır. WorkManager satırına ağır hesaplama ve zincir " +
                    "işleri de giriyor; adil test için Loglar'ı temizleyip her yöntemden aynı basit işi çalıştır."
            )
            DailyCard(stats)
        }
    }
}

// Tablonun bir satırı (başlık satırı da bunu kullanıyor)
@Composable
private fun TableRow(
    method: String,
    runs: String,
    duration: String,
    wakeUps: String,
    mah: String,
    header: Boolean = false
) {
    val style = if (header) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(text = method, style = style, modifier = Modifier.weight(1.6f))
        Text(text = runs, style = style, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
        Text(text = duration, style = style, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        Text(text = wakeUps, style = style, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
        Text(text = mah, style = style, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

// Basit yatay çubuk grafik. Ekstra kütüphane yok: çubuklar renkli kutu (Box) olarak çiziliyor.
// valueOf: çubuğun uzunluğunu belirleyen sayı, textOf: çubuğun yanında yazan yazı
@Composable
private fun ChartCard(
    title: String,
    stats: List<MethodStats>,
    valueOf: (MethodStats) -> Float,
    textOf: (MethodStats) -> String,
    hint: String? = null
) {
    // En büyük değer tam genişlikte çizilir, diğerleri ona oranla
    val max = stats.maxOf { valueOf(it) }

    SectionCard(title) {
        for (item in stats) {
            val fraction = if (max > 0f) valueOf(item) / max else 0f
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = item.method,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(120.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(methodColor(item.method))
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = textOf(item),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(64.dp)
                )
            }
        }
        if (hint != null) {
            HintText(hint)
        }
    }
}

// Günlük tahmin: iş 15 dakikada bir çalışırsa 1 günde kaç mAh harcar?
// Sadece zamanlanabilen yöntemler için (WorkManager, JobScheduler, AlarmManager).
// Müzik sürekli çalıştığı için onun için "1 saat çalarsa" hesabı gösteriliyor.
@Composable
private fun DailyCard(stats: List<MethodStats>) {
    val scheduled = stats.filter { it.method in listOf("WorkManager", "JobScheduler", "AlarmManager") }
    val musicMa = PowerProfile.currentMa("ForegroundService").toInt()

    SectionCard("📅 Günlük tahmin") {
        HintText(
            "İş 15 dakikada bir çalışırsa günde ${PowerProfile.RUNS_PER_DAY} kez çalışır. " +
                "Günlük = iş başına mAh × ${PowerProfile.RUNS_PER_DAY}"
        )
        if (scheduled.isEmpty()) {
            HintText("WorkManager, JobScheduler veya AlarmManager kaydı yok.")
        }
        for (item in scheduled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = item.method,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${formatMah(PowerProfile.dailyMah(item.perRunMah))} mAh / gün",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        HintText("Müzik 1 saat çalarsa: $musicMa mA × 1 saat = $musicMa mAh")
        HintText("Telefonu uykudan uyandırmanın ek maliyeti dahil değil; alarm gerçekte daha fazla harcar.")
    }
}
