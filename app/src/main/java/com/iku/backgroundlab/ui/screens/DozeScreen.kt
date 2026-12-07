package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.ui.theme.Tone
import com.iku.backgroundlab.ui.viewmodel.DozeViewModel
import com.iku.backgroundlab.util.delayStats
import com.iku.backgroundlab.util.formatDuration
import com.iku.backgroundlab.util.formatTime

// F5 - Doze test aracı: görevlerin hedef ve gerçek çalışma zamanını gösterir,
// normal moddaki gecikmeyle Doze / App Standby'daki gecikmeyi karşılaştırır.
@Composable
fun DozeScreen(onBack: () -> Unit, viewModel: DozeViewModel = viewModel()) {
    val testLogs by viewModel.testLogs.collectAsState(initial = emptyList())

    ScreenScaffold(
        title = "Doze Testi",
        subtitle = "Doze ve App Standby'da hangi iş gecikiyor?",
        onBack = onBack
    ) {
        // Cihazın şu anki durumu
        SectionCard(
            title = "Cihaz durumu",
            trailing = {
                if (viewModel.isDozing) {
                    StatusBadge("🌙 Doze'da", Tone.WARNING)
                } else {
                    StatusBadge("Doze'da değil", Tone.NEUTRAL)
                }
            }
        ) {
            HintText(
                "Uygulama cihazı kendisi Doze'a sokamaz. Doze ve App Standby, " +
                    "bilgisayardan adb komutlarıyla açılıp kapatılır."
            )
        }

        // 1) Test türü
        SectionCard("1. Test türü") {
            for (mode in DozeViewModel.MODES) {
                RadioRow(
                    text = mode,
                    selected = viewModel.testMode == mode,
                    onClick = { viewModel.testMode = mode }
                )
            }
            HintText("Önce Normal testi yap, sonra Doze ve Standby testlerini yapıp aşağıda karşılaştır.")
        }

        // 2) Seçilen türün adb komutları
        SectionCard("2. adb komutları (bilgisayarda)") {
            if (viewModel.testMode == DozeViewModel.MODE_NORMAL) {
                HintText("Normal testte komut gerekmez. Testi başlat ve 1 dakika bekle.")
            } else {
                HintText("Testi başlattıktan hemen sonra (1 dakika içinde):")
                for (command in startCommands(viewModel.testMode)) {
                    CommandText(command)
                }
                HintText("Görevlerin zamanı geçince geri almak için:")
                for (command in undoCommands(viewModel.testMode)) {
                    CommandText(command)
                }
                HintText(
                    "Kolay yol: bilgisayarda scripts klasöründeki " +
                        (if (viewModel.testMode == DozeViewModel.MODE_DOZE) "doze_test.bat" else "standby_test.bat") +
                        " dosyasını çalıştır. Aynı komutları sırayla çalıştırıp sonucu docs/test-results klasörüne kaydeder."
                )
            }
        }

        // Testi başlat
        Button(
            onClick = { viewModel.startTest() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text("Testi başlat (3 görev, 1 dk sonra)")
        }
        HintText(viewModel.status)

        // Son testin sonucu: hedef zaman ve gerçekleşen zaman
        SectionCard(
            title = "Son test",
            trailing = {
                if (viewModel.lastTargetAt > 0) {
                    StatusBadge(viewModel.lastTestMode, Tone.INFO)
                }
            }
        ) {
            if (viewModel.lastTargetAt == 0L) {
                HintText("Henüz test başlatılmadı.")
            } else {
                Text(
                    text = "Hedef zaman: ${formatTime(viewModel.lastTargetAt)}",
                    style = MaterialTheme.typography.bodyLarge
                )
                for (method in DozeViewModel.METHODS) {
                    // Bu testin (aynı hedef zaman) bu yönteme ait kaydı. Yoksa görev henüz çalışmadı.
                    val log = testLogs.find { it.method == method && it.targetAt == viewModel.lastTargetAt }
                    ResultRow(method, log)
                }
            }
        }

        // Doze öncesi / sonrası karşılaştırma
        SectionCard("Karşılaştırma: ortalama gecikme") {
            HintText("Gecikme = gerçekleşen zaman − hedef zaman. Parantez içindeki sayı test sayısı.")
            for (method in DozeViewModel.METHODS) {
                ComparisonRow(method, testLogs)
            }
            HintText("Kayıtları sıfırlamak için Loglar ekranındaki 'Temizle' butonunu kullan.")
        }
    }
}

// Son testteki bir yöntemin satırı: çalıştıysa zamanı ve gecikmesi, çalışmadıysa "Bekliyor"
@Composable
private fun ResultRow(method: String, log: TaskLog?) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MethodBadge(method)
                if (log == null) {
                    HintText("Henüz çalışmadı")
                } else {
                    val delayMs = log.createdAt - (log.targetAt ?: log.createdAt)
                    HintText("Çalıştı: ${formatTime(log.createdAt)} · gecikme ${formatDuration(delayMs)}")
                    HintText("O an cihaz: ${log.deviceState}")
                }
            }
            if (log == null) {
                StatusBadge("Bekliyor", Tone.WARNING)
            } else {
                StatusBadge("Çalıştı", Tone.SUCCESS)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// Bir yöntemin Normal / Doze / Standby testlerindeki ortalama gecikmesi yan yana
@Composable
private fun ComparisonRow(method: String, logs: List<TaskLog>) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        MethodBadge(method)
        Row(modifier = Modifier.fillMaxWidth()) {
            for (mode in DozeViewModel.MODES) {
                val stats = delayStats(logs, method, mode)
                Column(modifier = Modifier.weight(1f)) {
                    HintText(mode)
                    Text(
                        text = if (stats == null) "-" else "${formatDuration(stats.averageMs)} (${stats.count})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// adb komutu: kod gibi görünsün diye eş aralıklı (monospace) yazı
@Composable
private fun CommandText(command: String) {
    Text(
        text = command,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace
    )
}

private const val PACKAGE_NAME = "com.iku.backgroundlab"

// Cihazı Doze'a / uygulamayı Standby'a sokan komutlar
private fun startCommands(mode: String): List<String> {
    return if (mode == DozeViewModel.MODE_DOZE) {
        listOf(
            "adb shell dumpsys battery unplug",
            "adb shell dumpsys deviceidle force-idle"
        )
    } else {
        listOf(
            "adb shell dumpsys battery unplug",
            "adb shell am set-inactive $PACKAGE_NAME true"
        )
    }
}

// Geri alma komutları
private fun undoCommands(mode: String): List<String> {
    return if (mode == DozeViewModel.MODE_DOZE) {
        listOf(
            "adb shell dumpsys deviceidle unforce",
            "adb shell dumpsys battery reset"
        )
    } else {
        listOf(
            "adb shell am set-inactive $PACKAGE_NAME false",
            "adb shell dumpsys battery reset"
        )
    }
}
