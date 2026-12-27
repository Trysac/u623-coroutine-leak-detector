# coroutine-leak-detector

A coroutine left running by one test makes another test fail later, and the report blames the wrong one. coroutine-leak-detector fails a JUnit 5 test when coroutines started inside it are still running at the end, and names where each one was created.

## Installation

The package is not published to a registry. Install it from the repository:

```
git clone https://github.com/Trysac/u623-coroutine-leak-detector
cd u623-coroutine-leak-detector
java scripts/Gradle.java publishToMavenLocal
```

The Maven coordinates are `io.github.trysac:coroutine-leak-detector` and the package is `io.github.trysac.coroutine_leak_detector`. It requires Kotlin 2 on Java 21 or newer and kotlinx-coroutines 1.10 or later within 1.x.

## Usage

```kotlin
import io.github.trysac.coroutine_leak_detector.AllowLeaks
import io.github.trysac.coroutine_leak_detector.CoroutineLeakExtension
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@ExtendWith(CoroutineLeakExtension::class)
class MyTest {
    @Test
    @AllowLeaks("cache-refresh")
    fun works() {}
}
```

A test fails with `CoroutineLeakError` when a coroutine started during it is still running at its end. The message has one block per coroutine: its name, its state (such as `SUSPENDED`) and the first creation frame outside `kotlinx.coroutines`. Coroutines that existed before the test are not reported, and `runBlocking` or `runTest` blocks that end normally are never reported. Outside JUnit, `LeakDetector.check { ... }` runs a block and returns the leaked coroutines as a `List<LeakedCoroutine>`.

## Public API

- `CoroutineLeakExtension(gracePeriodMillis: Long = 200)`: JUnit 5 extension, registered with `@ExtendWith`. It holds the debug probes for the test class and checks each test. The grace period is the time waited for coroutines that are ending.
- `@AllowLeaks(vararg value: String)`: on a test method or class, ignores coroutines whose `CoroutineName` is one of the given names. An empty list is refused with `IllegalArgumentException` when the test starts.
- `LeakDetector.check(gracePeriod: Duration = DEFAULT_GRACE_PERIOD, ignoredNames: Set<String> = emptySet(), block: () -> Unit): List<LeakedCoroutine>`: returns at once when no coroutine is left, otherwise polls until the grace period ends. It throws `IllegalArgumentException` when `gracePeriod` is negative.
- `LeakDetector.acquire()` and `LeakDetector.release()`: reference-counted holds on the debug probes, for custom harnesses.
- `LeakedCoroutine(name, state, creationFrame, sequenceNumber)`: `name` is `coroutine#<n>` for an unnamed coroutine; `creationFrame` is null when no frame outside `kotlinx.coroutines` is known.
- `CoroutineLeakError(leaks)`: an `AssertionError`. Its `leaks` property lists the coroutines and its `code` is `COROUTINE_LEAK`. The message lists at most 20 coroutines, truncates each name to 100 characters and ends with `and N more` when there are more.
- When the test already failed, the `CoroutineLeakError` is added with `addSuppressed` to that original failure, which stays the reported error.

## JDK flag

The debug probes load a Java agent dynamically. On recent JDKs the JVM may print a warning about a dynamically loaded Java agent. Add `-XX:+EnableDynamicAgentLoading` to the test JVM arguments to silence it, or if a future JDK refuses dynamic agent loading.

## Limits

Tests run in parallel are not supported, because the debug probes see every coroutine of the JVM. Thread leaks, JUnit 4 and Android instrumented tests are not covered. A coroutine that ends after the grace period is still reported. See [the security notes](docs/SECURITY.md) for the threat model.

## How to verify

```
java scripts/Check.java
java scripts/Gradle.java test
```

The tests use no network.