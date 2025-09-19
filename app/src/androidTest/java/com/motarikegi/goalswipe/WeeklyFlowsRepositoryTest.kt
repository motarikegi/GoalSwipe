package com.motarikegi.goalswipe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.RoleEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeeklyFlowsRepositoryTest {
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
    fun allocateFromGuideline_populates_compass_for_active_roles() = runBlocking {
        // Seed two active roles
        val r1 = db.roleDao().upsert(RoleEntity(name = "Role1"))
        val r2 = db.roleDao().upsert(RoleEntity(name = "Role2"))
        val week = 1_700_000_000_000L
        val guidelineId = repo.ensureWeeklyGuideline(week)
        repo.upsertWeeklyTheme(guidelineId, title = "Role1 Sprint", priority = 1, tagsCsv = "Role1")
        repo.upsertWeeklyTheme(guidelineId, title = "Role2 Review", priority = 2, tagsCsv = "Role2")

        val result = repo.allocateFromGuideline(week)
        assertEquals(2, result.inserted)
        assertEquals(0, result.updated)
        val compass = repo.observeCompass(week).first()
        assertEquals(2, compass.size)
        val roleIds = compass.map { it.roleId }.toSet()
        assertTrue(roleIds.containsAll(listOf(r1, r2)))
        assertTrue(compass.all { it.weekStart == week })
        assertTrue(compass.any { it.goal.contains("Role1") })
        assertTrue(compass.any { it.goal.contains("Role2") })
        assertTrue(compass.map { it.priority }.toSet().containsAll(listOf(1, 2)))
    }

    @Test
    fun ensureGuideline_and_themes_flow() = runBlocking {
        val week = 1_700_000_100_000L
        val gid = repo.ensureWeeklyGuideline(week)
        // Upsert a theme and observe
        repo.upsertWeeklyTheme(gid, title = "ThemeX", priority = 2)
        val themes = repo.observeWeeklyThemes(gid).first()
        assertEquals(1, themes.size)
        assertEquals("ThemeX", themes.first().title)
    }
}

