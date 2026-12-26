package com.islamic.tasbih.data.repository

import com.islamic.tasbih.data.local.DhikrReminderDao
import com.islamic.tasbih.data.local.entity.DhikrReminder
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DhikrReminderRepository @Inject constructor(
    private val dao: DhikrReminderDao
) {
    fun observeAll(): Flow<List<DhikrReminder>> = dao.observeAll()

    suspend fun getAllOnce(): List<DhikrReminder> = dao.getAllOnce()

    suspend fun getEnabledOnce(): List<DhikrReminder> = dao.getEnabledOnce()

    suspend fun getById(id: Long): DhikrReminder? = dao.getById(id)

    suspend fun insert(reminder: DhikrReminder): Long = dao.insert(reminder)

    suspend fun update(reminder: DhikrReminder) = dao.update(reminder)

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun deleteById(id: Long) = dao.deleteById(id)
}
