# Building, installing and releasing

## Build

Gradle 9.9 wrapper, Java 21 toolchain. On Windows use `.\gradlew.bat` in PowerShell.

`settings.gradle` pulls in **sibling checkouts** as composite builds: `../megamek`, `../megameklab`, `../mekhq` (which in turn need `../mm-data`). They must exist, and `org.megamek:megamek` resolves to that local source, not to a published artifact. The same goes for `org.megamek:megameklab` and `org.megamek:MekHQ`. MegaMek API changes in the sibling checkout therefore break this build directly; check the sibling source for current signatures.

```
./gradlew classes --parallel --continue          # compile everything
./gradlew :Common:compileJava                    # compile one module
./gradlew checkstyleMain --continue              # lint (compiles first)
./gradlew :MekWarsServer:checkstyleMain
./gradlew test                                   # see below
./gradlew installAll                             # folders that are ready to run, see below; or installClient, installDedicated, installServer
./gradlew runServer                              # install, then start; also runClient, runDedicated
./gradlew runServerNoBuild                       # start what is installed; also runClientNoBuild, runDedicatedNoBuild
./gradlew distributions                          # .tar.gz archives to give to others, see below
```

- A cold build also compiles MegaMek, MegaMekLab and MekHQ and takes several minutes.
- Local overrides go in git-ignored `settings_local.gradle` / `properties_local.gradle`.
- The build follows that of MegaMek, MegaMekLab and MekHQ, so that MekWars could be merged there later: same Gradle, plugin, library and Checkstyle versions, `.editorconfig` and Spotless. `gradle/java-module.gradle` holds the settings of all modules. When the siblings change a version, change it here too, and do not let Dependabot get ahead of them. AI contributions are welcome in this repository; do not copy the limits of the MegaMek projects on them.
- `project.version` is that of the suite (`Version.properties` of MegaMek). `mekwarsVersion` is another thing: client and server compare it.
- `./gradlew spotlessApply` corrects imports and spaces in files that differ from `origin/main`. It is not part of `build`.
- The jars are sealed: a package must not exist in two modules, tests included. The updater is the exception.
- `test` also runs Checkstyle and writes the coverage report. Results come from the build cache if nothing changed.
- The workflows in `.github/workflows` are ignored by `.gitignore`: add new ones with `git add -f`. They get the siblings with `.github/actions/suite-setup`, at the MegaMek release in its `suite-release.properties`. Use the same release in the sibling folders, and change both together.
- **Tests** are JUnit tests in `<module>/unittests`, with Mockito. `gradle/unit-tests.gradle` sets them up for all modules. More are being added: `docs/test-plan.md` has the progress, rules and quick commands, `docs/test-findings.txt` the errors found. Tests with `@Disabled("Bug: ...")` show errors that are not corrected yet. Tests of the server use `TestCampaign`. They run in `<module>/build/test-data`, which gets only the files from `../mm-data/data` that the module lists in `unitTestData`. `TemplateBuildTablesTest` checks that every unit in the build tables of `MekWars/server-dist` is a current MegaMek file. A single test runs with `./gradlew :Common:test --tests 'mekwars.common.MegaMekLabLibraryTest'`.
- **Live test**: the module `MekWarsLiveTest` starts the installed server, clients and dedicated host with their start scripts and plays four battles (`docs/live-test.md`). The workflow "Live Test on Linux" does this on GitHub; it is started by hand. Locally, give it an install folder of its own.
- `gradlew run` starts in the folder of the module, without data; use `runServer` and the like. Entry points (`mainClass` in the build files): `mekwars.server.MWServ`, `mekwars.client.MWClient`, `mekwars.dedicatedhost.MWDedHost`, `mekwars.tracker.MWTracker`, `mekwars.hpgnet.HPGNet`, `mekwars.OperationsEditor.MainOperations`, `mekwars.updaters.MekWarsAutoUpdate`.
- `installAll` (or `installClient`, `installDedicated`, `installServer`) builds `build/install/{client,dedicated,server}`. Each holds the program, its libraries, the data from `../mm-data`, the settings from `../megamek`, and the files from `MekWars/{client,dedicated,server}-dist`. Start it with the `.bat` or `.sh` file in it. The client folder includes the admin tools and the operation editor.
  - All folders hold the MegaMekLab and MekHQ libraries. The server and client folders also hold the data these read; the server has no other pictures or sounds. The server folder also holds the dedicated host and the boards, for battles with bots. The dedicated host has no record sheet templates or fonts.
  - The first run copies about 100,000 files and takes over 10 minutes; later runs take about a minute.
  - Running it again updates programs and MegaMek data, but keeps settings, operations and campaigns. `gradlew clean` deletes all of it.
  - Stop programs that run from these folders first. A running program breaks when its jars are replaced.
  - `-PmekwarsInstallDir=<folder>` installs and runs in another place than `build/install`. Do not run two installs at the same time; Gradle fails with a lock timeout.
  - The install tasks use `doNotTrackState`. Without it, Gradle deletes a folder in `build` that it has no record of, including the campaign in it.
  - The install and run tasks refuse to work while `build/distributions` still holds a program folder of an older build, so that nobody loses sight of a campaign. Move it to `build/install`.
  - The memory and JVM options of the run tasks are also in the start scripts of the templates and in `windowsProgram` of the modules; change all.
  - `.run` holds shared IntelliJ run configurations for the install, run and distribution tasks. When a task is renamed, change them too.
  - Every folder and archive has a complete Java for Windows, Linux and macOS in `runtime` (Eclipse Temurin, about 190 MB per archive). `gradle/java-runtimes.gradle` pins the version and checksums and downloads it. All start scripts must use `runtime/java.bat` or `runtime/java.sh` (from `MekWars/runtime-dist`), not `java`. An update of an installed folder keeps its old start scripts. The run tasks use the JDK of the build.
  - `gradle/runnable-jar.gradle` gives the jars their `Main-Class`, `Class-Path` and `Add-Opens`. `gradle/distributions.gradle` builds the folders and the archives.
