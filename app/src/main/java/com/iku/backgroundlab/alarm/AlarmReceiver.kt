package com.iku.backgroundlab.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.notification.NotificationHelper
import com.iku.backgroundlab.util.DeviceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Alarm zamanı gelince sistem bu receiver'ı çağırır.
// Uygulama kapalı olsa bile çalışır.
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val startTime = System.currentTimeMillis()
        val deviceState = DeviceState.now(context)

        val type = intent.getStringExtra(EXTRA_TYPE) ?: "Alarm"
        // Doze testinden geldiyse hedef zaman ve test türü de gelir (normal alarmda 0 ve null)
        val targetAt = intent.getLongExtra(EXTRA_TARGET_AT, 0L)
        val testMode = intent.getStringExtra(EXTRA_TEST_MODE)
        val text = "$type çaldı"
        Log.d(TAG, text)

        AlarmHelper.markFired(context, type)

        val notificationId = when (type) {
            AlarmHelper.TYPE_EXACT -> 3001
            AlarmHelper.TYPE_CLOCK -> 3002
            else -> 3003
        }
        NotificationHelper.show(context, NotificationHelper.CHANNEL_ALARM, notificationId, "Alarm çaldı", text)

        // onReceive ana thread'de çalışır ve kısa sürmeli.
        // goAsync() ile sisteme "biraz daha bekle, veritabanına yazıyorum" diyoruz.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = TaskRepository(AppDatabase.getDatabase(context).taskLogDao())
                repository.addLog(
                    method = "AlarmManager",
                    message = text,
                    durationMs = System.currentTimeMillis() - startTime,
                    deviceState = deviceState,
                    targetAt = if (targetAt > 0) targetAt else null,
                    testMode = testMode
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_TYPE = "type"
        const val EXTRA_TARGET_AT = "target_at"
        const val EXTRA_TEST_MODE = "test_mode"
        private const val TAG = "AlarmReceiver"
    }
}
