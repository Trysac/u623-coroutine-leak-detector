package io.github.trysac.coroutine_leak_detector

import kotlinx.coroutines.debug.DebugProbes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.platform.engine.discovery.DiscoverySelectors.selectClass
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder
import org.junit.platform.launcher.core.LauncherFactory
import org.junit.platform.launcher.listeners.SummaryGeneratingListener
import org.junit.platform.launcher.listeners.TestExecutionSummary

/** Runs sample classes with the JUnit Launcher and reads the result. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CoroutineLeakExtensionTest {
    private fun run(type: Class<*>): TestExecutionSummary {
        System.setProperty("leak.sample", "true")
        try {
            val request = LauncherDiscoveryRequestBuilder.request().selectors(selectClass(type)).build()
            val listener = SummaryGeneratingListener()
            LauncherFactory.create().execute(request, listener)
            return listener.summary
        } finally {
            System.clearProperty("leak.sample")
            SampleJobs.cancelAll()
        }
    }

    private fun failureOf(
        summary: TestExecutionSummary,
        method: String,
    ): Throwable = summary.failures.single { it.testIdentifier.displayName.startsWith(method) }.exception

    @Test
    fun leakFailsTestWithBlockPerCoroutine() {
        val summary = run(LeakySample::class.java)
        assertEquals(1, summary.failures.size)
        val error = summary.failures[0].exception
        assertTrue(error is CoroutineLeakError)
        val message = error.message.orEmpty()
        assertTrue(message.contains("SUSPENDED"), message)
        assertTrue(message.contains("LeakySample"), message)
        assertEquals("COROUTINE_LEAK", (error as CoroutineLeakError).code)
    }

    @Test
    fun normallyEndingCoroutinesAreNeverReported() {
        val summary = run(CleanSample::class.java)
        assertEquals(2, summary.testsSucceededCount)
        assertEquals(0, summary.failures.size)
    }

    @Test
    fun allowLeaksIgnoresNamedCoroutinesOnly() {
        val summary = run(AllowedSample::class.java)
        assertEquals(1, summary.testsSucceededCount)
        assertEquals(1, summary.failures.size)
        assertTrue(failureOf(summary, "otherName") is CoroutineLeakError)
        assertTrue(failureOf(summary, "otherName").message.orEmpty().contains("other"))
    }

    @Test
    fun emptyAllowLeaksIsRefused() {
        val summary = run(EmptyAllowSample::class.java)
        assertTrue(failureOf(summary, "empty") is IllegalArgumentException)
    }

    @Test
    fun existingFailureIsKeptAndLeakIsSuppressed() {
        val summary = run(FailingSample::class.java)
        val error = summary.failures.single().exception
        assertTrue(error is IllegalStateException)
        assertEquals("boom", error.message)
        assertTrue(error.suppressed.any { it is CoroutineLeakError })
    }

    @Test
    fun probesAreInstalledOnceAndRemovedAfterTheClass() {
        assertFalse(DebugProbes.isInstalled)
        val summary = run(ProbeSample::class.java)
        assertEquals(2, summary.testsSucceededCount)
        assertFalse(DebugProbes.isInstalled)
    }
}
