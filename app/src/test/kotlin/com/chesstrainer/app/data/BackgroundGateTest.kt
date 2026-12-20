package com.chesstrainer.app.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundGateTest {

    @Test
    fun backgroundWorkWaitsWhileHeld() = runTest {
        val gate = BackgroundGate()
        val lease = gate.hold()
        var passed = false
        launch {
            gate.awaitOpen()
            passed = true
        }
        runCurrent()
        assertFalse(passed)
        lease.close()
        lease.close() // closing twice must not open a second hold
        runCurrent()
        assertTrue(passed)
        assertFalse(gate.isHeld)
    }
}
