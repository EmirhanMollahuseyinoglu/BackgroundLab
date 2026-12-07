package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.iku.backgroundlab.ui.navigation.Routes
import com.iku.backgroundlab.ui.theme.Indigo600
import com.iku.backgroundlab.ui.theme.Teal600

// Ana menüdeki bir kart
private data class MenuItem(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val route: String
)

private val menuItems = listOf(
    MenuItem("⏰", "Görev Zamanlayıcı", "WorkManager, JobScheduler, Alarm", Routes.SCHEDULER),
    MenuItem("🎵", "Müzik Çalar", "Foreground service + Media3", Routes.PLAYER),
    MenuItem("🧮", "Ağır Hesaplama", "3 yöntemi karşılaştır", Routes.HEAVY),
    MenuItem("📋", "Loglar", "Tüm arka plan kayıtları", Routes.LOGS),
    MenuItem("🔋", "Pil Karşılaştırma", "Çalışma, süre, wake-up, mAh", Routes.BATTERY),
    MenuItem("🌙", "Doze Testi", "Doze ve App Standby", Routes.DOZE)
)

// Ana ekran: üstte başlık, altında 2 sütunlu kartlar
@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Başlık iki sütunu da kaplasın
        item(span = { GridItemSpan(maxLineSpan) }) {
            HomeHeader()
        }
        items(menuItems) { item ->
            MenuCard(item = item, onClick = { onNavigate(item.route) })
        }
    }
}

@Composable
private fun HomeHeader() {
    // Renk geçişli (gradient) arka plan. Açık ve koyu temada aynı kalsın diye sabit renkler.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Indigo600, Teal600)))
            .padding(24.dp)
    ) {
        Column {
            Text(
                text = "BackgroundLab",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Android'de arka plan işlerini dene, karşılaştır ve pil etkisini gör.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Project 15 · Emirhan & Umut",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun MenuCard(item: MenuItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EmojiCircle(emoji = item.emoji)
            Text(text = item.title, style = MaterialTheme.typography.titleMedium)
            HintText(item.subtitle)
        }
    }
}
