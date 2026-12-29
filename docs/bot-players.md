# Bot players: design and implementation

A faction can defend itself when no player does. A temporary bot player gets a generated garrison, and the server starts a
dedicated host on which MegaMek's bot, Princess, fights the attacker. This document is for developers. Operators find
settings and instructions in [`BotPlayers.txt`](../MekWars/server-dist/docs/BotPlayers.txt), which is in the folder `docs` of
every server.

State: December 25, 2026, branch `bot-players`.

## Contents

- [Requirements and decisions](#requirements-and-decisions)
- [How a battle runs](#how-a-battle-runs)
- [Components](#components)
- [The bot player](#the-bot-player)
- [The garrison](#the-garrison)
- [The host](#the-host)
- [How a battle ends](#how-a-battle-ends)
- [Rewards and losses](#rewards-and-losses)
- [The turn timer](#the-turn-timer)
- [Hidden units](#hidden-units)
- [Threads and races](#threads-and-races)
- [Security](#security)
- [Changes to existing code](#changes-to-existing-code)
- [Tests](#tests)
- [Differences from the plan](#differences-from-the-plan)
- [Open points](#open-points)
- [Decisions to review later](#decisions-to-review-later)
- [Where to change what](#where-to-change-what)

## Requirements and decisions

| Requirement | Solution |
|---|---|
| A bot player for the faction that is the target of an operation | A real `SPlayer` in that faction, so that the operation, the resolver and the reports work as with a person |
| Units | A temporary garrison from the build tables of the faction, with about the battle value of the attacker |
| Triggers can be configured | Timeout, no opponents, attacker's choice, and bot-only operations, in the pane "Bot Player" |
| Own rewards, and no lasting damage on request | Percentages for all operations, and the existing `NoDestructionMode` |
| A host on the side of the server, on demand, in a container if possible | The server starts `MekWarsDed.jar` for one battle, with Docker or Podman or as a process |

The protocol between client and server is unchanged. Players need no new client; only administrators do, for the pane.

## How a battle runs

```mermaid
sequenceDiagram
    participant A as Attacker (client)
    participant S as Campaign server
    participant H as Bot host
    A->>S: /c attack
    S->>S: ShortValidator: opponents? otherwise a bot?
    S->>S: BotPlayerManager.onAttack: now, timer or choice
    Note over S: A player can still defend
    S->>S: create bot player and garrison, claimDefense, addDefender
    S->>H: start with battle.properties and garrison.mul
    H->>S: sign on as [Dedicated] Bot-n, open the game (NG)
    S->>A: "The battle is ready"
    H->>H: Princess joins and adds the garrison
    A->>H: join, map and options, units, done
    H->>H: battle
    H->>S: report (CR)
    S->>S: ShortResolver, with the settings of the bots
    H->>H: ends with an exit code
    S->>S: remove bot player, units and folder
```

The attacker's client sets the map and the game options, as in every battle. Princess is ready as soon as the attacker has units
in the game. Changes in the lounge make everybody undone, so the host repeats that.

## Components

Server, package `mekwars.server.campaign.bot`:

| Class | Task |
|---|---|
| `BotPlayerManager` | Decides when a bot defends, starts battles, and looks after them until everything is cleaned up |
| `BotPlayers` | Names, creates and removes bot players; finds the defending faction; knows which operations are unsuitable |
| `GarrisonGenerator` | Draws the army |
| `BotHostManager` | Ports, passwords, folders, and the number of hosts |
| `BotHostLauncher` | Interface with `ProcessBotHostLauncher` and `ContainerBotHostLauncher` |
| `BotHost` | A running host |
| `BattleFolder` | Makes the folder of a battle, links data into it, and deletes it safely |
| `BotBattleGuests` | Players who fight a bot and may leave it for the attack of a player |
| `BotSettings` | Typed access to the settings `Bot*`; reads them each time, so changes count at once |
| `BotMessages` | Texts for players, from `messages.properties` |

Elsewhere:

| Class | Task |
|---|---|
| `mekwars.common.campaign.bot.BotBattleSettings` | The file `battle.properties`, and the exit codes |
| `mekwars.common.campaign.bot.PlayerBots` | Makes the bots of players, chooses Princess or Caspar, and tells the bots of players from those of the campaign |
| `mekwars.common.campaign.clientutils.BotSurrender` | Decides whether bots give up |
| `mekwars.dedicatedhost.BotBattle` | Lets the bot fight one battle, then ends the program |
| `mekwars.dedicatedhost.HiddenGarrison` | Chooses the units that the bot hides |
| `mekwars.common.campaign.clientutils.HiddenDeployment` | Lets hidden units deploy with walk-on deployment, on every host |
| `mekwars.server.campaign.commands.BotDefendCommand` | `/c botdefend#<attack number>`, behind the link in the chat |
| `mekwars.admin.dialog.serverConfigDialogs.BotPlayerPanel` | The pane "Bot Player"; the names of the controls are the keys of the settings |

The defaults of all settings are in `DefaultServerOptions`.

## The bot player

Bot players are called `[Bot] <faction>`, `[Bot] <faction> 2` and so on, up to `BotPlayersPerFaction`. They exist only during
their battle.

- `BotPlayers.isBot(name)` is the only test for them. Use it instead of comparing names.
- They wait in the reserve and are never active, even after the battle (`SPlayer.setFighting`). Players could attack them
  otherwise. They get no immunity either.
- `CampaignMain` neither loads nor saves them, leaves them out of the list of players that clients get at the login, and drops
  messages to them. Chat would be stored for a later login otherwise.
- After a battle, `CampaignMain.getPlayer` returns `null` for them. Code that goes through the players of a finished operation
  must expect that.

`BotPlayers.findDefender` chooses the faction: the one with the most influence on the planet, without the attacker, the training
faction and the share that belongs to nobody.

## The garrison

`GarrisonGenerator.createArmy` works like this:

1. It removes types from `BotUnitTypes` that the operation does not allow for defenders.
2. It draws units with a random type and weight class with `BuildTable.getUnitFilename`, which uses the table `Common` if the
   faction has none. Error units and unit lists are ignored.
3. It adds what fits until the battle value is within the tolerance. After 25 misses in a row, or 24 units, the garrison is
   complete.
4. It does this up to 50 times, and keeps the closest army that `ShortValidator.isValidDefender` accepts. It stops as soon as one
   is within the tolerance.

Only the chosen units get campaign IDs, so that the others use up none. If no garrison is valid, the attacker is told, and the
attack is cancelled unless players can still defend.

## The host

### Starting

`BotHostManager.start` takes a free port and makes the folder `bot-hosts/battle-<n>` in the folder of the server:

| Content | Purpose |
|---|---|
| `battle.properties` | Name and password of the host, addresses, ports, players, deployment edge, behavior, minefields, hidden units, timeout |
| `garrison.mul` | The units, as a unit list of MegaMek |
| `mmconf` | A copy, because the host changes it |
| `data` | The parts in `BattleFolder.SHARED_DATA`, linked or mounted |
| `logs`, `savegames` | Files of the host; what Java prints is in `logs/start.log` |

The external IDs of the units in `garrison.mul` are the unit IDs of the campaign. `ShortResolver` finds the units in the report by
them. `BotBattleTest` checks that they survive the file.

The command is `java -jar MekWarsDed.jar --bot-battle battle.properties`. In this mode, `MWDedHost` takes its settings from the
file instead of `mwconfig.txt`, ignores commands from other users, and does not restart or update itself. It ends when it cannot
reach the server or loses it.

The host signs on first, then reads the units in a thread of its own (`MWDedHost.readGarrison`), and opens the battle when they
are there. The server announces the battle when it is open. `BotHostStartTimeout` applies to the sign-on and again to the reading.

`MWServ` replaces the address that the host reports with `BotHostAddress`, because the host does not know how players reach it.

### Process

`ProcessBotHostLauncher` uses the Java that runs the server. The shared data are junctions on Windows, where symbolic links need
an administrator, and symbolic links elsewhere.

**Delete such folders only with `BattleFolder.delete`.** Other methods can follow a junction and delete the MegaMek data of the
server. Java does not report a junction as a symbolic link, but as a directory for which `isOther()` is true.

### Container

`ContainerBotHostLauncher` runs the image `eclipse-temurin:21.0.13.1_2-jre` without changes, with the program and the data
mounted read-only. Only the battle folder can be written to. The container has no capabilities, no root user, limits for memory
and processes, and a read-only file system. Only the game port is published. It reaches the server as `host.docker.internal`.

`BotHostMode` `Auto` checks for each battle whether Linux containers work, and uses a process otherwise.

## How a battle ends

`BotPlayerManager.checkBattles` runs every second and compares each operation with its host. The host tells how it went with its
exit code:

| Code | Constant | Meaning | Reaction |
|---|---|---|---|
| 0 | `EXIT_FINISHED` | The battle has a result | The report resolves it. Without a valid one after 15 seconds, the attack is cancelled |
| 20 | `EXIT_NOT_JOINED` | The attacker was not there before the battle began | Cancelled |
| 21 | `EXIT_ATTACKER_LEFT` | The attacker left a running battle, or reset the game | The bot wins |
| 22 | `EXIT_ERROR` | The host failed | Cancelled |
| other | | The host was killed or crashed | Cancelled |

A cancelled attack ends with `TERM_BOT_HOST_ENDED`, which also works for a running operation. The costs of the attack are paid
back, and the attacker is active again.

After the operation has ended, the bot player stays for 5 more seconds, because the resolver still uses it. The host stays while
the attacker looks at the result, for up to 60 seconds; the server stops it after 180 seconds at the latest. Logs of battles
without a result go to `logs/failed-battle-<n>`.

`BotBattle` listens for the victory phase instead of checking for it. The game returns to the lounge as soon as the players leave
the result, which can take less time than the interval of the checks.

At its start, the server deletes the battle folders that a crash left behind.

### Giving up

MegaMek's `ChatProcessor` lets a bot admit defeat as soon as a player claims the victory, and never on its own. The host
therefore decides for all bots in a battle, those of players too, in `BotSurrender` and `CampaignGameManager`:

- `CampaignServer` drops `/defeat` of a bot. It also reads the reports in which bots name their withdrawing units.
- `CampaignGameManager.victory()` runs at the end of each round, before MegaMek looks for a winner. It claims the victory for
  the only side that is not beaten, and lets the beaten bots admit defeat. MegaMek forgets a claim after the round.
- `/defeat` of a player against bots only becomes a claim for the bots, so that nobody has to confirm it.
- The minimum number of rounds comes from the campaign server as `BSR|<rounds>` (`BotSurrenderRule`), with `HUL|`. Older hosts
  ignore it.
- `VictoryOptions` makes MegaMek's conditions for a victory. If the battle has some, `BotSurrender` leaves the decision to them.

### Leaving a bot for a player

If the operation has `LeaveBotBattleAllowed`, `BotBattleGuests.getOpponents` adds players who fight a bot to the opponents of an
army. They are looked up for each attack, not kept in the lists of `OpponentListHelper`. `DefendCommand` first claims the defense,
then calls `BotPlayerManager.leaveBattle`, which terminates the battle with `TERM_LEFT_BOT` and stops its host. If the battle was
decided in this moment, the claim is released. `isReportAccepted` refuses late reports of that host, because they would count for
the new battle of the player.

## Rewards and losses

`ShortResolver` asks `ShortOperation.isBotBattle()` and applies the settings:

- Money and reward points, influence, and experience of player and pilots are scaled after the operation has calculated them.
- The points of the planet are scaled with `BotInfluencePercent`; `ModifyLandExchangeByExp` is ignored.
- The rating does not change.
- Without `BotAllowSalvage`, units of the bot that could be salvaged count as destroyed.
- With `BotNoDamage`, `nonDestructionMode` is on, as in operations with `NoDestructionMode`.

## The turn timer

MegaMek's timer (`megamek.client.ui.util.TurnTimer`) runs in the client of each player and follows five game options,
`turn_timer_*`. MekWars only sets these options; there is no timer in its own code. Princess does not use it.

`TurnTimerOptions.get` returns the options for a battle. `ShortOperation` appends them to its message `GO|`, when the battle
begins and it is known whether a bot defends. `GameOptionsCommand` in the client keeps the last value of each option, so they
replace those of the server. The client sends them to the host, also to the host of a bot. The order is:

1. the operation, with `UseOperationTurnTimer` (defaults in `DefaultOperation`, tab `TurnTimerPanel` in the operation editor),
2. the campaign configuration, with `UseTurnTimer` and optionally `TurnTimerOnlyWithBots` (pane "Bot Player"),
3. the MegaMek game options of the server.

One level counts with all its values; the levels are not mixed. Values that are negative or not a number are 0, no limit.

MegaMek has no timer for deployment and for reports.

## Hidden units

Princess reveals hidden units (`Princess.revealEntities`), but never hides any. `GameHost.gamePhaseChange` therefore calls, when
MegaMek changes from the lounge to the phase `EXCHANGE`:

1. `BotBattle.hideUnits`, which hides `BotHiddenUnitsPercent` of the units, the slowest first. At this time the attacker can no
   longer see it in the lounge.
2. `HiddenDeployment.prepare`, for the units of all players. It first shows units above the limit of the operation.

The host does not know the operation. `MWServ.sendHiddenUnitsLimit` therefore sends it `HUL|<type>|<value>` when a player with an
operation joins it, and when the battle of a player on the host begins. Older hosts ignore this message.

Planning the deployment is necessary because of walk-on deployment. In the deployment phase, MegaMek skips units that can walk on; in the movement
phase, it skips hidden ones. A hidden unit at an edge would never come. `RulesGame.canWalkOnThisRound` is only true for units that
start at an edge, so hidden units get the zone `START_ANY` with a rectangle at their edge. They deploy in the deployment phase of
round 0, before the first initiative. All other units at an edge get deployment round 2.

Both change the game of the server directly. MegaMek plans the deployment after `EXCHANGE` and sends all units to the clients
before the next phases, so the clients need no change. The zones 11 to 18 ("deep") are no alternative: MegaMek now uses these
numbers for zones that a map defines.

## Threads and races

- All work of `BotPlayerManager` happens in its own thread, "Bot Players". Commands call `onAttack`, `takeOver` and `choose`,
  which only plan work there. They can hold locks that the defense needs.
- A bot defends 2 seconds after the attack at the earliest, because the attack command still sets up the attacker after it created
  the operation.
- A player and a bot can want to defend at the same moment. `ShortOperation.claimDefense()` returns `true` only once, and only
  its winner may call `addDefender`. `DefendCommand` uses it too.
- When the last possible defender leaves, `OperationManager` asks `takeOver` before it cancels the attack.
- If all bots or hosts are busy, the manager tries again every 30 seconds.

## Security

- `ServerWrapper.signOn` refuses names that begin with `[Bot]`. Names that begin with `[Dedicated] Bot-` need the random password
  that the server made for the host.
- `CampaignMain` ignores reports about a bot's battle that do not come from its host.
- `BotContainerCommand` can only be `docker` or `podman`. Administrators can change it from their client, and must not be able to
  run other programs on the server.
- A host sees only the data in `SHARED_DATA`, not the passwords or the campaign. For a process, this only follows from its
  folder; only a container enforces it.
- The games have no password, as on other dedicated hosts, so other players can connect to them.

## Changes to existing code

| File | Change |
|---|---|
| `ShortValidator` | A bot replaces missing opponents at the three places that refused the attack; `isValidDefender` |
| `OperationManager`, `I_OperationManager` | Calls of the manager; termination with `TERM_BOT_HOST_ENDED` |
| `ShortOperation` | `claimDefense`, `isBotBattle`, deployment edge and minefields of the defender; opposite edges for bot battles |
| `ShortResolver` | Rewards, salvage, no-damage mode; no scrap threads for bots |
| `DefendCommand` | Claims the defense; refuses bot-only operations |
| `CampaignMain` | Owns the manager; exceptions for bot players; checks reports |
| `DefaultOperation`, `OperationsDialog` | Defaults and tab of the turn timer |
| `SPlayer`, `ImmunityThread` | Bots are never active or immune |
| `BuildTable` | `isErrorUnit` |
| `MWServ`, `ServerWrapper` | Address of the hosts; reserved names |
| `MWDedHost` | The mode for one battle |
| `ServerConfigurationDialog`, `DefaultServerOptions` | The pane and the defaults |
| `gradle/distributions.gradle` | The server gets the dedicated host, `boards` (129 MB) and `mapsetup` |
| `MekWarsDedicated/build.gradle` | Unit tests |

## Tests

### Unit tests

| Class | Checks |
|---|---|
| `BotBattleSettingsTest` | The battle file, also incomplete ones |
| `BotSettingsTest` | Defaults, invalid values, scaling, allowed container programs |
| `BotPlayersTest` | Names, number of bots, removal, defending faction |
| `GarrisonGeneratorTest` | Selection by battle value |
| `BattleFolderTest` | Shared data; deleting links does not delete their targets |
| `BotHostManagerTest` | Ports, protected names, both commands |
| `HiddenGarrisonTest` | Which units are hidden |
| `HiddenUnitsLimitTest` | The limit of the operation, and its message |
| `HiddenDeploymentTest` | Hidden units can deploy from every edge, others walk on from round 2 |
| `DeploymentOptionsTest` | The options of the operation, and that MegaMek knows them |
| `BotBattleTest` | Unit IDs survive the unit list |
| `TurnTimerOptionsTest` | Which level counts, invalid times, and that MegaMek knows the options |

```
./gradlew :Common:test --tests '*bot*' --quiet --console=plain
./gradlew :MekWarsServer:test --tests 'mekwars.server.campaign.bot.*' --quiet --console=plain
./gradlew :MekWarsDedicated:test --quiet --console=plain
```

These tests and Checkstyle passed on December 25, 2026.

### Complete battles

They ran on December 25, 2026 on Windows 10, against an installed server in a separate folder. The attackers were a script that
speaks the client protocol and lets Princess play. All hosts ran as processes.

| Situation | Result |
|---|---|
| No opponents | Bot at once; host ready after 11 to 15 seconds; battle, report and payout |
| A player ignores the attack for 25 seconds | The bot defended 28 seconds after the attack |
| A player defends in time | No bot |
| The attacker chooses the bot | Bot after 2 seconds |
| Bot-only operation with a possible defender online | Not offered to the player; bot at once |
| Two battles of one faction; a third attack | Both ran; the third waited for a free host |
| The attacker does not join | Cancelled after the timeout; attacker active again |
| The attacker leaves the battle | The bot won after the timeout |
| The host is killed | Cancelled within seconds; logs kept |
| The server is killed | The host ended by itself; the folder was deleted at the restart, and the shared data were intact |
| Pay 1000 and 10 planet points at 50 percent | 500 and 5 |
| `BotNoDamage` off and on | The destroyed unit was lost; it came back |
| Turn timer: 90 seconds of movement on the server, 45 without extension in one of two operations, both fought at the same time | Each host got the values of its own battle |
| Core Rules, 100 percent hidden, limit of one unit; the attacker hid one unit too | One hidden unit of each side deployed before round 1; the others walked on in round 2 |
| Core Rules, 100 percent hidden, no limit | The only unit of the bot stayed hidden until the attacker moved next to it in round 4 |
| Sign-on as `[Bot] ...` or `[Dedicated] Bot-1` | Refused |

### A game with the real client

On 2026-12-28, one campaign server and two real clients (Hanse and Theodore, on the same computer) played with an operation that
has `LeaveBotBattleAllowed`. A helper program operated the clients: it sent their commands, made the moves and clicked the
buttons. The windows, the connections and the hosts were the normal ones. `BotNoDamage` was off, `BotMinimumRounds` was 2.

| Case | Result |
|---|---|
| Hanse fights a bot, Theodore attacks Hanse | Hanse gets the link to defend, and the note that they do not have to |
| Hanse accepts | The battle with the bot ends at once, its host stops, the costs of 50 are back, and the new battle begins |
| Hanse accepts after two units were destroyed and one was damaged | All units are undamaged, in the hangar and in the lobby of the new battle |
| Hanse does nothing | No penalty. The battle with the bot goes on, and after the delay a bot defends against Theodore |
| The battle of the two players is played to its end | Normal result: pay, experience and influence for the winner |
| Hanse enters `/defeat` once against a bot | The battle ends in the same round, and the campaign gets the result |

The player who leaves sees MegaMek's message "Disconnected!" and closes the old window.

The test showed two errors, which are corrected and were played again:

- The result of a battle was lost when its host closed soon after the end. Now the host reports a decided battle before it closes
  (`GameHost.reportBeforeClosing`), and a report no longer waits for MegaMek's list of units (`UnitUtils.getReportName`).
- The host of a bot was announced before it had read the units. Now it opens the battle afterwards. The units of the bot were in
  the lobby 4 seconds after the host had read them.

## Differences from the plan

- The default ports are 2360-2369. The planned 2350-2359 include 2350, the server's default if `SERVERPORT` is missing.
- There is no `Dockerfile`, because the plain Java image is enough. Nothing has to be built.
- Containers have no limit for the processor.
- Bot players are removed after a battle instead of waiting in the reserve.

## Open points

- **Container mode has never run.** Docker is not installed on the development computer, and virtualization is disabled in its
  firmware. To do: a complete battle in `Container` mode, the fallback of `Auto` while Docker is stopped, no leftover containers,
  and Linux with and without root.
- The process launcher is untested on Linux and macOS.
- Settings have not been saved from the pane. It was only checked as an image.
- Resetting a running game, which counts as leaving, has not been tried in a battle.
- Bots are untested with `UseNewOpManager`.
- MegaMek's window with the running turn timer has not been tried, because the script has no window. The tests only show that the
  host gets the options.
- Accepting a proposal to attack from reserve while fighting a bot is only covered by unit tests.
- Hidden units have not been tried on a host of a player, or in a battle between two players.
- There is no time limit for whole battles, only for turns. In one test, two bots passed turns forever because neither could reach the other.
- Bots get no automatic artillery, gun emplacements or MUL armies.
- `BotNoDamage` and the percentages apply to all operations, not to each one.
- With the defaults, `BotDefenseDelay` (180) is longer than `TimeToNondefensePenalty` (60), so players get the penalty before a bot
  defends.

## Decisions to review later

These three points work as described. They were decided while building the feature and may be changed later.

1. **MegaMek's victory conditions replace the decision of the bot.** If a battle has a condition such as destroyed battle value or
   a kill count, only the condition ends it, and a beaten bot does not give up. A limit of the rounds alone does not count.
   - Alternative: a beaten bot also gives up when conditions are set, whichever comes first.
   - Place: `BotSurrender.findRefusal` (`Refusal.CONDITIONS`) and the tests in `BotSurrenderTest`.
2. **The victory conditions of the server only count in battles with bot players.** If an operation has none of its own, the ones in
   the MegaMek game options of the server apply there. In battles between players they are switched off, as they always were.
   - Alternatives: let them count in all battles, which changes running campaigns, or add a setting for it.
   - Place: `VictoryOptions.get` and `VictoryOptionsTest`.
3. **Leaving a bot can be abused.** Somebody who is losing can ask a friend to attack, and so avoid all losses. The game with real
   clients showed it: two destroyed units came back. The setting is off by default, and `BotPlayers.txt` warns operators.
   - Alternatives: allow it only in the first rounds, only until the first unit is lost, or only once per period; keep the losses
     but pay nothing; or report it to the moderators.
   - Place: `BotBattleGuests.findBattle` decides who may leave, `BotPlayerManager.leaveBattle` what happens then. The campaign server
     does not know the round or the losses of a running battle in detail, so limits by round need a message of the host.

## Where to change what

| Task | Place |
|---|---|
| Add a setting | `DefaultServerOptions`, `BotSettings`, `BotPlayerPanel` and its properties file, `BotPlayers.txt` |
| Add a trigger | `BotPlayerManager.onAttack` or `takeOver` |
| Change the choice of units | `GarrisonGenerator.drawUnit` |
| Allow another kind of operation | `BotPlayers.UNSUITABLE`; check `ShortOperation.addDefender` and the resolver |
| Give the host more data | `BattleFolder.SHARED_DATA` and `serverData` in `gradle/distributions.gradle`; never settings or passwords |
| Update the Java of the containers | `ContainerBotHostLauncher.IMAGE`, together with `gradle/java-runtimes.gradle` |
| Change how Princess plays | `BotBattle.connect`, or `mmconf/princessBehaviors.xml` of the server |
