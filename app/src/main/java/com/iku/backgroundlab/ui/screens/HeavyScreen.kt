package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkInfo
import com.iku.backgroundlab.ui.theme.Tone
import com.iku.backgroundlab.ui.theme.toneOf
import com.iku.backgroundlab.ui.viewmodel.HeavyViewModel
import com.iku.backgroundlab.work.HeavyWorker

@Composable
fun HeavyScreen(onBack: () -> Unit, viewModel: HeavyViewModel = viewModel()) {
    val workInfo by viewModel.workInfo.collectAsState(initial = null)

    // Coroutine ile yapılan hesaplama bu ekrana bağlı olmalı:
    //  - uygulama arka plana geçince (Home tuşu -> ON_STOP) iptal et
    //  - bu ekrandan çıkınca (onDispose) iptal et
    val activity = LocalContext.current as ComponentActivity
    DisposableEffect(Unit) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.cancelCoroutine()
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            viewModel.cancelCoroutine()
        }
    }

    // WorkManager işi bitmemişse (sırada / çalışıyor) aktif sayıyoruz
    val workActive = workInfo != null && workInfo?.state?.isFinished == false
    val workProgress = when (workInfo?.state) {
        WorkInfo.State.SUCCEEDED -> 100
        else -> workInfo?.progress?.getInt(HeavyWorker.KEY_PROGRESS, 0) ?: 0
    }

    ScreenScaffold(
        title = "Ağır Hesaplama",
        subtitle = "Aynı işi 3 yolla çalıştır, farkı gör",
        onBack = onBack
    ) {
        SectionCard("🧮 Ne yapıyor?") {
            HintText("1'den N'e kadar asal sayıları sayar. Bilerek yavaş yöntem kullanılıyor ki işlemci yorulsun.")
            // UI donma göstergesi: ana thread meşgulse bu çark durur
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Bu çark dönmeyi bırakırsa ekran donmuş demektir.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        SectionCard("Büyüklük") {
            for (option in HeavyViewModel.LIMITS) {
                RadioRow(
                    text = "${option / 1_000_000} milyona kadar",
                    selected = viewModel.limit == option,
                    onClick = { viewModel.limit = option }
                )
            }
        }

        // 1) Ana thread
        SectionCard(
            title = "1) Ana thread",
            trailing = { StatusBadge("YANLIŞ", Tone.ERROR) }
        ) {
            HintText(
                "Seçili büyüklüğe kadar ana thread'de sayar. Ekran donar, hiçbir buton çalışmaz. " +
                    "Bu sırada ekrana dokunursan yaklaşık 5 sn sonra Android " +
                    "\"BackgroundLab yanıt vermiyor\" (ANR) hata penceresini gösterir."
            )
            OutlinedButton(
                onClick = { viewModel.runOnMainThread() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ana thread'de çalıştır")
            }
        }

        // 2) Coroutine
        SectionCard(
            title = "2) Coroutine",
            trailing = { StatusBadge("YARIM", Tone.WARNING) }
        ) {
            HintText("Dispatchers.Default'ta çalışır, ekran donmaz. Ama bu ekrandan çıkarsan ya da Home'a basıp uygulamayı arka plana alırsan hesaplama iptal olur.")
            ProgressWithPercent(viewModel.coroutineProgress)
            Row {
                Button(
                    onClick = { viewModel.runWithCoroutine() },
                    enabled = !viewModel.coroutineRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Başlat")
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { viewModel.cancelCoroutine() },
                    enabled = viewModel.coroutineRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("İptal")
                }
            }
        }

        // 3) WorkManager
        SectionCard(
            title = "3) WorkManager + bildirim",
            trailing = { StatusBadge("DOĞRU", Tone.SUCCESS) }
        ) {
            HintText("Uygulamadan çıksan da devam eder, ilerleme bildirimde görünür. İstersen sadece şarjdayken çalışır (pil dostu).")
            CheckRow("Sadece şarjdayken", viewModel.onlyCharging) { viewModel.onlyCharging = it }
            CheckRow("Pil düşük değilken", viewModel.onlyBatteryNotLow) { viewModel.onlyBatteryNotLow = it }
            StatusBadge(heavyStatusText(workInfo, workProgress), toneOf(workInfo?.state))
            ProgressWithPercent(workProgress)
            Row {
                Button(
                    onClick = { viewModel.runWithWorkManager() },
                    enabled = !workActive,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Başlat")
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { viewModel.cancelWork() },
                    enabled = workActive,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("İptal")
                }
            }
        }

        // Sonuç
        SectionCard("Son sonuç (1. ve 2. yol)") {
            Text(
                text = if (viewModel.resultText.isEmpty()) "-" else viewModel.resultText,
                style = MaterialTheme.typography.bodyMedium
            )
            HintText("Tüm sonuçlar süreleriyle Loglar ekranına da yazılıyor.")
        }
    }
}

// İlerleme çubuğu + yanında yüzde
@Composable
private fun ProgressWithPercent(percent: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = "%$percent", style = MaterialTheme.typography.labelLarge)
    }
}

private fun heavyStatusText(info: WorkInfo?, progress: Int): String {
    if (info == null) return "Henüz başlatılmadı"
    return when (info.state) {
        WorkInfo.State.ENQUEUED -> "Sırada (kısıt bekleniyor olabilir)"
        WorkInfo.State.RUNNING -> "Hesaplanıyor... %$progress"
        WorkInfo.State.SUCCEEDED -> "Bitti: " + (info.outputData.getString(HeavyWorker.KEY_RESULT) ?: "")
        WorkInfo.State.FAILED -> "Başarısız"
        WorkInfo.State.BLOCKED -> "Bekliyor"
        WorkInfo.State.CANCELLED -> "İptal edildi"
    }
}
