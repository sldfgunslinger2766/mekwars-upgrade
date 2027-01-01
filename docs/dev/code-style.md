# Coding style and licensing

The complete rules; `CLAUDE.md` has the short version. For cases not covered here, follow the Google Java Style Guide.

## Mandatory Source File Header & Licensing
Every source file must begin with the exact block comment of `docs/dev/license-header.txt`, with package name set to `MekWars`.
- **New Files**: Set the copyright year to the current year.
- **Existing Files**: Merge at the top above any existing copyrights NOT belonging to The MegaMek Team. If updating a single year, hyphenate with the current year (e.g., `2020-2027`). If already hyphenated, update the end year to the current year.
- **Dual License**: Java source code uses GPLv3; non-code assets/data use CC-BY-NC-SA-4.0.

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

