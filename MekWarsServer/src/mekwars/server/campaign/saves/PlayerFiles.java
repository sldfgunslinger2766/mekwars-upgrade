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

package mekwars.server.campaign.saves;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.bot.BotPlayers;

/**
 * The saved players in {@code campaign/players}. If neither the file of a player nor its backup can be read, the player is
 * locked: nobody can sign on with the name, and the server does not write the file. This lasts until the file is
 * repaired or deleted, for which the server need not be restarted.
 */
public final class PlayerFiles {
    private static final MMLogger LOGGER = MMLogger.create(PlayerFiles.class);
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.saves.messages");
    private static final Path FOLDER = Path.of("campaign", "players");
    /** The sender of messages to the staff. Not "NOTE", which takes the first word of the text for a user. */
    private static final String SENDER = "SERVER";

    private static final Pattern PLAYER_ID = Pattern.compile("~" + SPlayer.ID_PREFIX + "(\\d{1,9})~");

    /** The locked players, in lower case */
    private static final Set<String> LOCKED = ConcurrentHashMap.newKeySet();
    /** The factions whose files could not be read when the server started, in lower case */
    private static final Set<String> MISSING_FACTIONS = ConcurrentHashMap.newKeySet();

    private PlayerFiles() {}

    /**
     * @param name the name of a player
     *
     * @return the file of the player, which need not exist
     *
     * @throws InvalidPathException if no file can have this name
     */
    static Path getFile(String name) {
        return FOLDER.resolve(toKey(name) + SavedFile.ENDING);
    }

    /**
     * Reads a player from the disk. If the file is damaged, its backup is used and takes its place.
     *
     * @param name the name of the player
     *
     * @return the player, or {@code null} if there is no such player, or if the player is locked
     */
    public static @Nullable SPlayer load(String name) {
        Optional<SPlayer> unsaved = SaveGroup.findPlayer(name);
        if (unsaved != null) {
            // an action that is not saved yet has changed or deleted the player, so the file is out of date
            return unsaved.orElse(null);
        }
        if (!exists(name)) {
            LOCKED.remove(toKey(name));
            return null;
        }

        Path file = getFile(name);
        try {
            SPlayer player = readOrRestore(name, file);
            LOCKED.remove(toKey(name));
            if (player.getPlayerId() == 0) {
                // the file of an older version; without saving, the player would get another number the next time
                save(player);
            }
            return player;
        } catch (IOException ex) {
            // every use of the name reads the file again, but one report is enough
            if (LOCKED.add(toKey(name))) {
                LOGGER.error(ex, "Unable to read the file of a player");
                LOGGER.error("The player {} is locked until the file {} can be read.", name, file);
                tellStaff("staffLocked", name, ex.getMessage());
            }
            return null;
        }
    }

