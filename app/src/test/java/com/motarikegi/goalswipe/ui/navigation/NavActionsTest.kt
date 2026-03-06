package com.motarikegi.goalswipe.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavActionsTest {

    @Test
    fun `buildTopNavActions keeps unified ordering regardless of current route`() {
        val actions = buildTopNavActions(Routes.Weekly)

        assertEquals(
            listOf("HOME", "今日", "週間", "月間", "ガント", "役割", "管理"),
            actions.map { it.label }
        )
        assertEquals(
            listOf(
                Routes.Home,
                Routes.Daily,
                Routes.Weekly,
                Routes.Monthly,
                Routes.MonthlyGantt,
                Routes.Roles,
                Routes.Milestones,
            ),
            actions.map { it.route }
        )
    }

    @Test
    fun `buildTopNavActions returns same list for unknown and blank routes`() {
        val unknownActions = buildTopNavActions("unknown")
        val blankActions = buildTopNavActions("   ")

        assertEquals(7, unknownActions.size)
        assertEquals(unknownActions.map { it.route }, blankActions.map { it.route })
        assertTrue(blankActions.isNotEmpty())
        assertEquals("HOME", blankActions.first().label)
    }
}
