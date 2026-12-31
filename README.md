<p align="center">
  <img src="https://raw.githubusercontent.com/kobol-lang/kobol/main/assets/logo.svg" alt="Kobol" width="120">
</p>

<h1 align="center">Kobol Compact</h1>

Kobol Compact ships one language on two JVM floors: Java 8 and Java 17. A single
compiler source tree builds both distributions. Target adapters, CLI identity,
and dependency pins are the only differences.

Use this repo when deployment cannot move to Java 21. The Java 21 line lives in
[kobol-lang/kobol](https://github.com/kobol-lang/kobol) and stays separate.

VS Code and Open VSX use the shared
[Kobol Language Support](https://marketplace.visualstudio.com/items?itemName=kobol-lang.kobol-language-support)
extension. Set `kobol.runtimeTarget` to `8` or `17`; the extension selects the
matching Compact compiler and language server. A duplicate Compact extension
is intentionally not published because both tools own the same `.kbl` language.

Kobol (with a K) is inspired by COBOL. It is not COBOL: not a dialect, not source
compatible, and not affiliated with a COBOL vendor or standards body.

## What "compact" means

Compact is scope, not a runtime layer.

- Two distributions: `kobol-8` and `kobol-17`.
- One shared language, compiler, runtime, and stdlib source tree.
- No MRJAR, jlink, native image, JRE bundle, or source rewrite.
- No build step reads a sibling checkout.

## Specification

Language syntax and semantics come from the
[Kobol Language Specification](https://github.com/kobol-lang/kobol/blob/main/docs/LANGUAGE_SPEC.md).
Compact implements that SPEC for older JVMs. It does not define a second
language. When documentation and code disagree, the linked SPEC is the
authority. `docs/LANGUAGE_SPEC.md` is a local snapshot used by drift tests.

## Layout

| Path | Role |
| --- | --- |
| `common/compiler` | Lexer, parser, type checker, ASM emitter, CLI core |
| `common/runtime` | Validation, text, date, test helpers, concurrency shim |
| `common/stdlib` | HTTP, JSON, XML, JDBC, MongoDB, Redis, text/math helpers |
| `common/gradle-plugin` | Gradle plugin implementation shared by both ids |
| `targets/j8`, `targets/j17` | Target modules, adapters, facades |
| `.github/fixtures/` | Private smoke programs used by standalone release jobs |
| `build-logic/convention` | Target profile and generated `BuildInfo` |
| `docs/adr` | Architecture decisions |

## Identity

| Item | kobol-8 | kobol-17 |
| --- | --- | --- |
| Package root | `org.kobol_lang.compact.*` | `org.kobol_lang.compact.*` |
| CLI facade | `org.kobol_lang8.MainKt` | `org.kobol_lang17.MainKt` |
| CLI | `kobol-8` | `kobol-17` |
| Compiler jar | `kobolc-8.jar` | `kobolc-17.jar` |
| Runtime jar | `kobol-runtime-8.jar` | `kobol-runtime-17.jar` |
| Stdlib jar | `kobol-stdlib-8.jar` | `kobol-stdlib-17.jar` |
| Plugin jar | `kobol-gradle-plugin-8.jar` | `kobol-gradle-plugin-17.jar` |
| Plugin id | `org.kobol_lang8` | `org.kobol_lang17` |
| Coordinates | `org.kobol-lang.compact:*-8` | `org.kobol-lang.compact:*-17` |
| Home env | `KOBOL_8_HOME` | `KOBOL_17_HOME` |
| Bytecode | major 52 | major 61 |

`BuildInfo` is generated per module. Common code reads it for identity, JVM
level, dependency versions, and HTTP defaults.

## Runtime profile

| Area | kobol-8 | kobol-17 |
| --- | --- | --- |
| Threads | Bounded platform pools | Platform threads |
| HTTP client | `HttpURLConnection`, optional OkHttp 4.12.0 | `java.net.http.HttpClient` |
| PATCH | `POST` + `X-HTTP-Method-Override: PATCH` | direct `PATCH` |
| Javalin | 4.6.8 | 7.2.2 |
| H2 | 1.4.200 | 2.2.224 |
| LSP4J | 0.20.1 | 0.23.1 |

Public shim signatures stay unchanged: `runAll`, `runAllFailFast`, and
`startVirtual`. No external Java concurrency library is used.

## Build

```powershell
cd kobol-compact
.\gradlew.bat clean build
.\gradlew.bat verifyBytecode
.\gradlew.bat releaseArchives
```

Pinned: Gradle 8.14.8, Foojay 0.9.0, Kotlin 2.4.21, ASM 9.11.1, JUnit Jupiter
5.14.5, Platform 1.14.5, MongoDB 5.15.0, Jedis 8.1.0, SLF4J 2.0.20, OkHttp
4.12.0. Target-only pins live in `gradle/libs.versions.toml`.

`verifyBytecode` checks every shipped jar. Classes under `org/kobol_lang/compact/`
must match the target major exactly. No class may exceed the target major. No
`module-info.class` may enter the Java 8 artifact.

`releaseArchives` writes one zip per target to `build/distributions/`. Each
archive carries the CLI fat jar, runtime, stdlib, compiler and plugin jars,
README, ADRs, and license texts.

Maven Central artifacts use `org.kobol-lang.compact` for both targets:

```text
org.kobol-lang.compact:runtime-8
org.kobol-lang.compact:stdlib-8
org.kobol-lang.compact:compiler-8
org.kobol-lang.compact:kobolc-8

org.kobol-lang.compact:runtime-17
org.kobol-lang.compact:stdlib-17
org.kobol-lang.compact:compiler-17
org.kobol-lang.compact:kobolc-17
```

## Install

Kobol Compact **0.1.7** is available for both Java 8 and Java 17 targets
through Homebrew, Chocolatey, Docker, direct GitHub releases, and Maven Central.

```bash
# Homebrew
brew tap kobol-lang/tap
brew install kobol-8
brew install kobol-17
```

```powershell
# Chocolatey
choco install kobol-8
choco install kobol-17
```

Download `kobol-8-0.1.7.zip` or `kobol-17-0.1.7.zip` directly from the
[Kobol Compact releases page](https://github.com/kobol-lang/kobol-compact/releases),
or run the published container images:

```bash
docker pull ghcr.io/kobol-lang/kobol-8:0.1.7
docker pull ghcr.io/kobol-lang/kobol-17:0.1.7
```

The Compact CLIs and compiled programs require a compatible JVM. Use Java 8 or
later for `kobol-8`, and Java 17 or later for `kobol-17`.

The source `Formula/` and `chocolatey/` directories contain package-release
definitions and templates. Release automation may stamp their versions and
checksums, so checked-in placeholders may differ from the live packages.

Gradle plugin marker artifacts use plugin IDs `org.kobol-lang8` and
`org.kobol-lang17`, so they remain release-archive and Maven Local artifacts.
They are not uploaded to the `org.kobol-lang.compact` Central namespace.
Plugin Portal publication is excluded from the `0.1.7` release scope.
Add a Portal workflow before claiming the three Gradle plugins are published.

Maven Central publication runs only for tags that exactly match `kobolVersion`.
Snapshot tags publish to Central Snapshots. Release tags publish to Central Portal.

Install one CLI locally:

```powershell
.\gradlew.bat :targets:j8:facade-8:installLocal
.\gradlew.bat :targets:j17:facade-17:installLocal
```

## Test

CI builds both targets, runs unit tests, checks bytecode gates, assembles both
archives, then compiles and runs an internal release smoke fixture:

- kobol-8 on Java 8, 11, 17, and 21.
- kobol-17 on Java 17 and 21.

Floor JVMs are the real gate. Java 21 is forward-compatibility proof.

## Tutorials

Public tutorials, examples, flow samples, and verification output live in the
separate [`kobol-tutorial`](https://github.com/kobol-lang/kobol-tutorial)
repository. Compact keeps only a private `.github/fixtures` smoke program so
standalone release jobs do not depend on sibling checkouts.

## Compatibility promise

- Java 8 artifact runs on Java 8 and later and emits major 52.
- Java 17 artifact runs on Java 17 and later and emits major 61.
- No build step reads a sibling checkout.
- No source rewrite, MRJAR, native image, jlink, or JRE bundle.
- Public concurrency shim signatures do not change.

## Licensing

Code in this repository is available under your choice of
[Apache License 2.0](LICENSE) or
[Eclipse Public License 2.0](LICENSE-EPL-2.0.txt). Derivative works must retain
[NOTICE](NOTICE), per Apache 2.0 section 4.

Documentation under `docs/` is licensed under
[Creative Commons Attribution 4.0](docs/LICENSE). Attribution goes to The Kobol
Project.
