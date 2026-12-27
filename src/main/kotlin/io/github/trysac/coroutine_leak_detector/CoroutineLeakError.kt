package io.github.trysac.coroutine_leak_detector

private const val MAX_LISTED = 20
private const val MAX_NAME = 100

private fun describe(leaks: List<LeakedCoroutine>): String {
    val blocks =
        leaks.take(MAX_LISTED).map {
            "- coroutine \"${it.name.take(
                MAX_NAME,
            )}\"\n    state: ${it.state}\n    created at: ${it.creationFrame ?: "unknown"}"
        }
    val more = if (leaks.size > MAX_LISTED) "\n... and ${leaks.size - MAX_LISTED} more" else ""
    return "${leaks.size} coroutine(s) still running at the end of the test:\n" +
        blocks.joinToString("\n") + more
}

/**
 * Thrown when coroutines started during a test are still running at its end.
 */
public class CoroutineLeakError(
    /** The leaked coroutines, in creation order. */
    public val leaks: List<LeakedCoroutine>,
) : AssertionError(describe(leaks)) {
    /** Stable machine-readable code of this error. */
    public val code: String = "COROUTINE_LEAK"
}
