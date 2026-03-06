package com.motarikegi.goalswipe

import androidx.activity.ComponentActivity
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.pref.UserPrefs
import com.motarikegi.goalswipe.ui.WeeklyBoardScreen
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeeklyGoalUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private lateinit var vm: TaskViewModel
    private var roleId: Long = 0
    private var milestoneGoalId: Long = 0

    @Before
    fun setup() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = androidx.room.Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db)
        vm = TaskViewModel(repo)

        roleId = db.roleDao().upsert(com.motarikegi.goalswipe.data.entity.RoleEntity(name = "Engineering"))
        val month = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val planId = repo.ensureMonthlyPlan(month)
        val milestoneId = repo.upsertMilestone(planId, "Backend milestone", null, null, null, roleId)
        milestoneGoalId = requireNotNull(db.monthlyMilestoneDao().observeForPlan(planId).first()
            .single { it.id == milestoneId }.goalId)

        composeRule.setContent { WeeklyBoardScreen(viewModel = vm) }
    }

    @After
    fun tearDown() {
        composeRule.activityRule.scenario.close()
        runBlocking { vm.viewModelScope.coroutineContext[Job]?.cancelAndJoin() }
        db.close()
    }

    @Test
    fun add_weekly_goal_from_milestone_and_set_compass_priority() = runBlocking {
        composeRule.waitUntil(5_000) {
            try {
                composeRule.onNodeWithText("Engineering", useUnmergedTree = true).assertExists()
                true
            } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithText("追加").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            try {
                composeRule.onNodeWithText("Backend milestone").assertExists()
                true
            } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithText("目標タイトル").performTextInput("Stabilize backend")
        composeRule.onNodeWithText("Backend milestone").performClick()
        composeRule.onNodeWithText("保存").performClick()

        val week = weekStart()
        val weeklyGoal = withTimeout(5_000) {
            db.weeklyGoalDao().observeByWeek(week).first { rows -> rows.any { it.title == "Stabilize backend" } }
        }.single { it.title == "Stabilize backend" }
        assertEquals(roleId, weeklyGoal.roleId)
        assertEquals(milestoneGoalId, weeklyGoal.goalId)
        composeRule.waitUntil(5_000) {
            try {
                composeRule.onNodeWithText("最優先に設定").assertExists()
                true
            } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithText("最優先に設定").performScrollTo().performClick()
        val compass = withTimeout(5_000) {
            repo.observeCompass(week).first { rows -> rows.any { it.sourceWeeklyGoalId == weeklyGoal.id } }
        }.single { it.sourceWeeklyGoalId == weeklyGoal.id }
        assertEquals("Stabilize backend", compass.goal)
        assertEquals(roleId, compass.roleId)
    }

    private fun weekStart(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val dow = cal.get(java.util.Calendar.DAY_OF_WEEK)
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val offset = if (UserPrefs.isWeekStartSunday(context)) {
            (dow - java.util.Calendar.SUNDAY + 7) % 7
        } else {
            if (dow == java.util.Calendar.SUNDAY) 6 else dow - java.util.Calendar.MONDAY
        }
        cal.add(java.util.Calendar.DAY_OF_MONTH, -offset)
        return cal.timeInMillis
    }
}
