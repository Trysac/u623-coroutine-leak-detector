# Project record

## Objective

Fail a JUnit 5 test when coroutines started inside it are still running at the end, and name where each one was created, so that a leaked coroutine is reported in the test that leaked it.

## Scope

- In scope: the JUnit 5 extension `CoroutineLeakExtension`, the annotation `AllowLeaks`, the `LeakDetector` check for use without JUnit, the `LeakedCoroutine` data class and the `CoroutineLeakError` error, as documented in [README.md](../README.md) and tested.
- Out of scope: thread leaks, JUnit 4, Android instrumented tests, parallel test execution, and anything that needs dependencies or I/O beyond the declared ones.

## Timeline

| Date | Event                                                 |
| ---- | ----------------------------------------------------- |
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric                  | Value               |
| ----------------------- | ------------------- |
| Tokens (input / output) | 419202 / 55995      |
| Hours (human)           | pending measurement |
| Cost (USD)              | 0.4456              |
