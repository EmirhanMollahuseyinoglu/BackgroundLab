package com.iku.backgroundlab.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Zamanı "15:20:05" şeklinde yazar. Birçok ekran ve sınıf kullandığı için tek yerde duruyor.
fun formatTime(time: Long): String {
    val format = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return format.format(Date(time))
}

fun timeNow(): String = formatTime(System.currentTimeMillis())

// Süreyi okunur yazar: 850 -> "850 ms", 12400 -> "12.4 sn"
fun formatDuration(ms: Long): String {
    return if (ms < 1000) {
        "$ms ms"
    } else {
        String.format(Locale.US, "%.1f sn", ms / 1000.0)
    }
}
