package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.MissionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MissionDao {
    @Query("SELECT * FROM missions ORDER BY id DESC")
    fun observeAll(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions WHERE id = :id")
    suspend fun getById(id: Long): MissionEntity?

    @Query("SELECT * FROM missions WHERE value_id = :valueId ORDER BY id DESC")
    fun observeForValue(valueId: Long): Flow<List<MissionEntity>>

    // Preserve foreign-key children when editing an existing row.
    @Upsert
    suspend fun upsertRow(entity: MissionEntity): Long

    suspend fun upsert(entity: MissionEntity): Long {
        val insertedId = upsertRow(entity)
        return if (insertedId == -1L) entity.id else insertedId
    }

    @Delete
    suspend fun delete(entity: MissionEntity)
}
