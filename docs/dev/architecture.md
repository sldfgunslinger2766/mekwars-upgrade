# Architecture of the client and the protocol

## Architecture

`Common` is the shared library; every other module depends on it and on MegaMek, and not on each other. `Common` is not just data: it also holds most of the client's Swing UI (`common.gui`, including `CMainFrame`) and the client-side protocol handlers, written against the `IClient` interface that both `MWClient` and `MWDedHost` implement (each extends `GameHost`, which hosts MegaMek games).

The client uses FlatLaf themes, set up in `common.gui.ClientTheme`. Do not use fixed colors in the UI: leave colors to the theme, or adapt them with the methods of that class so that they are readable in light and dark themes and follow a change of the theme.

The look of the client has two styles (`WindowStyle`): "Console" with the theme `ConsoleLaf` in one of the colors of `WindowColor`, and "Classic" with the theme that the player chooses. Use `WindowParts` for headings, notes and frames, `StatusColors` for good, warning and danger (it knows the setting for color blind players), and `ArrowSplitPane` for parts that the player can hide. With a scaled screen the first line of pixels of a component can be cut off: do not draw an outline there.

`UnitTable` and `Renderer` draw the units of the headquarters; `UnitToolTip` builds the tooltip only when it is needed. `DamageLevel` is the one source for the gauge, the scars on the picture and the tooltip.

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

### Pilot skills and abilities

- `PilotAbility` (Common) lists the abilities of MegaMek with their IDs, options, unit types and choices. Settings, windows and server skills come from it: a new ability only needs an entry there. Abilities with `hasFlatBattleValue()` share the server class `MegaMekAbilitySkill`; the others have classes of their own.
- The skills that only MekWars has (Astech, Trait, Gifted and so on) are not in that list, only in `PilotSkill`.
- Gunnery/Laser, /Missile and /Ballistic have no option in MegaMek. `UnitUtils.createEntityPilot` sets the separate gunnery values of the crew, which MegaMek only uses with the game option `rpg_gunnery`.

### Pilots and crews

- Pilots, crews and the prices of their training are MekWars' own code. Do not convert them into the `Person` of MekHQ, and do not take roles, skill levels or prices from `mekhq.campaign.personnel`. This is an exception to "Using MekHQ and MegaMekLab" above.
- Planned for the Chaos Campaign: one crew entry for each unit, with a fixed type that is set when the crew is hired. A unit takes only crews of its type. Only units with several pilots (such as tripods and QuadVees) need more than one entry.
- One pilot stands for the whole crew of a unit. The places that change for Warchest are marked `TODO (Warchest)`.
- `PilotUpgradeCost` has the prices of pilot training, for the server and the client.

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

### Ports in the router (UPnP)

`RouterPorts` (Common) opens and closes ports through `megamek.common.net.upnp.UPnP`, in a thread of its own, because the router can take seconds; never call `UPnP` directly. It closes only what it opened, and notes that in `data/open-router-ports.txt` for the next start after a crash. `GameHost.openRouterPort` uses it for clients and dedicated hosts. `HomeNetwork` (server) uses it for the ports of the server and of the hosts of bots, which can run in containers and so cannot do it themselves; it also decides which address of a battle each user gets (`MWServ.describeGame`). The setting `UPNP` is in `serverconfig.txt` or `mwconfig.txt`, off by default. Tests without a real router: `RouterPortsNetworkTest` with `SimulatedRouter`, and the live test, see `docs/live-test.md`.

### Error reports

MegaMek's `MMLogger` passes every logged exception to Sentry, which ignores it until `ErrorReporting.start` (Common) was called. The server and the client call it in `MWServ.main` and `MWClient.main`. It is off unless `sentry.properties` in the folder of the program has `enabled=true` and a `dsn`; never commit a DSN. `ErrorReporting` removes private data and limits repeated errors (`ErrorReportLimit`): do not add logs or names of threads and players. `PerformanceTrace` measures the steps of a task if the file has a `traces-sample-rate`, so far only the start of the client; its names must be fixed texts. The updater must stay without it. The Gradle plugin of Sentry only adds the libraries.
