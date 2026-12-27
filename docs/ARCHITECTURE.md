# Architecture

The library has six source files in `src/main/kotlin/io/github/trysac/coroutine_leak_detector/`.

- `LeakDetector.kt`: the `LeakDetector` object. It owns the lifecycle of `DebugProbes` with a reference count: the first holder installs the probes when they are not already installed, and the last release removes them only if this object installed them. `check` takes a baseline of coroutine identifiers, runs the block, and then returns the coroutines that are not in the baseline, are not completed, and whose `CoroutineName` is not ignored. Leaks are polled every 5 ms until the grace period ends, and the check returns at once when none is left.
- `CoroutineLeakExtension.kt`: the JUnit 5 extension. It acquires the probes before all tests and releases them after all tests. Before each test it records the baseline and the ignored names, read from `@AllowLeaks` on the method and on the class. After each test it computes the leaks and either throws `CoroutineLeakError` or, when the test already failed, adds the error to the failure with `addSuppressed`.
- `AllowLeaks.kt`: the annotation that lists coroutine names to ignore.
- `CoroutineLeakError.kt`: the error type, with the `leaks` list and the `COROUTINE_LEAK` code. It formats the message with the limits of 20 listed coroutines and 100 characters per name.
- `LeakedCoroutine.kt`: the data class for one leaked coroutine.
- `Frames.kt`: the internal function that picks the first stack frame whose class name does not start with `kotlinx.coroutines` or `_COROUTINE`.

The `sequenceNumber` field of `LeakedCoroutine` holds `System.identityHashCode` of the coroutine's `Job`. It identifies a coroutine within the baseline comparison, but it is not a creation counter: it is not guaranteed to be unique or to increase with creation order, so the leaks in an error are sorted by it and not by creation time.

The extension is tested by running sample classes with the JUnit Launcher and reading the result; see [TESTING.md](TESTING.md).