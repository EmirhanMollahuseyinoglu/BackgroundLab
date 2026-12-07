package com.iku.backgroundlab.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.data.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

// Loglar ekranının ViewModel'i: kayıtları okur ve temizler
class LogsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TaskRepository(AppDatabase.getDatabase(application).taskLogDao())

    // Room'dan Flow geliyor, tabloya kayıt eklenince ekran kendiliğinden güncellenir
    val logs: Flow<List<TaskLog>> = repository.allLogs

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }
}
