package com.motarikegi.goalswipe.domain

import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyThemeCompassAllocatorTest {
    private val allocator = WeeklyThemeCompassAllocator()

    @Test
    fun `正常系 - 既存候補を再利用して更新する`() {
        val weekStart = 1_700_000_000_000L
        val now = 1_700_000_123_000L
        val role = role(id = 10, name = "仕事", order = 0)
        val theme = theme(id = 1, title = "仕事の優先順位整理", tagsCsv = "仕事", priority = 2)
        val existing = CompassItemEntity(
            id = 100,
            weekStart = weekStart,
            roleId = role.id,
            goal = "古いゴール",
            themeTag = "旧タグ",
            priority = 1,
            sourceWeeklyGoalId = 99,
        )

        val plan = allocator.buildPlan(
            weekStart = weekStart,
            themes = listOf(theme),
            roles = listOf(role),
            existingCompass = listOf(existing),
            now = now,
        )

        assertEquals("更新対象は1件", 1, plan.upsertItems.size)
        val updated = plan.upsertItems.single()
        assertEquals("既存IDを再利用", existing.id, updated.id)
        assertEquals("仕事の優先順位整理", updated.goal)
        assertEquals("仕事", updated.themeTag)
        assertEquals(2, updated.priority)
        assertEquals(null, updated.sourceWeeklyGoalId)
        assertEquals(now, updated.updatedAt)
        assertEquals(0, plan.result.inserted)
        assertEquals(1, plan.result.updated)
        assertEquals(0, plan.result.alreadyAligned)
    }

    @Test
    fun `異常系相当 - 役割またはテーマが空なら処理しない`() {
        val weekStart = 1_700_000_000_000L

        val noRoles = allocator.buildPlan(
            weekStart = weekStart,
            themes = listOf(theme(id = 1, title = "テーマ")),
            roles = emptyList(),
            existingCompass = emptyList(),
            now = 1L,
        )
        assertTrue("upsertなし", noRoles.upsertItems.isEmpty())
        assertEquals(0, noRoles.result.inserted)
        assertEquals(1, noRoles.result.totalThemes)
        assertEquals(0, noRoles.result.rolesConsidered)

        val noThemes = allocator.buildPlan(
            weekStart = weekStart,
            themes = emptyList(),
            roles = listOf(role(id = 1, name = "自己", order = 0)),
            existingCompass = emptyList(),
            now = 1L,
        )
        assertTrue("upsertなし", noThemes.upsertItems.isEmpty())
        assertEquals(0, noThemes.result.totalThemes)
        assertEquals(1, noThemes.result.rolesConsidered)
    }

    @Test
    fun `境界値 - priority 0以下は1に補正して新規作成`() {
        val weekStart = 1_700_000_000_000L
        val now = 1_700_000_999_000L
        val role = role(id = 2, name = "家庭", order = 1)
        val theme = theme(id = 2, title = "家事を整える", priority = 0)

        val plan = allocator.buildPlan(
            weekStart = weekStart,
            themes = listOf(theme),
            roles = listOf(role),
            existingCompass = emptyList(),
            now = now,
        )

        assertEquals(1, plan.upsertItems.size)
        val inserted = plan.upsertItems.single()
        assertEquals(1, inserted.priority)
        assertEquals("家庭", inserted.themeTag)
        assertEquals("家庭: 家事を整える", inserted.goal)
        assertEquals(1, plan.result.inserted)
        assertEquals(0, plan.result.updated)
        assertEquals(0, plan.result.alreadyAligned)
    }

    @Test
    fun `回帰防止 - 既存テーマ一致のみ更新し別テーマの上書きを防ぐ`() {
        val weekStart = 1_700_000_000_000L
        val now = 1_700_000_555_000L
        val role = role(id = 3, name = "仕事", order = 0)
        val themes = listOf(
            theme(id = 10, title = "既存テーマ", tagsCsv = "仕事", priority = 1),
            theme(id = 11, title = "新テーマ", tagsCsv = "仕事", priority = 2),
        )
        val manualCompass = CompassItemEntity(
            id = 501,
            weekStart = weekStart,
            roleId = role.id,
            goal = "仕事: 既存テーマ",
            themeTag = "仕事",
            priority = 1,
        )

        val plan = allocator.buildPlan(
            weekStart = weekStart,
            themes = themes,
            roles = listOf(role),
            existingCompass = listOf(manualCompass),
            now = now,
        )

        assertEquals("1件は既存更新、もう1件は新規追加", 2, plan.upsertItems.size)
        assertEquals(1, plan.result.inserted)
        assertEquals(1, plan.result.updated)
        val updatedIds = plan.upsertItems.map { it.id }
        assertTrue("手入力ゴールのidを再利用する更新が1件だけある", updatedIds.contains(manualCompass.id))
        val overwrittenExisting = plan.upsertItems.any { it.id == manualCompass.id && it.goal == "仕事: 新テーマ" }
        assertFalse("別テーマで既存テーマ一致レコードを上書きしない", overwrittenExisting)

        val insertedGoals = plan.upsertItems.filter { it.id == 0L }.map { it.goal }
        assertTrue("新テーマは新規追加される", insertedGoals.contains("仕事: 新テーマ"))
    }

    private fun role(id: Long, name: String, order: Int): RoleEntity = RoleEntity(
        id = id,
        name = name,
        category = "General",
        icon = null,
        order = order,
    )

    private fun theme(
        id: Long,
        title: String,
        tagsCsv: String? = null,
        priority: Int = 1,
    ): WeeklyThemeEntity = WeeklyThemeEntity(
        id = id,
        guidelineId = 1,
        title = title,
        tagsCsv = tagsCsv,
        priority = priority,
        notes = null,
    )
}
