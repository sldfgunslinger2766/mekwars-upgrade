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
package mekwars.server.campaign.pilot;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import jakarta.annotation.Nullable;
import megamek.MMConstants;
import megamek.client.generator.RandomCallsignGenerator;
import megamek.client.generator.RandomGenderGenerator;
import megamek.client.generator.RandomNameGenerator;
import megamek.codeUtilities.MathUtility;
import megamek.common.enums.Gender;
import megamek.common.universe.Faction2;
import megamek.common.universe.Factions2;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

/**
 * Names new pilots, for example {@code Hiroshi "Viper" Tanaka}.
 * <p>
 * The names come from MegaMek: a first name and a surname that fit the faction, and a callsign as the nickname. Pilots of
 * the Clans have no surname. If the server setting {@value #SETTING} is off or the data of MegaMek is missing, the names
 * come from the files in {@code data/pilotnames} instead. The first line of such a file is the number of names, and each
 * other line is a name.
 */
public final class PilotNames {
    private static final MMLogger LOGGER = MMLogger.create(PilotNames.class);

    /** The server setting that switches between the names of MegaMek and the name files of the server. */
    public static final String SETTING = "UseMegaMekPilotNames";
    private static final Path NAME_FILES = Path.of("data", "pilotnames");
    private static final String FILE_ENDING = "Pilotnames.txt";
    /** Older name files were written on Windows computers without Unicode. */
    private static final Charset OLD_CHARSET = Charset.forName("windows-1252");
    /** Characters that separate values in messages and save files, or mean something in HTML, are not in this list. */
    private static final String FORBIDDEN_CHARACTERS = "[^\\p{L}\\p{M}\\p{N} '.\\-]";
    private static final long LOAD_TIMEOUT_MILLISECONDS = 30_000;
    private static final long POLL_MILLISECONDS = 50;

    /** {@code true} after MegaMek could not deliver names, so that the server does not wait for them again. */
    private static volatile boolean isGeneratorBroken = false;

    private PilotNames() {}

    /**
     * Starts to read MegaMek's names in the background if the server uses them. The first pilot does not have to wait for
     * them then.
     */
    public static void load() {
        if (isGeneratorUsed()) {
            RandomNameGenerator.getInstance();
        }
    }

    /**
     * Makes a name with MegaMek's data.
     *
     * @param factionCode MegaMek's code of the faction, for example {@code FS}. For other codes and {@code null} the name
     *                    can be from anywhere in the Inner Sphere.
     *
     * @return the name, or nothing if the server uses its name files
     */
    public static Optional<String> generate(@Nullable String factionCode) {
        if (!isGeneratorUsed()) {
            return Optional.empty();
        }
        try {
            Optional<Faction2> faction = Factions2.getInstance().getFaction(factionCode);
            boolean isClan = faction.map(Faction2::isClan).orElse(false);
            // MegaMek uses the general names if a faction has no names of its own
            String nameKey = faction.map(Faction2::getNameGenerator)
                                   .orElse(isClan ? RandomNameGenerator.KEY_DEFAULT_CLAN
                                                 : RandomNameGenerator.KEY_DEFAULT_FACTION);
            String[] name = generateParts(RandomGenderGenerator.generate(), isClan, nameKey);
            if (name != null) {
                return Optional.of(format(name[0], RandomCallsignGenerator.getInstance().generate(), name[1]));
            }
            LOGGER.error("MegaMek has no pilot names. Check data/names. The server uses data/pilotnames until it restarts.");
        } catch (RuntimeException exception) {
            LOGGER.error(exception, "MegaMek cannot make pilot names. Check data/names and data/universe/factions. The "
                                          + "server uses data/pilotnames until it restarts.");
        }
        isGeneratorBroken = true;
        return Optional.empty();
    }

    private static boolean isGeneratorUsed() {
        return !isGeneratorBroken
                     && CampaignMain.campaignMain.getBooleanConfig(SETTING)
                     && new File(MMConstants.NAME_FACTIONS_DIRECTORY_PATH).isDirectory();
    }

    /** @return the first name and the surname, or {@code null} if MegaMek does not finish loading its names */
    private static @Nullable String[] generateParts(Gender gender, boolean isClan, String nameKey) {
        long end = System.currentTimeMillis() + LOAD_TIMEOUT_MILLISECONDS;
        do {
            String[] name = RandomNameGenerator.getInstance().generateGivenNameSurnameSplit(gender, isClan, nameKey);
            if (isUsable(name[0], name[1], isClan)) {
                return name;
            }
            try {
                Thread.sleep(POLL_MILLISECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return null;
            }
        } while (System.currentTimeMillis() < end);
        return null;
    }

    /**
     * Checks a name of MegaMek. Its data has a few mistakes, such as an empty surname and a number as a first name.
     *
     * @param givenName the first name
     * @param surname   the surname
     * @param isClan    {@code true} for a pilot of the Clans, who has no surname
     *
     * @return {@code false} if another name is needed, also while MegaMek is still loading its names
     */
    static boolean isUsable(String givenName, String surname, boolean isClan) {
        return !RandomNameGenerator.UNNAMED.equals(givenName) && hasLetter(givenName) && (isClan || hasLetter(surname));
    }

    private static boolean hasLetter(String text) {
        return text.codePoints().anyMatch(Character::isLetter);
    }

    /**
     * Puts a name together.
     *
     * @param givenName the first name
     * @param callsign  the nickname, or {@code null} for none
     * @param surname   the surname; empty for pilots of the Clans
     *
     * @return the name without characters that the messages and save files of MekWars cannot have
     */
    static String format(String givenName, @Nullable String callsign, String surname) {
        StringBuilder name = new StringBuilder(clean(givenName));
        String nickname = (callsign == null) ? "" : clean(callsign);
        if (!nickname.isEmpty()) {
            name.append(" \"").append(nickname).append('"');
        }
        return name.append(' ').append(clean(surname)).toString().strip();
    }

    private static String clean(String text) {
        return text.replaceAll(FORBIDDEN_CHARACTERS, "").strip();
    }

    /**
     * Picks a name from a file of the server.
     *
     * @param factionName the name of the faction, or an empty text for the common file
     * @param random      picks the name
     *
     * @return the name
     *
     * @throws IOException if there is no such file, or no name in it
     */
    static String pickFromFile(String factionName, RandomGenerator random) throws IOException {
        List<String> names = readNames(NAME_FILES.resolve(factionName + FILE_ENDING));
        return names.get(random.nextInt(names.size()));
    }

    /**
     * Reads a file of the server.
     *
     * @param file the file
     *
     * @return at least one name
     *
     * @throws IOException if there is no such file, or no name in it
     */
    static List<String> readNames(Path file) throws IOException {
        List<String> lines = decode(Files.readAllBytes(file)).lines().toList();
        int count = lines.isEmpty() ? 0 : MathUtility.parseInt(lines.getFirst().strip(), 0);
        List<String> names = lines.stream().skip(1).limit(Math.max(0, count)).filter(name -> !name.isBlank()).toList();
        if (names.isEmpty()) {
            throw new IOException("No names in " + file + ". The first line must be the number of names.");
        }
        return names;
    }

    private static String decode(byte[] text) {
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(text)).toString();
        } catch (CharacterCodingException exception) {
            return new String(text, OLD_CHARSET);
        }
    }
}
