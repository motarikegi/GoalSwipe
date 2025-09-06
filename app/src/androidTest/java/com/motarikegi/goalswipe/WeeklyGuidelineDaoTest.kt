package com.motarikegi.goalswipe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeeklyGuidelineDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun themes_observe_order_and_delete() = runBlocking {
        val week = 1_700_000_000_000L
        val gid = db.weeklyGuidelineDao().upsertGuideline(WeeklyGuidelineEntity(weekStart = week))
        // Initially empty
        val empty = db.weeklyGuidelineDao().observeThemes(gid).first()
        assertTrue(empty.isEmpty())

        // Insert with different priorities; order is by priority ASC, then id ASC
        val t1 = WeeklyThemeEntity(guidelineId = gid, title = "T1", priority = 2)
        val t2 = WeeklyThemeEntity(guidelineId = gid, title = "T2", priority = 1)
        val t3 = WeeklyThemeEntity(guidelineId = gid, title = "T3", priority = 1)
        val id1 = db.weeklyGuidelineDao().upsertTheme(t1)
        val id2 = db.weeklyGuidelineDao().upsertTheme(t2)
        val id3 = db.weeklyGuidelineDao().upsertTheme(t3)

        val list = db.weeklyGuidelineDao().observeThemes(gid).first()
        assertEquals(3, list.size)
        // T2 and T3 (priority 1) should come before T1 (priority 2)
        assertTrue(list[0].priority <= list[1].priority)
        assertTrue(list[1].priority <= list[2].priority)

        // Delete one and confirm it disappears
        db.weeklyGuidelineDao().deleteTheme(WeeklyThemeEntity(id = id2, guidelineId = gid, title = "T2", priority = 1))
        val afterDelete = db.weeklyGuidelineDao().observeThemes(gid).first()
        assertEquals(2, afterDelete.size)
        assertTrue(afterDelete.none { it.id == id2 })
    }
}

