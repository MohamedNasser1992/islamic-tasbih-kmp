package com.islamic.tasbih.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.islamic.tasbih.data.local.entity.Dhikr
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrDao {
    @Query("SELECT * FROM adhkar ORDER BY isBuiltIn ASC, createdAt DESC")
    fun observeAll(): Flow<List<Dhikr>>

    @Query("SELECT * FROM adhkar WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<Dhikr?>

    @Query("SELECT * FROM adhkar WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Dhikr?

    @Query("SELECT COUNT(*) FROM adhkar")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM adhkar WHERE isBuiltIn = 1")
    suspend fun countBuiltIn(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dhikr: Dhikr): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Dhikr>)

    @Update
    suspend fun update(dhikr: Dhikr)

    @Query("DELETE FROM adhkar WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE adhkar SET currentCount = currentCount + 1 WHERE id = :id")
    suspend fun incrementCount(id: Long)

    @Query("UPDATE adhkar SET currentCount = 0 WHERE id = :id")
    suspend fun resetCount(id: Long)
}

