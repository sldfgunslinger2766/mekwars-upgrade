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

package mekwars.server.campaign.months;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

import megamek.logging.MMLogger;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;

/**
 * Counts the months that the staff has given to everyone and to factions. Every player remembers how many of them they
 * have received and gets the rest when they log in, so that offline players miss nothing and nobody gets them twice.
 * New players, and players who change their faction, start with the present numbers.
 */
final class MonthGrants {
    static final Path FILE = Path.of("campaign", "months.properties");
    private static final MMLogger LOGGER = MMLogger.create(MonthGrants.class);
    private static final String EVERYONE = "everyone";
    private static final String FACTION = "faction.";

    private MonthGrants() {}

    /**
     * Adds months for a group. Players get them with {@link #receive(SPlayer)}.
     *
     * @param faction the faction, or {@code null} for everyone
     * @param months  how many months
     *
     * @throws IOException if the number cannot be saved; then nothing has changed
     */
    static synchronized void add(SHouse faction, int months) throws IOException {
        Properties counts = read();
        String key = (faction == null) ? EVERYONE : FACTION + faction.getId();
        counts.setProperty(key, String.valueOf(count(counts, key) + months));

        Files.createDirectories(FILE.getParent());
        Path newFile = FILE.resolveSibling(FILE.getFileName() + ".new");
        try (OutputStream output = Files.newOutputStream(newFile)) {
            counts.store(output, "Months given by the staff. Do not edit while the server runs.");
        }
        Files.move(newFile, FILE, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Gives a player the months for their groups that they have not received yet.
     *
     * @param player the player
     *
     * @return how many months were added
     */
    static int receive(SPlayer player) {
        PlayerMonth month = player.getPlayerMonth();
        String before = month.toSaveText();
        int added = addMissing(month, player.getMyHouse().getId(), CampaignMonths.getBattlesPerMonth(player));
        // Outside of the lock, because saving waits while the server makes a backup
        if (!before.equals(month.toSaveText())) {
            player.setSave();
        }
        return added;
    }

    private static synchronized int addMissing(PlayerMonth month, int factionId, int battles) {
        try {
            Properties counts = read();
            return month.receive(count(counts, EVERYONE), factionId, count(counts, FACTION + factionId),
                  battles);
        } catch (IOException exception) {
            // Without the right numbers the player would get months twice later
            LOGGER.error(exception, "Unable to read {}. Players do not get months of their groups until it is repaired.",
                  FILE);
            return 0;
        }
    }

    private static Properties read() throws IOException {
        Properties counts = new Properties();
        if (Files.exists(FILE)) {
            try (InputStream input = Files.newInputStream(FILE)) {
                counts.load(input);
            } catch (IllegalArgumentException exception) {
                throw new IOException("damaged file", exception);
            }
        }
        return counts;
    }

    private static int count(Properties counts, String key) throws IOException {
        try {
            return Integer.parseInt(counts.getProperty(key, "0").trim());
        } catch (NumberFormatException exception) {
            throw new IOException("wrong number for " + key, exception);
        }
    }
}
