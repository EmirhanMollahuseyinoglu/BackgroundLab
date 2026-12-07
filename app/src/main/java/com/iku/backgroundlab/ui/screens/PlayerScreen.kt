package com.iku.backgroundlab.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iku.backgroundlab.ui.theme.Tone
import com.iku.backgroundlab.ui.viewmodel.PlayerViewModel

@Composable
fun PlayerScreen(onBack: () -> Unit, viewModel: PlayerViewModel = viewModel()) {
    ScreenScaffold(
        title = "Müzik Çalar",
        subtitle = "Foreground service + Media3",
        onBack = onBack
    ) {
        // Şu an çalan parça
        SectionCard("Şu an") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiCircle(emoji = "🎵", size = 72.dp)
                Spacer(modifier = Modifier.width(16.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = viewModel.title, style = MaterialTheme.typography.titleLarge)
                    if (viewModel.isPlaying) {
                        StatusBadge("▶ Çalıyor", Tone.SUCCESS)
                    } else {
                        StatusBadge("⏸ Çalmıyor", Tone.NEUTRAL)
                    }
                }
            }
            if (!viewModel.isConnected) {
                HintText("Müzik servisine bağlanılıyor...")
            }
        }

        // Kontroller
        SectionCard("Kontroller") {
            Row {
                Button(
                    onClick = { viewModel.play() },
                    enabled = viewModel.isConnected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Oynat")
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = { viewModel.pause() },
                    enabled = viewModel.isConnected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Duraklat")
                }
            }
            OutlinedButton(
                onClick = { viewModel.stop() },
                enabled = viewModel.isConnected,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tamamen durdur")
            }
            HintText("Oynat'tan sonra uygulamadan çıksan da müzik devam eder; bildirimden de kontrol edilir.")
        }
    }
}
