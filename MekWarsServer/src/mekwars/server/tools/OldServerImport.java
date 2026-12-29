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
package mekwars.server.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import jakarta.annotation.Nullable;

/**
 * Copies the campaign, the players and the settings of an older server. The folder of that server is only read.
 */
final class OldServerImport {
    /**
     * What a server or its operator writes into the folder {@code data}. The rest comes from MegaMek, and the new server
     * has current versions of it.
     */
    private static final List<String> DATA = List.of("serverconfig.txt", "campaignconfig.txt", "factions.xml",
          "planets.xml", "terrain.xml", "advterr.xml", "advancedTerrain.xml", "buildtables", "operations", "commands",
          "armies", "Providers", "discord", "mechfiles", "pilotnames", "pilotmessages", "influencemessages",
          "scrapmessages", "tasknames", "mails.txt", "accountbans.txt", "ipbans.txt", "isps.txt", "pFlags.dat",
          "blackmarketsettings.dat", "partsblackmarket.dat", "supportunits.txt", "songs.txt", "mapoverlay.txt",
          "allchatforbot.txt", "HTMLSanitizer.cfg", "mw_who.css", "certificate");
    private static final String GAME_OPTIONS = "gameoptions.xml";
    private static final String BACKUPS = "backup";
    private static final String CAMPAIGN_CONFIG = "campaignconfig.txt";
    /** Operators keep their own notes and lists in files of these types, so none of them may get lost. */
    private static final List<String> TEXT_FORMATS = List.of(".dat", ".txt", ".xml");
    /** The folder in the data for files of which the new server has another version. */
    static final String OTHER_FILES = "old-server-files";
    private static final String TOP_IDS = "topserverid.dat";
    private static final String FACTION_CONFIG = "_configs.dat";
    private static final String SAVED_FILE = ".dat";
    /** The number of a saved planet. It follows the time of the last change. */
    private static final Pattern PLANET_NUMBER = Pattern.compile("#\\d{14}#(\\d{1,9})#");
    /** The file of a saved unit. */
    private static final Pattern SAVED_UNIT_FILE = Pattern.compile("CM\\$([^$|]*)\\$");
    /** A saved unit with the number of the unit. */
    private static final Pattern UNIT =
          Pattern.compile("CM\\$[^$]*\\$-?\\d+\\$-?\\d+\\$[^$]*\\$[^$]*\\$-?\\d+\\$(\\d{1,9})\\$");
    /** The end of a saved pilot: the number of the pilot, the hits and an unused value. */
    private static final Pattern PILOT = Pattern.compile("#(\\d{1,9})#\\d+#0(?!\\d)");

    private final Path source;

    /**
     * What happened to the files in {@code data} that are not on the list.
     *
     * @param skipped   the files and folders without anything that was copied
     * @param partly    the folders of which only the text files were copied
     * @param different the files that are now in {@link #OTHER_FILES}
     */
    record Copied(List<String> skipped, List<String> partly, List<String> different) {}

    /**
     * @param source the folder of the old server, or the folder with its backup
     */
    OldServerImport(Path source) {
        this.source = source;
    }

    /**
     * Checks that a folder is that of another server.
     *
     * @param server the folder of the new server
     *
     * @return what is wrong, or {@code null} if the folder can be used
     */
    @Nullable String findProblem(Path server) {
        try {
            OldServerFiles files = OldServerFiles.find(source);
            if (!files.isFound()) {
                return FactionGeneratorMessages.get("wizard.old.noServer", source.toAbsolutePath());
            }
            if (files.getSource().toRealPath().equals(server.toRealPath())) {
                return FactionGeneratorMessages.get("wizard.old.sameServer");
            }
        } catch (IOException exception) {
            return FactionGeneratorMessages.get("wizard.old.unreadable", exception.getMessage());
        }
        return null;
    }

    /**
     * Reads the settings of the campaign. They can be in another file than the usual one.
     *
     * @return the settings; empty if there is no such file
     *
     * @throws IOException if a file cannot be read
     */
    SettingsFile readCampaignConfig() throws IOException {
        OldServerFiles files = OldServerFiles.find(source);
        SettingsFile config = null;
        String path = readServerConfig().get("CAMPAIGNCONFIG");
        if (path != null) {
            config = files.readSettings(BuildTableGeneratorMain.parsePath(path));
        }
        if (config == null) {
            config = files.readSettings(Path.of("data", CAMPAIGN_CONFIG));
        }
        return (config == null) ? SettingsFile.parse(new byte[0]) : config;
    }

    /**
     * @return the settings of the old server
     *
     * @throws IOException if they cannot be read
     */
    SettingsFile readServerConfig() throws IOException {
        SettingsFile config = OldServerFiles.find(source).readSettings(Path.of("data", "serverconfig.txt"));
        return (config == null) ? SettingsFile.parse(new byte[0]) : config;
    }

