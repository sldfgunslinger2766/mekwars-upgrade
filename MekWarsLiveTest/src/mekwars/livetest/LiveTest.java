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
package mekwars.livetest;

import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Plays with the installed programs as people would: starts a new server, two clients and a dedicated host with their
 * start scripts, signs two new players up, and lets them fight on the dedicated host, on the host of a player, and
 * against a bot. The result, the logs and pictures of the windows are in the work folder.
 * <p>
 * It needs a screen, which can be a virtual one, and new installations: it changes their settings and refuses a server
 * that has a campaign.
 */
public final class LiveTest {
    private static final String ATTACKER = "Hanse";
    private static final String DEFENDER = "Theodore";
    private static final String HOST = "LiveHost";
    /** Belongs to the faction of the defender in the campaign of the template and is near the attacker. */
    private static final String PLANET = "Marlowe's Rift";
    private static final String FINGERPRINT = "(?:[0-9A-F]{2}:){31}[0-9A-F]{2}";
    private static final int CHAT_PORT = 2347;
    private static final int DATA_PORT = 4867;
    private static final int DEDICATED_PORT = 2346;
    private static final int ATTACKER_PORT = 2350;
    private static final int DEFENDER_PORT = 2351;
    /** The ports that the server opens in a router for as long as it runs */
    private static final Set<Integer> SERVER_PORTS = Set.of(CHAT_PORT, DATA_PORT);
    private static final int SECONDS_TO_READ_UNITS = 480;
    private static final int SECONDS_FOR_ANSWER = 30;
    private static final int SECONDS_FOR_HOST = 120;
    private static final int SECONDS_FOR_BATTLE = 300;
    /** After this time without the player, the bot wins */
    private static final int SECONDS_TO_RETURN = 60;
    private static final String ROUTER_SETTING = "UPNP=true";
    private static final int STATUS_RESERVE = 2;
    private static final int STATUS_ACTIVE = 3;
    private static final int STATUS_FIGHTING = 4;
    /** The WP after a battle without losses: 200 to enter it, 100 for the victory, 100 for the units that are left */
    private static final int START_POINTS = 1000;
    private static final int WINNER_POINTS = 1000;
    private static final int LOSER_POINTS = 900;
    /** The most that a player can exchange in a month */
    private static final int EXCHANGED_POINTS = 100;
    /** What three formations of four simple units get for these WP. It is also the price of a better piloting skill. */
    private static final int SUPPORT_POINTS = 150;
    /** The largest force for the start. Only the first units of it fight, so that the battles are short. */
    private static final int START_UNITS = 12;
    private static final int UNITS_IN_BATTLE = 4;

    private final Path install;
    private final Path work;
    private final Log log;
    private final HomeRouter router = new HomeRouter();
    /** Plays the first months of a Chaos Campaign with the supplied preset, instead of the battles of a Classic campaign. */
    private final boolean isChaosCampaign = Boolean.getBoolean("mekwars.livetest.chaos");
    /** Only signs up the players and leaves the campaign for people who want to test by hand. */
    private final boolean isSetupOnly = Boolean.getBoolean("mekwars.livetest.setup");
    private final Map<String, String> results = new LinkedHashMap<>();
    private final List<Program> programs = new ArrayList<>();
    private Program server;
    private Program attacker;
    private Program defender;

    private LiveTest(Path install, Path work) {
        this.install = install;
        this.work = work;
        log = new Log(work.resolve("test.log"));
    }

    /**
     * @param arguments the folder with the installed programs and the folder for the results
     */
    public static void main(String[] arguments) throws Exception {
        if (arguments.length != 2) {
            System.err.println("Usage: LiveTest <folder with client, dedicated and server> <empty folder for results>");
            System.exit(2);
        }
        Path work = Path.of(arguments[1]).toAbsolutePath().normalize();
        Files.createDirectories(work);
        boolean isGood = new LiveTest(Path.of(arguments[0]).toAbsolutePath().normalize(), work).run();
        System.exit(isGood ? 0 : 1);
    }

    private interface Step {
        void run() throws Exception;
    }

