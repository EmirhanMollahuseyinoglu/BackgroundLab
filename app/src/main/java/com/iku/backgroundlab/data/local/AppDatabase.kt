package com.iku.backgroundlab.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Uygulamanın tek veritabanı.
// Yeni tablo eklersek entities listesine ekleyip version'ı artırıyoruz.
// version 1 -> 2: sync_items tablosu ve task_logs.workKey sütunu eklendi
// version 2 -> 3: sync_items.id String (UUID) oldu
// version 3 -> 4: sync_conflicts tablosu kaldırıldı (planda sadece TaskLog ve SyncItem var)
// version 4 -> 5: task_logs'a durationMs, deviceState, targetAt, testMode sütunları eklendi (Aşama 3)
// version 5 -> 6: veri senkronu özelliği kaldırıldı, sync_items tablosu silindi.
//   Not: tabloyu değiştirip version'ı artırmazsak Room "cannot verify the data integrity"
//   hatası verip uygulamayı çökertir. Tablo değişince version mutlaka artmalı.
@Database(entities = [TaskLog::class], version = 6, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskLogDao(): TaskLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Singleton: uygulama boyunca sadece bir tane veritabanı nesnesi olsun
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "background_lab.db"
                )
                    // Sürüm değişince eski tabloları silip yeniden kurar.
                    // Ders projesi olduğu için migration yazmadık, eski test kayıtları silinir.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
