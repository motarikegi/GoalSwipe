package com.motarikegi.goalswipe.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.motarikegi.goalswipe.data.dao.DailySummaryDao
import com.motarikegi.goalswipe.data.dao.EventLogDao
import com.motarikegi.goalswipe.data.dao.GoalDao
import com.motarikegi.goalswipe.data.dao.JournalDao
import com.motarikegi.goalswipe.data.dao.RoleDao
import com.motarikegi.goalswipe.data.dao.TaskDao
import com.motarikegi.goalswipe.data.dao.ValueDao
import com.motarikegi.goalswipe.data.dao.WeeklyGoalDao
import com.motarikegi.goalswipe.data.dao.MissionDao
import com.motarikegi.goalswipe.data.dao.MonthlyMilestoneDao
import com.motarikegi.goalswipe.data.dao.MonthlyPlanDao
import com.motarikegi.goalswipe.data.dao.TaskValueXrefDao
import com.motarikegi.goalswipe.data.dao.ReviewSummaryDao
import com.motarikegi.goalswipe.data.dao.WeeklyGuidelineDao
import com.motarikegi.goalswipe.data.dao.CompassDao
import com.motarikegi.goalswipe.data.dao.RoleValueXrefDao
import com.motarikegi.goalswipe.data.dao.WeeklyGoalTaskXrefDao
import com.motarikegi.goalswipe.data.entity.DailySummaryEntity
import com.motarikegi.goalswipe.data.entity.EventLogEntity
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.JournalEntryEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import com.motarikegi.goalswipe.data.entity.TaskValueXrefEntity
import com.motarikegi.goalswipe.data.entity.ReviewSummaryEntity
import com.motarikegi.goalswipe.data.entity.MonthlyPlanEntity
import com.motarikegi.goalswipe.data.entity.MonthlyPlanTaskXref
import com.motarikegi.goalswipe.data.entity.MissionEntity
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.WeeklyPlanEntity
import com.motarikegi.goalswipe.data.entity.WeeklyPlanTaskXref
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import com.motarikegi.goalswipe.data.entity.RoleValueXrefEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalTaskXrefEntity

    @Database(
        entities = [
            GoalEntity::class,
            TaskEntity::class,
            DailySummaryEntity::class,
            RoleEntity::class,
            JournalEntryEntity::class,
            EventLogEntity::class,
            ValueEntity::class,
            WeeklyGoalEntity::class,
            TaskValueXrefEntity::class,
            ReviewSummaryEntity::class,
            MonthlyPlanEntity::class,
            MonthlyPlanTaskXref::class,
            MissionEntity::class,
            MonthlyMilestoneEntity::class,
            WeeklyPlanEntity::class,
            WeeklyPlanTaskXref::class,
            WeeklyGuidelineEntity::class,
            WeeklyThemeEntity::class,
            CompassItemEntity::class,
            RoleValueXrefEntity::class,
            WeeklyGoalTaskXrefEntity::class,
        ],
        version = 17,
        exportSchema = true,
    )
