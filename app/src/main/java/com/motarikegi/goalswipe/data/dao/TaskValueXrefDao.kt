package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.TaskValueXrefEntity

@Dao
interface TaskValueXrefDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(xref: TaskValueXrefEntity)

    @Query("DELETE FROM task_value_xref WHERE task_id = :taskId")
    suspend fun deleteByTask(taskId: Long)

    @Query("SELECT value_id FROM task_value_xref WHERE task_id = :taskId")
    suspend fun getValueIdsForTask(taskId: Long): List<Long>
}

