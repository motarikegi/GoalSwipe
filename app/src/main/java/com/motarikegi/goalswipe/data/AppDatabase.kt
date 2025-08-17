package com.motarikegi.goalswipe.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.motarikegi.goalswipe.data.dao.DailySummaryDao
import com.motarikegi.goalswipe.data.dao.GoalDao
import com.motarikegi.goalswipe.data.dao.TaskDao
import com.motarikegi.goalswipe.data.entity.DailySummaryEntity
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity

@Database(
    entities = [GoalEntity::class, TaskEntity::class, DailySummaryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun goalDao(): GoalDao
    abstract fun taskDao(): TaskDao
    abstract fun dailySummaryDao(): DailySummaryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "goalswipe.db"
                ).build().also { INSTANCE = it }
            }
    }
}

