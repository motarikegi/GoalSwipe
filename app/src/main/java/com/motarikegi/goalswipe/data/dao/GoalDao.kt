package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.GoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE archived = 0 ORDER BY priority DESC, created_at DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE archived = 1 ORDER BY created_at DESC")
    fun observeArchived(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getById(id: Long): GoalEntity?

    @Query("UPDATE goals SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean): Int

    // Preserve foreign-key children when editing an existing row.
    @Upsert
    suspend fun upsertRow(goal: GoalEntity): Long

    suspend fun upsert(goal: GoalEntity): Long {
        val insertedId = upsertRow(goal)
        return if (insertedId == -1L) goal.id else insertedId
    }

    @Update
    suspend fun update(goal: GoalEntity)

    @Delete
    suspend fun delete(goal: GoalEntity)
}
