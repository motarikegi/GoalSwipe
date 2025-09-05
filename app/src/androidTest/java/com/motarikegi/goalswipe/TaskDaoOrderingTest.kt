package com.motarikegi.goalswipe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.dao.TaskDao
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskDaoOrderingTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: TaskDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.taskDao()
        // seed a goal for FK
        runBlocking {
            db.goalDao().upsert(GoalEntity(title = "G"))
        }
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun pending_sorted_by_abc_then_order_then_due() = runBlocking {
        val goalId = db.goalDao().getById(1)!!.id
        // Insert tasks with different ABC/order/due
        val now = System.currentTimeMillis()
        dao.upsert(TaskEntity(goalId = goalId, title = "t1", abc = "B", order = 2, dueDate = now + 3_000))
        dao.upsert(TaskEntity(goalId = goalId, title = "t2", abc = "A", order = 2, dueDate = now + 5_000))
        dao.upsert(TaskEntity(goalId = goalId, title = "t3", abc = "A", order = 1, dueDate = now + 10_000))
        dao.upsert(TaskEntity(goalId = goalId, title = "t4", abc = "C", order = 0, dueDate = null))

        val list = dao.observePending().first()
        val titles = list.map { it.title }
        // Expected: A(order1)->A(order2)->B(order2)->C
        assertEquals(listOf("t3", "t2", "t1", "t4"), titles)
    }

    @Test
    fun status_deleted_is_excluded() = runBlocking {
        val goalId = db.goalDao().getById(1)!!.id
        val id = dao.upsert(TaskEntity(goalId = goalId, title = "x", abc = "A", order = 0)).toLong()
        dao.updateStatus(id, "deleted", System.currentTimeMillis())
        val list = dao.observePending().first()
        assertEquals(0, list.size)
    }

    @Test
    fun update_fields_work() = runBlocking {
        val goalId = db.goalDao().getById(1)!!.id
        val id = dao.upsert(TaskEntity(goalId = goalId, title = "x", abc = "B", order = 5)).toLong()
        dao.updateAbc(id, "A", System.currentTimeMillis())
        dao.updateOrder(id, 1, System.currentTimeMillis())
        dao.updateDueDate(id, 1234L, System.currentTimeMillis())
        val after = dao.getById(id)!!
        assertEquals("A", after.abc)
        assertEquals(1, after.order)
        assertEquals(1234L, after.dueDate)
    }
}

