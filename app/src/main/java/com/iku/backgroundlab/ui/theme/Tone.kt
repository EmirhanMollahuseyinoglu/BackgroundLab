package com.iku.backgroundlab.ui.theme

import androidx.work.WorkInfo

// Durum etiketlerinin rengi: ne durumda olduğunu renkten de anlayalım
enum class Tone {
    NEUTRAL,  // gri: bilgi yok / iptal
    INFO,     // mavi: çalışıyor
    SUCCESS,  // yeşil: bitti
    WARNING,  // sarı: bekliyor
    ERROR     // kırmızı: hata
}

// WorkManager iş durumunu renge çevirir (birden fazla ekran kullanıyor)
fun toneOf(state: WorkInfo.State?): Tone {
    return when (state) {
        WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> Tone.WARNING
        WorkInfo.State.RUNNING -> Tone.INFO
        WorkInfo.State.SUCCEEDED -> Tone.SUCCESS
        WorkInfo.State.FAILED -> Tone.ERROR
        WorkInfo.State.CANCELLED, null -> Tone.NEUTRAL
    }
}
