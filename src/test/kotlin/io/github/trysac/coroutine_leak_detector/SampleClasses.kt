package io.github.trysac.coroutine_leak_detector

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.debug.DebugProbes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfSystemProperty
import org.junit.jupiter.api.extension.ExtendWith
import java.util.concurrent.ConcurrentLinkedQueue

/** Jobs started by sample classes, cancelled by the harness. */
object SampleJobs {
    private val jobs = ConcurrentLinkedQueue<Job>()

    fun add(job: Job) {
        jobs.add(job)
    }

    fun cancelAll() {
        jobs.forEach { it.cancel() }
        jobs.clear()
    }
}

@EnabledIfSystemProperty(named = "leak.sample", matches = "true")
@ExtendWith(CoroutineLeakExtension::class)
@OptIn(DelicateCoroutinesApi::class)
class LeakySample {
    @Test
    fun leaks() {
        SampleJobs.add(GlobalScope.launch { delay(60_000) })
    }
}

@EnabledIfSystemProperty(named = "leak.sample", matches = "true")
@ExtendWith(CoroutineLeakExtension::class)
class CleanSample {
    @Test
    fun blocking() {
        runBlocking { delay(10) }
    }

    @Test
    fun virtualTime() {
        runTest { delay(1000) }
    }
}

@EnabledIfSystemProperty(named = "leak.sample", matches = "true")
@ExtendWith(CoroutineLeakExtension::class)
@OptIn(DelicateCoroutinesApi::class)
class AllowedSample {
    @Test
    @AllowLeaks("cache-refresh")
    fun allowed() {
        SampleJobs.add(GlobalScope.launch(CoroutineName("cache-refresh")) { delay(60_000) })
    }

    @Test
    @AllowLeaks("cache-refresh")
    fun otherName() {
        SampleJobs.add(GlobalScope.launch(CoroutineName("other")) { delay(60_000) })
    }
}

@EnabledIfSystemProperty(named = "leak.sample", matches = "true")
@ExtendWith(CoroutineLeakExtension::class)
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EmptyAllowSample {
    @Test
    @AllowLeaks()
    fun empty() {
        check(DebugProbes.isInstalled)
    }
}

@EnabledIfSystemProperty(named = "leak.sample", matches = "true")
@ExtendWith(CoroutineLeakExtension::class)
@OptIn(DelicateCoroutinesApi::class)
class FailingSample {
    @Test
    fun failsAndLeaks() {
        SampleJobs.add(GlobalScope.launch { delay(60_000) })
        error("boom")
    }
}

@EnabledIfSystemProperty(named = "leak.sample", matches = "true")
@ExtendWith(CoroutineLeakExtension::class)
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProbeSample {
    @Test
    fun first() {
        assertTrue(DebugProbes.isInstalled)
    }

    @Test
    fun second() {
        assertTrue(DebugProbes.isInstalled)
    }
}
