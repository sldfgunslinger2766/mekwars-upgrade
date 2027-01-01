# CLAUDE.md

MekWars is a persistent online campaign layer for MegaMek: a central server tracks factions, planets, players and units; players use a Swing client to manage forces and launch MegaMek games whose results feed back into the campaign. GPL-licensed, derived from MegaMekNET.

This file has only what every task needs. **Read the file for your task first, or search it with Grep; do not read all of them:**

| Task | File |
|---|---|
| Gradle, install and run tasks, distributions, tests, Java runtimes, state of the migration | `docs/dev/build.md` |
| Modules, client UI, MekHQ and MegaMekLab, protocol, updater, error reports | `docs/dev/architecture.md` |
| Operations, joining battles, maps, bots, campaign months | `docs/dev/campaign-server.md` |
| Settings, saved files, single player factions, build tables, generators, server wizard | `docs/dev/configuration.md` |
| Test rules and known errors | `docs/test-plan.md`, `docs/test-findings.txt` |
| Live test | `docs/live-test.md` |

New knowledge goes into those files, not here. `history.txt` is the changelog, including notes to server operators.

## Build

Gradle 9.9 wrapper, Java 21. On Windows `.\gradlew.bat` in PowerShell. The sibling folders `../megamek`, `../megameklab`, `../mekhq` and `../mm-data` are needed: MegaMek API changes there break this build, so check their sources for signatures.

```
./gradlew :Common:compileJava -q --console=plain
./gradlew :MekWarsServer:checkstyleMain :MekWarsServer:test --tests '*SPlanetTest' -q --console=plain
./gradlew installAll -PmekwarsInstallDir=<folder>     # also installServer, installClient, installDedicated
```

- Run one Gradle build at a time. Stop programs that run from an install folder before you install into it.
- `mekwarsVersion` is compared by client and server; `project.version` is that of the MegaMek suite.
- The jars are sealed: a package must not exist in two modules, tests included.
- Tests are in `<module>/unittests` (JUnit, Mockito); tests of the server use `TestCampaign`.
- New workflows in `.github/workflows` need `git add -f`.
- AI contributions are welcome here; do not copy the limits of the MegaMek projects on them.

### Checkstyle rules

`config/checkstyle/checkstyle.xml` fails on any violation:
- Every file needs a license/copyright header.
- The words "mech", "battlemech", "mechwarrior", "omnimech", "protomech", "aerotech" etc. are forbidden as whole words (case-insensitive), including in comments. Use the "Mek" spellings. Suppress with `// CHECKSTYLE IGNORE ForbiddenWords FOR n LINES`.

## Traps

- `Common` is the shared library, and also has most of the client's Swing UI and protocol handlers. Base types are in `mekwars.common`, server types have the prefix `S`, client types `C`. "House" and "faction" are the same.
- Handlers of messages hold the lock of `MWClient`: never wait for the window in them, use `WindowThread.run`.
- Message tokens in `ClientCommandFactory` are part of the protocol; do not rename them with classes. Search for string literals and `Class.forName` when you rename.
- Never use a plain `Socket` for the server (`ServerConnections.open`), and do not log messages that contain a password.
- Leave colors to the theme (`ClientTheme`).
- Every setting needs a default in `DefaultServerOptions`, or the server deletes it from the operator's file, and a control in `serverConfigDialogs` of `MekWarsAdmin` with the name of the setting.
- Files under `campaign/` only go through `SavedFile`, players through `PlayerFiles`. What changes together is saved in one `SaveGroup`; note changed factions and planets with `addFaction` and `addPlanet`.
- Never put data into `toClientText` that only the server may know. Refer to players and factions by number in new files.
- Register new commands in `CampaignMain.init()`. Those with which players fight, repair, buy, sell, hire or train also belong in `DowntimeActivity` or `CampaignMonths.BATTLE_COMMANDS`.
- Create MegaMek servers only with `GameHost.createServer` and clients only with `BattleClient`.
- `Position.distanceSq` returns the distance itself, not its square.
- `planets.xml`, `terrain.xml` and `advterr.xml` of the template are huge: never print or read them whole.

