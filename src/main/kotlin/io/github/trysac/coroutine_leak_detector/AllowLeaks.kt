package io.github.trysac.coroutine_leak_detector

/**
 * Makes [CoroutineLeakExtension] ignore coroutines whose `CoroutineName` is one of [value].
 * An empty list of names is refused with an `IllegalArgumentException` when the test starts.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
public annotation class AllowLeaks(
    /** The coroutine names that may outlive the test. */
    vararg val value: String,
)
