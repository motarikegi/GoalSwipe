package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.ValueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ValueDao {
    @Query("SELECT * FROM core_values ORDER BY order_index ASC, id ASC")
    fun observeAll(): Flow<List<ValueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: ValueEntity): Long

    @Delete
    suspend fun delete(value: ValueEntity)

    @Query("SELECT COUNT(*) FROM core_values")
    suspend fun count(): Int

    @Query("SELECT * FROM core_values WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): ValueEntity?
}
