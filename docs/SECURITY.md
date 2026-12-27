# Security notes

## Threat model

`io.github.trysac:coroutine-leak-detector` is a library without network or file I/O. It runs inside the test JVM and reads debug information about coroutines through `kotlinx-coroutines-debug`. Its declared dependencies are `kotlinx-coroutines-core` and `kotlinx-coroutines-debug` (1.x), `junit-jupiter-api` and, for tests only, `junit-platform-launcher` and `kotlinx-coroutines-test`.

Defended:

- Leaks are attributed per test: a baseline is taken before each test, so coroutines that existed before it are not reported.
- Reports contain only the coroutine name, its state, its sequence value and the first stack frame outside `kotlinx.coroutines`. They do not contain coroutine arguments or results.
- Error messages are bounded: at most 20 coroutines are listed and each name is cut to 100 characters, which limits the size of logs.
- The library does not deserialize data, start processes or open connections.
- The probes are removed after the last holder releases them, so the library does not leave debug instrumentation installed for the rest of the JVM run.

Not defended:

- Parallel test execution: the probes see every coroutine of the JVM, so a leak can be reported in a test that did not start it.
- Dynamic agent loading: the debug probes load a Java agent at run time. The library does not verify it. A JVM that refuses dynamic agent loading makes the probes fail; trust in the JDK and the classpath is assumed.
- Untrusted coroutine names: a name is copied into the error message after truncation to 100 characters, without escaping line breaks or other control characters.
- Identifier collisions: leaks are compared with `System.identityHashCode` of each coroutine's `Job`. Two coroutines can share that value, so a leak can be hidden by a collision with the baseline.
- Slow shutdown: a coroutine that ends after the grace period is reported as a leak, and a coroutine that ends within it is not, so the grace period changes which leaks are seen.

To report a vulnerability, use the repository's security policy and do not open a public issue.