    private boolean run() throws IOException, InterruptedException {
        try {
            boolean isReady = step("Prepare the settings", this::prepare)
                                    && step("Start the server", this::startServer)
                                    && step("Start both clients, trust the server, load an update", this::startClients)
                                    && step("Sign up two players", this::signUp);
            if (isReady && isSetupOnly) {
                step("Leave the campaign for a test by hand", this::leaveCampaign);
            } else if (isReady && isChaosCampaign) {
                playChaosCampaign();
            } else if (isReady) {
                step("Battle on a dedicated host", this::playOnDedicatedHost);
                step("Battle on the host of a player", this::playOnPlayerHost);
                step("Battle against a bot", this::playAgainstBot);
                if (!router.isWanted()) {
                    step("Leave a battle against a bot", this::leaveBot);
                }
                step("Close the clients", this::closeClients);
                if (!router.isWanted()) {
                    step("Passwords are only saved encrypted", this::checkPasswords);
                    step("A unit without its file keeps its details", this::hideUnitFile);
                }
                if (router.isPresent()) {
                    step("The server closes its ports in the router", this::closeServerPorts);
                }
            }
        } finally {
            for (Program program : programs) {
                program.stop();
            }
        }
        writeResults();
        return results.values().stream().allMatch("passed"::equals);
    }

    /** Each step needs the balances that the one before it has left. */
    private void playChaosCampaign() throws InterruptedException {
        boolean isPlayed = step("Month 2: a battle costs and brings WP", this::playSecondMonth)
                                 && step("Downtime: exchange WP and train a pilot", this::trainInDowntime)
                                 && step("Month 3: a damaged unit in a battle against a bot", this::damageUnit)
                                 && step("Downtime: repair the unit for SP", this::repairInDowntime)
                                 && step("The campaign is the same after a restart", this::restartCampaign);
        if (isPlayed) {
            step("Close the clients", this::closeClients);
        }
    }

