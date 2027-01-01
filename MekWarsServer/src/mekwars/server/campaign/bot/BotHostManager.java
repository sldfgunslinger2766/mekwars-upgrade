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

package mekwars.server.campaign.bot;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.IntPredicate;

import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import megamek.common.units.EntityListFile;
import megamek.logging.MMLogger;
import mekwars.common.campaign.bot.BotBattleSettings;
import mekwars.server.campaign.bot.BotSettings.HostMode;
import mekwars.server.util.HomeNetwork;

/**
 * Starts and stops the dedicated hosts of the battles with bots.
 */
public class BotHostManager {
    private static final MMLogger LOGGER = MMLogger.create(BotHostManager.class);

    /** Where the folders of the battles are, in the folder of the server */
    static final String FOLDER = "bot-hosts";
    private static final int PASSWORD_BYTES = 16;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int STOP_SECONDS = 10;

    private final BotSettings settings;
    private final Path serverFolder;
    private final Set<Integer> serverPorts;
    private final Map<String, BotHost> hosts = new ConcurrentHashMap<>();
    private int battleCount = 0;
    /** Opens the ports of the battles in the router; {@code null} if there is no need to */
    private volatile @Nullable HomeNetwork homeNetwork;

    /**
     * @param settings     the settings of the bots
     * @param serverFolder the folder of the campaign server
     * @param serverPorts  the ports that the campaign server uses itself
     */
    BotHostManager(BotSettings settings, Path serverFolder, Set<Integer> serverPorts) {
        this.settings = settings;
        this.serverFolder = serverFolder;
        this.serverPorts = serverPorts;
    }

    /**
     * @param homeNetwork opens the ports of the battles in the router
     */
    public void setHomeNetwork(HomeNetwork homeNetwork) {
        this.homeNetwork = homeNetwork;
    }

    /** @return the address of this computer in its home network, or {@code null} if it is not known */
    @Nullable String getHomeAddress() {
        HomeNetwork network = homeNetwork;
        return (network == null) ? null : network.getLocalAddress();
    }

    /**
     * What a battle needs, except for what this class chooses.
     *
     * @param botName           the bot player
     * @param attackerName      the player who fights it
     * @param startingEdge      the deployment zone of the bot
     * @param conventionalMines the number of conventional minefields of the bot
     * @param vibraMines        the number of vibrabomb minefields of the bot
     * @param units             the units of the bot, whose external IDs are the ones of the campaign
     */
    record Battle(String botName, String attackerName, int startingEdge, int conventionalMines, int vibraMines,
          List<Entity> units) {}

    /**
     * @return {@code true} if another host can be started
     */
    boolean hasFreeSlot() {
        return (countRunningHosts() < settings.getMaximumHosts()) && (findFreePort() != 0);
    }

    private int countRunningHosts() {
        int count = 0;
        for (BotHost host : hosts.values()) {
            if (host.isRunning()) {
                count++;
            }
        }
        return count;
    }

    private int findFreePort() {
        Set<Integer> usedPorts = new HashSet<>(serverPorts);
        hosts.values().forEach(host -> usedPorts.add(host.battle().gamePort()));
        return findFreePort(settings.getPorts(), usedPorts, BotHostManager::isFree);
    }

    /**
     * @param ports     the ports to choose from
     * @param usedPorts those that belong to something else
     * @param isFree    checks whether another program uses a port
     *
     * @return the first free one, or 0
     */
    static int findFreePort(List<Integer> ports, Set<Integer> usedPorts, IntPredicate isFree) {
        for (int port : ports) {
            if (!usedPorts.contains(port) && isFree.test(port)) {
                return port;
            }
        }
        return 0;
    }

    private static boolean isFree(int port) {
        try (ServerSocket socket = new ServerSocket(port)) {
            return socket.isBound();
        } catch (IOException exception) {
            return false;
        }
    }

    /**
     * Starts the host of a battle.
     *
     * @param battle            the battle
     * @param listeningAddress  the address on which the campaign server listens, or an empty text for all of them
     * @param serverPort        the chat port of the campaign server
     * @param dataPort          the data port of the campaign server
     * @param serverCertificate the fingerprint of the certificate of the campaign server
     *
     * @return the host, which still has to connect to the server
     *
     * @throws IOException if it cannot be started
     */
    BotHost start(Battle battle, String listeningAddress, int serverPort, int dataPort, String serverCertificate)
          throws IOException {
        int gamePort = findFreePort();
        if (gamePort == 0) {
            throw new IOException("No port of the setting BotHostPorts is free");
        }

        battleCount++;
        BotHostLauncher launcher = chooseLauncher();
        byte[] password = new byte[PASSWORD_BYTES];
        SECURE_RANDOM.nextBytes(password);
        BotBattleSettings battleSettings = new BotBattleSettings(BotBattleSettings.HOST_NAME_PREFIX + battleCount,
              HexFormat.of().formatHex(password),
              launcher.getServerAddress(listeningAddress),
              serverPort,
              dataPort,
              gamePort,
              battle.botName(),
              battle.attackerName(),
              battle.startingEdge(),
              settings.getType(),
              settings.getBehavior(),
              battle.conventionalMines(),
              battle.vibraMines(),
              settings.getHiddenUnitsPercent(),
              settings.getJoinTimeout(),
              serverCertificate);

        Path folder = serverFolder.resolve(FOLDER).resolve("battle-" + battleCount);
        try {
            BattleFolder.delete(folder);
            BattleFolder.create(folder, serverFolder);
            battleSettings.save(folder.resolve(BotBattleSettings.FILE_NAME));
            EntityListFile.saveTo(folder.resolve(BotBattleSettings.GARRISON_FILE_NAME).toFile(),
                  new ArrayList<>(battle.units()));
            Process process = launcher.start(battleSettings, folder, settings.getHostMemory());
            BotHost host = new BotHost(battleSettings, folder, process, launcher);
            hosts.put(getKey(battleSettings.hostName()), host);
            HomeNetwork network = homeNetwork;
            if (network != null) {
                network.openBattlePort(gamePort);
            }
            LOGGER.info("Started {} on port {} with {}.", battleSettings.hostName(), gamePort,
                  launcher.getClass().getSimpleName());
            return host;
        } catch (IOException exception) {
            deleteFolder(folder);
            throw exception;
        }
    }

