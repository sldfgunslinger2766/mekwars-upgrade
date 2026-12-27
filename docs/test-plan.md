# Unit tests: plan and progress

Goal: tests for the classes that have none, in five sessions of about an hour. Work on the branch `add-unit-tests`.
Program code stays unchanged; errors go to `test-findings.txt`.

## Progress

- [x] **Day 1:** test setup for all modules, coverage reports, `TestCampaign`, `ShortValidator`, `ShortResolver`
- [x] **Day 2:** rest of the server core: `SPlayer`, `SHouse`, saving and loading, market, pilots, chat server, tools
- [x] **Day 3:** logic in `Common`: protocol handlers, units, planets, operations, utilities
- [x] **Day 4:** server commands: one table-driven test of access levels and bad input for all; own tests for the 93
  longer than 150 lines, and for short ones that change money, units or ownership
- [x] **Day 5:** client, dedicated host, updater, HPGNet, tracker; then all tests and a list of what is still untested

Windows and dialogs are left out for now.

## Still without tests

- About 150 windows and dialogs, most of them in `Common`, `MekWarsAdmin` and `MekWarsOpEditor`. They need a screen, or
  their logic must first move into classes of its own.
- `Common`: `GameHost`, `RepairManagmentThread`, `SalvageManagmentThread`, `ActivationThread`, `ReaderThread`,
  `WriterThread`, `ConnectionHandlerLocal`, `VerticalLayout`, `SpringLayoutHelper`
- Server: `BattleResolver`, `Battlefield` and `LongOperation` (not in use), `NewOperationManager`, `BattleToJSON`,
  `StartChristmasJob`, `ReaderThread`, `dataProvider.Server`. Many short commands, mostly for the staff, only have the
  tests of access levels and bad input.
- Client and hosts: `AePlayWave`, `CRefreshGUI`, connections in `MWClient` and `MWDedHost`, the fight in `BotBattle`
- `MekWarsAutoUpdate`: questions to the player, restart, `AnimationThread`

## Rules

- JUnit Jupiter 6.0.3 and Mockito 5.23.0, as in MegaMek, MegaMekLab and MekHQ. No other test libraries.
- Test behavior (results, messages, saved data), not only that a class loads. No tests for plain getters.
- A test that shows an error expects the right behavior and gets `@Disabled("Bug: ...")`. Run it once without that
  annotation to see it fail, and add the error to `test-findings.txt`.
- Server tests use `TestCampaign`: `new TestCampaign()` before each test and `close()` after it.
- The test classes of the server run in up to three processes with one working folder. Tests that write files use
  `@TempDir`, or names of their own.
- One subagent at a time. Commit at the end of each session, after all tests and `checkstyleTest` have passed.

## Commands

- All: `gradlew test checkstyleTest --parallel --continue --quiet --console=plain` (about 6 minutes)
- One class: `gradlew :MekWarsServer:test --tests '*ShortResolverTest' -x :MekWarsServer:testData` (about 30 seconds).
  Without `-x ...:testData`, Gradle first compares 6,000 data files, which takes a minute. Leave it out in the first run
  after a `clean`.
- Also the disabled tests: set the environment variable `JAVA_TOOL_OPTIONS` to
  `-Djunit.jupiter.conditions.deactivate=org.junit.*DisabledCondition` for that run.
- Coverage: `gradlew :MekWarsServer:jacocoTestReport`, then open
  `MekWarsServer/build/reports/jacoco/test/html/index.html`.
