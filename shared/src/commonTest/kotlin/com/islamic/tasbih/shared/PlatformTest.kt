package com.islamic.tasbih.shared

import kotlin.test.Test
import kotlin.test.assertTrue

class PlatformTest {
    @Test
    fun `platform name and clock are non-empty`() {
        assertTrue(platformName().isNotBlank())
        assertTrue(currentTimeMillis() > 0L)
    }
}
