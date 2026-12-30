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

package mekwars.common.campaign.bot;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;

/**
 * What a dedicated host has to know to play one battle with a bot. The campaign server writes it to a file, and starts
 * the host with the path of that file.
 *
 * @param hostName          the name under which the host signs on
 * @param password          proves to the server that it started this host; valid for one battle
 * @param serverAddress     the address of the campaign server
 * @param serverPort        the chat port of the campaign server
 * @param dataPort          the data port of the campaign server
 * @param gamePort          the port on which players join the battle
 * @param botName           the name of the bot player, as the campaign knows it
 * @param attackerName      the name of the player who fights the bot
 * @param startingEdge      the deployment zone of the bot, in the numbers of MegaMek
 * @param botType           the name of the bot of MegaMek, Princess or Caspar
 * @param behavior          the name of the behavior settings of MegaMek's bot
 * @param conventionalMines the number of conventional minefields of the bot
 * @param vibraMines        the number of vibrabomb minefields of the bot
 * @param hiddenPercent     how many of its units the bot hides, in percent, if the game options allow hidden units
 * @param joinTimeout       the seconds after which the host gives up if the player is not in the game
 * @param serverCertificate the fingerprint of the certificate of the campaign server, the only one that the host trusts
 */
public record BotBattleSettings(String hostName, String password, String serverAddress, int serverPort, int dataPort,
      int gamePort, String botName, String attackerName, int startingEdge, String botType, String behavior,
      int conventionalMines, int vibraMines, int hiddenPercent, int joinTimeout, String serverCertificate) {

    /** The option of the dedicated host that is followed by the path of the settings */
    public static final String OPTION = "--bot-battle";
    /** The name of the settings file in the folder of a battle */
    public static final String FILE_NAME = "battle.properties";
    /** The name of the file that holds the host's temporary password */
    public static final String PASSWORD_FILE_NAME = "battle.password";
    /** The name of the unit list of the bot, next to the settings */
    public static final String GARRISON_FILE_NAME = "garrison.mul";
    /** The start of the names of all hosts that a server starts for bots; players cannot sign on with it */
    public static final String HOST_NAME_PREFIX = "[Dedicated] Bot-";

    /** Exit code of the host: the battle was fought and reported */
    public static final int EXIT_FINISHED = 0;
    /** Exit code of the host: the player never joined */
    public static final int EXIT_NOT_JOINED = 20;
    /** Exit code of the host: the player left a running battle and did not come back */
    public static final int EXIT_ATTACKER_LEFT = 21;
    /** Exit code of the host: something went wrong; its log says what */
    public static final int EXIT_ERROR = 22;

    private static final String HOST_NAME = "hostName";
    private static final String PASSWORD = "password";
    private static final String SERVER_ADDRESS = "serverAddress";
    private static final String SERVER_PORT = "serverPort";
    private static final String DATA_PORT = "dataPort";
    private static final String GAME_PORT = "gamePort";
    private static final String BOT_NAME = "botName";
    private static final String ATTACKER_NAME = "attackerName";
    private static final String STARTING_EDGE = "startingEdge";
    private static final String BOT_TYPE = "botType";
    private static final String BEHAVIOR = "behavior";
    private static final String CONVENTIONAL_MINES = "conventionalMines";
    private static final String VIBRA_MINES = "vibraMines";
    private static final String HIDDEN_PERCENT = "hiddenPercent";
    private static final String JOIN_TIMEOUT = "joinTimeout";
    private static final String SERVER_CERTIFICATE = "serverCertificate";

    /**
     * @param file the file to write
     *
     * @throws IOException if the file cannot be written
     */
    public void save(Path file) throws IOException {
        Properties properties = new Properties();
        properties.setProperty(HOST_NAME, hostName);
        properties.setProperty(SERVER_ADDRESS, serverAddress);
        properties.setProperty(SERVER_PORT, Integer.toString(serverPort));
        properties.setProperty(DATA_PORT, Integer.toString(dataPort));
        properties.setProperty(GAME_PORT, Integer.toString(gamePort));
        properties.setProperty(BOT_NAME, botName);
        properties.setProperty(ATTACKER_NAME, attackerName);
        properties.setProperty(STARTING_EDGE, Integer.toString(startingEdge));
        properties.setProperty(BOT_TYPE, botType);
        properties.setProperty(BEHAVIOR, behavior);
        properties.setProperty(CONVENTIONAL_MINES, Integer.toString(conventionalMines));
        properties.setProperty(VIBRA_MINES, Integer.toString(vibraMines));
        properties.setProperty(HIDDEN_PERCENT, Integer.toString(hiddenPercent));
        properties.setProperty(JOIN_TIMEOUT, Integer.toString(joinTimeout));
        properties.setProperty(SERVER_CERTIFICATE, serverCertificate);
        Path passwordFile = file.resolveSibling(PASSWORD_FILE_NAME);
        Files.deleteIfExists(passwordFile);
        if (file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Set<PosixFilePermission> permissions =
                  EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
            Files.createFile(passwordFile, PosixFilePermissions.asFileAttribute(permissions));
        } else {
            Files.createFile(passwordFile);
        }
        Files.writeString(passwordFile, password);
        try (OutputStream output = Files.newOutputStream(file)) {
            properties.store(output, null);
        }
    }

    /**
     * @param file a file that {@link #save} wrote
     *
     * @return its settings
     *
     * @throws IOException if the file cannot be read, or a setting is missing or not a number
     */
    public static BotBattleSettings load(Path file) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
        }
        Path passwordFile = file.resolveSibling(PASSWORD_FILE_NAME);
        String password = Files.exists(passwordFile) ? Files.readString(passwordFile) : getText(properties, PASSWORD);
        return new BotBattleSettings(getText(properties, HOST_NAME),
              password,
              getText(properties, SERVER_ADDRESS),
              getNumber(properties, SERVER_PORT),
              getNumber(properties, DATA_PORT),
              getNumber(properties, GAME_PORT),
              getText(properties, BOT_NAME),
              getText(properties, ATTACKER_NAME),
              getNumber(properties, STARTING_EDGE),
              getText(properties, BOT_TYPE),
              getText(properties, BEHAVIOR),
              getNumber(properties, CONVENTIONAL_MINES),
              getNumber(properties, VIBRA_MINES),
              getNumber(properties, HIDDEN_PERCENT),
              getNumber(properties, JOIN_TIMEOUT),
              getText(properties, SERVER_CERTIFICATE));
    }

    private static String getText(Properties properties, String key) throws IOException {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new IOException("The setting " + key + " is missing");
        }
        return value;
    }

    private static int getNumber(Properties properties, String key) throws IOException {
        try {
            return Integer.parseInt(getText(properties, key));
        } catch (NumberFormatException exception) {
            throw new IOException("The setting " + key + " is not a number", exception);
        }
    }
}
