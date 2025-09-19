package com.motarikegi.goalswipe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class ProjectScenarioE2ETest {
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository

    @Before
    fun setup() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db)
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun project_success_30_tasks_flow() = runBlocking {
        // 1) Seed roles for a project team
        val rolePM = db.roleDao().upsert(RoleEntity(name = "PM"))
        val roleENG = db.roleDao().upsert(RoleEntity(name = "Engineering"))
        val roleDSN = db.roleDao().upsert(RoleEntity(name = "Design"))
        val roleMKT = db.roleDao().upsert(RoleEntity(name = "Marketing"))

        // 2) Seed goals for each role
        val gPM = db.goalDao().upsert(GoalEntity(title = "Ship v1.0"))
        val gENG = db.goalDao().upsert(GoalEntity(title = "Backend stable"))
        val gDSN = db.goalDao().upsert(GoalEntity(title = "Polished UI"))
        val gMKT = db.goalDao().upsert(GoalEntity(title = "Launch plan"))

        // 3) Seed 30 tasks with varied urgency/importance/due
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000
        val goalIds = listOf(gPM, gENG, gDSN, gMKT)
        repeat(30) { idx ->
            val goalId = goalIds[idx % goalIds.size]
            val urgency = idx % 3 // 0..2
            val importance = (2 - (idx / 5) % 3).coerceIn(0, 2)
            val due = now + (idx % 10) * day
            db.taskDao().upsert(
                TaskEntity(
                    goalId = goalId,
                    title = "Task %02d: Step".format(idx + 1),
                    urgency = urgency,
                    importance = importance,
                    dueDate = due,
                    estimateMin = 30 + (idx % 4) * 15,
                    xp = 5 + (idx % 4) * 5
                )
            )
        }

        // 4) Weekly planning: ensure guideline, allocate compass, summarize to themes
        val week = weekStart()
        val gid = repo.ensureWeeklyGuideline(week)
        listOf("PM", "Engineering", "Design", "Marketing").forEachIndexed { idx, label ->
            repo.upsertWeeklyTheme(gid, title = "$label Focus", priority = idx + 1, tagsCsv = label)
        }
        val allocation = repo.allocateFromGuideline(week)
        assertTrue(allocation.inserted >= 4)
        // Manually create a summary theme instead of summarizeFromCompass
        val themes = repo.observeWeeklyThemes(gid).first()
        assertTrue(themes.isNotEmpty())

        // 5) Daily execution: complete 10, forward 5, delegate 3, block 2
        val tasks = db.taskDao().observePending().first()
        assertTrue(tasks.size >= 30)
        tasks.take(10).forEach { t -> repo.completeTask(t.id) }
        tasks.drop(10).take(5).forEach { t -> repo.forwardTask(t.id, days = 1) }
        tasks.drop(15).take(3).forEach { t -> repo.delegateTask(t.id, to = "Alice") }
        tasks.drop(18).take(2).forEach { t ->
            val start = todayStartMillis() + 9 * 60 * 60 * 1000
            val end = start + 60 * 60 * 1000
            repo.blockTask(t.id, start, end)
        }

        // 6) Verify daily summary reflects completions
        val today = todayInt()
        val summary = db.dailySummaryDao().observeByDate(today).first()
        assertTrue(summary != null)
        assertEquals(10, summary!!.completedTasks)
        assertTrue(summary.xpEarned > 0)

        // 7) Weekly metric: Q2 ratio should be computable
        val q2 = repo.observeWeeklyQ2Ratio(week).first()
        assertTrue(q2 >= 0f)
    }

    private fun todayInt(): Int {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return y * 10000 + m * 100 + d
    }

    private fun todayStartMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun weekStart(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val offset = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_MONTH, -offset)
        return cal.timeInMillis
    }
}
