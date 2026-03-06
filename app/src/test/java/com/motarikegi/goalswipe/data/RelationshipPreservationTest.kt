package com.motarikegi.goalswipe.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.MissionEntity
import com.motarikegi.goalswipe.data.entity.MonthlyPlanEntity
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalTaskXrefEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RelationshipPreservationTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private var goalId = 0L
    private var taskId = 0L
    private var roleId = 0L
    private var weeklyGoalId = 0L

    @Before
    fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        repo = TaskRepository(db)
        goalId = db.goalDao().upsert(GoalEntity(title = "Goal"))
        taskId = db.taskDao().upsert(TaskEntity(goalId = goalId, title = "Task"))
        roleId = db.roleDao().upsert(RoleEntity(name = "Role"))
        weeklyGoalId = db.weeklyGoalDao().upsert(
            WeeklyGoalEntity(weekStart = 100L, roleId = roleId, title = "Weekly"),
        )
        repo.setWeeklyGoalTasks(weeklyGoalId, listOf(taskId))
    }

    @After
    fun teardown() = db.close()

    @Test
    fun editingGoalPreservesTasksAndReturnsExistingId() = runBlocking {
        val goal = requireNotNull(db.goalDao().getById(goalId))
        assertEquals(goalId, db.goalDao().upsert(goal.copy(title = "Edited")))
        assertEquals("Edited", db.goalDao().getById(goalId)?.title)
        assertEquals(goalId, db.taskDao().getById(taskId)?.goalId)
        assertLinks(weeklyGoalId)
    }

    @Test
    fun editingTaskPreservesWeeklyLinkAndReturnsExistingId() = runBlocking {
        val task = requireNotNull(db.taskDao().getById(taskId))
        assertEquals(taskId, db.taskDao().upsert(task.copy(title = "Edited")))
        assertEquals("Edited", db.taskDao().getById(taskId)?.title)
        assertLinks(weeklyGoalId)
    }

    @Test
    fun editingWeeklyGoalPreservesTaskLinkAndReturnsExistingId() = runBlocking {
        val weekly = db.weeklyGoalDao().observeByWeek(100L).first().single()
        assertEquals(weeklyGoalId, db.weeklyGoalDao().upsert(weekly.copy(title = "Edited")))
        assertEquals("Edited", db.weeklyGoalDao().observeByWeek(100L).first().single().title)
        assertLinks(weeklyGoalId)
    }

    @Test
    fun editingRolePreservesWeeklyGoal() = runBlocking {
        val role = db.roleDao().getActiveOnce().single()
        assertEquals(roleId, db.roleDao().upsert(role.copy(name = "Edited")))
        assertEquals("Edited", db.roleDao().getActiveOnce().single().name)
        assertEquals(weeklyGoalId, db.weeklyGoalDao().observeByWeek(100L).first().single().id)
        assertLinks(weeklyGoalId)
    }

    @Test
    fun editingMissionPreservesGoalRelationship() = runBlocking {
        val valueId = db.valueDao().upsert(ValueEntity(name = "Value"))
        val missionId = db.missionDao().upsert(MissionEntity(valueId = valueId, title = "Mission"))
        val goal = requireNotNull(db.goalDao().getById(goalId))
        db.goalDao().update(goal.copy(missionId = missionId))
        val mission = requireNotNull(db.missionDao().getById(missionId))
        assertEquals(missionId, db.missionDao().upsert(mission.copy(title = "Edited")))
        assertEquals("Edited", db.missionDao().getById(missionId)?.title)
        assertEquals(missionId, db.goalDao().getById(goalId)?.missionId)
    }

    @Test
    fun assigningTaskInAnotherWeekPreservesPreviousWeekAndReassignsWithinSameWeek() = runBlocking {
        val nextWeekId = db.weeklyGoalDao().upsert(
            WeeklyGoalEntity(weekStart = 200L, roleId = roleId, title = "Next week"),
        )
        repo.setWeeklyGoalTasks(nextWeekId, listOf(taskId, taskId))
        assertLinks(weeklyGoalId, nextWeekId)
        val replacementId = db.weeklyGoalDao().upsert(
            WeeklyGoalEntity(weekStart = 200L, roleId = roleId, title = "Replacement"),
        )
        repo.setWeeklyGoalTasks(replacementId, listOf(taskId))
        assertLinks(weeklyGoalId, replacementId)
        repo.setWeeklyGoalTasks(replacementId, emptyList())
        assertLinks(weeklyGoalId)
    }

    @Test
    fun savingValueByIdOrNamePreservesMission() = runBlocking {
        val value = ValueEntity(name = "Value")
        val valueId = db.valueDao().upsert(value)
        val missionId = db.missionDao().upsert(MissionEntity(valueId = valueId, title = "Mission"))
        assertEquals(valueId, db.valueDao().upsert(value.copy(id = valueId, principle = "First")))
        assertEquals(valueId, db.valueDao().upsert(value.copy(principle = "Second")))
        assertEquals("Second", db.valueDao().findByName("Value")?.principle)
        assertEquals(valueId, db.missionDao().getById(missionId)?.valueId)
    }

    @Test
    fun savingMonthlyPlanByIdOrMonthPreservesMilestones() = runBlocking {
        val plan = MonthlyPlanEntity(monthStart = 100L, focusText = null, notes = null)
        val planId = db.monthlyPlanDao().upsert(plan)
        val milestoneId = db.monthlyMilestoneDao().upsert(
            MonthlyMilestoneEntity(
                monthlyPlanId = planId, goalId = goalId, roleId = roleId,
                startDate = null, title = "Milestone", dueDate = null,
            ),
        )
        assertEquals(planId, db.monthlyPlanDao().upsert(plan.copy(id = planId, notes = "First")))
        assertEquals(planId, db.monthlyPlanDao().upsert(plan.copy(notes = "Second")))
        assertEquals("Second", db.monthlyPlanDao().getByMonth(100L)?.notes)
        assertEquals(milestoneId, db.monthlyMilestoneDao().observeForPlan(planId).first().single().id)
    }

    @Test
    fun savingGuidelineByIdOrWeekPreservesThemes() = runBlocking {
        val guideline = WeeklyGuidelineEntity(weekStart = 100L)
        val guidelineId = db.weeklyGuidelineDao().upsertGuideline(guideline)
        val themeId = db.weeklyGuidelineDao().upsertTheme(
            WeeklyThemeEntity(guidelineId = guidelineId, title = "Theme"),
        )
        assertEquals(guidelineId, db.weeklyGuidelineDao().upsertGuideline(guideline.copy(id = guidelineId)))
        assertEquals(guidelineId, db.weeklyGuidelineDao().upsertGuideline(guideline.copy(updatedAt = 123L)))
        assertEquals(123L, db.weeklyGuidelineDao().getGuideline(100L)?.updatedAt)
        assertEquals(themeId, db.weeklyGuidelineDao().listThemes(guidelineId).single().id)
    }

    private suspend fun assertLinks(vararg weeklyIds: Long) {
        assertEquals(
            weeklyIds.map { WeeklyGoalTaskXrefEntity(it, taskId) }.toSet(),
            db.weeklyGoalTaskXrefDao().observeAll().first().toSet(),
        )
    }
}
