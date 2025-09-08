package com.motarikegi.goalswipe

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.DailyScreen
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyScreenUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private lateinit var vm: TaskViewModel
    private var goalId: Long = 0

    @Before
    fun setup() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = androidx.room.Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db)
        vm = TaskViewModel(repo)
        goalId = db.goalDao().upsert(GoalEntity(title = "G"))
        composeRule.setContent { DailyScreen(viewModel = vm) }
    }

    @After
    fun tearDown() {
        // Composeの再コンポーズ中にFlowがDBへアクセスする競合を避けるため、明示Closeは行わない
    }

    @Test
    fun swipe_complete_marks_task_done() = runBlocking {
        val id = db.taskDao().upsert(TaskEntity(goalId = goalId, title = "SwipeMe"))
        // UI should show the task (wait for emission)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("SwipeMe", substring = false), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("SwipeMe", useUnmergedTree = true).assertExists()
        // swipe left to mark complete
        composeRule.onNodeWithText("SwipeMe", useUnmergedTree = true).performTouchInput { swipeLeft() }
        // Verify in DB
        val t = db.taskDao().getById(id)!!
        assertTrue(t.isCompleted)
    }

    @Test
    fun abc_chip_display_only() = runBlocking {
        val id = db.taskDao().upsert(TaskEntity(goalId = goalId, title = "Prioritize", abc = "C"))
        // Ensure task appears
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("Prioritize", substring = false), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        // ABC indicator shows current value only
        composeRule.onNodeWithText("C", useUnmergedTree = true).assertExists()
        // DB value remains unchanged
        val t = db.taskDao().getById(id)!!
        assertTrue(t.abc == "C")
    }

    @Test
    @org.junit.Ignore("Daily screen no longer exposes add UI; covered in WeeklyAddFromThemeUiTest")
    fun weekly_compass_add_goal() = runBlocking {
        val roleId = db.roleDao().upsert(RoleEntity(name = "Parent"))
        // Panel should show "追加"
        // wait for panel to render
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("追加", substring = false), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("追加", useUnmergedTree = true).performClick()
        // ダイアログが開いていることを確認
        composeRule.onNodeWithText("保存", useUnmergedTree = true).assertExists()
        // UIとDBの連携確認: 直接VM経由で保存→UIが"編集"に変わることを確認
        val week = weekStartLikeUi()
        vm.upsertCompassItem(week, roleId, "Quality time", themeTag = null, priority = 1)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(hasText("編集", substring = false), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun weekStartLikeUi(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val dow = cal.get(java.util.Calendar.DAY_OF_WEEK)
        val offset = if (dow == java.util.Calendar.SUNDAY) 6 else dow - java.util.Calendar.MONDAY
        cal.add(java.util.Calendar.DAY_OF_MONTH, -offset)
        return cal.timeInMillis
    }
}
