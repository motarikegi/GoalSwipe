package com.motarikegi.goalswipe.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.motarikegi.goalswipe.data.AppDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Ignore

/**
 * マイグレーションテスト（ゴールデンDB雛形）
 * - assets/databases/golden_v9.db を用意（旧バージョン）
 * - 現行version(=AppDatabaseのversion)までマイグレーション → 検証
 */
@RunWith(AndroidJUnit4::class)
class RoomMigrationGoldenTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Ignore("ゴールデンDBを追加後に有効化してください")
    @Test
    fun migrate_golden_v9_to_current() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        // 1) 旧DBをコピー（createFromAssetでの直接生成でも可）
        val name = "test_migrate.db"
        helper.runMigrationsAndValidate(
            name,
            AppDatabaseVersion.CURRENT,
            true,
            *AppMigrations.migrations()
        )
        // 2) 簡易検証: テーブル/カラムが存在、件数など
        val db = Room.databaseBuilder(ctx, AppDatabase::class.java, name).build()
        db.close()
    }
}

/**
 * 便宜上: 現行versionやMigration配列をここで提供（実装に合わせて置換）
 */
object AppDatabaseVersion { const val CURRENT = 16 }
object AppMigrations {
    fun migrations(): Array<androidx.room.migration.Migration> = arrayOf()
}
