package com.iku.backgroundlab.service

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.iku.backgroundlab.R
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.DeviceState
import com.iku.backgroundlab.util.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Müzik çalar foreground service'i (Media3).
// MediaSessionService şunları kendisi yapıyor:
//  - çalma listesinde şarkı olunca medya bildirimini gösterir, çalınca foreground'a geçer
//  - bildirimdeki oynat / durdur butonlarını player'a bağlar
//  - çalma listesi boşalınca bildirimi kaldırır
// Manifest'te foregroundServiceType="mediaPlayback" olarak tanımlı.
class MusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    // Çalmanın başladığı an (0 = şu an çalmıyor). Pil karşılaştırma için süreyi ölçüyoruz.
    private var playStartedAt = 0L

    override fun onCreate() {
        super.onCreate()

        val player = ExoPlayer.Builder(this).build()
        player.repeatMode = Player.REPEAT_MODE_ONE  // bitince başa sarsın
        // Not: Şarkı burada listeye eklenmiyor; ekranda Oynat'a basınca ekleniyor (aşağıdaki onAddMediaItems).
        // "Tamamen durdur" listeyi boşaltıyor; Media3 bildirimi ancak liste boşalınca kaldırıyor.

        // Çalma başlayınca zamanı tut, durunca ne kadar çaldığını log'a yaz
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    playStartedAt = System.currentTimeMillis()
                } else {
                    savePlayLog()
                }
            }
        })

        // Ekrandaki MediaController ve bildirim player'ı bu oturum üzerinden kontrol eder
        mediaSession = MediaSession.Builder(this, player)
            .setCallback(object : MediaSession.Callback {
                // Ekran "şarkıyı ekle" deyince çağrılır.
                // Ekran sadece şarkının id'sini gönderiyor, dosyanın yerini (uri) burada veriyoruz.
                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>
                ): ListenableFuture<MutableList<MediaItem>> {
                    return Futures.immediateFuture(mutableListOf(demoSong()))
                }
            })
            .build()
    }

    // Çalınacak dosya: res/raw/demo_melody.wav (internet gerekmez)
    private fun demoSong(): MediaItem {
        return MediaItem.Builder()
            .setMediaId(SONG_ID)
            .setUri("android.resource://$packageName/${R.raw.demo_melody}")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("Demo melodi")
                    .setArtist("BackgroundLab")
                    .build()
            )
            .build()
    }

    // Biri (ekran veya sistem bildirimi) bağlanmak isteyince oturumu veriyoruz
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    // Foreground service'in ne kadar çalıştığını task_logs tablosuna yazar
    private fun savePlayLog() {
        if (playStartedAt == 0L) return  // zaten çalmıyordu

        val durationMs = System.currentTimeMillis() - playStartedAt
        playStartedAt = 0L
        val deviceState = DeviceState.now(this)

        // Veritabanına yazma ana thread'i bekletmesin diye IO thread'inde
        CoroutineScope(Dispatchers.IO).launch {
            val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskLogDao())
            repository.addLog(
                method = "ForegroundService",
                message = "Müzik çalındı (${formatDuration(durationMs)})",
                durationMs = durationMs,
                deviceState = deviceState
            )
        }
    }

    override fun onDestroy() {
        // Servis kapanırken müzik hâlâ çalıyorsa süreyi kaydet
        savePlayLog()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        const val SONG_ID = "demo_melody"
    }
}
