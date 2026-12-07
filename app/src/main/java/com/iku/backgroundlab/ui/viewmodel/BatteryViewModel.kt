package com.iku.backgroundlab.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.repository.TaskRepository
import com.iku.backgroundlab.util.MethodStats
import com.iku.backgroundlab.util.calculateMethodStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Pil Karşılaştırma ekranının ViewModel'i.
// Log kayıtları değiştikçe yöntem başına özet yeniden hesaplanır.
class BatteryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TaskRepository(AppDatabase.getDatabase(application).taskLogDao())

    val stats: Flow<List<MethodStats>> = repository.allLogs.map { logs -> calculateMethodStats(logs) }
}
