package com.motarikegi.goalswipe.data

import android.content.Context
import android.util.Log
import java.io.File
import java.nio.channels.FileChannel

/**
 * 軽量スナップショット/ロールバック（壊れたセッションからの安全復旧）
 * - DB本体(.db)と .db-wal / .db-shm をまとめてコピー
 * - 最新3世代を保持
 */
object DbSnapshotRollback {
    private const val TAG = "DbSnapshot"
    private const val DB_NAME = "goalswipe.db"

    private fun dbDir(ctx: Context): File = ctx.getDatabasePath(DB_NAME).parentFile!!
    private fun dbFile(ctx: Context): File = ctx.getDatabasePath(DB_NAME)
    private fun walFile(ctx: Context) = File(dbDir(ctx), "$DB_NAME-wal")
    private fun shmFile(ctx: Context) = File(dbDir(ctx), "$DB_NAME-shm")
    private fun snapDir(ctx: Context) = File(ctx.filesDir, "db_snapshots").apply { mkdirs() }

    fun takeSnapshot(ctx: Context): File? {
        return try {
            val ts = System.currentTimeMillis()
            val dir = File(snapDir(ctx), ts.toString()).apply { mkdirs() }
            copyIfExists(dbFile(ctx), File(dir, DB_NAME))
            copyIfExists(walFile(ctx), File(dir, "$DB_NAME-wal"))
            copyIfExists(shmFile(ctx), File(dir, "$DB_NAME-shm"))
            trimOld(dir.parentFile!!, keep = 3)
            dir
        } catch (t: Throwable) {
            Log.w(TAG, "snapshot failed", t); null
        }
    }

    fun restoreLatest(ctx: Context): Boolean {
        val base = snapDir(ctx)
        val snaps = base.listFiles()?.sortedByDescending { it.name } ?: return false
        for (dir in snaps) {
            try {
                copyIfExists(File(dir, DB_NAME), dbFile(ctx))
                copyIfExists(File(dir, "$DB_NAME-wal"), walFile(ctx))
                copyIfExists(File(dir, "$DB_NAME-shm"), shmFile(ctx))
                Log.i(TAG, "restored from ${dir.name}")
                return true
            } catch (t: Throwable) {
                Log.w(TAG, "restore failed from ${dir.name}", t)
            }
        }
        return false
    }

    private fun copyIfExists(src: File, dst: File) {
        if (!src.exists()) return
        FileChannel.open(src.toPath()).use { s ->
            FileChannel.open(dst.toPath(), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.WRITE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING).use { d ->
                s.transferTo(0, s.size(), d)
            }
        }
    }

    private fun trimOld(parent: File, keep: Int) {
        val dirs = parent.listFiles()?.sortedByDescending { it.name } ?: return
        dirs.drop(keep).forEach { it.deleteRecursively() }
    }
}

/**
 * 安全にDBを開くヘルパ: オープン失敗時は直近スナップショットにロールバックして再試行
 */
object SafeDatabaseOpen {
    fun get(ctx: Context): AppDatabase {
        return try {
            AppDatabase.getInstance(ctx)
        } catch (t: Throwable) {
            android.util.Log.e("SafeDB", "open failed, try restore", t)
            if (DbSnapshotRollback.restoreLatest(ctx)) AppDatabase.getInstance(ctx) else throw t
        }
    }
}

