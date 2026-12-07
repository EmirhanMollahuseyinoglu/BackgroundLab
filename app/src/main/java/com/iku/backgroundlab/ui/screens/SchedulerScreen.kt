package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iku.backgroundlab.alarm.AlarmHelper
import com.iku.backgroundlab.ui.theme.Tone
import com.iku.backgroundlab.ui.viewmodel.Method
import com.iku.backgroundlab.ui.viewmodel.SchedulerViewModel
import com.iku.backgroundlab.ui.viewmodel.TaskItem
import com.iku.backgroundlab.ui.viewmodel.TaskType

@Composable
fun SchedulerScreen(onBack: () -> Unit, viewModel: SchedulerViewModel = viewModel()) {
    val context = LocalContext.current
    val workTasks by viewModel.workTasks.collectAsState(initial = emptyList())
    val logs by viewModel.recentLogs.collectAsState(initial = emptyList())

    // Görev listesi = JobScheduler + AlarmManager + WorkManager işleri
    val allTasks = viewModel.otherTasks + workTasks

    ScreenScaffold(
        title = "Görev Zamanlayıcı",
        subtitle = "WorkManager · JobScheduler · AlarmManager",
        onBack = onBack
    ) {
        // 1) Yöntem seçimi
        SectionCard("1. Yöntem") {
            for (method in Method.entries) {
                RadioRow(
                    text = method.title,
                    selected = viewModel.method == method,
                    onClick = { viewModel.selectMethod(method) }
                )
            }
        }

        // 2) Seçilen yöntemin görevleri
        SectionCard("2. Görev") {
            for (type in TaskType.entries.filter { it.method == viewModel.method }) {
                RadioRow(
                    text = type.title,
                    selected = viewModel.taskType == type,
                    onClick = { viewModel.selectTaskType(type) }
                )
            }
        }

        // 3) Kısıtlar: sadece destekleyen görevlerde görünür (alarmda gizli)
        if (viewModel.taskType.usesConstraints) {
            SectionCard("3. Kısıtlar") {
                CheckRow("İnternet bağlı olsun", viewModel.needNetwork) { viewModel.needNetwork = it }
                CheckRow("Şarjda olsun", viewModel.needCharging) { viewModel.needCharging = it }
                // JobScheduler görevinde sadece ağ ve şarj kısıtı var
                if (viewModel.method == Method.WORK_MANAGER) {
                    CheckRow("Pil düşük olmasın", viewModel.needBatteryNotLow) { viewModel.needBatteryNotLow = it }
                }
                HintText("Kısıt sağlanmazsa iş bekler, sağlanınca kendiliğinden çalışır.")
            }
        }

        // Alarm seçiliyse: tam alarm izni durumu
        if (viewModel.method == Method.ALARM) {
            SectionCard(
                title = "3. Tam alarm izni",
                trailing = {
                    if (viewModel.exactAlarmAllowed) {
                        StatusBadge("✓ İzin var", Tone.SUCCESS)
                    } else {
                        StatusBadge("✗ İzin yok", Tone.ERROR)
                    }
                }
            ) {
                if (!viewModel.exactAlarmAllowed) {
                    HintText("Android 12+ için bu izin Ayarlar'dan açılmalı.")
                    // Ayarlar ekranını açmak bir UI işi, o yüzden ekrandan çağırıyoruz
                    OutlinedButton(
                        onClick = { AlarmHelper.openExactAlarmSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("İzni aç (Ayarlar)")
                    }
                }
                HintText("Alarm 1 dakika sonraya kurulur. Alarmlar kısıt (internet, şarj) desteklemez.")
            }
        }

        // Planla
        Button(
            onClick = { viewModel.schedule() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)  // uzun görev adı iki satıra sığsın
        ) {
            Text("Planla: ${viewModel.taskType.title}")
        }
        HintText(viewModel.status)

        // Görev listesi
        SectionCard(
            title = "Görev listesi",
            trailing = { StatusBadge("${allTasks.size} görev", Tone.NEUTRAL) }
        ) {
            if (allTasks.isEmpty()) {
                HintText("Henüz görev yok. Yukarıdan bir görev planla.")
            }
            for (task in allTasks) {
                TaskRow(task)
            }
            Row {
                OutlinedButton(
                    onClick = { viewModel.cancelAll() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tümünü iptal et")
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { viewModel.clearFinished() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Bitenleri sil")
                }
            }
        }

        // Son loglar
        SectionCard("Son kayıtlar") {
            if (logs.isEmpty()) {
                HintText("Henüz kayıt yok.")
            }
            for (log in logs) {
                LogRow(log)
            }
        }
    }
}

// Görev listesindeki bir satır: solda isim + yöntem, sağda renkli durum
@Composable
private fun TaskRow(task: TaskItem) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = task.name, style = MaterialTheme.typography.bodyLarge)
                HintText(task.method)
            }
            StatusBadge(task.status, task.tone)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