    /**
     * Copies the files.
     *
     * @param target     the folder that receives {@code campaign}, {@code data} and {@code mmconf}
     * @param serverData the data of the new server; it is only read
     * @param scratch    a folder for the content of archives
     *
     * @return the files and folders of the old server in {@code data} that were not simply copied
     *
     * @throws IOException if a file cannot be copied
     */
    Copied copy(Path target, Path serverData, Path scratch) throws IOException {
        OldServerFiles files = OldServerFiles.find(source);
        Path oldData = files.open(OldServerFiles.DATA, scratch);
        if (oldData == null) {
            throw new IOException(FactionGeneratorMessages.get("wizard.old.noServer", source.toAbsolutePath()));
        }
        Path newData = target.resolve("data");
        Copied copied = new Copied(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        List<Path> dataFiles;
        try (Stream<Path> found = Files.list(oldData)) {
            dataFiles = found.sorted().toList();
        }
        for (Path file : dataFiles) {
            String name = file.getFileName().toString();
            boolean isFactionConfig = name.toLowerCase(Locale.ROOT).endsWith(FACTION_CONFIG);
            if (isFactionConfig || DATA.stream().anyMatch(name::equalsIgnoreCase)) {
                copyTree(file, newData.resolve(name), null);
            } else {
                copyTextFiles(oldData, file, newData, serverData, copied);
            }
        }
        SettingsFile campaignConfig = readCampaignConfig();
        if (!campaignConfig.isEmpty()) {
            campaignConfig.write(newData.resolve(CAMPAIGN_CONFIG));
        }

        Path newCampaign = target.resolve(OldServerFiles.CAMPAIGN);
        Path oldCampaign = files.open(OldServerFiles.CAMPAIGN, scratch);
        if (oldCampaign != null) {
            copyTree(oldCampaign, newCampaign, oldCampaign.resolve(BACKUPS));
        }
        for (String part : OldServerFiles.CAMPAIGN_PARTS) {
            Path oldPart = files.open(part, scratch);
            if ((oldPart != null) && Files.notExists(newCampaign.resolve(part))) {
                copyTree(oldPart, newCampaign.resolve(part), null);
            }
        }
        if (Files.exists(newCampaign)) {
            restoreEmptyFiles(newCampaign);
            restartInactivity(newCampaign.resolve("players"));
            createTopIds(newCampaign);
        }

        Path gameOptions = files.getSource().resolve("mmconf").resolve(GAME_OPTIONS);
        if (Files.exists(gameOptions)) {
            copyTree(gameOptions, target.resolve("mmconf").resolve(GAME_OPTIONS), null);
        }
        return copied;
    }

    /**
     * Copies the text files of a file or folder that is not on the list of {@link #DATA}. What the new server does not
     * know goes to the same place. The new server keeps its own files and the folders of MegaMek; different files for
     * these are kept apart, because old files can stop MegaMek from working.
     */
    private static void copyTextFiles(Path oldData, Path file, Path newData, Path serverData, Copied copied)
          throws IOException {
        String name = file.getFileName().toString();
        List<Path> files;
        try (Stream<Path> found = Files.walk(file)) {
            files = found.filter(Files::isRegularFile).toList();
        }
        boolean isNew = Files.notExists(serverData.resolve(name));
        int textCount = 0;
        for (Path path : files) {
            String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);
            if (TEXT_FORMATS.stream().noneMatch(fileName::endsWith)) {
                continue;
            }
            textCount++;
            String relativePath = oldData.relativize(path).toString();
            Path current = serverData.resolve(relativePath);
            if (isNew) {
                copyTree(path, newData.resolve(relativePath), null);
            } else if (!Files.isRegularFile(current) || (Files.mismatch(path, current) >= 0)) {
                copyTree(path, newData.resolve(OTHER_FILES).resolve(relativePath), null);
                copied.different().add(relativePath);
            }
        }
        if (textCount == 0) {
            copied.skipped().add(name);
        } else if (textCount < files.size()) {
            copied.partly().add(name);
        }
    }

    /**
     * Gives the files of the players the current time. A server can delete players whose file has not changed for some
     * days (the setting {@code PurgePlayerFilesDays}), and nobody could play while the server was not running.
     */
    private static void restartInactivity(Path players) throws IOException {
        if (Files.notExists(players)) {
            return;
        }
        FileTime now = FileTime.from(Instant.now());
        List<Path> files;
        try (Stream<Path> found = Files.walk(players)) {
            files = found.filter(Files::isRegularFile).toList();
        }
        for (Path file : files) {
            Files.setLastModifiedTime(file, now);
        }
    }

