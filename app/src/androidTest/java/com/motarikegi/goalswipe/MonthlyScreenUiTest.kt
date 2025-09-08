package com.motarikegi.goalswipe

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.dao.MonthlyPlanDao
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.ui.MonthlyScreen
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class MonthlyScreenUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private lateinit var vm: TaskViewModel

    private fun monthStart(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Before
    fun setup() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = androidx.room.Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db)
        vm = TaskViewModel(repo)

        // Seed a goal with targetDate in current month to trigger unallocated alert
        val ms = monthStart()
        val target = Calendar.getInstance().apply { timeInMillis = ms; add(Calendar.DAY_OF_MONTH, 3) }.timeInMillis
        db.goalDao().upsert(GoalEntity(title = "Goal in month", targetDate = target))

        composeRule.setContent { MonthlyScreen(viewModel = vm) }
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun add_milestone_via_fab() = runBlocking {
        // Wait for screen
        composeRule.waitUntil(3_000) {
            try { composeRule.onNodeWithText("Master Task List", useUnmergedTree = true).assertExists(); true } catch (_: AssertionError) { false }
        }
        // Open dialog via FAB (text "+")
        composeRule.onNodeWithText("+", useUnmergedTree = true).performClick()
        composeRule.waitUntil(2_000) {
            try { composeRule.onNodeWithText("マイルストーン追加", useUnmergedTree = true).assertExists(); true } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithText("タイトル", useUnmergedTree = true).performTextInput("M1")
        composeRule.onNodeWithText("追加", useUnmergedTree = true).performClick()

        // Verify in DB
        val planId = db.monthlyPlanDao().getByMonth(monthStart())!!.id
        val list = kotlinx.coroutines.runBlocking { db.monthlyMilestoneDao().observeForPlan(planId).first() }
        assertTrue(list.any { it.title == "M1" })
    }

    @Test
    fun alert_allocates_unallocated_goals() = runBlocking {
        // Wait for alert banner
        composeRule.waitUntil(5_000) {
            try { composeRule.onNodeWithText("未配分の目標が", useUnmergedTree = true).assertExists(); true } catch (_: AssertionError) { false }
        }
        // Click 配分
        composeRule.onNodeWithText("配分", useUnmergedTree = true).performClick()

        // Verify milestones created for the goal(s)
        val planId = db.monthlyPlanDao().getByMonth(monthStart())!!.id
        val list = kotlinx.coroutines.runBlocking { db.monthlyMilestoneDao().observeForPlan(planId).first() }
        assertTrue(list.any { it.title.startsWith("配分: ") })
    }
}
