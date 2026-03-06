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

    @Upsert
    suspend fun upsertGuidelineRow(entity: WeeklyGuidelineEntity): Long

    @Transaction
    suspend fun upsertGuideline(entity: WeeklyGuidelineEntity): Long {
        val existingId = if (entity.id == 0L) getGuideline(entity.weekStart)?.id else null
        val resolved = existingId?.let { entity.copy(id = it) } ?: entity
        val insertedId = upsertGuidelineRow(resolved)
        return if (insertedId == -1L) resolved.id else insertedId
    }

    @Query("SELECT * FROM weekly_themes WHERE guideline_id = :guidelineId ORDER BY priority ASC, updated_at DESC, id DESC")
    fun observeThemes(guidelineId: Long): Flow<List<WeeklyThemeEntity>>

    @Query("SELECT * FROM weekly_themes WHERE guideline_id = :guidelineId ORDER BY priority ASC, updated_at DESC, id DESC")
    suspend fun listThemes(guidelineId: Long): List<WeeklyThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTheme(entity: WeeklyThemeEntity): Long

    @Query("DELETE FROM weekly_themes WHERE guideline_id = :guidelineId")
    suspend fun deleteThemesByGuidelineId(guidelineId: Long): Int

    @Delete
    suspend fun deleteTheme(entity: WeeklyThemeEntity)
}