    /**
     * Writes the last used numbers of units and pilots, which are not in a backup. Without them, the server would give
     * new units the numbers of units whose players have not logged in yet.
     */
    private static void createTopIds(Path campaign) throws IOException {
        Path topIds = campaign.resolve(TOP_IDS);
        if (Files.exists(topIds)) {
            return;
        }
        int topUnit = 0;
        int topPilot = 0;
        for (String folder : List.of("factions", "players")) {
            for (Path file : listSavedFiles(campaign.resolve(folder))) {
                String text = Files.readString(file, StandardCharsets.ISO_8859_1);
                topUnit = Math.max(topUnit, findHighest(UNIT, text));
                topPilot = Math.max(topPilot, findHighest(PILOT, text));
            }
        }
        // the first number is the next unit, the second one the last pilot
        Files.writeString(topIds, "%d%n%d%n".formatted(topUnit + 1, Math.max(topPilot, 1)));
    }

    /**
     * Changes the files of the units that players and factions have, if MegaMek has the unit in another file now.
     *
     * @param campaign   the copied campaign; it does not have to exist
     * @param otherNames the old files with the new ones
     *
     * @return the number of changed units
     *
     * @throws IOException if a file cannot be read or written
     */
    static int renameUnits(Path campaign, Map<String, String> otherNames) throws IOException {
        int count = 0;
        for (String folder : List.of("factions", "players")) {
            for (Path file : listSavedFiles(campaign.resolve(folder))) {
                // every byte is a character, so nothing else in the file changes
                String text = Files.readString(file, StandardCharsets.ISO_8859_1);
                Matcher matcher = SAVED_UNIT_FILE.matcher(text);
                StringBuilder newText = new StringBuilder();
                int oldCount = count;
                while (matcher.find()) {
                    String newName = otherNames.get(matcher.group(1));
                    if (newName != null) {
                        matcher.appendReplacement(newText, Matcher.quoteReplacement("CM$" + newName + "$"));
                        count++;
                    }
                }
                if (count > oldCount) {
                    matcher.appendTail(newText);
                    Files.writeString(file, newText, StandardCharsets.ISO_8859_1);
                }
            }
        }
        return count;
    }

    private static List<Path> listSavedFiles(Path folder) throws IOException {
        if (Files.notExists(folder)) {
            return List.of();
        }
        try (Stream<Path> found = Files.list(folder)) {
            return found.filter(file -> file.getFileName().toString().endsWith(SAVED_FILE)).toList();
        }
    }

    /**
     * Replaces empty files with the copy that the server makes before it writes a file. A file is empty if the server was
     * stopped while it wrote.
     */
    private static void restoreEmptyFiles(Path campaign) throws IOException {
        for (String folder : OldServerFiles.CAMPAIGN_PARTS) {
            for (Path file : listSavedFiles(campaign.resolve(folder))) {
                String name = file.getFileName().toString();
                Path copy = file.resolveSibling(name.substring(0, name.length() - SAVED_FILE.length()) + ".bak");
                if ((Files.size(file) == 0) && Files.exists(copy) && (Files.size(copy) > 0)) {
                    Files.copy(copy, file, StandardCopyOption.REPLACE_EXISTING);
                    if (folder.equals("planets")) {
                        renumberPlanet(file);
                    }
                }
            }
        }
    }

    /**
     * Gives a restored planet a new number if another planet has its number. An old server can have used it again, and of
     * two planets with one number only one would be loaded.
     */
    private static void renumberPlanet(Path planet) throws IOException {
        String text = Files.readString(planet, StandardCharsets.ISO_8859_1);
        Matcher matcher = PLANET_NUMBER.matcher(text);
        if (!matcher.find()) {
            return;
        }
        int number = Integer.parseInt(matcher.group(1));
        int highest = number;
        boolean isTaken = false;
        for (Path other : listSavedFiles(planet.getParent())) {
            if (!other.equals(planet)) {
                int otherNumber = findHighest(PLANET_NUMBER, Files.readString(other, StandardCharsets.ISO_8859_1));
                isTaken = isTaken || (otherNumber == number);
                highest = Math.max(highest, otherNumber);
            }
        }
        if (isTaken) {
            Files.writeString(planet, text.substring(0, matcher.start(1)) + (highest + 1) + text.substring(matcher.end(1)),
                  StandardCharsets.ISO_8859_1);
        }
    }

    private static int findHighest(Pattern pattern, String text) {
        return pattern.matcher(text).results()
                     .mapToInt(match -> Integer.parseInt(match.group(1)))
                     .max()
                     .orElse(0);
    }

    /**
     * Copies a file, or a folder with all that is in it.
     *
     * @param from   the file or folder
     * @param to     the new file or folder; its parent folder is created
     * @param except a folder to leave out, or {@code null}
     *
     * @throws IOException if something cannot be copied
     */
    static void copyTree(Path from, Path to, @Nullable Path except) throws IOException {
        Files.createDirectories(to.toAbsolutePath().getParent());
        List<Path> paths;
        try (Stream<Path> found = Files.walk(from)) {
            paths = found.filter(path -> (except == null) || !path.startsWith(except)).toList();
        }
        for (Path path : paths) {
            // the folders come before what is in them
            Files.copy(path, to.resolve(from.relativize(path).toString()));
        }
    }
}
