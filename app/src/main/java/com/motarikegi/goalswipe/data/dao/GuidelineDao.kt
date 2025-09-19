package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyGuidelineDao {
    @Query("SELECT * FROM weekly_guidelines WHERE week_start = :weekStart LIMIT 1")
    fun observeGuideline(weekStart: Long): Flow<WeeklyGuidelineEntity?>

    @Query("SELECT * FROM weekly_guidelines WHERE week_start = :weekStart LIMIT 1")
    suspend fun getGuideline(weekStart: Long): WeeklyGuidelineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGuideline(entity: WeeklyGuidelineEntity): Long

    @Query("SELECT * FROM weekly_themes WHERE guideline_id = :guidelineId ORDER BY priority ASC, id ASC")
    fun observeThemes(guidelineId: Long): Flow<List<WeeklyThemeEntity>>

    @Query("SELECT * FROM weekly_themes WHERE guideline_id = :guidelineId ORDER BY priority ASC, id ASC")
    suspend fun listThemes(guidelineId: Long): List<WeeklyThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTheme(entity: WeeklyThemeEntity): Long

    @Delete
    suspend fun deleteTheme(entity: WeeklyThemeEntity)
}