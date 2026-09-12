package com.motarikegi.goalswipe.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TaskRepositoryWeeklyThemePriorityTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: TaskRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TaskRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `正常系 - upsertWeeklyTheme は入力priorityを保持して保存する`() = runBlocking {
        val guidelineId = repository.ensureWeeklyGuideline(weekStart = 1_700_000_000_000L)

        repository.upsertWeeklyTheme(
            guidelineId = guidelineId,
            title = "priority=3 theme",
            priority = 3,
            tagsCsv = null,
            notes = null,
        )

        val saved = db.weeklyGuidelineDao().listThemes(guidelineId).single()
        assertEquals("upsertWeeklyTheme should keep explicit priority", 3, saved.priority)
    }

    @Test
    fun `境界値 - upsertWeeklyTheme は0以下priorityを1に正規化する`() = runBlocking {
        val guidelineId = repository.ensureWeeklyGuideline(weekStart = 1_700_000_000_000L)

        repository.upsertWeeklyTheme(
            guidelineId = guidelineId,
            title = "priority=0 theme",
            priority = 0,
            tagsCsv = null,
            notes = null,
        )

        val saved = db.weeklyGuidelineDao().listThemes(guidelineId).single()
        assertEquals("upsertWeeklyTheme should coerce priority to at least 1", 1, saved.priority)
    }

    @Test
    fun `異常系相当 - updateWeeklyTheme は負数priorityを1に正規化して更新する`() = runBlocking {
        val guidelineId = repository.ensureWeeklyGuideline(weekStart = 1_700_000_000_000L)
        val themeId = repository.upsertWeeklyTheme(
            guidelineId = guidelineId,
            title = "base theme",
            priority = 2,
            tagsCsv = null,
            notes = null,
        )

        repository.updateWeeklyTheme(
            WeeklyThemeEntity(
                id = themeId,
                guidelineId = guidelineId,
                title = "updated theme",
                priority = -5,
                tagsCsv = null,
                notes = null,
            )
        )

        val saved = db.weeklyGuidelineDao().listThemes(guidelineId).single { it.id == themeId }
        assertEquals("updateWeeklyTheme should coerce priority to at least 1", 1, saved.priority)
        assertEquals("updated theme", saved.title)
    }
}
