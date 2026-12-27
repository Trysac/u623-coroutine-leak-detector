# Testing

## Running

```sh
java scripts/Gradle.java test   # JUnit 5 and jqwik tests
java scripts/Check.java         # the local gates
```

## Test files

All tests are in `src/test/kotlin/io/github/trysac/coroutine_leak_detector/`.

- `CoroutineLeakExtensionTest.kt`: runs the sample classes with the JUnit Launcher (`SummaryGeneratingListener`) and reads the summary. It checks that a leaking test fails with `CoroutineLeakError` and code `COROUTINE_LEAK`, that normally ending coroutines are not reported, that `@AllowLeaks` ignores only the named coroutines, that an empty `@AllowLeaks` is refused with `IllegalArgumentException`, that an existing failure is kept with the leak suppressed, and that `DebugProbes` is installed once and removed after the class.
- `LeakDetectorTest.kt`: tests `LeakDetector.check` directly. It covers the returned name, state and creation frame; the generated name of an unnamed coroutine; a coroutine ending within the grace period; an immediate return when nothing is left; ignored names; coroutines started before the check; a negative grace period being refused; `release` without `acquire`; the 20-block limit of the error message; and the frame filter. One test calls `addSuppressed` directly on an exception and does not exercise the extension.
- `FramePropertiesTest.kt`: a jqwik property test that the first user frame is chosen over internal `kotlinx.coroutines` frames.
- `SampleClasses.kt`: the fixtures run by the Launcher test (`LeakySample`, `CleanSample`, `AllowedSample`, `EmptyAllowSample`, `FailingSample`, `ProbeSample`) and the `SampleJobs` holder that cancels their jobs. Each sample class is enabled only when the system property `leak.sample` is `true`, which the Launcher test sets for the run and clears afterwards, so the samples do not run in a normal test pass.

The repository has no resource fixtures and no tests tagged as conformance tests.

## Policy

- Tests exercise the public API and assert returned values, thrown exceptions and their messages.
- Property tests state invariants with jqwik `@Property`.
- Tests are deterministic and use no network.
- Tests in `LeakDetectorTest` use short grace periods or `Duration.ZERO`; a few wait for coroutines that are launched on `GlobalScope`, so they depend on timing within the grace period.