    private BotHostLauncher chooseLauncher() throws IOException {
        HostMode mode = settings.getHostMode();
        if (mode != HostMode.PROCESS) {
            ContainerBotHostLauncher launcher = new ContainerBotHostLauncher(serverFolder,
                  settings.getContainerCommand());
            if (launcher.isAvailable()) {
                return launcher;
            }
            if (mode == HostMode.CONTAINER) {
                throw new IOException("BotHostMode is Container, but \"" + settings.getContainerCommand()
                                            + "\" does not run Linux containers. Start it, or change the setting.");
            }
            LOGGER.warn("\"{}\" does not run Linux containers, so the host of the bot runs as a process. Set "
                              + "BotHostMode to Process if you do not want to use containers.",
                  settings.getContainerCommand());
        }
        return new ProcessBotHostLauncher(serverFolder);
    }

    /** Loads the image of the containers in the background, because this can take longer than a player would wait. */
    void prepare() {
        if (settings.getHostMode() != HostMode.PROCESS) {
            ContainerBotHostLauncher launcher = new ContainerBotHostLauncher(serverFolder,
                  settings.getContainerCommand());
            if (launcher.isAvailable()) {
                launcher.loadImage();
            }
        }
    }

    /**
     * @param userName the name of a user
     *
     * @return {@code true} if only a host that this server started can have the name
     */
    public static boolean isHostName(String userName) {
        return getKey(userName).startsWith(getKey(BotBattleSettings.HOST_NAME_PREFIX));
    }

    /**
     * @param userName the name with which a host signs on
     * @param password its password
     *
     * @return {@code true} if this server started the host
     */
    public boolean isAuthentic(String userName, @Nullable String password) {
        BotHost host = hosts.get(getKey(userName));
        return (host != null) && (password != null) && MessageDigest.isEqual(
              host.battle().password().getBytes(StandardCharsets.UTF_8),
              password.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Stops a host and deletes its folder. The log of a failed one is kept.
     *
     * @param host     the host
     * @param isFailed {@code true} if it did not work
     */
    void remove(BotHost host, boolean isFailed) {
        host.stop();
        HomeNetwork network = homeNetwork;
        if (network != null) {
            network.closeBattlePort(host.battle().gamePort());
        }
        try {
            // Windows cannot delete files that a process still uses
            if (!host.process().waitFor(STOP_SECONDS, TimeUnit.SECONDS)) {
                LOGGER.error("{} does not stop.", host.battle().hostName());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        if (isFailed) {
            keepLogs(host.folder());
        }
        deleteFolder(host.folder());
        hosts.remove(getKey(host.battle().hostName()));
    }

    private void keepLogs(Path folder) {
        Path target = serverFolder.resolve("logs").resolve("failed-" + folder.getFileName());
        try {
            BattleFolder.delete(target);
            Files.createDirectories(target.getParent());
            Files.move(folder.resolve("logs"), target);
            LOGGER.error("The host of a bot failed. Its logs are in {}.", target);
        } catch (IOException exception) {
            LOGGER.error(exception, "Unable to keep the logs of a failed host");
        }
    }

    private static void deleteFolder(Path folder) {
        try {
            BattleFolder.delete(folder);
        } catch (IOException exception) {
            LOGGER.warn("Unable to delete {}: {}. The next start of the server tries it again.", folder,
                  exception.getMessage());
        }
    }

    /** Deletes the folders of hosts that ran when the server was last stopped. */
    void removeLeftovers() {
        Path folder = serverFolder.resolve(FOLDER);
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (DirectoryStream<Path> leftovers = Files.newDirectoryStream(folder, "battle-*")) {
            leftovers.forEach(BotHostManager::deleteFolder);
        } catch (IOException exception) {
            LOGGER.error(exception, "Unable to read {}", folder);
        }
    }

    /** Stops all hosts, when the server ends. */
    void stopAll() {
        hosts.values().forEach(BotHost::stop);
    }

    private static String getKey(String hostName) {
        return hostName.toLowerCase(Locale.ROOT);
    }
}
