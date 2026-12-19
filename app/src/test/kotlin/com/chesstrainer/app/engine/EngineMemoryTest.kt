package com.chesstrainer.app.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class EngineMemoryTest {
    private val gb = 1024L * 1024 * 1024

    @Test
    fun hashFollowsPhoneMemory() {
        assertEquals(16, EngineMemory.hashMbFor(isLowRam = true, totalBytes = 8 * gb))
        assertEquals(32, EngineMemory.hashMbFor(isLowRam = false, totalBytes = 4 * gb))
        assertEquals(64, EngineMemory.hashMbFor(isLowRam = false, totalBytes = 8 * gb))
    }
}
