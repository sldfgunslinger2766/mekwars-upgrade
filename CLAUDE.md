# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

MekWars is a persistent online campaign layer for MegaMek: a central server tracks factions, planets, players and units; players use a Swing client to manage forces and launch MegaMek games whose results feed back into the campaign. GPL-licensed, derived from MegaMekNET.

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

### Checkstyle rules

`config/checkstyle/checkstyle.xml` fails on any violation:
- Every file needs a license/copyright header.
- The words "mech", "battlemech", "mechwarrior", "omnimech", "protomech", "aerotech" etc. are forbidden as whole words (case-insensitive), including in comments. Use the "Mek" spellings. Suppress with `// CHECKSTYLE IGNORE ForbiddenWords FOR n LINES`.

## Migration state (observed 2026-12-24)

The code is mid-migration to Java 21/Gradle and to `mekwars.*` packages. Remove items here as they are fixed.

- All modules compile. The server starts, reads the template campaign, and accepts sign-on, enroll, login and logout. The GUI client runs against it (login, all main tabs, map, most player dialogs). Two clients on one computer have played a full game: attack, defend, host, join, battle, result and payout. The same works on a `MekWarsDedicated` host, including its management commands and an operation with buildings.
- `MekWars/server-dist` and `MekWars/client-dist` are only templates: `gradlew installAll` adds the programs and current MegaMek data. `SUnit.loadMech` prefers `data/mekfiles` and falls back to the old archives in `data/mechfiles`.
- The server and client read all unit files the first time they start (about a minute) and keep the result in `data/mekfiles/units.cache`. The server opens its ports, and the client connects, only when it has read them; otherwise the first unit would block all messages.
- The client needs `data/universe/factions` to open the MegaMek window, and the current unit pictures; the ones left in `MekWars/client-dist` are outdated and are left out of the build. That folder holds only files that MegaMek does not have; do not add others. The code reads the pictures' `mekset.txt`, or the old `mechset.txt` if that is missing.
- Client and server exchange data and messages: the client's data fetching, sign-on, enrolling and chat work against a running server without a GUI, and the dedicated host signs on. The server also sends `TL|` when an operation starts; the client ignores it on purpose, because the same text arrives as chat.

Handlers of messages run in the thread that reads them and hold the lock of `MWClient`. They must never wait for the window, or both can block each other for good: change windows and open dialogs with `WindowThread.run` (Common).

Message tokens are mapped to handlers in `ClientCommandFactory` (Common). They are part of the protocol and must not follow class renames. When renaming a class or package, search for string literals and `Class.forName` as well as references.

## Architecture

`Common` is the shared library; every other module depends on it and on MegaMek, and not on each other. `Common` is not just data: it also holds most of the client's Swing UI (`common.gui`, including `CMainFrame`) and the client-side protocol handlers, written against the `IClient` interface that both `MWClient` and `MWDedHost` implement (each extends `GameHost`, which hosts MegaMek games).

The client uses FlatLaf themes, set up in `common.gui.ClientTheme`. Do not use fixed colors in the UI: leave colors to the theme, or adapt them with the methods of that class so that they are readable in light and dark themes and follow a change of the theme.

`MekWarsDedicated` is a headless game host; `MekWarsAdmin` is admin menus/dialogs for the client; `MekWarsOpEditor` edits operation files; `MekWarsTracker` and `HPGNet` collect reports from running servers and generate web pages (HPGNet is intended to replace the tracker).

### Using MekHQ and MegaMekLab

`Common`, `MekWarsServer`, `MekWarsClient` and `MekWarsAdmin` can import classes of MekHQ (`mekhq.*`) and MegaMekLab (`megameklab.*`), set up in `gradle/suite-libraries.gradle`. Call them rather than copying code; both are GPLv3. `MegaMekLabLibraryTest` and `MekHqLibraryTest` are working examples.