# MekWars Java 21 Upgrade & MegaMek Suite Alignment

## Project Context & Goal
- **Objective**: Upgrade MekWars to **Java 21 (LTS)** to align with current MegaMek, MegaMekLab, and MekHQ core releases.
- **Build System**: Gradle (verify `build.gradle` / `build.gradle.kts` uses Java 21 toolchain: `JavaLanguageVersion.of(21)`).
- **Scope**: Modernize Gradle configurations, replace removed/deprecated JDK APIs, update MegaMek suite integrations, and bring touched files into compliance with MegaMek coding standards without unsolicited refactors unrelated to the upgrade task.
- **Fallback Reference**: For any style edge case not covered below, follow the **Google Java Style Guide**.

## Build & Verification Commands (Token-Efficient)
Always run Gradle with `--quiet` (`-q`) and `--console=plain` to prevent verbose progress bars and logs from wasting context tokens:
- **Compile Java**: `./gradlew compileJava compileTestJava --quiet --console=plain`
- **Run Targeted Tests**: `./gradlew test --tests "fully.qualified.ClassName" --quiet --console=plain`
- **Full Check / Build**: `./gradlew check --quiet --console=plain`
- **Dependency / Deprecation Audit**: `./gradlew compileJava --warning-mode=all --console=plain` (use selectively when hunting Java 21 deprecation warnings).

## Mandatory Source File Header & Licensing
Every source file must begin with the exact block comment of `docs/dev/license-header.txt`, with package name set to `MekWars`.
- **New Files**: Set the copyright year to the current year (`2026`).
- **Existing Files**: Merge at the top above any existing copyrights NOT belonging to The MegaMek Team. If updating a single year, hyphenate with the current year (e.g., `2020-2026`). If already hyphenated, update the end year to `2026`.
- **Dual License**: Java source code uses GPLv3 (as below); non-code assets/data use CC-BY-NC-SA-4.0.

The text is in `docs/dev/license-header.txt`: copy it from there.

## MegaMek Coding Style Rules (Strict Compliance)

### Imports & Indentation
- **Indentation**: Always **4 spaces** per block. **Never use tabs**. Indent each `case` block inside a `switch` statement one level.
- **Wildcard Imports**: Permitted **only** when importing more than 10 classes from the same package.

### Braces (Kernighan & Ritchie Style)
- Opening brace `{` goes at the end of the declaration/control line, separated from `)` by a single space.
- Closing brace `}` goes on its own line, unless followed by a connecting keyword (`else`, `catch`, `finally`, `while`).
- **Never omit braces** on `if`, `else`, `for`, `while`, or `do`, even for single statements or empty blocks.
- **Empty blocks**: Single-line `{}` is allowed *only* when not part of a multi-block statement (`if`/`else`, `try`/`catch`).
  - Allowed: `public void maybeDoTheThing() {}`
  - Forbidden: `try { defuseBomb(); } catch (WrongWireException ex) {}`

### Whitespace & Parentheses
- Always place a space:
  - Between a reserved word and `(` or `{`.
  - Between `)` and `{`.
  - On both sides of binary and ternary operators (except `::` and `.`).
  - After every comma `,`.
- **Boolean Grouping**: Always wrap component boolean expressions in explicit parentheses:
  - Use `if ((a == b) && (c == d))`, never `if (a == b && c == d)`.
  - If nested parentheses become hard to read, extract into named intermediate `boolean` variables.

### Naming & Localization
- **Classes / Interfaces / Enums / Records**: `UpperCamelCase`
- **Methods / Variables / Parameters**: `lowerCamelCase` (use `this.` only when necessary to disambiguate, such as in constructors/setters).
- **Constants (`static final` and `enum` values)**: `UPPER_SNAKE_CASE`
- **`var` keyword**: Allowed only when the type is immediately obvious from the right-hand side. Never write `var result = getResult();`.
- **Localization**: Never hardcode UI text or Report strings in Java files; place all user-facing strings in the appropriate `messages.properties` file.

