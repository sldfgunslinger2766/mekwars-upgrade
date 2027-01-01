# MekWars

MekWars is a persistent online campaign for [MegaMek](https://github.com/MegaMek/megamek). A central server keeps track
of factions, planets, players and units. Players manage their forces in the client and start MegaMek games from it. The
results of these games change the campaign.

This version is being upgraded to Java 21 and the current releases of MegaMek, MegaMekLab and MekHQ. `history.txt` lists
the changes, with notes for server operators.

## What you need

- A Java 21 JDK, for example [Eclipse Temurin](https://adoptium.net/temurin/releases/?version=21)
- Git
- About 10 GB of free disk space
- The source code of MegaMek, MegaMekLab and MekHQ, and the data in mm-data, in folders next to this one:

```
some-folder/
  megamek/
  megameklab/
  mekhq/
  mekwars/      this repository
  mm-data/
```

## Get the code

Run these commands in an empty folder. The folder names must be as shown above.

```
git clone --depth 1 https://github.com/MegaMek/megamek.git
git clone --depth 1 https://github.com/MegaMek/megameklab.git
git clone --depth 1 https://github.com/MegaMek/mekhq.git
git clone --depth 1 https://github.com/MegaMek/mm-data.git
git clone -b operation-start-up https://github.com/sldfgunslinger2766/mekwars-upgrade.git mekwars
```

The run configurations and the build described here are on the branch `operation-start-up`.

### If the newest MegaMek does not work

MekWars builds MegaMek from source, so a change there can break the build. These versions of 2026-12-24 work:

| Folder | Commit |
|---|---|
| `megamek` | `603d8b30990cc742c228856d0b47343071073efd` |
| `megameklab` | `1ca636218b9e4a72b5dfce58bc797bd66137421e` |
| `mekhq` | `5f7cd9713b0e74c1091ce460c86a953f3c9dfcd8` |
| `mm-data` | `09e533ba8696a7ab031ae510250f4f455b52d620` |

To use one of them, run this in its folder, with the commit from the table:

```
git fetch --depth 1 origin <commit>
git checkout FETCH_HEAD
```

## Run it

Run the commands in the `mekwars` folder. On Windows use `.\gradlew.bat`, on Linux and macOS `./gradlew`.

1. Start the server, and wait until its log says `Accepting socket connections on port 2347`:

   ```
   .\gradlew.bat runServer
   ```

2. Start the client in a second terminal:

   ```
   .\gradlew.bat runClient
   ```

3. Log in with any user name, no password, and the IP address `127.0.0.1`. To protect the name with a password, choose
   File > Register Nickname. Do not use a password that you use elsewhere: it is sent as plain text, and the server
   writes it to its log.

The first build compiles MegaMek, MegaMekLab and MekHQ and copies about 100,000 files, so it can take a long time. The
server and the client also read all unit files when they start for the first time.

| Command | What it does |
|---|---|
| `installAll`, `installClient`, `installDedicated`, `installServer` | Compiles and installs, or updates, the programs in `build/install` |
| `runClient`, `runDedicated`, `runServer` | Installs the program and starts it |
| `runClientNoBuild`, `runDedicatedNoBuild`, `runServerNoBuild` | Starts the program as it was last installed |
| `distributions`, `clientDistribution`, `dedicatedDistribution`, `serverDistribution` | Makes `.tar.gz` archives to give to others, in `build/distributions` |

Good to know:

- Edit the settings of your server and client in `build/install`. Installing again keeps them, and the campaign.
- **`gradlew clean` deletes `build/install` with your campaign.** For a real campaign, install in another place with
  `-PmekwarsInstallDir=<folder>`, or copy the server folder.
- Stop the programs before you install them again.
- `data/factions.xml` and `data/planets.xml` are only read when a new campaign starts. After that, the server uses the
  folder `campaign`.

### In IntelliJ IDEA

Open the `mekwars` folder as a Gradle project. The run configurations in `.run` appear by themselves, in the groups
Install, Run and Package.

## Use an archive

An archive needs neither Java nor the source code. Unpack it with `tar xzf <archive>`, which also works on Windows, and
start the program in its folder:

| Program | Windows | Linux and macOS |
|---|---|---|
| Client | `startClient.bat` | `./startClient.sh` |
| Dedicated host | `startDedicatedHost.bat` | `./startDedicatedHost.sh` |
| Server | `startserver.bat` | `./startserver.sh` |

Windows also has `MekWarsClient.exe`, `MekWarsDedicated.exe` and `MekWarsServer.exe`. They start the same programs with the
same settings. Players should prefer `startClient.bat`: only the scripts look for updates of the client before every start.

The folder `runtime` holds Java 21 ([Eclipse Temurin](https://adoptium.net)) for Windows, Linux (x64) and macOS (Intel and
Apple processors). The start scripts always use it, even if another Java is installed. You can delete the folders of the
other systems. Only on a system without a folder of its own, such as Linux on ARM, install Java 21 yourself.

Before its first start, the server opens the Server Creation Wizard. It asks for the name, the ports and the game year, and
then generates a campaign, makes a sandbox in which every player founds a faction, loads the data of an old server, or starts
with only the training faction. Without a screen, or
with the option `--no-wizard`, the server starts with the supplied campaign of 3025. To use the wizard again, stop the server
and delete its folder `campaign`: this deletes the campaign and its players.

The old server can be a server folder, or a backup of it. For a backup, select the folder that holds its parts, as ZIP archives
or unpacked: `data` and `campaign`, or `data`, `factions`, `planets` and `players` with or without the time in their names, as
a server makes them in `campaign/backup`. The old files are only read. The wizard can also import custom units (`.mtf` and
`.blk`, also in ZIP archives); players and dedicated hosts need the same files. See `data/server-wizard-report.txt` afterwards.

The server uses the ports 2347 (chat) and 4867 (data), set in `data/serverconfig.txt`. Set the address of the server for
a dedicated host in `data/mwconfig.txt`. A server or host at home can open its ports in the router itself: set `UPNP=true` in
its file, see `docs/NetworkSecurity.txt`.

## Updates for players

Every time a player starts the client with `startClient.bat` or `startClient.sh`, the updater compares its files with those
in the folder `client-files` of the server, and offers to replace the ones that differ. This needs the address of the server,
so it works from the second start on. If the server is offline or older, the client just starts.

For operators (complete instructions: `docs/AutoUpdater.txt` in the folder of the server):

- `client-files` has the structure of a client folder. It comes with the programs of the client. Add what your players need
  too, such as custom units in `client-files/data/mekfiles/custom`. The files in it are public.
- The version, for example `0.8.0.0-1a2b3c4d`, follows from the content of the files and is in the log at the start. You do
  not have to set it, or restart the server after a change.
- Updates use the data port of the server (4867). Settings, start scripts and the folder `runtime` of players never change,
  and files are never deleted.
- Updates are not encrypted or signed. Players should only accept them from servers that they trust.
- To use a web server instead, set `UPDATEURL` in the `data/mwconfig.txt` of the clients. It needs `LatestVersion.ver` with the
  name of a folder, and in that folder the files and the `Manifest.txt` that `MekWarsAutoUpdate.jar` makes.

## Bot players

If no player defends against an attack, a bot of the attacked faction can. The server generates its units and starts a host for
the battle, on which MegaMek's bot Princess fights. This is off by default. Operators switch it on in the server configuration,
page "Bot Player", and open the ports 2360 to 2369.

- For operators: `docs/BotPlayers.txt` in the folder of the server
  ([source](MekWars/server-dist/docs/BotPlayers.txt))
- For developers: [docs/bot-players.md](docs/bot-players.md)

## License

The source code is under the GNU General Public License, version 3 or later. Data of the MegaMek project is under
CC-BY-NC-SA-4.0. `LICENSE` explains which license applies to what. MekWars is derived from
MegaMekNET. `contributors.txt` lists the people who worked on it.

MechWarrior, BattleMech, `Mech and AeroTech are registered trademarks of The Topps Company, Inc. All Rights Reserved.
MekWars is not endorsed by or affiliated with Microsoft.
