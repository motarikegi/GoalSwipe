package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.RoleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoleDao {
    @Query("SELECT * FROM roles WHERE archived = 0 ORDER BY order_index ASC, id ASC")
    fun observeActive(): Flow<List<RoleEntity>>

    @Query("SELECT * FROM roles WHERE archived = 0 ORDER BY order_index ASC, id ASC")
    suspend fun getActiveOnce(): List<RoleEntity>

    // Preserve foreign-key children when editing an existing row.
    @Upsert
    suspend fun upsertRow(role: RoleEntity): Long

    suspend fun upsert(role: RoleEntity): Long {
        val insertedId = upsertRow(role)
        return if (insertedId == -1L) role.id else insertedId
    }

    @Delete
    suspend fun delete(role: RoleEntity)

    @Query("SELECT * FROM roles WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): RoleEntity?

    @Query("UPDATE roles SET order_index = :orderIndex, updated_at = :now WHERE id = :id")
    suspend fun updateOrder(id: Long, orderIndex: Int, now: Long): Int

    @Query("UPDATE roles SET archived = :archived, updated_at = :now WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean, now: Long): Int
}
