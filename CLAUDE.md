# CLAUDE.md

MekWars is a persistent online campaign layer for MegaMek: a central server tracks factions, planets, players and units; players use a Swing client to manage forces and launch MegaMek games whose results feed back into the campaign. GPL-licensed, derived from MegaMekNET.

**Read only the file your task needs, or search it with Grep:**

| Task | File |
|---|---|
| Gradle, install and run tasks, distributions, tests, Java runtimes, state of the migration | `docs/dev/build.md` |
| Modules, client UI, MekHQ and MegaMekLab, protocol, updater, error reports | `docs/dev/architecture.md` |
| Operations, joining battles, maps, bots, campaign months | `docs/dev/campaign-server.md` |
| Settings, saved files, single player factions, build tables, generators, server wizard | `docs/dev/configuration.md` |
| Full style rules, deprecation, logging, Java 21 guidelines | `docs/dev/code-style.md` |
| Test rules and known errors | `docs/test-plan.md`, `docs/test-findings.txt` |
| Live test | `docs/live-test.md` |

New knowledge goes into those files, not here. `history.txt` is the changelog, including notes to server operators.

## Delegating to subagents

The user wants the main model's time spent on judgment. This is a standing request to use these subagents without asking:

| Work | Agent | Model |
|---|---|---|
| Find where something is defined, used, saved or sent, if it takes more than about three files | `context-finder` | Haiku |
| Gradle builds, Checkstyle and tests with long output | `build-runner` | Haiku |
| Repetitive edits with a clear pattern: renames, headers, moving texts to properties, style fixes, tests modeled on an existing one | `mechanic` | Sonnet, low effort |
| Draft plan for a change across modules | `planner` | Sonnet |

- **The main model keeps:** design, locks and threads, saves, protocol, networking, passwords, game rules, unclear bugs, and the review of every diff that a subagent made.
- **Do it directly** if it takes only one or two tool calls: each subagent starts without context, which costs more than a small task saves.
- Give the subagent exact paths, the pattern to follow, what not to touch, and the form of the answer. Do not repeat its search yourself.
- Subagents do not know the plans and the rulebook (PDF) notes in `C:\mekwars-upgrade\*.txt`: if a job depends on one, name the file in the prompt, and the section to search for.
- Run searches in parallel, but only one agent that edits or builds at a time in a checkout.
- If a subagent fails once, give it the missing fact or take over; do not keep retrying.
- If an agent is missing (`.claude` is not in git, so other worktrees lack it), use `general-purpose` with the `model` from the table.

Save context: read line ranges, not whole large files; do not print whole diffs or logs; suggest `/clear` between unrelated tasks.

## Build

Gradle 9.9 wrapper, Java 21. On Windows `.\gradlew.bat` in PowerShell. Always use `-q --console=plain`. The sibling folders `../megamek`, `../megameklab`, `../mekhq` and `../mm-data` are needed: MegaMek API changes there break this build, so check their sources for signatures.

```
./gradlew :Common:compileJava -q --console=plain
./gradlew :MekWarsServer:checkstyleMain :MekWarsServer:test --tests '*SPlanetTest' -q --console=plain
./gradlew installAll -PmekwarsInstallDir=<folder>     # also installServer, installClient, installDedicated
```

- Run only the affected tests locally; the full run and the live test belong on GitHub.
- Run one Gradle build at a time. Stop programs that run from an install folder before you install into it.
- `mekwarsVersion` is compared by client and server; `project.version` is that of the MegaMek suite.
- The jars are sealed: a package must not exist in two modules, tests included.
- Tests are in `<module>/unittests` (JUnit, Mockito); tests of the server use `TestCampaign`.
- New workflows in `.github/workflows` need `git add -f`.
- AI contributions are welcome here; do not copy the limits of the MegaMek projects on them.

## Code style

MegaMek style, 4 spaces, K&R braces. What is easy to miss:

- Every file starts with the header of `docs/dev/license-header.txt`. In existing files, extend the year to the current one, such as `2020-2027`.
- Checkstyle forbids "mech", "battlemech", "mechwarrior", "omnimech", "protomech", "aerotech" etc. as whole words in any case, also in comments. Use the "Mek" spellings, or suppress with `// CHECKSTYLE IGNORE ForbiddenWords FOR n LINES`.
- Nullability annotations only from `jakarta.annotation`.
- Always use braces, and parentheses around each part of a condition: `if ((a == b) && (c == d))`.
- No streams inside an `if` condition. `var` only if the type is obvious. Wildcard imports only for more than 10 classes.
- Texts for users go into `messages.properties`, never into Java files.
- JavaDoc on new or changed classes and methods, except trivial ones; `@Override` always.
- Loggers are `private static final ... LOGGER` with `{}` placeholders; no logging in loops except `trace`.
- Do not delete non-private API: deprecate it with `forRemoval = true` and name the replacement.
- Keep to the task: no unrelated refactoring. Do not change the protocol or game rules unless asked.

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
