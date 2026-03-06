package com.motarikegi.goalswipe.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.core.view.drawToBitmap
import androidx.room.Room
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.theme.GoalSwipeTheme
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MonthlyScreenScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repository: TaskRepository
    private lateinit var viewModel: TaskViewModel

    @Before
    fun setUp() = runBlocking {
        val context = composeRule.activity
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TaskRepository(db)
        viewModel = TaskViewModel(repository)

        val monthStart = monthStartMillis()
        val planId = repository.ensureMonthlyPlan(monthStart)
        val goalA = repository.upsertGoal(
            GoalEntity(
                title = "新規市場調査",
                targetDate = monthStart + DAY_MILLIS * 10,
            )
        )
        val goalB = repository.upsertGoal(
            GoalEntity(
                title = "ローンチ準備",
                targetDate = monthStart + DAY_MILLIS * 20,
            )
        )

        repository.upsertMilestone(
            planId = planId,
            title = "調査完了",
            startDate = monthStart + DAY_MILLIS * 2,
            dueDate = monthStart + DAY_MILLIS * 10,
            goalId = goalA,
            roleId = null,
        )
        repository.upsertMilestone(
            planId = planId,
            title = "β公開",
            startDate = monthStart + DAY_MILLIS * 14,
            dueDate = monthStart + DAY_MILLIS * 20,
            goalId = goalB,
            roleId = null,
        )

        repository.upsertTask(
            TaskEntity(
                goalId = goalA,
                title = "ユーザーインタビュー",
                start = monthStart + DAY_MILLIS,
                dueDate = monthStart + DAY_MILLIS * 4,
                importance = 2,
            )
        )
        repository.upsertTask(
            TaskEntity(
                goalId = goalB,
                title = "PRD確定",
                start = monthStart + DAY_MILLIS * 12,
                dueDate = monthStart + DAY_MILLIS * 18,
                importance = 2,
            )
        )

        composeRule.setContent {
            GoalSwipeTheme(darkTheme = false, dynamicColor = false) {
                Surface(color = Color.White) {
                    MonthlyScreen(viewModel = viewModel)
                }
            }
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun captureMonthlyScreenGanttPng_onJvm() {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("マイルストーン別タスク", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("調査完了", substring = true, useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
        }

        val contentView = composeRule.activity.findViewById<View>(android.R.id.content)
        val rendered = contentView.drawToBitmap(Bitmap.Config.ARGB_8888)
        val bitmap = Bitmap.createBitmap(rendered.width, rendered.height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawColor(AndroidColor.WHITE)
            drawBitmap(rendered, 0f, 0f, null)
        }

        val outputFile = resolveOutputFile("monthly-screen.png")
        outputFile.parentFile?.mkdirs()

        FileOutputStream(outputFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }

        assertTrue("スクリーンショットが生成されていません: ${outputFile.absolutePath}", outputFile.exists())
        assertTrue("スクリーンショットのサイズが0です", outputFile.length() > 0)
    }

    private fun resolveOutputFile(fileName: String): File {
        val outputDir = System.getProperty(SCREENSHOT_OUTPUT_DIR_PROPERTY)
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?: File("app/build/reports/screenshots")
        return File(outputDir, fileName)
    }

    private fun monthStartMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    companion object {
        private const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L
        private const val SCREENSHOT_OUTPUT_DIR_PROPERTY = "goalswipe.screenshot.outputDir"
    }
}