### Modern Java 21, Streams & Optionals
- Prioritize **human readability over cleverness**. Use descriptive identifiers (`AmmoType ammoType`, never `AmmoType at`).
- **Streams**: Never use streams directly inside an `if (...)` test expression. Keep multi-line streams readable by storing results in descriptively named variables or extracting them into helper methods.
- **Optionals**: Use judiciously—primarily as method return types where callers must handle absence—and avoid where they add clutter.

### Comments, JavaDoc & Annotations
- Add JavaDoc (`/** ... */`) to **all** new or modified `public` and `protected` classes and methods (and package/private ones unless trivial like basic getters/setters). Write JavaDoc for readers unfamiliar with the code.
- Do not repeat parent JavaDoc on overridden methods unless behavior changes.
- Always annotate overridden methods with `@Override`.

### Deprecating & Deleting Public APIs
- **Never delete** non-private classes, methods, or fields directly.
- Annotate with `@Deprecated(since = "<CURRENT_SEMVER>", forRemoval = true)` and provide a clear, drop-in replacement alternative.
- Remove internal codebase usages of the deprecated element before marking `forRemoval = true`. (Private members may be deleted directly without deprecation.)

### Logging Standards
- Declare loggers as `private static final` and always name the field `LOGGER`.
- Use parameterized/templated messages (`LOGGER.debug("Loaded {} with crew {}", entity, entity.getCrew());`), never string concatenation.
- **No logging inside loops** (`for`/`while`/`forEach`), except lightweight `LOGGER.trace(...)` calls when strictly necessary. For loops, log aggregate counts/summaries before and after the loop instead.
- Match severity accurately: `fatal` (unrecoverable crash), `error` (unexpected blocker/exception), `warn` (recoverable bad data/config—include actionable fix details for users), `info` (high-level lifecycle milestones, low frequency), `debug` (state/parameters outside loops), `trace` (execution path tracing only).

## Java 21 Upgrade Guidelines
- **Gradle Modernization**: Update Gradle wrapper and plugins to Java 21-compatible versions; replace deprecated Gradle configurations (`compile`, `testCompile`, `runtime`) with `implementation`, `testImplementation`, and `runtimeOnly`.
- **Removed/Deprecated JDK APIs**: Replace `SecurityManager`, `finalize()`, `Thread.stop()`, internal `sun.*` APIs, and removed Java EE/CORBA modules (`javax.xml.bind`, etc.) with standard Java 21 equivalents or explicit Gradle dependencies.
- **Legacy Collections & I/O**: Modernize `Vector`, `Hashtable`, and `StringBuffer` to `ArrayList`, `HashMap`/`ConcurrentHashMap`, and `StringBuilder` only where synchronization behavior is verified safe. Prefer `java.nio.file.Path` and `Files` over `java.io.File`.
- **Compatibility Guardrails**: Preserve MekWars client-server network protocol compatibility and BattleTech game-rule logic unless explicitly instructed otherwise.

## Model Routing & Token Efficiency
- **Default (`Sonnet` / medium effort)**: Use for 90% of tasks—file-by-file Java 21 upgrades, Gradle script updates, compiler error fixes, style compliance, and unit tests.
- **Escalation (`Opus` / `/opusplan`)**: Reserve strictly for cross-module architecture, concurrency/networking rewrites, or tangled dependency conflicts.
- **Subagents (`Haiku`)**: Delegate mechanical searches, copyright header audits, and file discovery.
- **Context Hygiene**:
  - Read only target files and direct dependencies; never load whole packages into context.
  - Run `/clear` between unrelated modules and `/compact` when context reaches ~50%.
  - Output concise diffs or targeted edits instead of echoing full unchanged files.
  - Compile and run targeted tests after small batches of changes using the quiet Gradle commands above.
