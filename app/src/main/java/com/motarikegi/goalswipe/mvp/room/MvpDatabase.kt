package com.motarikegi.goalswipe.mvp.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.motarikegi.goalswipe.mvp.room.dao.*
import com.motarikegi.goalswipe.mvp.room.entity.*

@Database(
    entities = [
        Value::class,
        Mission::class,
        Goal::class,
        MonthlyPlan::class,
        WeeklyGuideline::class,
        WeeklyTheme::class,
        CompassItem::class,
        Role::class,
        Task::class,
        Log::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MvpDatabase : RoomDatabase() {
    abstract fun valueDao(): ValueDao
    abstract fun missionDao(): MissionDao
    abstract fun goalDao(): GoalDao
    abstract fun monthlyPlanDao(): MonthlyPlanDao
    abstract fun weeklyGuidelineDao(): WeeklyGuidelineDao
    abstract fun weeklyThemeDao(): WeeklyThemeDao
    abstract fun compassDao(): CompassDao
    abstract fun roleDao(): RoleDao
    abstract fun taskDao(): TaskDao
    abstract fun logDao(): LogDao

    companion object {
        @Volatile private var INSTANCE: MvpDatabase? = null
        fun get(context: Context): MvpDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                MvpDatabase::class.java,
                "mvp.db"
            ).build().also { INSTANCE = it }
        }
    }
}

