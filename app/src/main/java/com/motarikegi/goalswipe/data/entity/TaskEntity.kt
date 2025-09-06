package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.NO_ACTION,
        )
    ],
    indices = [Index("goal_id"), Index("is_completed"), Index("due_date")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "goal_id")
    val goalId: Long,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "due_date")
    val dueDate: Long? = null,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null,
    @ColumnInfo(name = "priority")
    val priority: Int = 0,
    // Eisenhower inputs
    @ColumnInfo(name = "urgency")
    val urgency: Int = 1, // 0..2
    @ColumnInfo(name = "importance")
    val importance: Int = 1, // 0..2
    @ColumnInfo(name = "estimate_min")
    val estimateMin: Int? = null,
    @ColumnInfo(name = "xp")
    val xp: Int = 10,
    // Franklin-style extensions
    @ColumnInfo(name = "abc")
    val abc: String = "B", // A/B/C
    @ColumnInfo(name = "order_index")
    val order: Int = 0, // A1, A2 ... の番号付け用
    @ColumnInfo(name = "status")
    val status: String = "open", // open/inprogress/forwarded/delegated/deleted
    @ColumnInfo(name = "start_at")
    val start: Long? = null,
    @ColumnInfo(name = "end_at")
    val end: Long? = null,
    @ColumnInfo(name = "role_id")
    val roleId: Long? = null,
    @ColumnInfo(name = "time_block")
    val timeBlock: Boolean = false,
    @ColumnInfo(name = "delegated_to")
    val delegatedTo: String? = null,
    @ColumnInfo(name = "parent_id")
    val parentId: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "forwarded_from")
    val forwardedFrom: Long? = null,
    @ColumnInfo(name = "linked_goal_id")
    val linkedGoalId: Long? = null,
    @ColumnInfo(name = "linked_step_id")
    val linkedStepId: Long? = null,
)
