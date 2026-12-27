package io.github.trysac.coroutine_leak_detector

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.constraints.AlphaChars
import net.jqwik.api.constraints.StringLength
import org.junit.jupiter.api.Assertions.assertTrue

/** Property tests of the frame filter. */
class FramePropertiesTest {
    @Property
    fun userFrameIsChosenOverInternalOnes(
        @ForAll @AlphaChars @StringLength(min = 1, max = 10) name: String,
    ) {
        val trace =
            listOf(
                StackTraceElement("kotlinx.coroutines.$name", "m", "A.kt", 1),
                StackTraceElement("app.$name", "m", "B.kt", 2),
            )
        assertTrue(firstUserFrame(trace).orEmpty().startsWith("app.$name"))
    }
}
