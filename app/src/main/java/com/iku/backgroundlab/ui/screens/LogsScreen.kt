package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.ui.viewmodel.LogsViewModel
import com.iku.backgroundlab.util.formatTime

@Composable
fun LogsScreen(onBack: () -> Unit, viewModel: LogsViewModel = viewModel()) {
    val logs by viewModel.logs.collectAsState(initial = emptyList())

    // F6.2 - Yönteme göre filtre. rememberSaveable: ekran dönünce seçim kaybolmasın.
    var selectedMethod by rememberSaveable { mutableStateOf(ALL) }

    // Çipler sadece kayıtlarda gerçekten geçen yöntemlerden oluşuyor
    val methods = logs.map { it.method }.distinct()
    // Seçili yöntemin hiç kaydı kalmadıysa (örn. "Temizle"ye basıldı) "Tümü" gibi davran
    val activeFilter = if (selectedMethod in methods) selectedMethod else ALL
    val shownLogs = if (activeFilter == ALL) logs else logs.filter { it.method == activeFilter }

    // Liste uzun olabileceği için burada ScreenScaffold yerine LazyColumn kullanıyoruz
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Loglar", subtitle = "Tüm arka plan işlerinin kayıtları", onBack = onBack)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = if (activeFilter == ALL) "${logs.size} kayıt" else "${shownLogs.size} / ${logs.size} kayıt",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { viewModel.clearLogs() }) {
                Text("Temizle")
            }
        }

        // Filtre çipleri. Çok yöntem olunca sağa kaydırılabiliyor.
        if (logs.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            ) {
                FilterChip(
                    selected = activeFilter == ALL,
                    onClick = { selectedMethod = ALL },
                    label = { Text(ALL) }
                )
                for (method in methods) {
                    FilterChip(
                        selected = activeFilter == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method) },
                        // Yöntemin rengi: log etiketleri ve pil grafiğiyle aynı renk
                        leadingIcon = { MethodDot(method) }
                    )
                }
            }
        }

        if (logs.isEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                EmojiCircle(emoji = "📭", size = 72.dp)
                HintText("Henüz kayıt yok. Görev Zamanlayıcı'dan bir iş başlat.")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(shownLogs) { log ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        LogRow(log)
                    }
                }
            }
        }
    }
}

// Tek bir log satırı: renkli yöntem etiketi + mesaj + saat. Scheduler ekranı da kullanıyor.
@Composable
fun LogRow(log: TaskLog) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        MethodBadge(log.method)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = log.message, style = MaterialTheme.typography.bodyMedium)
            HintText(formatTime(log.createdAt))
        }
    }
}

// Filtre çipindeki küçük renkli nokta
@Composable
private fun MethodDot(method: String) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(methodColor(method))
    )
}

// "Tümü" seçiliyse filtre uygulanmıyor
private const val ALL = "Tümü"
