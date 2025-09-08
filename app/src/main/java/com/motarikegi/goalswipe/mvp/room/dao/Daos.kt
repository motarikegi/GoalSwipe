package com.motarikegi.goalswipe.mvp.room.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.motarikegi.goalswipe.mvp.room.entity.*

@Dao interface ValueDao { @Query("SELECT * FROM core_values_mvp ORDER BY order_index ASC, id ASC") fun observe(): Flow<List<Value>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: Value): Long; @Delete suspend fun delete(e: Value) }
@Dao interface MissionDao { @Query("SELECT * FROM missions WHERE value_id=:valueId ORDER BY id DESC") fun observeForValue(valueId: Long): Flow<List<Mission>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: Mission): Long; @Delete suspend fun delete(e: Mission) }
@Dao interface GoalDao { @Query("SELECT * FROM goals_mvp WHERE mission_id=:missionId ORDER BY target_date ASC, id DESC") fun observeForMission(missionId: Long): Flow<List<Goal>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: Goal): Long; @Delete suspend fun delete(e: Goal) }
@Dao interface MonthlyPlanDao { @Query("SELECT * FROM monthly_plans_mvp WHERE month_start=:monthStart") fun observe(monthStart: Long): Flow<List<MonthlyPlan>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: MonthlyPlan): Long }
@Dao interface WeeklyGuidelineDao { @Query("SELECT * FROM weekly_guidelines_mvp WHERE week_start=:weekStart LIMIT 1") fun observe(weekStart: Long): Flow<WeeklyGuideline?>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: WeeklyGuideline): Long }
@Dao interface WeeklyThemeDao { @Query("SELECT * FROM weekly_themes_mvp WHERE guideline_id=:g ORDER BY priority ASC, id ASC") fun observe(g: Long): Flow<List<WeeklyTheme>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: WeeklyTheme): Long; @Delete suspend fun delete(e: WeeklyTheme) }
@Dao interface CompassDao { @Query("SELECT * FROM compass_items_mvp WHERE week_start=:w ORDER BY role_id ASC, priority ASC") fun observe(w: Long): Flow<List<CompassItem>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: CompassItem): Long; @Delete suspend fun delete(e: CompassItem) }
@Dao interface RoleDao { @Query("SELECT * FROM roles_mvp WHERE archived=0 ORDER BY order_index ASC, id ASC") fun observeActive(): Flow<List<Role>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: Role): Long }
@Dao interface TaskDao { @Query("SELECT * FROM tasks_mvp WHERE status='open' ORDER BY abc ASC, id DESC") fun observeOpen(): Flow<List<Task>>; @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: Task): Long; @Query("UPDATE tasks_mvp SET abc=:abc WHERE id=:id") suspend fun setAbc(id: Long, abc: String) }
@Dao interface LogDao { @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(e: Log): Long }
