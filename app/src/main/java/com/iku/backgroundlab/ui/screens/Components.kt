package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iku.backgroundlab.ui.theme.MethodAlarm
import com.iku.backgroundlab.ui.theme.MethodCoroutine
import com.iku.backgroundlab.ui.theme.MethodForeground
import com.iku.backgroundlab.ui.theme.MethodJobScheduler
import com.iku.backgroundlab.ui.theme.MethodMainThread
import com.iku.backgroundlab.ui.theme.MethodWorkManager
import com.iku.backgroundlab.ui.theme.Tone

// Birden fazla ekranın kullandığı ortak parçalar.
// Ekranlar bunları kullandığı için hepsi aynı görünüyor.

// Alt ekranların iskeleti: üstte renkli başlık, altında kaydırılabilir kartlar
@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = title, subtitle = subtitle, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

// Renkli başlık çubuğu: geri butonu + başlık + alt başlık
@Composable
fun ScreenHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 20.dp)
        ) {
            IconButton(onClick = onBack) {
                Text(
                    text = "←",
                    style = MaterialTheme.typography.headlineSmall,
                    // Ekran okuyucu "ok" yerine "Geri" desin
                    modifier = Modifier.clearAndSetSemantics { contentDescription = "Geri" }
                )
            }
            Column {
                Text(text = title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
        }
    }
}

// Başlıklı beyaz kart. trailing: başlığın sağına konacak küçük bir şey (örn. etiket)
@Composable
fun SectionCard(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

// Gri, küçük açıklama yazısı
@Composable
fun HintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Yuvarlak köşeli renkli durum etiketi: "Bekliyor", "Bitti" gibi
@Composable
fun StatusBadge(text: String, tone: Tone) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) = when (tone) {
        Tone.NEUTRAL -> colors.surfaceVariant to colors.onSurfaceVariant
        Tone.INFO -> colors.primaryContainer to colors.onPrimaryContainer
        Tone.SUCCESS -> colors.secondaryContainer to colors.onSecondaryContainer
        Tone.WARNING -> colors.tertiaryContainer to colors.onTertiaryContainer
        Tone.ERROR -> colors.errorContainer to colors.onErrorContainer
    }
    Surface(color = background, contentColor = foreground, shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// Her yöntemin kendi rengi var. Log etiketleri ve pil ekranındaki grafik aynı rengi kullanıyor.
fun methodColor(method: String): Color {
    return when (method) {
        "WorkManager" -> MethodWorkManager
        "JobScheduler" -> MethodJobScheduler
        "AlarmManager" -> MethodAlarm
        "ForegroundService" -> MethodForeground
        "Coroutine" -> MethodCoroutine
        "Ana thread" -> MethodMainThread
        else -> Color.Gray
    }
}

// Log satırlarındaki yöntem etiketi
@Composable
fun MethodBadge(method: String) {
    Surface(color = methodColor(method), contentColor = Color.White, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = method,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

// Daire içinde emoji (ikon yerine kullanıyoruz, ekstra kütüphane gerekmiyor)
@Composable
fun EmojiCircle(emoji: String, size: Dp = 48.dp) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = emoji,
                fontSize = (size.value * 0.45f).sp,
                modifier = Modifier.clearAndSetSemantics { }  // süs, ekran okuyucu okumasın
            )
        }
    }
}

// Yuvarlak seçim satırı. Yazıya dokununca da seçilir.
@Composable
fun RadioRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text)
    }
}

@Composable
fun CheckRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(text)
    }
}
