/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.server.util;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.util.StringUtils;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;

/**
 * The administrator whom the operator names in the server creation wizard. The campaign has no players at that time, so
 * the name and the hash of the password wait in a file until this player registers. Nobody else can register the name
 * before, because that needs the same password.
 *
 * @param name         the name of the player
 * @param passwordHash the password as {@link MWPasswd} saves it, never as text that people can read
 */
public record FirstAdministrator(String name, String passwordHash) {
    private static final MMLogger LOGGER = MMLogger.create(FirstAdministrator.class);

    /** The file in the data folder of the server. */
    public static final String FILE = "first-administrator.txt";
    /** The fewest characters of a password that players can register with. */
    public static final int SHORTEST_PASSWORD = 4;
    /** The most characters of a password that players can register with. */
    public static final int LONGEST_PASSWORD = 10;
    /** The most characters of the name. */
    public static final int LONGEST_NAME = 20;

    private static final String NAME = "name";
    private static final String PASSWORD = "password";

    /** What can be wrong with the choice of the operator. */
    public enum Problem {
        /** The name is empty, too long, reserved, or has characters that names of players cannot have. */
        NAME,
        /** The password is too short or too long, or has characters that the protocol needs. */
        PASSWORD
    }

    /**
     * Checks a name and password before they are used.
     *
     * @param name     the name of the player
     * @param password the password as the operator typed it
     *
     * @return the problem, or {@code null} if the player can register like this
     */
    public static @Nullable Problem findProblem(String name, String password) {
        String lowerCase = name.toLowerCase(Locale.ROOT);
        boolean isReserved = lowerCase.startsWith("nobody") || lowerCase.equals("draw") || lowerCase.equals("server");
        if (isReserved || (name.length() > LONGEST_NAME) || !name.matches("[A-Za-z0-9_-]+")) {
            return Problem.NAME;
        }
        boolean hasLength = (password.length() >= SHORTEST_PASSWORD) && (password.length() <= LONGEST_PASSWORD);
        // the command for the registration separates the name and the password with a comma
        boolean isReadable = StringUtils.hasBadChars(password).isEmpty() && !password.contains(",")
                                   && password.equals(password.trim());
        return (hasLength && isReadable) ? null : Problem.PASSWORD;
    }

    /**
     * Names the administrator.
     *
     * @param name     the name of the player
     * @param password the password as the operator typed it
     *
     * @return the administrator, without the readable password
     */
    public static FirstAdministrator create(String name, String password) {
        return new FirstAdministrator(name, MWPasswd.hash(password));
    }

    /**
     * Reads who shall become the administrator.
     *
     * @param data the data folder of the server
     *
     * @return the administrator, or {@code null} if nobody is waiting
     */
    public static @Nullable FirstAdministrator read(Path data) {
        Path file = data.resolve(FILE);
        if (Files.notExists(file)) {
            return null;
        }
        Properties values = new Properties();
        try {
            values.load(new StringReader(Files.readString(file, StandardCharsets.UTF_8)));
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.error(exception, "Cannot read {}, so nobody becomes the administrator", file);
            return null;
        }
        String name = values.getProperty(NAME, "");
        String password = values.getProperty(PASSWORD, "");
        if (name.isBlank() || password.isBlank()) {
            LOGGER.error("{} has no name or no password, so nobody becomes the administrator", file);
            return null;
        }
        return new FirstAdministrator(name, password);
    }

    /**
     * Saves the administrator until they register.
     *
     * @param data the data folder of the server
     *
     * @throws IOException if the file cannot be written
     */
    public void write(Path data) throws IOException {
        Files.writeString(data.resolve(FILE), NAME + '=' + name + '\n' + PASSWORD + '=' + passwordHash + '\n',
              StandardCharsets.UTF_8);
    }

    /**
     * Forgets the administrator, after they have registered.
     *
     * @param data the data folder of the server
     */
    public static void delete(Path data) {
        try {
            Files.deleteIfExists(data.resolve(FILE));
        } catch (IOException exception) {
            LOGGER.error(exception, "Delete {} by hand: the administrator has registered", data.resolve(FILE));
        }
    }

    /**
     * Gives the account of this player the chosen password and the rights of an administrator. Call this only after the
     * player has proved to know the password.
     *
     * @param player the player with the name of the administrator
     * @param data   the data folder of the server
     */
    public void register(SPlayer player, Path data) {
        player.setPassword(new MWPasswdRecord(player.getName(), IAuthenticator.ADMIN, passwordHash,
              System.currentTimeMillis(), ""));
        // before the file is gone, or nobody is the administrator after a crash
        CampaignMain.campaignMain.forceSavePlayer(player);
        delete(data);
        LOGGER.info("{} is registered as the administrator", name);
    }

    /** @return {@code true} if this is the name of the administrator, in any case */
    public boolean hasName(String other) {
        return name.equalsIgnoreCase(other);
    }

    /** @return {@code true} if this is the password that the operator has chosen */
    public boolean hasPassword(String password) {
        return MWPasswd.matches(password, passwordHash);
    }

    /** Leaves the hash out, so that it does not get into a log. */
    @Override
    public String toString() {
        return name;
    }
}
