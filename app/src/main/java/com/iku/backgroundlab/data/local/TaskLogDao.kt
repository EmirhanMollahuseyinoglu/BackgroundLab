package com.iku.backgroundlab.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskLogDao {

    @Insert
    suspend fun insert(log: TaskLog)

    // Aynı workKey ile kayıt zaten varsa eklemez (IGNORE) ve -1 döner
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOnce(log: TaskLog): Long

    // Flow döndürdüğü için tabloya yeni kayıt gelince ekran kendiliğinden güncellenir
    @Query("SELECT * FROM task_logs ORDER BY createdAt DESC")
    fun getAll(): Flow<List<TaskLog>>

    @Query("DELETE FROM task_logs")
    suspend fun deleteAll()
}
