package io.github.trysac.coroutine_leak_detector

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.debug.DebugProbes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Tests of the detector, the error and the frame filter. */
@OptIn(DelicateCoroutinesApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LeakDetectorTest {
    @AfterEach
    fun cleanUp() {
        SampleJobs.cancelAll()
    }

    @Test
    fun checkReturnsLeakedCoroutine() {
        val leaks = LeakDetector.check { SampleJobs.add(GlobalScope.launch(CoroutineName("x")) { delay(60_000) }) }
        assertEquals(1, leaks.size)
        assertEquals("x", leaks[0].name)
        assertEquals("SUSPENDED", leaks[0].state)
        assertTrue(leaks[0].creationFrame.orEmpty().contains("LeakDetectorTest"))
        assertFalse(DebugProbes.isInstalled)
    }

    @Test
    fun unnamedCoroutineGetsGeneratedName() {
        val leaks = LeakDetector.check { SampleJobs.add(GlobalScope.launch { delay(60_000) }) }
        assertTrue(leaks.single().name.startsWith("coroutine#"))
    }

    @Test
    fun endingCoroutineWithinGraceIsNotReported() {
        val leaks = LeakDetector.check { GlobalScope.launch { delay(50) } }
        assertTrue(leaks.isEmpty())
    }

    @Test
    fun returnsAtOnceWhenNothingIsLeft() {
        val start = System.nanoTime()
        val leaks = LeakDetector.check(gracePeriod = 30.seconds) { }
        assertTrue(leaks.isEmpty())
        assertTrue(System.nanoTime() - start < 10_000_000_000L)
    }

    @Test
    fun ignoredNamesAreSkipped() {
        val leaks =
            LeakDetector.check(Duration.ZERO, setOf("cache-refresh")) {
                SampleJobs.add(GlobalScope.launch(CoroutineName("cache-refresh")) { delay(60_000) })
            }
        assertTrue(leaks.isEmpty())
    }

    @Test
    fun coroutinesExistingBeforeAreNotReported() {
        LeakDetector.acquire()
        try {
            SampleJobs.add(GlobalScope.launch { delay(60_000) })
            assertTrue(LeakDetector.check(Duration.ZERO) { }.isEmpty())
        } finally {
            LeakDetector.release()
        }
    }

    @Test
    fun checkBlockReturnsListOfLeakedCoroutine() {
        // `LeakDetector.check { block }` returns `List<LeakedCoroutine>`, without JUnit.
        val leaks: List<LeakedCoroutine> = LeakDetector.check { }
        assertTrue(leaks.isEmpty())
    }

    @Test
    fun existingFailureGetsLeakViaAddSuppressed() {
        // Same as the Launcher-based extension test; EngineTestKit is not a dependency.
        val first = IllegalStateException("first")
        first.addSuppressed(CoroutineLeakError(listOf(LeakedCoroutine("a", "SUSPENDED", null, 1))))
        assertTrue(first.suppressed.single() is CoroutineLeakError)
    }

    @Test
    fun negativeGraceIsRefused() {
        assertThrows<IllegalArgumentException> { LeakDetector.check(gracePeriod = (-1).seconds) { } }
    }

    @Test
    fun releaseWithoutAcquireIsHarmless() {
        LeakDetector.release()
        assertFalse(DebugProbes.isInstalled)
    }

    @Test
    fun errorListsAtMostTwentyBlocks() {
        val leaks = (1..25).map { LeakedCoroutine("c$it", "RUNNING", null, it.toLong()) }
        val message = CoroutineLeakError(leaks).message.orEmpty()
        assertTrue(message.contains("25 coroutine(s)"))
        assertTrue(message.contains("and 5 more"))
        assertTrue(message.contains("created at: unknown"))
        assertFalse(message.contains("c25"))
    }

    @Test
    fun firstUserFrameSkipsCoroutinesInternals() {
        val trace =
            listOf(
                StackTraceElement("kotlinx.coroutines.BuildersKt", "launch", "Builders.kt", 1),
                StackTraceElement("com.acme.Foo", "bar", "Foo.kt", 10),
            )
        assertTrue(firstUserFrame(trace).orEmpty().contains("com.acme.Foo.bar"))
        assertNull(firstUserFrame(emptyList()))
    }
}