    private boolean step(String name, Step step) throws InterruptedException {
        long start = System.nanoTime();
        String result;
        try {
            step.run();
            result = "passed";
        } catch (InterruptedException ex) {
            throw ex;
        } catch (Exception ex) {
            result = "FAILED: " + ex.getMessage();
            log.add("ERROR " + ex + " at " + ex.getStackTrace()[0]);
            savePictures("failed-" + (results.size() + 1));
        }
        results.put(name, result);
        String line = name + ": " + result + " (" + TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - start) + " s)";
        log.add(line);
        System.out.println(line);
        return "passed".equals(result);
    }

    // Preparation

    private void prepare() throws IOException, InterruptedException {
        Path players = folder("server").resolve("campaign").resolve("players");
        if (Files.isDirectory(players)) {
            try (Stream<Path> files = Files.list(players)) {
                if (files.findAny().isPresent()) {
                    throw new IOException("The server has a campaign. The test needs a new installation: "
                                                + folder("server"));
                }
            }
        }
        if (Files.notExists(folder("client2"))) {
            copyFolder(folder("client"), folder("client2"));
        }

        // Fights can begin at once, and bots only take the operation that is meant for them
        append(folder("server").resolve("data/campaignconfig.txt"), "ImmunityTime=0", "MinActiveTime=0",
              // the first units are drawn by lot and can need more technicians than a new player has
              "MaxNegativeBaysForActivation=-1",
              "BotDefenseEnabled=true", "BotDefenseDelay=20", "BotOnlyOperations=BotStrike", "BotHostMode=Process",
              "BotHostJoinTimeout=" + SECONDS_TO_RETURN, "DisconnectionAddUnitsDestroyed=0", "DisconnectionAddUnitsSalvage=1");
        if (isChaosCampaign) {
            Path preset = folder("client").resolve("data/rulepresets/Campaign Operations.xml");
            String[] rules = Pattern.compile("<setting name=\"([^\"]+)\">([^<]*)</setting>")
                                   .matcher(Files.readString(preset))
                                   .results()
                                   .map(setting -> setting.group(1) + '=' + setting.group(2))
                                   .toArray(String[]::new);
            append(folder("server").resolve("data/campaignconfig.txt"), rules);
        }
        String operation = String.join("\n", "MinAttackerBV=0", "MaxAttackerBV=50000", "MaxBVDifference=50000",
              "BaseAttackerPayExperience=20", "BaseDefenderPayExperience=20",
              "BaseAttackerSalvagePercent=100", "BaseDefenderSalvagePercent=100", "");
        Files.writeString(folder("server").resolve("data/operations/short/Strike.txt"), operation);
        Files.writeString(folder("server").resolve("data/operations/short/BotStrike.txt"), operation);

        if (router.isWanted()) {
            append(folder("server").resolve("data/serverconfig.txt"), ROUTER_SETTING);
        }
        writeClientSettings("client", ATTACKER, ATTACKER_PORT, "127.0.0.1");
        writeClientSettings("client2", DEFENDER, DEFENDER_PORT, router.getServerAddress());
        // The update has to bring this file back
        Files.deleteIfExists(folder("client").resolve("MekWarsAdmin.jar"));
    }

    private Path folder(String name) {
        return install.resolve(name);
    }

    private void writeClientSettings(String folderName, String name, int port, String server) throws IOException {
        Path file = folder(folderName).resolve("data/mwconfig.txt");
        Files.deleteIfExists(file);
        append(file, "NAME=" + name, "NAMEPASSWORD=" + password(name), "AUTOCONNECT=true", "SERVERIP=" + server,
              "SERVERPORT=" + CHAT_PORT, "DATAPORT=" + DATA_PORT, "PORT=" + port);
        if (router.isWanted()) {
            append(file, ROUTER_SETTING);
        }
    }

    /** Only for this server, which nobody else can reach. */
    private static String password(String name) {
        return "live" + name.length() + "test";
    }

    private static void append(Path file, String... lines) throws IOException {
        Files.writeString(file, "\n" + String.join("\n", lines) + "\n", StandardCharsets.ISO_8859_1,
              StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static void copyFolder(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path folder, BasicFileAttributes attributes) throws IOException {
                Files.createDirectories(target.resolve(source.relativize(folder)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.copy(file, target.resolve(source.relativize(file)), StandardCopyOption.COPY_ATTRIBUTES);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    // Programs

    private void startServer() throws IOException, InterruptedException {
        server = new Program("The server", folder("server"), "startserver", List.of("--no-wizard"), Map.of(),
              work.resolve("server.out"), folder("server").resolve("logs/unified_log.log"), null);
        programs.add(server);
        waitForPort(CHAT_PORT);
        waitForPort(DATA_PORT);
        if (router.isWanted()) {
            for (int port : SERVER_PORTS) {
                server.waitForText(router.isPresent() ? "The router lets players reach port " + port + "."
                                         : "Port " + port + " is not open: no router with UPnP was found.",
                      SECONDS_FOR_ANSWER);
            }
        }
        if (router.isPresent()) {
            server.waitForText("The address of this server for players in the internet: " + router.getServerAddress(),
                  SECONDS_FOR_ANSWER);
        }
        router.waitForPorts(SERVER_PORTS);
    }

    private void waitForPort(int port) throws IOException, InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(SECONDS_TO_READ_UNITS);
        while (true) {
            try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), port)) {
                return;
            } catch (IOException ex) {
                if (!server.isRunning() || (System.nanoTime() > end)) {
                    throw new IOException("The server does not open port " + port, ex);
                }
            }
            Thread.sleep(1_000);
        }
    }

    private void startClients() throws IOException, InterruptedException {
        attacker = startClient("client", ATTACKER, List.of());
        defender = startClient("client2", DEFENDER, router.outside());
        String fingerprint = server.waitFor(FINGERPRINT, SECONDS_FOR_ANSWER).group();

        attacker.waitFor("DIALOG .*" + fingerprint.substring(0, 20), SECONDS_FOR_HOST);
        attacker.waitFor("DIALOG 'MekWars Update'.* -> Yes", SECONDS_FOR_HOST);
        attacker.waitFor("STARTED", SECONDS_TO_READ_UNITS);
        defender.waitFor("DIALOG .*" + fingerprint.substring(0, 20), SECONDS_FOR_HOST);
        defender.waitFor("STARTED", SECONDS_TO_READ_UNITS);

        Path updated = folder("client").resolve("MekWarsAdmin.jar");
        Path offered = folder("server").resolve("client-files/MekWarsAdmin.jar");
        if (Files.notExists(updated) || (Files.mismatch(updated, offered) >= 0)) {
            throw new IOException("The update did not bring back " + updated);
        }
        savePictures("started");
    }

    private Program startClient(String folderName, String player, List<String> runner) throws IOException {
        Path jar;
        try {
            jar = Path.of(LiveTest.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (java.net.URISyntaxException ex) {
            throw new IOException(ex);
        }
        // The key for saved passwords must not go into the home folder of whoever runs the test
        String options = "-javaagent:" + jar + '=' + work + ',' + player + " -Dmekwars.keyFolder="
                               + work.resolve("keys") + " -Duser.language=en";
        Program client = new Program("The client of " + player, runner, folder(folderName), "startClient", List.of(),
              Map.of("JAVA_TOOL_OPTIONS", options), work.resolve(player + ".out"), work.resolve(player + ".log"),
              work.resolve(player + ".commands"));
        programs.add(client);
        return client;
    }

    // Players

    private void signUp() throws IOException, InterruptedException {
        signUp(attacker, ATTACKER, "Federated Suns",
              List.of("Enforcer ENF-4R", "Valkyrie VLK-QA"));
        signUp(defender, DEFENDER, "Draconis Combine",
              List.of("Wolverine WVR-6K", "Panther PNT-9R"));
        savePictures("signed-up");
    }

    private void signUp(Program client, String name, String faction, List<String> startForce)
          throws IOException, InterruptedException {
        client.send("campaign enroll");
        client.waitFor("WELCOME TO MEKWARS", SECONDS_FOR_ANSWER);
        client.send("campaign register#" + name + ',' + password(name));
        client.waitFor("successfully registered", SECONDS_FOR_ANSWER);
        client.send("campaign defect#" + faction + "#CONFIRM");
        waitForState(client, "faction=" + faction + ";");
        if (isChaosCampaign) {
            chooseStartForce(client, startForce);
        }
        client.send(isChaosCampaign ? ("army " + UNITS_IN_BATTLE) : "army");
        client.waitFor("inarmy=[1-9]", SECONDS_FOR_HOST);
    }

    /**
     * In a Chaos Campaign, players choose free units from the build tables of their faction before they can fight. The
     * units of the attacker weigh at most 50 tons, so that the SP of one month are enough for each repair.
     */
    private void chooseStartForce(Program client, List<String> units) throws IOException, InterruptedException {
        waitForState(client, " units=0 .*startforce=open");
        for (int i = 0; i < START_UNITS; i++) {
            client.send("campaign solcreateunit#" + units.get(i % units.size()) + ".mtf#0");
            waitForState(client, " units=" + (i + 1) + ' ');
        }
        client.send("campaign activate#" + clientVersion());
        client.waitFor("still choosing the force", SECONDS_FOR_ANSWER);
        client.send("campaign startforce#ready");
        // a campaign begins with a downtime
        waitForState(client, "startforce=closed month=1 downtime=true wp=" + START_POINTS + " sp=0 ");
        client.send("campaign activate#" + clientVersion());
        client.waitFor("cannot fight during your downtime", SECONDS_FOR_ANSWER);
        client.send("campaign advancemonth");
        waitForState(client, "month=2 downtime=false wp=" + START_POINTS + ' ');
    }

    private Matcher waitForState(Program client, String pattern) throws IOException, InterruptedException {
        IOException failure = null;
        for (int i = 0; i < SECONDS_FOR_ANSWER; i++) {
            client.send("state");
            String state = client.waitFor("STATE .*", SECONDS_FOR_ANSWER).group();
            Matcher matcher = Pattern.compile(pattern).matcher(state);
            if (matcher.find()) {
                return matcher;
            }
            failure = new IOException("Expected " + pattern + ", but it is: " + state);
            Thread.sleep(1_000);
        }
        throw failure;
    }

    private int getExperience(Program client) throws IOException, InterruptedException {
        return Integer.parseInt(waitForState(client, "experience=(\\d+)").group(1));
    }

    private int getUnits(Program client) throws IOException, InterruptedException {
        return Integer.parseInt(waitForState(client, " units=(\\d+)").group(1));
    }

    private void activate(Program client) throws IOException, InterruptedException {
        client.send("campaign activate#" + clientVersion());
        waitForState(client, "status=" + STATUS_ACTIVE);
    }

    /** The version is in the title of the start: the server compares it when a player becomes active. */
    private static String clientVersion() {
        return System.getProperty("mekwars.version", "0.8.0.0");
    }

    // Battles

    private void playOnDedicatedHost() throws IOException, InterruptedException {
        String fingerprint = Pattern.compile(FINGERPRINT).matcher(server.readLog()).results().findFirst().orElseThrow()
                                   .group();
        append(folder("dedicated").resolve("data/mwconfig.txt"), "NAME=" + HOST, "DEDICATEDOWNERNAME=" + ATTACKER,
              "SERVERCERTIFICATE=" + fingerprint);
        if (router.isWanted()) {
            append(folder("dedicated").resolve("data/mwconfig.txt"), ROUTER_SETTING);
        }
        Program host = new Program("The dedicated host", folder("dedicated"), "startDedicatedHost", List.of(), Map.of(),
              work.resolve("dedicated.out"), folder("dedicated").resolve("logs/unified_log.log"), null);
        programs.add(host);
        String hostName = "[Dedicated] " + HOST;
        waitForHost(attacker, hostName);
        waitForHost(defender, hostName);
        if (router.isWanted()) {
            host.waitForText("Port " + DEDICATED_PORT + " in the router: "
                                   + (router.isPresent() ? "OPENED" : "NO_ROUTER"), SECONDS_FOR_ANSWER);
        }
        router.waitForPorts(withServerPorts(DEDICATED_PORT));
        playAgainstEachOther(hostName, false, "dedicated");
        host.stop();
        router.waitForPorts(SERVER_PORTS);
    }

    private static Set<Integer> withServerPorts(int port) {
        Set<Integer> ports = new TreeSet<>(SERVER_PORTS);
        ports.add(port);
        return ports;
    }

    private void playOnPlayerHost() throws IOException, InterruptedException {
        playAgainstEachOther(ATTACKER, true, "player-host");
        attacker.send("stophost");
        router.waitForPorts(SERVER_PORTS);
    }

    private void waitForHost(Program client, String hostName) throws IOException, InterruptedException {
        for (int i = 0; i < SECONDS_TO_READ_UNITS; i++) {
            client.send("hosts");
            if (client.waitFor("HOSTS .*", SECONDS_FOR_ANSWER).group().contains(hostName)) {
                return;
            }
            Thread.sleep(1_000);
        }
        throw new IOException("The host " + hostName + " is not in the list of battles");
    }

    private void playAgainstEachOther(String hostName, boolean isPlayerHost, String pictures)
          throws IOException, InterruptedException {
        int attackerExperience = getExperience(attacker);
        int defenderExperience = getExperience(defender);
        activate(attacker);
        activate(defender);
        defender.skipLog();
        attacker.send("campaign attack#Strike#0#" + PLANET);
        String operation = defender.waitFor("defend#(\\d+)#", SECONDS_FOR_ANSWER).group(1);
        defender.send("campaign defend#" + operation + "#0#-1");
        waitForState(attacker, "status=" + STATUS_FIGHTING);
        waitForState(defender, "status=" + STATUS_FIGHTING);

        if (isPlayerHost) {
            attacker.send("host");
            if (router.isWanted()) {
                attacker.waitForText(router.isPresent()
                                           ? "Your router now lets players reach your game on port " + ATTACKER_PORT
                                           : "No router with UPnP was found.", SECONDS_FOR_ANSWER);
            }
            router.waitForPorts(withServerPorts(ATTACKER_PORT));
            waitForHost(defender, hostName);
        } else {
            attacker.send("join " + hostName);
        }
        defender.send("join " + hostName);
        waitForLobby(attacker);
        waitForLobby(defender);
        attacker.send("ready");
        defender.send("ready");
        attacker.waitFor("BATTLE round 2 MOVEMENT", SECONDS_FOR_BATTLE);
        savePictures(pictures);
        attacker.send("say /victory");
        // MegaMek refuses to concede before the other side has declared its victory
        defender.waitFor("BATTLE CHAT .*declares .*victory", SECONDS_FOR_ANSWER);
        defender.send("say /defeat");
        finishBattle(attacker, attackerExperience);
        finishBattle(defender, defenderExperience);
    }

    /** An undamaged bot does not give up, so the player has to; nobody has to confirm that. */
    private void playAgainstBot() throws IOException, InterruptedException {
        int experience = getExperience(attacker);
        startBattleWithBot();
        savePictures("bot");
        if (router.isPresent() && (router.getOpenPorts().size() != (SERVER_PORTS.size() + 1))) {
            throw new IOException("The port of the battle with the bot is not open: " + router.getOpenPorts());
        }
        attacker.send("say /victory");
        attacker.waitFor("BATTLE CHAT .*does not give up", SECONDS_FOR_ANSWER);
        attacker.send("say /defeat");
        finishBattle(attacker, experience);
        router.waitForPorts(SERVER_PORTS);
    }

    /** The bot wins if the player does not return. It gets one of the units, and the player must be free again. */
    private void leaveBot() throws IOException, InterruptedException {
        int units = getUnits(attacker);
        startBattleWithBot();
        attacker.send("closebattle");
        attacker.waitFor("GAME RESOLVED AUTOMATICALLY", SECONDS_FOR_BATTLE);
        waitForState(attacker, "status=" + STATUS_RESERVE);
        int remainingUnits = getUnits(attacker);
        if (remainingUnits != (units - 1)) {
            throw new IOException("The player had " + units + " units and now has " + remainingUnits);
        }
    }

    // Chaos Campaign

    private void playSecondMonth() throws IOException, InterruptedException {
        playOnPlayerHost();
        waitForState(attacker, "month=2 downtime=true wp=" + WINNER_POINTS + " sp=0 ");
        waitForState(defender, "month=2 downtime=true wp=" + LOSER_POINTS + " sp=0 ");
        attacker.send("campaign activate#" + clientVersion());
        attacker.waitFor("cannot fight during your downtime", SECONDS_FOR_ANSWER);
    }

    private void trainInDowntime() throws IOException, InterruptedException {
        attacker.send("exchange " + EXCHANGED_POINTS);
        int points = WINNER_POINTS - EXCHANGED_POINTS;
        Matcher state = waitForState(attacker, "wp=" + points + " sp=" + SUPPORT_POINTS + " \\| [^|]*#(\\d+) 3/4");
        attacker.send("campaign promotepilot#" + state.group(1) + "#piloting");
        waitForState(attacker, "wp=" + points + " sp=0 .*#" + state.group(1) + " 3/3");
        savePictures("trained");
        attacker.send("campaign advancemonth");
        waitForState(attacker, "month=3 downtime=false");
    }

    /** The player is the only human in this battle, so nobody else has to agree to a Game Master. */
    private void damageUnit() throws IOException, InterruptedException {
        int experience = getExperience(attacker);
        startBattleWithBot();
        attacker.send("say /gm");
        attacker.waitFor("becomes Game Master", SECONDS_FOR_ANSWER);
        attacker.send("damage");
        attacker.waitFor("BATTLE round 3 MOVEMENT", SECONDS_FOR_BATTLE);
        attacker.send("say /victory");
        attacker.waitFor("BATTLE CHAT .*does not give up", SECONDS_FOR_ANSWER);
        attacker.send("say /defeat");
        finishBattle(attacker, experience);
        // the loser keeps the reward for the units that are left
        int points = (WINNER_POINTS - EXCHANGED_POINTS) - (START_POINTS - LOSER_POINTS);
        waitForState(attacker, "month=3 downtime=true wp=" + points + " sp=0 ");
    }

    /** Asks for the price of each unit, until one is damaged. */
    private void repairInDowntime() throws IOException, InterruptedException {
        attacker.send("exchange " + EXCHANGED_POINTS);
        String state = waitForState(attacker, " sp=" + SUPPORT_POINTS + " .*").group();
        List<String> units = Pattern.compile("#(\\d+) ").matcher(state).results().map(unit -> unit.group(1)).toList();
        for (String unit : units) {
            attacker.send("campaign repairshop#repair#" + unit);
            Matcher answer = attacker.waitFor("has no damage\\.|c (repairshop#repair#" + unit + "#(\\d+))",
                  SECONDS_FOR_ANSWER);
            if (answer.group(1) != null) {
                attacker.send("campaign " + answer.group(1));
                waitForState(attacker, " sp=" + (SUPPORT_POINTS - Integer.parseInt(answer.group(2))) + ' ');
                attacker.send("campaign repairshop#repair#" + unit);
                attacker.waitFor("has no damage\\.", SECONDS_FOR_ANSWER);
                attacker.send("campaign advancemonth");
                waitForState(attacker, "month=4 downtime=false");
                return;
            }
        }
        throw new IOException("No unit is damaged: " + state);
    }

    private void restartCampaign() throws IOException, InterruptedException {
        String before = waitForState(attacker, "startforce=.*").group();
        attacker.send("exit");
        if (!attacker.waitForEnd(SECONDS_FOR_ANSWER)) {
            throw new IOException("The client does not end");
        }
        defender.send("exit");
        defender.waitForEnd(SECONDS_FOR_ANSWER);
        server.stop();
        startServer();
        // The new clients would do all commands of the old ones again
        Files.deleteIfExists(work.resolve(ATTACKER + ".commands"));
        Files.deleteIfExists(work.resolve(DEFENDER + ".commands"));
        attacker = startAgain("client", ATTACKER);
        defender = startAgain("client2", DEFENDER);
        waitForState(attacker, Pattern.quote(before));
        waitForState(defender, "month=2 downtime=true wp=" + LOSER_POINTS + " sp=0 ");
    }

    private Program startAgain(String folderName, String player) throws IOException, InterruptedException {
        Program client = startClient(folderName, player, List.of());
        client.skipLog();
        client.waitFor("STARTED", SECONDS_TO_READ_UNITS);
        return client;
    }

    private void startBattleWithBot() throws IOException, InterruptedException {
        activate(attacker);
        attacker.skipLog();
        attacker.send("campaign attack#BotStrike#0#" + PLANET);
        String hostName = attacker.waitFor("The battle is ready\\. Join the host (.*?) in the list", SECONDS_FOR_BATTLE)
                                .group(1);
        waitForHost(attacker, hostName);
        attacker.send("join " + hostName);
        waitForLobby(attacker);
        attacker.send("ready");
        attacker.waitFor("BATTLE round 2 MOVEMENT", SECONDS_FOR_BATTLE);
    }

    private static void waitForLobby(Program client) throws IOException, InterruptedException {
        client.waitFor("BATTLE round -?\\d+ LOUNGE units [1-9]", SECONDS_FOR_HOST);
    }

    /** The server has booked the battle when the player is back in reserve or active, with more experience. */
    private void finishBattle(Program client, int experienceBefore) throws IOException, InterruptedException {
        client.waitFor("BATTLE round \\d+ VICTORY", SECONDS_FOR_BATTLE);
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(SECONDS_FOR_BATTLE);
        while (getExperience(client) <= experienceBefore) {
            if (System.nanoTime() > end) {
                throw new IOException("The server has not booked the battle");
            }
            Thread.sleep(1_000);
        }
        client.send("closebattle");
        client.send("campaign deactivate");
        waitForState(client, "status=" + STATUS_RESERVE);
    }

    // End

    /** The first player becomes an administrator. */
    private void leaveCampaign() throws IOException, InterruptedException {
        attacker.send("campaign adminpassword#level#" + ATTACKER + "#200");
        // the players are saved when they leave
        closeClients();
        server.stop();
        // the clients have encrypted the passwords with a key that only this test has
        writeClientSettings("client", ATTACKER, ATTACKER_PORT, "127.0.0.1");
        writeClientSettings("client2", DEFENDER, DEFENDER_PORT, "127.0.0.1");
    }

    private void closeClients() throws IOException, InterruptedException {
        for (Program client : List.of(attacker, defender)) {
            client.send("exit");
            if (!client.waitForEnd(SECONDS_FOR_ANSWER)) {
                throw new IOException("A client does not end");
            }
        }
        if (!server.isRunning()) {
            throw new IOException("The server has ended by itself");
        }
    }

    private void closeServerPorts() throws IOException, InterruptedException {
        server.stop();
        router.waitForPorts(Set.of());
    }

    private void checkPasswords() throws IOException {
        for (String folderName : List.of("client", "client2")) {
            String settings = Files.readString(folder(folderName).resolve("data/mwconfig.txt"),
                  StandardCharsets.ISO_8859_1);
            boolean isReadable = Pattern.compile(password(ATTACKER) + '|' + password(DEFENDER))
                                       .matcher(settings).find();
            if (isReadable || !Pattern.compile("(?m)^NAME_?PASSWORD=encrypted").matcher(settings).find()) {
                throw new IOException("The password in " + folderName + "/data/mwconfig.txt is not encrypted");
            }
        }
    }

    // Units

    /** Takes the file of a unit away, lets the server save the unit without it, and brings the file back. */
    private void hideUnitFile() throws IOException, InterruptedException {
        Path saved = folder("server").resolve("campaign/players").resolve(ATTACKER.toLowerCase(Locale.ROOT) + ".dat");
        String unit = Stream.of(Files.readString(saved).split("~"))
                            .filter(text -> text.startsWith("CM$") && text.contains("$IS Ammo"))
                            .findFirst()
                            .orElseThrow(() -> new IOException("No unit of " + ATTACKER + " has ammunition"));
        String fileName = unit.split("\\$")[1];
        Path unitFile = findUnitFile(fileName);
        Path hidden = work.resolve("hidden-unit-file");
        log.add("UNIT " + unit);

        server.stop();
        Files.move(unitFile, hidden);
        try {
            startServer();
            savePlayerAgain(saved);
            server.waitFor("Cannot load the unit file " + Pattern.quote(fileName), SECONDS_FOR_ANSWER);
            checkSavedUnit(saved, unit, "without its file");
        } finally {
            server.stop();
            Files.move(hidden, unitFile);
        }

        startServer();
        savePlayerAgain(saved);
        checkSavedUnit(saved, unit, "with its file again");
    }

    private Path findUnitFile(String fileName) throws IOException {
        try (Stream<Path> files = Files.walk(folder("server").resolve("data/mekfiles"))) {
            return files.filter(file -> file.getFileName().toString().equals(fileName))
                         .findFirst()
                         .orElseThrow(() -> new IOException("There is no unit file " + fileName));
        }
    }

    /** The server saves a player who leaves. */
    private void savePlayerAgain(Path saved) throws IOException, InterruptedException {
        // The new client would do all commands of the old one again
        Files.deleteIfExists(work.resolve(ATTACKER + ".commands"));
        attacker = startClient("client", ATTACKER, List.of());
        attacker.skipLog();
        attacker.waitFor("STARTED", SECONDS_TO_READ_UNITS);
        waitForState(attacker, "faction=");
        FileTime before = Files.getLastModifiedTime(saved);
        attacker.send("exit");
        if (!attacker.waitForEnd(SECONDS_FOR_ANSWER)) {
            throw new IOException("The client does not end");
        }
        for (int i = 0; i < SECONDS_FOR_ANSWER; i++) {
            if (Files.getLastModifiedTime(saved).compareTo(before) > 0) {
                return;
            }
            Thread.sleep(1_000);
        }
        throw new IOException("The server did not save " + ATTACKER);
    }

    private void checkSavedUnit(Path saved, String unit, String when) throws IOException {
        List<String> units = List.of(Files.readString(saved).split("~"));
        if (!units.contains(unit)) {
            log.add("SAVED " + units);
            throw new IOException("The unit has changed " + when);
        }
    }

    private void savePictures(String name) {
        try {
            for (Program client : programs) {
                if ((client == attacker) || (client == defender)) {
                    client.send("picture " + name);
                }
            }
            if (!GraphicsEnvironment.isHeadless() && Boolean.getBoolean("mekwars.livetest.screen")) {
                Rectangle screen = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
                ImageIO.write(new Robot().createScreenCapture(screen), "png",
                      work.resolve("screen-" + name + ".png").toFile());
            }
        } catch (Exception ex) {
            log.add("No picture of " + name + ": " + ex);
        }
    }

    /** Writes a table that GitHub can show, and what the logs of the programs complain about. */
    private void writeResults() {
        StringBuilder text = new StringBuilder("# Live test on " + System.getProperty("os.name") + "\n\n| Step | Result |"
                                                     + "\n|---|---|\n");
        results.forEach((name, result) -> text.append("| ").append(name).append(" | ").append(result.replace('|', '/'))
                                                .append(" |\n"));
        text.append("\n## Errors in the logs of the programs\n\n");
        for (String folderName : List.of("server", "client", "client2", "dedicated")) {
            text.append("- ").append(folderName).append(": ").append(countErrors(folderName)).append('\n');
        }
        try {
            Files.writeString(work.resolve("results.md"), text.toString());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        System.out.println(text);
    }

    private String countErrors(String folderName) {
        Path file = folder(folderName).resolve("logs/unified_log.log");
        try (Stream<String> lines = Files.lines(file, StandardCharsets.ISO_8859_1)) {
            return lines.filter(line -> line.contains(" ERROR ") || line.contains(" FATAL ")).count() + " errors";
        } catch (IOException | UncheckedIOException ex) {
            return "no log";
        }
    }
}
