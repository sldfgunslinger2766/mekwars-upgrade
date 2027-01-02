# Live test

The unit tests check single classes. The live test (module `MekWarsLiveTest`) plays with the installed programs, as
people would. It is the only automatic test of the start scripts, the supplied Java and the windows, and the way to find
problems that only exist on Linux.

## What it does

1. Starts a new server with `startserver`.
2. Starts two clients with `startClient`. The updater asks whether the server is the right one, and brings back a missing
   file.
3. Signs up two new players, who register, join a faction and make an army.
4. Plays a battle on a dedicated host (`startDedicatedHost`), one on the host of a player, and one against a bot. The
   players walk on, stand still for a round and agree on a winner. The bot is undamaged and must refuse to give up, so
   the player does. The server has to book the result.
5. Leaves another battle against a bot for good. The bot has to win and get a unit, and the player has to be free again.
6. Closes the clients and checks that they saved the passwords encrypted.
7. Takes the file of a unit away, and starts the server twice: without the file and with it. The player logs in and out
   each time, and the saved unit has to stay the same.

It does not look at the pictures. Look at them yourself after changes of windows.

## On GitHub

"Actions", "Live Test on Linux", "Run workflow". Choose the branch. The page of the run shows the results; `live-test` at
its end has the logs and the pictures. Pull requests that change the test run it, too. It plays three times at
the same time: all programs in one network, with a router, and a Chaos Campaign.

## On your computer

It works on Windows as well, opens real windows and takes the ports 2346 to 2369 and 4867. Use folders of their own: the
test changes the settings of the installed programs, and refuses a server that has a campaign.

```
./gradlew installAll :MekWarsLiveTest:jar -PmekwarsInstallDir=<new folder>
java -jar MekWarsLiveTest/build/libs/MekWarsLiveTest.jar <new folder> <folder for the results>
```

The second client is a copy of the first, `client2`.

## A Chaos Campaign

`-Dmekwars.livetest.chaos=true` before `-jar` loads the preset "Campaign Operations" and plays other steps after the
players have joined: they choose their starting force, fight one battle for WP, exchange WP for SP and train a pilot in
the downtime, let a unit be damaged in a battle against a bot, and repair it. The balances must be those of the preset.
Then the server starts again, and everything has to be the same.

## A campaign for a test by hand

`-Dmekwars.livetest.setup=true`, also together with the Chaos Campaign, stops after the players have joined. Then start the
server and both clients with their normal scripts. The player Hanse is an administrator, and both log in by themselves.

## With a router (UPnP)

`-Dmekwars.livetest.router` before `-jar` turns the option UPNP on in all programs, and leaves out steps 5, 7 and the passwords:

- `none`: there is no router with UPnP. The programs have to say so, and everything else must work. This also works on
  Windows. Do not use it in a network whose router has UPnP: the programs would open real ports.
- the path of `MekWarsLiveTest/router/home-router.sh` (Linux, needs `sudo`): the script makes three separate networks: a
  home with the server, the dedicated host and one player; a router with `miniupnpd`, which many real routers use; and an
  internet with the other player, who only gets in through ports that are open in the router. The test checks which ports
  are open during and after each battle, and after the end of the server. `start` and then `check` try the router without
  MekWars in a few seconds.

`RouterPortsNetworkTest`, a unit test, covers what is hard to play: a router that refuses, is slow or restarts, a program
that is killed, and ports that belong to others. Neither test replaces a real router and the firewall of Windows.

## How it works

`LiveTest` starts the programs and waits for messages in their logs. The start scripts and programs stay as they are:
`JAVA_TOOL_OPTIONS` makes Java load `PlayerAgent` into the client and its updater. There `DialogAnswers` presses the
buttons of questions, `PlayerCommands` does what `LiveTest` writes into `<player>.commands`, and `BattlePlayer` plays.
Every question, all chat and every phase of a battle are in `<player>.log`.
