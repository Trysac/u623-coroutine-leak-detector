package io.github.trysac.coroutine_leak_detector

/** Text helpers of this library. */
public object Text {
    /**
     * Trims surrounding whitespace and lower-cases [input].
     *
     * @throws BlankInputException when nothing is left after trimming, instead of an empty string
     */
    public fun normalize(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            throw BlankInputException()
        }
        return trimmed.lowercase()
    }
}
