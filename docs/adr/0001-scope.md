# ADR-0001: Compact repository scope

Status: Accepted. Date: 2026-11-27.

## Decision

Ship exactly two distributions from one repository: `kobol-8` and `kobol-17`.
The repository is named `kobol-compact`. The Java 21 line stays in `kobol/` and
is out of scope.

Each distribution owns its CLI name, Gradle plugin id, Maven coordinates,
runtime adapters, and emitted classfile version. Tutorial publishing is
deferred. Lesson material stays outside the tracked repository and enters no
release archive.

## Reasons

- Two targets keep identity and dependency pins unambiguous.
- `kobol-platform` overstates the scope. This repo packages two LTS lines, not a
  runtime platform.
- `kobol-compat` implies a compatibility layer. The emitted language surface is
  the same; only adapters differ.
- `kobol-lts` hides the Java 17 line and conflicts with the separate 21 line.
- One shared source tree prevents identity drift between targets.

## Non-goals

No Java 11 distribution, annotations, MRJAR, native image, jlink, JRE bundle,
tutorial publishing, or sibling-repository reads. Virtual threads remain a Java
21 feature. The Java 8 `startVirtual` name is a platform-thread compatibility
shim.

## Consequences

Builds must prove both targets independently: unit tests, bytecode major gate,
and JVM smoke tests on floor and forward JVMs. Target identity comes from
generated `BuildInfo`, not from a source-rewrite plugin.
