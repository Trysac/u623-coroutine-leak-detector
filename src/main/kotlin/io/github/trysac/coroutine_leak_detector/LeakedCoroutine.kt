package io.github.trysac.coroutine_leak_detector

/**
 * A coroutine that was still running when a check ended.
 */
public data class LeakedCoroutine(
    /** The `CoroutineName`, or `coroutine#<sequence>` when the coroutine has no name. */
    val name: String,
    /** The debug state, such as `SUSPENDED`, `RUNNING` or `CREATED`. */
    val state: String,
    /** The first creation frame outside `kotlinx.coroutines`, or null when none is known. */
    val creationFrame: String?,
    /** The debug sequence number, unique and increasing in creation order. */
    val sequenceNumber: Long,
)
