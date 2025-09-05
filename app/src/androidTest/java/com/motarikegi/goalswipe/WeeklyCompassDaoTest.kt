package com.motarikegi.goalswipe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.WeeklyCompassItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeeklyCompassDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun upsert_and_observe_by_week() = runBlocking {
        val roleId = db.roleDao().upsert(RoleEntity(name = "Parent")).toLong()
        val week = 1_700_000_000_000L
        db.weeklyCompassDao().upsert(
            WeeklyCompassItemEntity(weekStart = week, roleId = roleId, goal = "Quality time", notes = null)
        )
        val list = db.weeklyCompassDao().observeByWeek(week).first()
        assertEquals(1, list.size)
        assertEquals("Quality time", list.first().goal)
    }
}