abstract class AppDatabase : RoomDatabase() {
    abstract fun goalDao(): GoalDao
    abstract fun taskDao(): TaskDao
    abstract fun dailySummaryDao(): DailySummaryDao
    abstract fun roleDao(): RoleDao
    // weeklyCompassDao removed (legacy table dropped)
    abstract fun journalDao(): JournalDao
    abstract fun eventLogDao(): EventLogDao
    abstract fun valueDao(): ValueDao
    abstract fun weeklyGoalDao(): WeeklyGoalDao
    abstract fun missionDao(): MissionDao
    abstract fun monthlyMilestoneDao(): MonthlyMilestoneDao
    abstract fun monthlyPlanDao(): MonthlyPlanDao
    abstract fun taskValueXrefDao(): TaskValueXrefDao
    abstract fun reviewSummaryDao(): ReviewSummaryDao
    abstract fun weeklyGuidelineDao(): WeeklyGuidelineDao
    abstract fun compassDao(): CompassDao
    abstract fun roleValueXrefDao(): RoleValueXrefDao
    abstract fun weeklyGoalTaskXrefDao(): WeeklyGoalTaskXrefDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "goalswipe.db"
        ).addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
        ).build().also { INSTANCE = it }
            }
    }

    private object MIGRATION_1_2 : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Extend tasks
            db.execSQL("ALTER TABLE tasks ADD COLUMN abc TEXT NOT NULL DEFAULT 'B'")
            db.execSQL("ALTER TABLE tasks ADD COLUMN order_index INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE tasks ADD COLUMN status TEXT NOT NULL DEFAULT 'open'")
            db.execSQL("ALTER TABLE tasks ADD COLUMN start_at INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN end_at INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN role_id INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN time_block INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE tasks ADD COLUMN delegated_to TEXT")
            db.execSQL("ALTER TABLE tasks ADD COLUMN parent_id INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE tasks ADD COLUMN forwarded_from INTEGER")

            // roles
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS roles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    color INTEGER,
                    order_index INTEGER NOT NULL DEFAULT 0,
                    archived INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_roles_order_index ON roles(order_index)")

            // weekly_compass_items
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_compass_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    week_start INTEGER NOT NULL,
                    role_id INTEGER NOT NULL,
                    goal TEXT NOT NULL,
                    notes TEXT,
                    FOREIGN KEY(role_id) REFERENCES roles(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_compass_items_week_start ON weekly_compass_items(week_start)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_compass_items_role_id ON weekly_compass_items(role_id)")

            // journal_entries
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS journal_entries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    date INTEGER NOT NULL,
                    body TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_date ON journal_entries(date)")

            // event_logs
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS event_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    event TEXT NOT NULL,
                    payload TEXT,
                    at INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private object MIGRATION_2_3 : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // values (core_values)
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS core_values (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    color INTEGER,
                    order_index INTEGER NOT NULL DEFAULT 0,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_core_values_order_index ON core_values(order_index)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_core_values_name ON core_values(name)")

            // weekly_goals
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_goals (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    week_start INTEGER NOT NULL,
                    role_id INTEGER NOT NULL,
                    value_id INTEGER,
                    title TEXT NOT NULL,
                    notes TEXT,
                    FOREIGN KEY(role_id) REFERENCES roles(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(value_id) REFERENCES core_values(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_goals_week_start ON weekly_goals(week_start)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_goals_role_id ON weekly_goals(role_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_goals_value_id ON weekly_goals(value_id)")

            // task_value_xref
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS task_value_xref (
                    task_id INTEGER NOT NULL,
                    value_id INTEGER NOT NULL,
                    PRIMARY KEY(task_id, value_id),
                    FOREIGN KEY(task_id) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(value_id) REFERENCES core_values(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_task_value_xref_value_id ON task_value_xref(value_id)")

            // review_summaries
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS review_summaries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    week_start INTEGER NOT NULL,
                    summary_text TEXT NOT NULL,
                    value_alignment_score INTEGER NOT NULL,
                    role_balance_score INTEGER NOT NULL,
                    forwarded_rate INTEGER NOT NULL,
                    done_rate INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_review_summaries_week_start ON review_summaries(week_start)")
        }
    }

    private object MIGRATION_3_4 : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE roles ADD COLUMN category TEXT NOT NULL DEFAULT '自分'")
            db.execSQL("ALTER TABLE roles ADD COLUMN icon TEXT")
            db.execSQL("ALTER TABLE roles ADD COLUMN created_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE roles ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
        }
    }

    private object MIGRATION_4_5 : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE weekly_goals ADD COLUMN priority INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE weekly_goals ADD COLUMN status TEXT NOT NULL DEFAULT 'open'")
        }
    }

    private object MIGRATION_5_6 : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN linked_goal_id INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN linked_step_id INTEGER")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS monthly_plans (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    month_start INTEGER NOT NULL,
                    focus_text TEXT,
                    notes TEXT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS monthly_plan_task_xref (
                    monthly_plan_id INTEGER NOT NULL,
                    task_id INTEGER NOT NULL,
                    ord INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(monthly_plan_id, task_id),
                    FOREIGN KEY(monthly_plan_id) REFERENCES monthly_plans(id) ON DELETE CASCADE,
                    FOREIGN KEY(task_id) REFERENCES tasks(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_plans (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    week_start INTEGER NOT NULL,
                    notes TEXT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_plan_task_xref (
                    weekly_plan_id INTEGER NOT NULL,
                    task_id INTEGER NOT NULL,
                    ord INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(weekly_plan_id, task_id),
                    FOREIGN KEY(weekly_plan_id) REFERENCES weekly_plans(id) ON DELETE CASCADE,
                    FOREIGN KEY(task_id) REFERENCES tasks(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
        }
    }

    private object MIGRATION_6_7 : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_guidelines (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    week_start INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_weekly_guidelines_week_start ON weekly_guidelines(week_start)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_themes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    guideline_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    tags_csv TEXT,
                    priority INTEGER NOT NULL,
                    notes TEXT,
                    updated_at INTEGER NOT NULL,
                    FOREIGN KEY(guideline_id) REFERENCES weekly_guidelines(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_themes_guideline_id ON weekly_themes(guideline_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_themes_priority ON weekly_themes(priority)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS compass_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    week_start INTEGER NOT NULL,
                    role_id INTEGER NOT NULL,
                    goal TEXT NOT NULL,
                    theme_tag TEXT,
                    priority INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    value_id INTEGER,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_compass_items_week_start ON compass_items(week_start)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_compass_items_role_id ON compass_items(role_id)")
        }
    }

    private object MIGRATION_7_8 : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Add Eisenhower inputs to tasks
            db.execSQL("ALTER TABLE tasks ADD COLUMN urgency INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE tasks ADD COLUMN importance INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE tasks ADD COLUMN estimate_min INTEGER")

            // Index to speed quadrant filtering if needed
            db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_status_urg_imp ON tasks(status, urgency, importance)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_completed_at ON tasks(completed_at)")
        }
    }

    private object MIGRATION_8_9 : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Migrate legacy weekly_compass_items into compass_items (best-effort)
            // Missing fields are defaulted: theme_tag=NULL, priority=1, status='open', value_id=NULL, updated_at=now
            db.execSQL(
                """
                INSERT INTO compass_items (week_start, role_id, goal, theme_tag, priority, status, value_id, updated_at)
                SELECT week_start, role_id, goal, NULL AS theme_tag, 1 AS priority, 'open' AS status, NULL AS value_id, strftime('%s','now')*1000 AS updated_at
                FROM weekly_compass_items
                """.trimIndent()
            )
            // Drop legacy table and its indexes
            db.execSQL("DROP INDEX IF EXISTS index_weekly_compass_items_week_start")
            db.execSQL("DROP INDEX IF EXISTS index_weekly_compass_items_role_id")
            db.execSQL("DROP TABLE IF EXISTS weekly_compass_items")
        }
    }

    private object MIGRATION_9_10 : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Missions table
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS missions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    value_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    statement TEXT,
                    created_at INTEGER NOT NULL,
                    FOREIGN KEY(value_id) REFERENCES core_values(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_missions_value_id ON missions(value_id)")

            // Add mission_id and SMART fields to goals
            db.execSQL("ALTER TABLE goals ADD COLUMN mission_id INTEGER")
            db.execSQL("ALTER TABLE goals ADD COLUMN smart_specific TEXT")
            db.execSQL("ALTER TABLE goals ADD COLUMN smart_measurable TEXT")
            db.execSQL("ALTER TABLE goals ADD COLUMN smart_achievable TEXT")
            db.execSQL("ALTER TABLE goals ADD COLUMN smart_relevant TEXT")
            db.execSQL("ALTER TABLE goals ADD COLUMN smart_timebound TEXT")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_goals_mission_id ON goals(mission_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_goals_target_date ON goals(target_date)")

            // Monthly milestones
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS monthly_milestones (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    monthly_plan_id INTEGER NOT NULL,
                    goal_id INTEGER,
                    title TEXT NOT NULL,
                    due_date INTEGER,
                    FOREIGN KEY(monthly_plan_id) REFERENCES monthly_plans(id) ON DELETE CASCADE,
                    FOREIGN KEY(goal_id) REFERENCES goals(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_monthly_plan_id ON monthly_milestones(monthly_plan_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_goal_id ON monthly_milestones(goal_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_due_date ON monthly_milestones(due_date)")
        }
    }

    private object MIGRATION_10_11 : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE compass_items ADD COLUMN source_weekly_goal_id INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_compass_items_source_weekly_goal_id ON compass_items(source_weekly_goal_id)")
        }
    }

    private object MIGRATION_11_12 : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE weekly_goals ADD COLUMN goal_id INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_goals_goal_id ON weekly_goals(goal_id)")
        }
    }

    private object MIGRATION_12_13 : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE core_values ADD COLUMN principle TEXT")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS role_value_xref (
                    role_id INTEGER NOT NULL,
                    value_id INTEGER NOT NULL,
                    PRIMARY KEY(role_id, value_id),
                    FOREIGN KEY(role_id) REFERENCES roles(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(value_id) REFERENCES core_values(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_role_value_xref_value_id ON role_value_xref(value_id)")
        }
    }

    private object MIGRATION_13_14 : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE monthly_milestones ADD COLUMN role_id INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_role_id ON monthly_milestones(role_id)")
        }
    }

    private object MIGRATION_14_15 : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Rebuild monthly_milestones to ensure role_id foreign key exists for upgraded DBs.
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS monthly_milestones_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    monthly_plan_id INTEGER NOT NULL,
                    goal_id INTEGER,
                    role_id INTEGER,
                    title TEXT NOT NULL,
                    due_date INTEGER,
                    FOREIGN KEY(monthly_plan_id) REFERENCES monthly_plans(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(goal_id) REFERENCES goals(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(role_id) REFERENCES roles(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO monthly_milestones_new (id, monthly_plan_id, goal_id, role_id, title, due_date)
                SELECT id, monthly_plan_id, goal_id, role_id, title, due_date FROM monthly_milestones
                """.trimIndent()
            )
            db.execSQL("DROP TABLE IF EXISTS monthly_milestones")
            db.execSQL("ALTER TABLE monthly_milestones_new RENAME TO monthly_milestones")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_monthly_plan_id ON monthly_milestones(monthly_plan_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_goal_id ON monthly_milestones(goal_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_role_id ON monthly_milestones(role_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_due_date ON monthly_milestones(due_date)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_goal_task_xref (
                    weekly_goal_id INTEGER NOT NULL,
                    task_id INTEGER NOT NULL,
                    PRIMARY KEY(weekly_goal_id, task_id),
                    FOREIGN KEY(weekly_goal_id) REFERENCES weekly_goals(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(task_id) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_goal_task_xref_task_id ON weekly_goal_task_xref(task_id)")
        }
    }

    private object MIGRATION_15_16 : Migration(15, 16) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Repair migration for devices that already reached v15 with incomplete table constraints.
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS monthly_milestones_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    monthly_plan_id INTEGER NOT NULL,
                    goal_id INTEGER,
                    role_id INTEGER,
                    title TEXT NOT NULL,
                    due_date INTEGER,
                    FOREIGN KEY(monthly_plan_id) REFERENCES monthly_plans(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(goal_id) REFERENCES goals(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(role_id) REFERENCES roles(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO monthly_milestones_new (id, monthly_plan_id, goal_id, role_id, title, due_date)
                SELECT id, monthly_plan_id, goal_id, role_id, title, due_date FROM monthly_milestones
                """.trimIndent()
            )
            db.execSQL("DROP TABLE IF EXISTS monthly_milestones")
            db.execSQL("ALTER TABLE monthly_milestones_new RENAME TO monthly_milestones")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_monthly_plan_id ON monthly_milestones(monthly_plan_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_goal_id ON monthly_milestones(goal_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_role_id ON monthly_milestones(role_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_due_date ON monthly_milestones(due_date)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_goal_task_xref_new (
                    weekly_goal_id INTEGER NOT NULL,
                    task_id INTEGER NOT NULL,
                    PRIMARY KEY(weekly_goal_id, task_id),
                    FOREIGN KEY(weekly_goal_id) REFERENCES weekly_goals(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(task_id) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO weekly_goal_task_xref_new (weekly_goal_id, task_id)
                SELECT weekly_goal_id, task_id FROM weekly_goal_task_xref
                """.trimIndent()
            )
            db.execSQL("DROP TABLE IF EXISTS weekly_goal_task_xref")
            db.execSQL("ALTER TABLE weekly_goal_task_xref_new RENAME TO weekly_goal_task_xref")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_goal_task_xref_task_id ON weekly_goal_task_xref(task_id)")
        }
    }

    private object MIGRATION_16_17 : Migration(16, 17) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE monthly_milestones ADD COLUMN start_date INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_milestones_start_date ON monthly_milestones(start_date)")
        }
    }
}
