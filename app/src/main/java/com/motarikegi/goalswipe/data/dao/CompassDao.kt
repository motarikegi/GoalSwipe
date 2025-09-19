package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CompassDao {
    @Query("SELECT * FROM compass_items WHERE week_start = :weekStart ORDER BY role_id ASC, priority ASC")
    fun observeByWeek(weekStart: Long): Flow<List<CompassItemEntity>>

    @Query("SELECT * FROM compass_items WHERE week_start = :weekStart ORDER BY priority ASC, id ASC")
    suspend fun listByWeek(weekStart: Long): List<CompassItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CompassItemEntity): Long

    @Delete
    suspend fun delete(item: CompassItemEntity)
}