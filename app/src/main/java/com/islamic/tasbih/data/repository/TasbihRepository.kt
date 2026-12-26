package com.islamic.tasbih.data.repository

import com.islamic.tasbih.data.local.TasbihDao
import com.islamic.tasbih.data.local.entity.TasbihStateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TasbihRepository @Inject constructor(
    private val tasbihDao: TasbihDao
) {
    private val mutex = Mutex()
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun observeState(): Flow<TasbihStateEntity> = tasbihDao.observeState().map { entity ->
        val todayKey = LocalDate.now().format(dateFormatter)
        val base = entity ?: TasbihStateEntity(todayDateKey = todayKey)
        if (base.todayDateKey == todayKey) {
            base
        } else {
            base.copy(todayTotal = 0, todayDateKey = todayKey)
        }
    }

    suspend fun incrementMainCounter() {
        mutex.withLock {
            val todayKey = LocalDate.now().format(dateFormatter)
            val current = tasbihDao.getState() ?: TasbihStateEntity(todayDateKey = todayKey)
            val currentTodayTotal = if (current.todayDateKey == todayKey) current.todayTotal else 0
            tasbihDao.upsert(
                current.copy(
                    id = 1,
                    currentCount = current.currentCount + 1,
                    todayTotal = currentTodayTotal + 1,
                    todayDateKey = todayKey,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun recordTodayTotalOnly() {
        mutex.withLock {
            val todayKey = LocalDate.now().format(dateFormatter)
            val current = tasbihDao.getState() ?: TasbihStateEntity(todayDateKey = todayKey)
            val currentTodayTotal = if (current.todayDateKey == todayKey) current.todayTotal else 0
            tasbihDao.upsert(
                current.copy(
                    id = 1,
                    todayTotal = currentTodayTotal + 1,
                    todayDateKey = todayKey,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun resetMainCounter() {
        mutex.withLock {
            val todayKey = LocalDate.now().format(dateFormatter)
            val current = tasbihDao.getState() ?: TasbihStateEntity(todayDateKey = todayKey)
            tasbihDao.upsert(
                current.copy(
                    id = 1,
                    currentCount = 0,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateDailyGoal(goal: Int) {
        val safeGoal = goal.coerceIn(1, 999)
        mutex.withLock {
            val todayKey = LocalDate.now().format(dateFormatter)
            val current = tasbihDao.getState() ?: TasbihStateEntity(todayDateKey = todayKey)
            tasbihDao.upsert(
                current.copy(
                    id = 1,
                    dailyGoal = safeGoal,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}

