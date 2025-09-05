package com.motarikegi.goalswipe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.RoleEntity
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GuidelineCompassIntegrationTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository

    @Before
    fun setup() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db)
        runBlocking {
            // seed a couple of roles
            db.roleDao().upsert(RoleEntity(name = "仕事"))
            db.roleDao().upsert(RoleEntity(name = "家庭"))
        }
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun summarizeFromCompass_createsTheme() = runBlocking {
        val week = System.currentTimeMillis()
        // First allocate placeholder compass from empty guideline
        repo.allocateFromGuideline(week)
        // Then summarize back to guideline
        repo.summarizeFromCompass(week)
        val g = repo.observeWeeklyGuideline(week).first()
        assertTrue(g != null)
    }
}