- Many MekHQ classes need a MekHQ `Campaign`, which MekWars does not have. Data classes such as `mekhq.campaign.universe.Factions` and `Systems` work without one; call `Systems.setInstance(Systems.loadDefault())` first.
- Most of MegaMekLab's helpers work on a MegaMek `Entity` alone (`UnitUtil`, `printing.PrintRecordSheet` and its subclasses). Record sheets need `data/images/recordsheets` and `data/fonts`; without `data/fonts` the export fails.
- MekHQ's `Faction` and `PlanetarySystem` are not the campaign's `House` and `Planet`.
- Their own libraries are only on the runtime class path. A module that uses such a type directly, for example joda-money, must declare it.
- Both read their data relative to the working directory.
- MekHQ and MegaMek keep some options in the Java user preferences (the registry on Windows), which the tests do not isolate. Do not change `MekHQ.getMHQOptions()` in a test.

To show the values of a unit, use `UnitDetails` (MegaMek's `EntityReadoutDialog`). MegaMek's `UnitDisplayPanel` stays empty outside a running game.

### Shared vs. server domain types

Base types are in `mekwars.common` (`House`, `Planet`, `Unit`, `Army`, `Player`). Server subclasses are prefixed `S` (`SHouse`, `SPlanet`, `SUnit`, `SArmy`, `SPlayer`) in `mekwars.server.campaign`; client counterparts are prefixed `C` (`CPlayer`, `CUnit`, ...) in `mekwars.common.campaign`. "House" and "faction" mean the same thing.

### Client/server communication

Both ports only accept TLS 1.3 (operator guide: `MekWars/server-dist/docs/NetworkSecurity.txt`). The classes for it are in the module `MekWarsConnection`, which must not have dependencies: the jar of the updater has a copy of them. The server opens its ports with `ServerCertificate`; clients and hosts connect only with `ServerConnections.open` (Common), which checks the certificate against `data/known-servers.txt` (`KnownServers`). Never use a plain `Socket` for the server. Close connections on the server with `SocketCloser`, because closing an encrypted one can block. `ConnectionLimits` are the limits for clients (`serverconfig.txt`), and `SignOnThrottle` slows down guessing passwords. `PasswordProtection` encrypts passwords in `mwconfig.txt`; do not log messages that contain one.

Two separate channels:

1. **Chat socket** (`mekwars.server.MWChatServer`, wrapped by `ServerWrapper`): text lines. Server to client is `TASK|arg|...` (e.g. `PL|` player updates, `CH|` chat, `SM|` misc messages), dispatched by `doParseDataHelper` through `ClientCommandFactory` to a `Command` subclass. Low-level protocol commands (ping, sign-on) are instead tab-delimited with a `/` prefix and extend `CProtCommand`.
2. **Data provider** (`mekwars.server.dataProvider`, `DATA_PORT`, default 4867): the client's `DataFetchClient` pulls bulk data (planets, op list, server config, access levels) by naming a class in `dataProvider/commands`.

User commands (`/c name#arg#arg`) go `MWServ.clientRecieve` → `CampaignMain.fromUser`, which looks up the upper-cased name in a table and calls `Command.process(StringTokenizer, username)`. To add one: implement `mekwars.server.campaign.commands.Command` (in `commands/`, or `admin/`, `mod/`, `leader/`) and register it with `commands.put("NAME", ...)` in `CampaignMain.init()`. Unregistered classes are never reachable. Each command carries a numeric execution level that operators can reconfigure. Levels are plain ints because custom values (such as the faction leader level 30) are allowed; `IAuthenticator` has constants for the standard ones.

Note there are several unrelated `Command` types: `mekwars.server.campaign.commands.Command` (server) and `mekwars.common.commands.Command` (protocol handler).

The data port also answers HTTPS `GET` requests of the updater (`ClientFileRequest`), with the files in `client-files` of the server folder (`ClientFiles`), whose version is `SERVER_VERSION` and a checksum of all files. `MekWarsAutoUpdate` runs from the start script before every start of the client (`CHECK`), or from the client if its version is wrong (`PLAYER`, through `UpdaterLauncher`). It replaces the libraries of the client, so it must not use any, not even `Common` (only `MekWarsConnection`, copied into its jar); it runs from a copy in `update-tmp` to replace itself. It asks the player first. Dedicated hosts are only updated from `UPDATEURL`. `ClientUpdateTest` tests both sides together.

### Campaign server

`CampaignMain` is a global singleton (`CampaignMain.campaignMain`) used throughout the server. Its constructor loads all state and starts the data provider and background threads: `TickThread` and `SliceThread` (which drive periodic campaign processing through `CampaignMain.tick`/`slice`) and `ImmunityThread`.

**Operations** are the game types, defined by operator-written files in `data/operations/{short,long,modifiers}` and read by `OperationLoader`, with defaults in `DefaultOperation` (Common). `OperationManager` owns running ops: `ShortValidator` decides who may attack/defend, `ShortOperation` holds the state of one game, and `ShortResolver` turns the reported MegaMek result into payouts, salvage and planet influence. Running short ops are not persisted.

MegaMek's game options for a battle are the text `GO|` that `ShortOperation` builds: the options of the server, then those of the operation. The last value of an option counts. `TurnTimerOptions` adds the turn timer, from the operation or from the campaign configuration (pane "Bot Player"). `DeploymentOptions` adds walk-on deployment and hidden units if the operation sets them; walk-on deployment has no effect with MegaMek's Core rules, which always use it. MegaMek never lets hidden units onto the map with walk-on deployment, so `HiddenDeployment` (Common, called by every `GameHost` when the battle begins) gives them an area at their edge and lets all others walk on from round 2. It also applies the limit of the operation (`HiddenUnitsLimit`), which the server sends to the host as `HUL|` when a player joins it.

**Who may join a battle** is decided by the campaign server (`BattleAccess`), which tells the host with `BTR|<player>|<role>|<ticket>` (`FIGHTER`, `OBSERVER` or `NONE`) when a player joins or leaves it and when an operation begins. The host (`CampaignServer`, Common) admits nobody else and filters what players send; `CampaignGameManager` keeps the roles and knows which commands are allowed. `CampaignServer` must have no fields, because MegaMek accepts connections in its constructor. Create MegaMek servers only with `GameHost.createServer` and clients only with `BattleClient`, which ignores files that a host sends unasked. `AllowObservers` decides whether others can watch. The ticket is a secret for one player on one host, which the player gets as `BTK|` and `BattleClient` shows when it joins; without it, anyone could take the seat of a disconnected player. What observers may send is a short list in `CampaignServer.isAllowed`. MegaMek handles `PAUSE` before that, so `CampaignServer` replaces a private field of `Server` with a filter: `CampaignServerTest` fails if MegaMek renames it.

**Maps of battles**: `BattleMaps` (Common, used by `CampaignGameManager`) limits how often a player has the map generated again in the lobby (setting `MapRegenerationsPerPlayer`, sent to the host as `MRA|<player>|<operation>|<limit>`). It uses MegaMek's own lobby board, shows the map before the battle begins, and refuses changes that would replace it. The count belongs to the operation, so that a reset does not give more maps.

**Static maps** (`StaticMap`, Common) are battles on finished boards. A continent with one has a terrain named `Static Map: <folder>/<board>`, which is not in `terrain.xml`: `StaticMap.findTerrain` makes it from the name, so look up terrains of planets with it. `BattleTerrain` chooses the place of a battle: the setting `UseStaticMaps` allows the boards of planets, and `UseOperationMap` of an operation replaces the terrain. The host drops boards whose names differ from those of `ServerBoardHelper.scanForBoards`, which start with `/`. The size of a board comes from the file on the server. `BoardDialog` shows the boards of the server (data provider command `BoardList`).

**Bot players** (`mekwars.server.campaign.bot`, settings `Bot*`) defend a faction when no player does. A bot player is an `SPlayer` named `[Bot] <faction>` that exists only during its battle (design, tests and open points: `docs/bot-players.md`); `CampaignMain` neither saves it nor sends it messages. It joins through the normal `ShortOperation.addDefender`.
- `BotPlayerManager` decides when a bot defends and looks after the battles, in a thread of its own. Other threads only plan work there, because they can hold locks. A player and a bot can both want to defend: only the one for whom `ShortOperation.claimDefense()` returns `true` may.
- `BotHostManager` starts `MekWarsDed.jar --bot-battle <folder>/battle.properties` for each battle, in a container (`ContainerBotHostLauncher`) or as a process (`ProcessBotHostLauncher`). The folder is `bot-hosts/battle-<number>` in the server folder. A process has links to the shared data there: delete such folders only with `BattleFolder.delete`, which does not follow links.
- `BotBattle` (dedicated host) lets Princess or Caspar (`BotType`) fight. `BotBattleSettings` (Common) is the battle file, and has the exit codes that tell the server how it ended. The garrison is a MegaMek unit list whose external IDs are the campaign's unit IDs, because `ShortResolver` finds the units by them.
- The host decides whether bots give up (`BotSurrender`, called by `CampaignGameManager.victory`), also for the bots of players (`PlayerBots`), which the campaign does not know: tell them apart with `PlayerBots.isBotOfPlayer`, not by name.
- With `LeaveBotBattleAllowed` of an operation, players can be attacked while they fight a bot, and leave it (`BotBattleGuests`).
- MegaMek drops its list of units when a battle begins, and who waits for the list at that moment waits forever. Code that runs on a host during a battle must not wait for it: use `UnitUtils.getReportName`.
- Reports about such a battle count only from its own host, which signs on with a password made for this battle.

**Campaign months** (`mekwars.server.campaign.months`, setting `UseCampaignMonths`, off by default) give every player own months, which have nothing to do with `CampaignYear`. `PlayerMonth` is the state of a player, `CampaignMonths` the rules. `CampaignMain.fromUser` asks `CampaignMonths.getRefusal` before every command: a new command with which players fight, repair, buy, sell, hire or train must be added to `DowntimeActivity` or `CampaignMonths.BATTLE_COMMANDS`. `ShortResolver` opens the downtime in both of its ways to end a battle. The staff commands extend `MonthStaffCommand` and call `MonthOrders`; months for a faction or everyone are only counted (`MonthGrants`), and every player gets the difference at login, or at once if online.

### Error reports

MegaMek's `MMLogger` passes every logged exception to Sentry, which ignores it until `ErrorReporting.start` (Common) was called. The server and the client call it in `MWServ.main` and `MWClient.main`. It is off unless `sentry.properties` in the folder of the program has `enabled=true` and a `dsn`; never commit a DSN. `ErrorReporting` removes private data and limits repeated errors (`ErrorReportLimit`): do not add logs or names of threads and players. `PerformanceTrace` measures the steps of a task if the file has a `traces-sample-rate`, so far only the start of the client; its names must be fixed texts. The updater must stay without it. The Gradle plugin of Sentry only adds the libraries.

### Configuration and persistence

Paths are relative to the server's working directory; `MekWars/server-dist` is the template for one, and `gradlew installServer` builds a complete one.

- `data/serverconfig.txt`: network-level settings, read via `MWServ.getConfigParam` (returns `"-1"` if missing).
- `data/campaignconfig.txt`: gameplay settings, read via `CampaignMain.getConfig` and typed variants. Every key must have a default in `DefaultServerOptions`: at startup, keys without one are deleted from the operator's file (except `*RewardPointMultiplier`). Admin-editable settings also need a control in `MekWarsAdmin`'s `serverConfigDialogs`.
- `data/factions.xml` and `data/planets.xml` only seed a new campaign; live state is saved under `campaign/` and takes precedence afterwards. Terrain XML is read on every start.
- Files under `campaign/` are written and read with `SavedFile` (`mekwars.server.campaign.saves`), never with a plain stream: it replaces a file in one step and keeps the version before it as `.bak`. A file is complete if it ends with a line break. Players only go through `PlayerFiles`, which locks a player whose file and backup cannot be read (`isLocked`): code that treats a missing player as a new one must ask it first. `SPlayer.fromString` throws if the text cannot be read; do not use or save that player.
- One action is saved together with `SaveGroup` (same package): `setSave()` within it only notes the player, and the end of the group writes all noted players, factions and planets and `topserverid.dat`. Every user command, each tick of the two markets and each result of a battle is a group. Use `try (SaveGroup group = SaveGroup.begin())` for other actions that change more than one of them, such as those of a thread. Factions and planets are only noted by the methods that call `SaveGroup.addFaction` and `addPlanet`; add the call to new ones that move units, money or land. Until the end of the group the files have the old state: ask `PlayerFiles`, do not look at the files. Code that ends the program calls `SaveGroup.saveNow()` first. Several files are listed in `campaign/pending/changes.dat` before they are changed, and `SavedFile.finishPending` repeats this after a crash.
- Saved files and messages to the client are separate: `toSaveText` and `toClientText` of `SPlayer`, `SUnit`, `SArmy`, `SPilot` and `SPersonalPilotQueues`. Loading a player sends nothing to the client. Never put data into `toClientText` that only the server may know.
- Players (`SPlayer.getPlayerId`) and factions (`House.getId`) have permanent numbers, which are never used again. Refer to them by number in new files, not by name. `PlayerFiles.save` gives a new player the number; 0 means that there is none yet. `campaign/topserverid.dat` has the last ones.
- `generatefactions.bat`/`.sh` in the server folder (`mekwars.server.tools.FactionGeneratorMain`) makes a `data/factions.xml` for a game year, by default from the factions and years of the Master Unit List (`MulFactionList` reads its one main page, or the supplied `mul-factions.txt` if that fails; do not read its other pages, `robots.txt` forbids the ones by era). `mul-factions.txt` also has the MegaMek key of each faction, which planets and force generator need: add new factions there. `--all-factions` takes MegaMek's factions instead. Without arguments it opens a window; `--help` lists the arguments. With `--planets` it also writes `planets.xml`, `terrain.xml`, `advterr.xml` and `map-report.md`, from MekHQ's planetary systems (`MapGenerator`). `--playable-only` takes only the factions that MegaMek tags `PLAYABLE` and leaves out worlds without such an owner, as the default does; with `--keep-hidden-worlds` they stay as empty systems with the flag `CONNECTOR`. The factories of these worlds are lost, not moved. It does not change the build tables (see `generatebuildtables`). The template holds the generated map of 3025 (all canon systems except abandoned worlds; connector systems carry the planet flag `CONNECTOR`, see `Planet.isConnector()`, and are hidden from players), and `CampaignYear` in its `campaignconfig.txt` must match.
- Single player factions (`SinglePlayerFactions`) have a mark in their save, `SHouse.isSinglePlayerFaction()`. Ask that method, not the setting `AllowSinglePlayerFactions`, whether a faction is one: the setting only means that the whole server is made for them, and only then does a new faction get a planet. Nobody can defect to one, but `ForcedDefectCommand` ignores that on purpose. Every command by which a player leaves the campaign or a faction must call `dissolveIfEmpty`.
- A contract ends in `MercHouse.removePlayer`, with the refund. Code that removes a player only for a moment, such as `ChangeNameCommand`, must keep the contract itself.
- `data/buildtables/<folder>/<producer>_<weight class>[<type>].txt` say what factories build, in the syntax of MegaMek's random assignment tables or in the old one of MekWars. Read and write them only with `BuildTableFile` (Common) and the server's `BuildTable`; do not split the lines elsewhere. The new syntax has unit names, but MekWars stores unit files: `UnitFileNames` translates and needs the loaded unit cache. `convertbuildtables.bat`/`.sh` in the server folder (`BuildTableConverterMain`) converts the old syntax.
- `generatebuildtables.bat`/`.sh` in the server folder (`BuildTableGeneratorMain`) makes the build tables of all factions in `factions.xml` with MegaMek's force generator (`ForceGeneratorSource`); the abbreviation of a faction is its key there. `--help` lists the arguments. The force generator is only usable after the unit cache is loaded, and does not include salvage in its tables: `addSalvage` does that. Two runs can differ slightly in a few weights, because MegaMek rounds sums whose order varies.
- The server creation wizard opens in `MWServ.main` before anything is read, if there is no saved campaign and no `campaign/created-by-wizard.txt` (`ServerWizardLauncher`). `ServerWizardFrame` is the window, `ServerWizard` the work: it calls the generators below, copies an old server (`OldServerImport`) or makes a blank slate. Everything is made in `wizard-work` and moved to its place at the end; replaced files go to `wizard-backup`. `--no-wizard` or a missing screen skips it, and the start scripts must not set `java.awt.headless`. The install tasks do not add template build tables or operations to a server that the wizard has set up. Players see `ServerName` of `campaignconfig.txt`; `SERVERNAME` of `serverconfig.txt` is only for the news feed, so the wizard sets both. `OldServerFiles` finds the parts of an old server: a server folder, or a backup set of folders or ZIP archives (`data2025.10.11.13.00.zip`). `OldServerImport` copies known files; other `.dat`, `.txt` and `.xml` files are copied too, or go to `data/old-server-files` if the new server has its own version. A backup has no `topserverid.dat`, so the import makes one from the saved units. Empty `.dat` files are restored from their `.bak`, and units whose file has another name in MegaMek now get the new file name, in the saves and in the build tables. `UnitImport` imports and converts custom `.mtf` and `.blk` files into `data/mekfiles/custom`; the older formats are ignored on purpose.
- `createfactories.bat`/`.sh` in the server folder (`FactoryCreatorMain`) puts factories into `planets.xml` from the `manufacturer` and `primaryfactory` of all unit files (`UnitFile`; the two lists have the same order). A manufacturer gets one factory per world, type and weight class, named like "Defiance Industries (Heavy Mek)"; the founder is who controls the world on January 1 of the year. Unit files name no world for infantry: `InfantryWorlds` puts one factory for it on the capital of each faction (MekHQ's `Faction.getStartingPlanet`), or on its world with the most people if the map does not give it the capital (`--infantry capitals|all|none`). Only a faction with most of the influence, and at least half, can use the factories of a world, so a shared capital does not count. The next run recognizes its factories by that kind of name and replaces them. `FactoryWorldFinder` translates the names of worlds. Units that are introduced after the year are left out, except with `--all-years`. DropShips and other large spacecraft count as heavy Aero units, but the generated Aero tables only have fighters. What was not found is in `factory-report.md`. BattleArmor, ProtoMek and Aero factories need build tables of these types (`generatebuildtables --types`); the template has them for BattleArmor and Aero. Factories without a table of the founder or a Common one are left out (`FactoryTables`), but types without any table are not checked: generate the tables first. In the template this leaves out 15 BattleArmor factories.
- Pilots get their names from `PilotNames`, which uses MegaMek's name and callsign generators (`data/names`, by the abbreviation of the faction), or `data/pilotnames` if the setting `UseMegaMekPilotNames` is off. Names must not contain the separators of the protocol; it removes them.
- `gradlew generateMap -Pyear=3025` writes the same files to `build/generated-map/<year>` for review, starting from the template (options in `gradle/map-generator.gradle`, for example `-PallFactions`, which the template was made with). A rerun replaces the generated terrains and climates, which stand between marker comments; do not edit those by hand. Each continent has its own climate, so `advterr.xml` has about 37,000 entries: do not search or log them one by one.

`history.txt` is the changelog, including notes to server operators.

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
Every source file must begin with the exact block comment below with package name set to `MekWars`.
- **New Files**: Set the copyright year to the current year (`2026`).
- **Existing Files**: Merge at the top above any existing copyrights NOT belonging to The MegaMek Team. If updating a single year, hyphenate with the current year (e.g., `2020-2026`). If already hyphenated, update the end year to `2026`.
- **Dual License**: Java source code uses GPLv3 (as below); non-code assets/data use CC-BY-NC-SA-4.0.

```java
/*
 * Copyright (C) 2026 The MegaMek Team. All Rights Reserved.
 *
 * This file is part of MekWars.
 *
 * MekWars is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License (GPL),
 * version 3 or (at your option) any later version,
 * as published by the Free Software Foundation.
 *
 * MekWars is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty
 * of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * A copy of the GPL should have been included with this project;
 * if not, see <https://www.gnu.org/licenses/>.
 *
 * NOTICE: The MegaMek organization is a non-profit group of volunteers
 * creating free software for the BattleTech community.
 *
 * MechWarrior, BattleMech, `Mech and AeroTech are registered trademarks
 * of The Topps Company, Inc. All Rights Reserved.
 *
 * Catalyst Game Labs and the Catalyst Game Labs logo are trademarks of
 * InMediaRes Productions, LLC.
 *
 * MechWarrior Copyright Microsoft Corporation. MekWars was created under
 * Microsoft's "Game Content Usage Rules"
 * <https://www.xbox.com/en-US/developers/rules> and it is not endorsed by or
 * affiliated with Microsoft.
 */
```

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
