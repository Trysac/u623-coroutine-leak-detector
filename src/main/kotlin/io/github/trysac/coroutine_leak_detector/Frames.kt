package io.github.trysac.coroutine_leak_detector

private val INTERNAL_PREFIXES = listOf("kotlinx.coroutines", "_COROUTINE")

/** Returns the first frame of [trace] that is not inside `kotlinx.coroutines`, or null. */
internal fun firstUserFrame(trace: List<StackTraceElement>): String? =
    trace.firstOrNull { frame -> INTERNAL_PREFIXES.none { frame.className.startsWith(it) } }?.toString()
