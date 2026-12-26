package com.islamic.tasbih.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.islamic.tasbih.data.local.entity.TasbihStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TasbihDao {
    @Query("SELECT * FROM tasbih_state WHERE id = 1 LIMIT 1")
    fun observeState(): Flow<TasbihStateEntity?>

    @Query("SELECT * FROM tasbih_state WHERE id = 1 LIMIT 1")
    suspend fun getState(): TasbihStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: TasbihStateEntity)
}

