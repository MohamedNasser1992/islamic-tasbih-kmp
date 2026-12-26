package com.islamic.tasbih.data.repository

import com.islamic.tasbih.data.local.BuiltInAdhkar
import com.islamic.tasbih.data.local.DhikrDao
import com.islamic.tasbih.data.local.entity.Dhikr
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DhikrRepository @Inject constructor(
    private val dhikrDao: DhikrDao
) {
    private val seedMutex = Mutex()
    @Volatile
    private var seededOnce = false

    fun observeAll(): Flow<List<Dhikr>> = dhikrDao.observeAll()

    fun observeById(id: Long): Flow<Dhikr?> = dhikrDao.observeById(id)

    suspend fun getById(id: Long): Dhikr? = dhikrDao.getById(id)

    suspend fun ensureBuiltInSeeded() {
        if (seededOnce) return
        seedMutex.withLock {
            if (seededOnce) return
            if (dhikrDao.count() == 0) {
                dhikrDao.insertAll(BuiltInAdhkar.defaults())
            }
            seededOnce = true
        }
    }

    suspend fun restoreMissingBuiltInDefaults() {
        seedMutex.withLock {
            if (dhikrDao.countBuiltIn() == 0) {
                dhikrDao.insertAll(BuiltInAdhkar.defaults())
            }
        }
    }

    suspend fun addDhikr(text: String, targetCount: Int, category: String): Long {
        val cleanText = text.trim()
        val safeTarget = targetCount.coerceIn(1, 9999)
        return dhikrDao.insert(
            Dhikr(
                text = cleanText,
                targetCount = safeTarget,
                currentCount = 0,
                category = category,
                isBuiltIn = false,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun restoreDeletedDhikr(dhikr: Dhikr): Long {
        return dhikrDao.insert(dhikr)
    }

    suspend fun updateDhikr(dhikr: Dhikr) {
        dhikrDao.update(
            dhikr.copy(
                text = dhikr.text.trim(),
                targetCount = dhikr.targetCount.coerceIn(1, 9999)
            )
        )
    }

    suspend fun deleteById(id: Long) {
        dhikrDao.deleteById(id)
    }

    suspend fun incrementCount(id: Long) {
        dhikrDao.incrementCount(id)
    }

    suspend fun resetCount(id: Long) {
        dhikrDao.resetCount(id)
    }
}