- Windows programs (`MekWarsClient.exe`, `MekWarsDedicated.exe`, `MekWarsServer.exe`) are made by Launch4j (`gradle/windows-executable.gradle`, `windowsProgram` in the module). They start the jar next to them, with the options of the start scripts, but do not look for updates.
- `stageFiles`, `packagePrepWork` and `distTar` are the names of the suite for preparing and making the archives.
- `distributions` (or `clientDistribution`, `dedicatedDistribution`, `serverDistribution`) makes `build/distributions/MekWars-{Client,Dedicated,Server}-<version>.tar.gz`, together about 1.5 GB. They have the same contents as a new install, but come from the sources, never from `build/install`: a campaign, passwords or logs must not get into them. Add files to `contents` in `gradle/distributions.gradle`, which both use. The version is `mekwarsVersion` in `gradle.properties`; `checkVersion` compares it with the source code.
- `MekWars/build.xml` (Ant) and `MekWars/*Manifest.txt` are the pre-Gradle packaging and refer to old paths and package names.

## Migration state (observed 2026-12-24)

The code is mid-migration to Java 21/Gradle and to `mekwars.*` packages. Remove items here as they are fixed.

- All modules compile. The server starts, reads the template campaign, and accepts sign-on, enroll, login and logout. The GUI client runs against it (login, all main tabs, map, most player dialogs). Two clients on one computer have played a full game: attack, defend, host, join, battle, result and payout. The same works on a `MekWarsDedicated` host, including its management commands and an operation with buildings.
- `MekWars/server-dist` and `MekWars/client-dist` are only templates: `gradlew installAll` adds the programs and current MegaMek data. `SUnit.loadMech` prefers `data/mekfiles` and falls back to the old archives in `data/mechfiles`.
- The server and client read all unit files the first time they start (about a minute) and keep the result in `data/mekfiles/units.cache`. The server opens its ports, and the client connects, only when it has read them; otherwise the first unit would block all messages.
- The client needs `data/universe/factions` to open the MegaMek window, and the current unit pictures; the ones left in `MekWars/client-dist` are outdated and are left out of the build. That folder holds only files that MegaMek does not have; do not add others. The code reads the pictures' `mekset.txt`, or the old `mechset.txt` if that is missing.
- Client and server exchange data and messages: the client's data fetching, sign-on, enrolling and chat work against a running server without a GUI, and the dedicated host signs on. The server also sends `TL|` when an operation starts; the client ignores it on purpose, because the same text arrives as chat.

Handlers of messages run in the thread that reads them and hold the lock of `MWClient`. They must never wait for the window, or both can block each other for good: change windows and open dialogs with `WindowThread.run` (Common).

Message tokens are mapped to handlers in `ClientCommandFactory` (Common). They are part of the protocol and must not follow class renames. When renaming a class or package, search for string literals and `Class.forName` as well as references.
