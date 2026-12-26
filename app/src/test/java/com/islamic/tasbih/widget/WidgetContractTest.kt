package com.islamic.tasbih.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetContractTest {

    @Test
    fun `widget broadcast actions are unique and properly namespaced`() {
        val actions = setOf(
            PrayerTimesWidgetProvider.ACTION_REFRESH_PRAYERS,
            TasbihWidgetProvider.ACTION_TASBIH_INCREMENT,
            TasbihWidgetProvider.ACTION_TASBIH_RESET,
            WorshipDashboardWidgetProvider.ACTION_REFRESH_DASHBOARD
        )
        assertEquals(4, actions.size)
        assertTrue(actions.all { it.startsWith("com.islamic.tasbih.widget.") })
    }
}
