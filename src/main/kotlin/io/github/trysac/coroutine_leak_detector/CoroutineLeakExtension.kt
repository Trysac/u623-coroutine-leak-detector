package io.github.trysac.coroutine_leak_detector

import org.junit.jupiter.api.extension.AfterAllCallback
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.platform.commons.support.AnnotationSupport
import kotlin.time.Duration.Companion.milliseconds

private const val STATE_KEY = "leak-state"

private class RunState(
    val baseline: Set<Long>,
    val ignored: Set<String>,
)

/**
 * JUnit 5 extension that fails a test with [CoroutineLeakError] when coroutines started in it are
 * still running at its end. When the test already failed, the leak is added with `addSuppressed`
 * and the first error is kept. Tests run in parallel are not supported.
 *
 * @param gracePeriodMillis time to wait for coroutines that are ending, 200 ms by default
 */
public class CoroutineLeakExtension
    @JvmOverloads
    constructor(
        private val gracePeriodMillis: Long = 200,
    ) : BeforeAllCallback,
        AfterAllCallback,
        BeforeEachCallback,
        AfterEachCallback {
        override fun beforeAll(context: ExtensionContext) {
            LeakDetector.acquire()
        }

        override fun afterAll(context: ExtensionContext) {
            LeakDetector.release()
        }

        override fun beforeEach(context: ExtensionContext) {
            val ignored = allowedNames(context)
            LeakDetector.acquire()
            store(context).put(STATE_KEY, RunState(LeakDetector.snapshot(), ignored))
        }

        override fun afterEach(context: ExtensionContext) {
            val store = store(context)
            val state = store.remove(STATE_KEY, RunState::class.java) ?: return
            val failure = context.executionException.orElse(null)
            try {
                val leaks = LeakDetector.leaksSince(state.baseline, state.ignored, gracePeriodMillis.milliseconds)
                report(leaks, failure)
            } finally {
                LeakDetector.release()
            }
        }

        private fun report(
            leaks: List<LeakedCoroutine>,
            failure: Throwable?,
        ) {
            if (leaks.isEmpty()) return
            val error = CoroutineLeakError(leaks)
            if (failure == null) throw error
            failure.addSuppressed(error)
        }

        private fun store(context: ExtensionContext): ExtensionContext.Store =
            context.getStore(ExtensionContext.Namespace.create(CoroutineLeakExtension::class.java))

        private fun allowedNames(context: ExtensionContext): Set<String> {
            val onMethod =
                context.testMethod.orElse(null)?.let {
                    AnnotationSupport.findAnnotation(it, AllowLeaks::class.java).orElse(null)
                }
            val onClass =
                context.testClass.orElse(null)?.let {
                    AnnotationSupport.findAnnotation(it, AllowLeaks::class.java).orElse(null)
                }
            return listOfNotNull(onMethod, onClass)
                .flatMap { annotation ->
                    require(annotation.value.isNotEmpty()) { "@AllowLeaks needs at least one coroutine name" }
                    annotation.value.asList()
                }.toSet()
        }
    }
