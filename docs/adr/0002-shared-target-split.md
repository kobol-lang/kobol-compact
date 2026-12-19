# ADR-0002: Shared core and target adapters

Status: Accepted. Date: 2026-11-27.

## Decision

Common Kotlin sources live under `common/` in package `org.kobol_lang.compact.*`.
Gradle compiles those sources twice, once per target toolchain. Both targets
read a generated `org.kobol_lang.compact.BuildInfo` object for identity, bytecode
level, dependency versions, and transport defaults.

Target-specific code lives under `targets/j8/` and `targets/j17/`. Facades are
thin `main` entry points in `org.kobol_lang8` and `org.kobol_lang17`.

## Target profile

| Item | j8 | j17 |
| --- | --- | --- |
| Toolchain | 8 | 17 |
| Bytecode major | 52 | 61 |
| CLI | `kobol-8` | `kobol-17` |
| Compiler jar | `kobolc-8.jar` | `kobolc-17.jar` |
| Plugin id | `org.kobol_lang8` | `org.kobol_lang17` |
| HTTP default | `HttpURLConnection` | `java.net.http.HttpClient` |
| PATCH default | `POST` + override header | direct `PATCH` |
| Javalin | 4.6.8 | 7.2.2 |
| H2 | 1.4.200 | 2.2.224 |
| LSP4J | 0.20.1 | 0.23.1 |

OkHttp stays at 4.12.0 because it is the latest release that still targets
Java 8. MongoDB 5.15.0, Jedis 8.1.0, SLF4J 2.0.20, ASM 9.11.1, and Kotlin
2.4.21 are shared.

## Reasons

- Single-source compiler logic keeps parser, type checker, and ASM emission in
  lockstep.
- Generated `BuildInfo` avoids string rewriting at build time.
- Target adapters isolate API breaks in Javalin, HTTP clients, and server route
  registration.
- Facades give each distribution its own CLI class without duplicating language
  code.

## Consequences

A change to common code must pass both toolchains. New target-only APIs require
a target source file plus a `BuildInfo` switch, never a conditional on the host
JDK in common code. The bytecode gate checks all shipped jars and rejects any
class above the target major version.
