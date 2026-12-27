package io.github.trysac.coroutine_leak_detector

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.debug.CoroutineInfo
import kotlinx.coroutines.debug.DebugProbes
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Finds coroutines that were started and are still running. Uses `DebugProbes`, installed once for
 * all holders and removed when the last holder releases it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public object LeakDetector {
    /** Default time to wait for coroutines that are ending. */
    public val DEFAULT_GRACE_PERIOD: Duration = 200.milliseconds

    private const val POLL_MILLIS = 5L
    private val lock = Any()
    private var holders = 0
    private var owned = false

    /** Takes a hold on the debug probes, installing them for the first holder. */
    public fun acquire() {
        synchronized(lock) {
            if (holders == 0 && !DebugProbes.isInstalled) {
                DebugProbes.install()
                owned = true
            }
            holders++
        }
    }

    /** Releases a hold; the last release removes the probes when this object installed them. */
    public fun release() {
        synchronized(lock) {
            if (holders > 0) {
                holders--
                if (holders == 0 && owned) {
                    DebugProbes.uninstall()
                    owned = false
                }
            }
        }
    }

    /**
     * Runs [block] and returns the coroutines started during it that are still running after at
     * most [gracePeriod]. Coroutines named in [ignoredNames] are not reported. Returns at once when
     * none is left.
     *
     * @throws IllegalArgumentException when [gracePeriod] is negative
     */
    public fun check(
        gracePeriod: Duration = DEFAULT_GRACE_PERIOD,
        ignoredNames: Set<String> = emptySet(),
        block: () -> Unit,
    ): List<LeakedCoroutine> {
        require(!gracePeriod.isNegative()) { "gracePeriod must not be negative" }
        acquire()
        try {
            val baseline = snapshot()
            block()
            return leaksSince(baseline, ignoredNames, gracePeriod)
        } finally {
            release()
        }
    }

    internal fun snapshot(): Set<Long> = DebugProbes.dumpCoroutinesInfo().map { it.sequenceNumber }.toSet()

    internal fun leaksSince(
        baseline: Set<Long>,
        ignored: Set<String>,
        grace: Duration,
    ): List<LeakedCoroutine> {
        val deadline = System.nanoTime() + grace.inWholeNanoseconds
        var leaks = collect(baseline, ignored)
        while (leaks.isNotEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(POLL_MILLIS)
            leaks = collect(baseline, ignored)
        }
        return leaks
    }

    private fun collect(
        baseline: Set<Long>,
        ignored: Set<String>,
    ): List<LeakedCoroutine> =
        DebugProbes
            .dumpCoroutinesInfo()
            .filter { it.sequenceNumber !in baseline }
            .filter { it.job?.isCompleted != true }
            .filter { it.context[CoroutineName]?.name !in ignored }
            .sortedBy { it.sequenceNumber }
            .map { toLeak(it) }

    private val CoroutineInfo.sequenceNumber: Long
        get() = System.identityHashCode(job).toLong()

    private fun toLeak(info: CoroutineInfo): LeakedCoroutine {
        val seq = info.sequenceNumber
        return LeakedCoroutine(
            name = info.context[CoroutineName]?.name ?: "coroutine#$seq",
            state = info.state.name,
            creationFrame = firstUserFrame(info.creationStackTrace) ?: firstUserFrame(info.lastObservedStackTrace()),
            sequenceNumber = seq,
        )
    }
}
