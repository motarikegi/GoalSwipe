package com.motarikegi.goalswipe.mvp.di

import android.content.Context
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository

/**
 * Very lightweight DI container (Service Locator) for MVP skeleton.
 * Replace with Hilt/Koin later if desired.
 */
class AppContainer private constructor(context: Context) {
    private val db: AppDatabase = AppDatabase.getInstance(context)
    val repository: TaskRepository = TaskRepository(db)

    companion object {
        @Volatile private var INSTANCE: AppContainer? = null
        fun get(context: Context): AppContainer =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppContainer(context.applicationContext).also { INSTANCE = it }
            }
    }
}

