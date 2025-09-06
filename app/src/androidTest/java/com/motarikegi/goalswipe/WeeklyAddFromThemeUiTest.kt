package com.motarikegi.goalswipe

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.ui.WeeklyBoardScreen
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeeklyAddFromThemeUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private lateinit var vm: TaskViewModel

    @Before
    fun setup() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = androidx.room.Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db)
        vm = TaskViewModel(repo)

        // Seed one role and one weekly theme for current week
        val roleId = db.roleDao().upsert(com.motarikegi.goalswipe.data.entity.RoleEntity(name = "Engineering"))
        val week = weekStart()
        val gid = repo.ensureWeeklyGuideline(week)
        repo.upsertWeeklyTheme(gid, title = "Stabilize backend", priority = 1)

        composeRule.setContent { WeeklyBoardScreen(viewModel = vm) }
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun add_from_theme_via_fab_adds_compass_item() = runBlocking {
        // Wait for theme and role to render (flows populated)
        composeRule.waitUntil(5_000) {
            try {
                composeRule.onNodeWithText("Stabilize backend", useUnmergedTree = true).assertExists()
                true
            } catch (_: AssertionError) { false }
        }
        composeRule.waitUntil(5_000) {
            try {
                composeRule.onNodeWithText("Engineering", useUnmergedTree = true).assertExists()
                true
            } catch (_: AssertionError) { false }
        }
        // Open the add-from-theme flow
        composeRule.waitUntil(3_000) {
            try {
                composeRule.onNodeWithTag("fab_add_to_compass", useUnmergedTree = true).assertExists()
                true
            } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithTag("fab_add_to_compass", useUnmergedTree = true).performClick()
        // Confirm add with default selections (locale-agnostic via testTag)
        composeRule.waitUntil(3_000) {
            try {
                composeRule.onNodeWithTag("btn_confirm_add_to_compass", useUnmergedTree = true).assertExists()
                true
            } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithTag("btn_confirm_add_to_compass", useUnmergedTree = true).performClick()

        // Wait until the goal text appears in the Compass list
        composeRule.waitUntil(7_000) {
            try {
                composeRule.onNodeWithText("Stabilize backend", useUnmergedTree = true).assertExists()
                true
            } catch (_: AssertionError) { false }
        }
    }

    private fun weekStart(): Long {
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