    /**
     * Looks for the highest permanent number of a player in all files, for a campaign that does not know it.
     *
     * @return the number, or 0 if no player has one
     */
    public static int findHighestPlayerId() {
        if (!Files.isDirectory(FOLDER)) {
            return 0;
        }
        int highest = 0;
        try (Stream<Path> files = Files.list(FOLDER)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                // this encoding can read every file, and the numbers are the same in all of them
                Matcher matcher = PLAYER_ID.matcher(Files.readString(file, StandardCharsets.ISO_8859_1));
                while (matcher.find()) {
                    highest = Math.max(highest, Integer.parseInt(matcher.group(1)));
                }
            }
        } catch (IOException ex) {
            LOGGER.error(ex, "Unable to search all files of players for their numbers");
        }
        return highest;
    }

    /**
     * Looks in all files for players of a faction, without loading them. In a doubtful case, such as a file that cannot be
     * read, the answer is {@code true}, because players who lose their faction are locked.
     *
     * @param faction   the name of the faction
     * @param leaver    the name of a player who does not count
     *
     * @return {@code true} if the faction has another player
     */
    public static boolean hasOtherMembers(String faction, String leaver) {
        if (!Files.isDirectory(FOLDER)) {
            return false;
        }
        String savedFaction = "~" + faction + "~";
        String ownFile = toKey(leaver) + SavedFile.ENDING;
        try (Stream<Path> files = Files.list(FOLDER)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String fileName = toKey(file.getFileName().toString());
                boolean isOtherPlayer = fileName.endsWith(SavedFile.ENDING) && !fileName.equals(ownFile);
                if (isOtherPlayer && SavedFile.read(file).contains(savedFaction)) {
                    return true;
                }
            }
        } catch (IOException ex) {
            LOGGER.error(ex, "Unable to search all files of players for a faction");
            return true;
        }
        return false;
    }

    /**
     * @param name a name
     *
     * @return {@code true} if there is a player with this name, whether or not the file can be read
     */
    public static boolean exists(String name) {
        Optional<SPlayer> unsaved = SaveGroup.findPlayer(name);
        if (unsaved != null) {
            return unsaved.isPresent();
        }
        try {
            return Files.exists(getFile(name));
        } catch (InvalidPathException ex) {
            // users can sign on with names that no file can have, and are not players then
            return false;
        }
    }

    private static SPlayer readOrRestore(String name, Path file) throws IOException {
        try {
            return parse(SavedFile.read(file));
        } catch (DamagedSaveException ex) {
            SPlayer player;
            try {
                player = parse(SavedFile.readBackup(file));
            } catch (IOException backupProblem) {
                ex.addSuppressed(backupProblem);
                throw ex;
            }
            Path copy = SavedFile.keepDamaged(file);
            SavedFile.restore(file);
            LOGGER.error("The file of the player {} was damaged: {}", name, ex.getMessage());
            tellStaff("staffRestored", name, copy.getFileName());
            return player;
        }
    }

    private static SPlayer parse(String text) throws IOException {
        SPlayer player = new SPlayer();
        try {
            player.fromString(text.lines().findFirst().orElseThrow());
        } catch (MissingFactionException ex) {
            // the backup of the player would not help
            throw new IOException(ex.getMessage(), ex);
        } catch (RuntimeException ex) {
            throw new DamagedSaveException("The content makes no sense.", ex);
        }
        return player;
    }

    /**
     * Writes a player to the disk, except for bots, which only exist during a battle, and locked players. A player who is
     * saved for the first time gets a permanent number.
     * <p>
     * In a {@link SaveGroup} the player is only noted, and written at the end of the action together with all others.
     *
     * @param player the player
     */
    public static void save(SPlayer player) {
        String name = player.getName();
        if (BotPlayers.isBot(name)) {
            return;
        }
        if (isLocked(name)) {
            LOGGER.warn("The player {} was not saved, because the file cannot be read and must not be replaced.", name);
            return;
        }
        // before the lock on the player, because other threads lock the campaign first
        CampaignMain.campaignMain.assignPlayerID(player);
        try (SaveGroup group = SaveGroup.begin()) {
            group.addPlayer(player);
        }
    }

    /** Makes the new content of the file of a player. SPlayer.toSaveText must not lock the campaign. */
    static FileChange getChange(SPlayer player) {
        return FileChange.of(player, getFile(player.getName()), () -> player.toSaveText() + System.lineSeparator());
    }

    /**
     * Deletes the file of a player who leaves the campaign or gets another name.
     *
     * @param name the name of the player
     */
    public static void delete(String name) {
        try (SaveGroup group = SaveGroup.begin()) {
            group.deletePlayer(name);
        }
    }

    /**
     * Tells whether a player exists but cannot be read, so that nobody may use the name. This is known after an attempt to
     * get the player.
     *
     * @param name a name
     *
     * @return {@code true} if the player is locked
     */
    public static boolean isLocked(String name) {
        return LOCKED.contains(toKey(name));
    }

    /**
     * @return the names of the locked players in lower case, sorted
     */
    public static List<String> getLocked() {
        return LOCKED.stream().sorted().toList();
    }

    /**
     * Remembers that a faction is saved but could not be loaded. Its players would lose it, so they are locked.
     *
     * @param fileName the name of the file of the faction
     */
    public static void addMissingFaction(String fileName) {
        MISSING_FACTIONS.add(toKey(fileName));
    }

    /**
     * @param faction the name of a faction that the campaign does not have
     *
     * @return {@code true} if the faction is only missing because its file could not be read
     */
    public static boolean isMissingFaction(String faction) {
        return MISSING_FACTIONS.contains(toKey(faction.trim() + SavedFile.ENDING));
    }

    /**
     * @param key       the key of a text
     * @param arguments the values for its placeholders
     *
     * @return the text
     */
    public static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }

    private static void tellStaff(String key, Object... arguments) {
        CampaignMain.campaignMain.doSendModMail(SENDER, getText(key, arguments));
    }

    private static String toKey(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
