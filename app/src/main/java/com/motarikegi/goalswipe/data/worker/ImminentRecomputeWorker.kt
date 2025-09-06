package com.motarikegi.goalswipe.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.domain.PriorityClassifier
import java.time.Instant

class ImminentRecomputeWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.taskDao()
        val open = dao.listOpen()
        val now = System.currentTimeMillis()
        open.forEach { t ->
            val cls = PriorityClassifier.classify(
                urgency = t.urgency,
                importance = t.importance,
                dueAt = t.dueDate?.let { Instant.ofEpochMilli(it) },
                estimateMin = t.estimateMin,
                roleWeight = 1.0,
            )
            val newAbc = cls.abc.toString()
            val newOrder = cls.rank
            if (newAbc != t.abc) {
                dao.updateAbc(t.id, newAbc, now)
            }
            if (newOrder != t.order) {
                dao.updateOrder(t.id, newOrder, now)
            }
        }
        return Result.success()
    }
}

