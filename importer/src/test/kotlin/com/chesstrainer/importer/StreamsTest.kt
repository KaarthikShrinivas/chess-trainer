package com.chesstrainer.importer

import kotlin.test.Test
import kotlin.test.assertEquals

class StreamsTest {
    @Test
    fun readsAtMostOneByteOverTheLimit() {
        val data = ByteArray(20_000) { it.toByte() }
        assertEquals(20_000, data.inputStream().readAtMost(50_000).size)
        assertEquals(10_001, data.inputStream().readAtMost(10_000).size)
        assertEquals(20_000, data.inputStream().readAtMost(20_000).size)
    }
}
