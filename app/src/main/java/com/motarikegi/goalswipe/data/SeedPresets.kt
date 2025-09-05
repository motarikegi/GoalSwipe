package com.motarikegi.goalswipe.data

import android.content.Context
import com.motarikegi.goalswipe.data.dao.ValueDao
import com.motarikegi.goalswipe.data.dao.RoleDao
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity

object SeedPresets {
    private const val PREFS = "goalswipe_seed"
    private const val KEY_DONE = "seed_v1_done"

    private val defaultValues = listOf(
        "冒険心", "誠実", "ユーモア", "健康", "忍耐", "愛", "感謝", "尊敬", "チームワーク"
    )
    private val defaultRoles = listOf(
        "伴侶", "保護者", "従業員", "自分自身", "友人", "講師", "マネージャー", "スポーツ選手"
    )

    suspend fun ensure(context: Context, db: AppDatabase) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_DONE, false)) return

        val vDao: ValueDao = db.valueDao()
        val rDao: RoleDao = db.roleDao()

        if (vDao.count() == 0) {
            defaultValues.forEachIndexed { idx, name ->
                vDao.upsert(ValueEntity(name = name, order = idx))
            }
        }
        // Do not duplicate roles if already created
        defaultRoles.forEachIndexed { idx, name ->
            rDao.upsert(RoleEntity(name = name, order = idx))
        }

        prefs.edit().putBoolean(KEY_DONE, true).apply()
    }
}

