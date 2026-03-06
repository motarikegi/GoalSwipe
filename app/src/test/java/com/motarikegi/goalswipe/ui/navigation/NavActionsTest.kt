package com.motarikegi.goalswipe.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavActionsTest {

    @Test
    fun `buildTopNavActions when home route keeps 4 fixed actions including roles`() {
        val actions = buildTopNavActions(Routes.Home)

        assertEquals(listOf("今日", "週間", "月間", "役割"), actions.map { it.label })
        assertEquals(
            listOf(Routes.Daily, Routes.Weekly, Routes.Monthly, Routes.Roles),
            actions.map { it.route }
        )
    }

    @Test
    fun `buildTopNavActions when daily route keeps 4 fixed actions including roles`() {
        val actions = buildTopNavActions(Routes.Daily)

        assertEquals(listOf("HOME", "週間", "月間", "役割"), actions.map { it.label })
        assertEquals(
            listOf(Routes.Home, Routes.Weekly, Routes.Monthly, Routes.Roles),
            actions.map { it.route }
        )
    }

    @Test
    fun `buildTopNavActions when weekly route keeps order stable`() {
        val actions = buildTopNavActions(Routes.Weekly)

        assertEquals(listOf("HOME", "今日", "月間", "役割"), actions.map { it.label })
        assertEquals(
            listOf(Routes.Home, Routes.Daily, Routes.Monthly, Routes.Roles),
            actions.map { it.route }
        )
    }

    @Test
    fun `buildTopNavActions when monthly route keeps order stable`() {
        val actions = buildTopNavActions(Routes.Monthly)

        assertEquals(listOf("HOME", "今日", "週間", "役割"), actions.map { it.label })
        assertEquals(
            listOf(Routes.Home, Routes.Daily, Routes.Weekly, Routes.Roles),
            actions.map { it.route }
        )
    }

    @Test
    fun `buildTopNavActions when roles route keeps order stable`() {
        val actions = buildTopNavActions(Routes.Roles)

        assertEquals(listOf("HOME", "今日", "週間", "月間"), actions.map { it.label })
        assertEquals(
            listOf(Routes.Home, Routes.Daily, Routes.Weekly, Routes.Monthly),
            actions.map { it.route }
        )
    }

    @Test
    fun `buildTopNavActions when unknown route returns default navigation list`() {
        val actions = buildTopNavActions("unknown")

        assertEquals(5, actions.size)
        assertEquals(listOf("HOME", "今日", "週間", "月間", "役割"), actions.map { it.label })
    }

    @Test
    fun `buildTopNavActions trims route and handles blank as default`() {
        val spacedActions = buildTopNavActions("  ${Routes.Home}  ")
        val blankActions = buildTopNavActions("   ")

        assertEquals(listOf("今日", "週間", "月間", "役割"), spacedActions.map { it.label })
        assertTrue(blankActions.isNotEmpty())
        assertEquals("HOME", blankActions.first().label)
    }
}