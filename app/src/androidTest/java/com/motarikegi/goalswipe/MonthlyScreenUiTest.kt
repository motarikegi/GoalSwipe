package com.motarikegi.goalswipe

import androidx.activity.ComponentActivity
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.MilestoneManagerScreen
import com.motarikegi.goalswipe.ui.MonthlyScreen
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import org.junit.After
import org.junit.Assert.assertEquals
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
    private var roleId: Long = 0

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

        roleId = db.roleDao().upsert(RoleEntity(name = "Engineering"))
    }

    @After
    fun tearDown() {
        composeRule.activityRule.scenario.close()
        runBlocking { vm.viewModelScope.coroutineContext[Job]?.cancelAndJoin() }
        db.close()
    }

    @Test
    fun add_milestone_via_manager_fab(): Unit = runBlocking {
        composeRule.setContent { MilestoneManagerScreen(viewModel = vm) }
        composeRule.onNodeWithText("＋マイルストーン").performClick()
        composeRule.waitUntil(2_000) {
            try { composeRule.onNodeWithText("マイルストーン追加", useUnmergedTree = true).assertExists(); true } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithText("タイトル").performTextInput("M1")
        composeRule.waitUntil(5_000) {
            try { composeRule.onNodeWithText("Engineering").assertExists(); true } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithText("追加", useUnmergedTree = true).performClick()

        // Verify in DB
        val planId = db.monthlyPlanDao().getByMonth(monthStart())!!.id
        val list = withTimeout(5_000) {
            db.monthlyMilestoneDao().observeForPlan(planId).first { rows -> rows.any { it.title == "M1" } }
        }
        val milestone = list.single { it.title == "M1" }
        assertEquals(roleId, milestone.roleId)
        val goal = db.goalDao().getById(requireNotNull(milestone.goalId))!!
        assertEquals("M1", goal.title)
        composeRule.onNodeWithText("M1").assertExists()
    }

    @Test
    fun monthly_plan_displays_task_linked_to_milestone(): Unit = runBlocking {
        val planId = repo.ensureMonthlyPlan(monthStart())
        val milestoneId = repo.upsertMilestone(planId, "M1", null, null, null, roleId)
        val milestone = db.monthlyMilestoneDao().observeForPlan(planId).first().single { it.id == milestoneId }
        db.taskDao().upsert(TaskEntity(goalId = requireNotNull(milestone.goalId), title = "Linked task"))
        composeRule.setContent { MonthlyScreen(viewModel = vm) }
        var lastFailure: AssertionError? = null
        try {
        composeRule.waitUntil(5_000) {
            try {
                composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Linked task"))
                composeRule.onNodeWithText("Linked task").assertExists()
                true
            } catch (error: AssertionError) { lastFailure = error; false }
        }
        } catch (error: androidx.compose.ui.test.ComposeTimeoutException) {
            throw AssertionError(composeRule.onRoot().printToString(), lastFailure ?: error)
        }
        composeRule.onNodeWithText("M1 (1件)", substring = true).assertExists()
    }
}
