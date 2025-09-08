package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.MonthlyPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyPlanDao {
    @Query("SELECT * FROM monthly_plans WHERE month_start = :monthStart LIMIT 1")
    suspend fun getByMonth(monthStart: Long): MonthlyPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonthlyPlanEntity): Long

    @Delete
    suspend fun delete(entity: MonthlyPlanEntity)

    @Query("SELECT * FROM monthly_plans WHERE month_start = :monthStart LIMIT 1")
    fun observeByMonth(monthStart: Long): Flow<MonthlyPlanEntity?>
}

