package com.mibo.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomBarSettingsGuardTest {

    @Test
    fun reachable_whenProfileOrSettingsPresent() {
        val horizontal = listOf(BottomBarItem.Messages, BottomBarItem.Feed)
        val vertical = listOf(BottomBarItem.Publish, BottomBarItem.Profile)
        val result = BottomBarItem.ensureSettingsReachable(horizontal, vertical)
        assertEquals(horizontal, result.first)
        assertEquals(vertical, result.second)
    }

    @Test
    fun repairs_whenBothHidden() {
        val horizontal = listOf(BottomBarItem.Messages, BottomBarItem.Feed, BottomBarItem.Search)
        val vertical = listOf(BottomBarItem.Publish)
        val result = BottomBarItem.ensureSettingsReachable(horizontal, vertical)
        assertEquals(horizontal, result.first)
        assertTrue(BottomBarItem.Settings in result.second)
    }

    @Test
    fun repairs_whenVerticalEmpty() {
        val horizontal = listOf(BottomBarItem.Feed)
        val result = BottomBarItem.ensureSettingsReachable(horizontal, emptyList())
        assertTrue(BottomBarItem.Settings in result.second)
    }

    @Test
    fun repairs_whenVerticalFull() {
        val horizontal = listOf(BottomBarItem.Feed)
        val vertical = listOf(
            BottomBarItem.Messages,
            BottomBarItem.Search,
            BottomBarItem.Publish,
            BottomBarItem.Notifications,
            BottomBarItem.Topic,
            BottomBarItem.Nearby,
            BottomBarItem.Favorites,
            BottomBarItem.History,
        )
        val result = BottomBarItem.ensureSettingsReachable(horizontal, vertical)
        assertEquals(BottomBarItem.VerticalMaxCount, result.second.size)
        assertTrue(BottomBarItem.Settings in result.second)
    }
}
