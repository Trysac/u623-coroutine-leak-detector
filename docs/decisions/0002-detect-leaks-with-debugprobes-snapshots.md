# Detect leaks with DebugProbes snapshots

Status: accepted (generated, pending human review)

## Context

A coroutine left running by one test breaks later tests and the report blames the wrong one. We need to know which coroutines were started during a test and where.

## Decision

Install kotlinx-coroutines DebugProbes once (reference counted) and compare dumpCoroutinesInfo sequence numbers before and after each test, polling for a grace period. Report through a JUnit 5 extension and a framework-free LeakDetector.

## Consequences

Creation frames and states come for free, and earlier coroutines are excluded precisely. The probes are JVM-wide, so parallel tests are unsupported, and a dynamic agent warning may need a JVM flag on recent JDKs.
