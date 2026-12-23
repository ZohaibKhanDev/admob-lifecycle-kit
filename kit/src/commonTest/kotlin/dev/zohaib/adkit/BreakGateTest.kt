package dev.zohaib.adkit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BreakGateTest {
    private val gate = BreakGate(100)
    private val events = mutableListOf<Outcome>()
    private fun attempt(key: String, time: Long, active: Boolean = true, loaded: Long? = 0) =
        gate.begin(key, time, active, loaded) { events.add(it) }

    @Test fun duplicateAndLateCallbacks() {
        val first = assertNotNull(attempt("a", 0))
        assertNull(attempt("b", 1))
        gate.finish(first, Outcome.FAILED, 2)
        assertNull(attempt("a", 3))
        val second = assertNotNull(attempt("b", 4))
        gate.finish(first, Outcome.DISMISSED, 5)
        gate.finish(second, Outcome.DISMISSED, 6)
        gate.finish(second, Outcome.FAILED, 7)
        assertEquals(listOf(Outcome.FAILED, Outcome.DISMISSED), events)
    }

    @Test fun skippedBreaks() {
        attempt("a", 0, false)
        attempt("b", 0, loaded = null)
        attempt("b", 1, loaded = null)
        attempt("c", BreakGate.MAX_AGE)
        assertEquals(listOf(Outcome.INACTIVE, Outcome.NOT_READY, Outcome.EXPIRED), events)
    }

    @Test fun cooldownBoundary() {
        gate.finish(assertNotNull(attempt("a", 0)), Outcome.DISMISSED, 5)
        assertNull(attempt("b", 104))
        assertEquals(Outcome.COOLDOWN, events.last())
        assertNotNull(attempt("c", 105))
    }

    @Test fun ownerCleared() {
        val token = assertNotNull(attempt("a", 0))
        gate.clear()
        gate.finish(token, Outcome.DISMISSED, 1)
        assertTrue(events.isEmpty())
    }

    @Test fun customMaxAge() {
        val short = BreakGate(0, maxAgeMs = 10)
        short.begin("a", 10, true, 0) { events.add(it) }
        assertNotNull(short.begin("b", 19, true, 10) { events.add(it) })
        assertEquals(listOf(Outcome.EXPIRED), events)
    }
}
