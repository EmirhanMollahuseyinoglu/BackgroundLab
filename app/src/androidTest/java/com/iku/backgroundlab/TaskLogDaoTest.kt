package com.iku.backgroundlab

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.iku.backgroundlab.data.local.AppDatabase
import com.iku.backgroundlab.data.local.TaskLog
import com.iku.backgroundlab.data.local.TaskLogDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Instrumented test: emülatörde çalışır (Room gerçek bir Android ortamı istiyor).
@RunWith(AndroidJUnit4::class)
class TaskLogDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: TaskLogDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Bellekte geçici veritabanı: test bitince silinir, uygulamanın gerçek verisine dokunmaz
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = database.taskLogDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insert_kayitEklenirVeOkunur() {
        runBlocking {
            dao.insert(TaskLog(method = "WorkManager", message = "test kaydı"))

            val logs = dao.getAll().first()

            assertEquals(1, logs.size)
            assertEquals("WorkManager", logs[0].method)
            assertEquals("test kaydı", logs[0].message)
        }
    }

    @Test
    fun getAll_enYeniKayitEnUstte() {
        runBlocking {
            dao.insert(TaskLog(method = "WorkManager", message = "eski", createdAt = 1000))
            dao.insert(TaskLog(method = "AlarmManager", message = "yeni", createdAt = 2000))

            val logs = dao.getAll().first()

            assertEquals("yeni", logs[0].message)
            assertEquals("eski", logs[1].message)
        }
    }

    @Test
    fun insertOnce_ayniAnahtarIkinciKezEklenmez() {
        runBlocking {
            val first = dao.insertOnce(TaskLog(method = "WorkManager", message = "rapor", workKey = "anahtar-1"))
            val second = dao.insertOnce(TaskLog(method = "WorkManager", message = "rapor", workKey = "anahtar-1"))

            assertTrue(first > 0)        // ilk kayıt eklendi
            assertEquals(-1L, second)    // ikincisi eklenmedi (IGNORE)
            assertEquals(1, dao.getAll().first().size)
        }
    }

    @Test
    fun insert_dozeTestiAlanlariSaklanir() {
        runBlocking {
            dao.insert(
                TaskLog(
                    method = "AlarmManager",
                    message = "Doze testi alarmı çaldı",
                    durationMs = 12,
                    deviceState = "Doze",
                    targetAt = 5000,
                    testMode = "Doze"
                )
            )

            val log = dao.getAll().first()[0]

            assertEquals(12L, log.durationMs)
            assertEquals("Doze", log.deviceState)
            assertEquals(5000L, log.targetAt)
            assertEquals("Doze", log.testMode)
        }
    }

    @Test
    fun deleteAll_tumKayitlarSilinir() {
        runBlocking {
            dao.insert(TaskLog(method = "WorkManager", message = "a"))
            dao.insert(TaskLog(method = "JobScheduler", message = "b"))

            dao.deleteAll()

            assertTrue(dao.getAll().first().isEmpty())
        }
    }
}
