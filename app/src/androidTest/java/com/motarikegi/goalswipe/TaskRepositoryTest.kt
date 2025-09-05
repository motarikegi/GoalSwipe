package com.motarikegi.goalswipe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class TaskRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private var goalId: Long = 0

    @Before
    fun setup() = runBlocking {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db)
        goalId = db.goalDao().upsert(GoalEntity(title = "Test Goal"))
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun forwardTask_moves_due_date() = runBlocking {
        val base = System.currentTimeMillis()
        val id = db.taskDao().upsert(
            TaskEntity(goalId = goalId, title = "Fwd", dueDate = base)
        )
        repo.forwardTask(id, days = 2)
        val after = db.taskDao().getById(id)!!
        val cal = Calendar.getInstance().apply { timeInMillis = base; add(Calendar.DAY_OF_MONTH, 2) }
        assertEquals(cal.timeInMillis, after.dueDate)
    }

    @Test
    fun delegateTask_sets_status_and_delegatee() = runBlocking {
        val id = db.taskDao().upsert(TaskEntity(goalId = goalId, title = "Del"))
        repo.delegateTask(id, to = "Alice")
        val after = db.taskDao().getById(id)!!
        assertEquals("delegated", after.status)
        assertEquals("Alice", after.delegatedTo)
    }

    @Test
    fun blockTask_sets_time_block_range() = runBlocking {
        val id = db.taskDao().upsert(TaskEntity(goalId = goalId, title = "Block"))
        val start = todayStartMillis() + 9 * 60 * 60 * 1000
        val end = start + 30 * 60 * 1000
        repo.blockTask(id, start, end)
        val after = db.taskDao().getById(id)!!
        assertTrue(after.timeBlock)
        assertEquals(start, after.start)
        assertEquals(end, after.end)
    }

    @Test
    fun abc_and_order_updates_work() = runBlocking {
        val id = db.taskDao().upsert(TaskEntity(goalId = goalId, title = "Sort", abc = "B", order = 5))
        repo.setTaskAbc(id, "A")
        repo.bumpTaskOrder(id, -3)
        val after = db.taskDao().getById(id)!!
        assertEquals("A", after.abc)
        assertEquals(2, after.order)
    }

    @Test
    fun complete_and_mark_incomplete_updates_summary() = runBlocking {
        val id = db.taskDao().upsert(TaskEntity(goalId = goalId, title = "XP", xp = 20))
        repo.completeTask(id)
        val today = todayInt()
        val s1 = db.dailySummaryDao().observeByDate(today).first()
        requireNotNull(s1)
        assertEquals(1, s1.completedTasks)
        assertEquals(20, s1.xpEarned)

        repo.markIncomplete(id)
        val s2 = db.dailySummaryDao().observeByDate(today).first()
        requireNotNull(s2)
        assertEquals(0, s2.completedTasks)
        assertEquals(0, s2.xpEarned)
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
}

