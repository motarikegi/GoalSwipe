package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.ValueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ValueDao {
    @Query("SELECT * FROM core_values ORDER BY order_index ASC, id ASC")
    fun observeAll(): Flow<List<ValueEntity>>

    @Upsert
    suspend fun upsertRow(value: ValueEntity): Long

    @Transaction
    suspend fun upsert(value: ValueEntity): Long {
        val existingId = if (value.id == 0L) findByName(value.name)?.id else null
        val resolved = existingId?.let { value.copy(id = it) } ?: value
        val insertedId = upsertRow(resolved)
        return if (insertedId == -1L) resolved.id else insertedId
    }

    @Delete
    suspend fun delete(value: ValueEntity)

    @Query("SELECT COUNT(*) FROM core_values")
    suspend fun count(): Int

    @Query("SELECT * FROM core_values WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): ValueEntity?
}
