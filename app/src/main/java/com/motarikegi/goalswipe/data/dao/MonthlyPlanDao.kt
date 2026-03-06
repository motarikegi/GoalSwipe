package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.MonthlyPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyPlanDao {
    @Query("SELECT * FROM monthly_plans WHERE month_start = :monthStart LIMIT 1")
    suspend fun getByMonth(monthStart: Long): MonthlyPlanEntity?

    @Upsert
    suspend fun upsertRow(entity: MonthlyPlanEntity): Long

    @Transaction
    suspend fun upsert(entity: MonthlyPlanEntity): Long {
        val existingId = if (entity.id == 0L) getByMonth(entity.monthStart)?.id else null
        val resolved = existingId?.let { entity.copy(id = it) } ?: entity
        val insertedId = upsertRow(resolved)
        return if (insertedId == -1L) resolved.id else insertedId
    }

    @Delete
    suspend fun delete(entity: MonthlyPlanEntity)

    @Query("SELECT * FROM monthly_plans WHERE month_start = :monthStart LIMIT 1")
    fun observeByMonth(monthStart: Long): Flow<MonthlyPlanEntity?>
}
