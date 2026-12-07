package com.iku.backgroundlab.ui.viewmodel

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.iku.backgroundlab.service.MusicService

// Müzik ekranının ViewModel'i.
// Player servisin içinde duruyor; biz ona MediaController ile uzaktan kumanda gibi bağlanıyoruz.
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private var controller: MediaController? = null
    private val controllerFuture: ListenableFuture<MediaController>

    var isConnected by mutableStateOf(false)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var title by mutableStateOf("Demo melodi")
        private set

    // Player'daki değişiklikleri ekrana yansıtır (bildirimden basılınca da)
    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            title = mediaMetadata.title?.toString() ?: "Demo melodi"
        }
    }

    init {
        // MusicService'e bağlan. Servis çalışmıyorsa sistem onu başlatır.
        val token = SessionToken(application, ComponentName(application, MusicService::class.java))
        controllerFuture = MediaController.Builder(application, token).buildAsync()

        // Bağlantı hazır olunca (asenkron) çalışır
        controllerFuture.addListener({
            val connected = controllerFuture.get()
            connected.addListener(listener)
            controller = connected
            isConnected = true
            isPlaying = connected.isPlaying
            title = connected.mediaMetadata.title?.toString() ?: "Demo melodi"
        }, ContextCompat.getMainExecutor(application))
    }

    fun play() {
        val player = controller ?: return
        // İlk sefer ve "Tamamen durdur" sonrası çalma listesi boş, şarkıyı ekle.
        // Sadece id gönderiyoruz; dosyanın yerini MusicService veriyor.
        if (player.mediaItemCount == 0) {
            player.setMediaItem(MediaItem.Builder().setMediaId(MusicService.SONG_ID).build())
        }
        // Player boştaysa (IDLE) çalmadan önce hazırlamak gerekir
        if (player.playbackState == Player.STATE_IDLE) {
            player.prepare()
        }
        player.play()
    }

    fun pause() {
        controller?.pause()
    }

    // Tamamen durdur: player durur ve çalma listesi boşaltılır.
    // Media3 bildirimi ancak liste boşalınca kaldırıyor; sadece stop() yetmiyor.
    fun stop() {
        val player = controller ?: return
        player.stop()
        player.clearMediaItems()
    }

    override fun onCleared() {
        // Ekrandan çıkınca sadece bağlantıyı kapatıyoruz. Müzik serviste çalmaya devam eder.
        controller?.removeListener(listener)
        MediaController.releaseFuture(controllerFuture)
    }
}
