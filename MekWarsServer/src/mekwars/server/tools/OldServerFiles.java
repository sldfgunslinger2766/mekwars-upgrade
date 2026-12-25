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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.jspecify.annotations.Nullable;

/**
 * Finds the files of an old server. They are in the folder of the server, or in a backup set. A server makes such a set
 * in {@code campaign/backup}: the archives {@code data}, {@code factions}, {@code planets} and {@code players}, each
 * with the time in its name, such as {@code players2025.10.11.13.00.zip}. An archive or folder {@code campaign} counts as
 * well. All names can be with or without the time, and folders with these names are as good as archives, also those that
 * a program made to unpack an archive. Nothing is changed here.
 */
final class OldServerFiles {
    static final String DATA = "data";
    /** The parts of a saved campaign that a backup has. */
    static final List<String> CAMPAIGN_PARTS = List.of("factions", "planets", "players");
    static final String CAMPAIGN = "campaign";
    private static final String SAVED_FILE = ".dat";
    private static final List<String> CONFIGS = List.of("serverconfig.txt", "campaignconfig.txt");
    private static final Pattern PART_NAME =
          Pattern.compile("(data|campaign|factions|planets|players)([\\d.]*?)(\\.zip)?", Pattern.CASE_INSENSITIVE);

    private final Path source;
    private final boolean isServerFolder;
    private final Map<String, Path> parts;

    private OldServerFiles(Path source, boolean isServerFolder, Map<String, Path> parts) {
        this.source = source;
        this.isServerFolder = isServerFolder;
        this.parts = parts;
    }

    /**
     * Looks for the files. If there are several backups, this takes the latest one that is complete, or the latest one
     * if none is. Files of different backups are never mixed, because they do not fit together.
     *
     * @param source the folder of a server, or the folder with the backup
     *
     * @return what was found; see {@link #isFound()}
     *
     * @throws IOException if a file cannot be read
     */
    static OldServerFiles find(Path source) throws IOException {
        Path name = source.toAbsolutePath().normalize().getFileName();
        Path parent = source.toAbsolutePath().normalize().getParent();
        boolean isInServer = (name != null) && (parent != null) && Files.isDirectory(parent.resolve(DATA))
              && Files.isDirectory(source) && List.of(DATA, CAMPAIGN).contains(name.toString().toLowerCase(Locale.ROOT));
        if (isInServer && Files.notExists(source.resolve(DATA))) {
            // somebody selected one of the two folders of the server
            return find(parent);
        }

        Map<String, Map<String, Path>> backups = findBackups(source);
        if (Files.isDirectory(source.resolve(DATA))) {
            return new OldServerFiles(source, true, backups.get(""));
        }

        Map<String, Path> latest = Map.of();
        for (Map<String, Path> backup : backups.values()) {
            // other files can have such names as well
            boolean isBackup = backup.containsKey(DATA) && hasConfig(backup.get(DATA));
            if (isBackup && (isComplete(backup) || !isComplete(latest))) {
                latest = backup;
            }
        }
        return new OldServerFiles(source, false, latest);
    }

    /** @return the parts of all backups in a folder by their time, the oldest first */
    private static Map<String, Map<String, Path>> findBackups(Path source) throws IOException {
        Map<String, Map<String, Path>> backups = new TreeMap<>();
        if (!Files.isDirectory(source)) {
            return backups;
        }
        List<Path> files;
        try (Stream<Path> found = Files.list(source)) {
            files = found.sorted().toList();
        }
        for (Path file : files) {
            Matcher matcher = PART_NAME.matcher(file.getFileName().toString());
            if (matcher.matches() && ((matcher.group(3) == null) == Files.isDirectory(file))) {
                String part = matcher.group(1).toLowerCase(Locale.ROOT);
                Map<String, Path> backup = backups.computeIfAbsent(matcher.group(2), time -> new TreeMap<>());
                // a folder is easier to read than the archive that it was unpacked from
                if (!backup.containsKey(part) || Files.isDirectory(file)) {
                    backup.put(part, file);
                }
            }
        }
        return backups;
    }

    private static boolean isComplete(Map<String, Path> backup) {
        return backup.containsKey(DATA)
              && (backup.containsKey(CAMPAIGN) || backup.keySet().containsAll(CAMPAIGN_PARTS));
    }

    private static boolean hasConfig(Path part) throws IOException {
        for (String name : CONFIGS) {
            if (read(DATA, part, name) != null) {
                return true;
            }
        }
        return false;
    }

    /** @return the folder of the server, or the folder with the backup */
    Path getSource() {
        return source;
    }

    /** @return {@code true} if there is an old server, at least with its settings */
    boolean isFound() {
        return parts.containsKey(DATA);
    }

    /** @return the folder or archive of each part, by the name of the part */
    Map<String, Path> getParts() {
        return Collections.unmodifiableMap(parts);
    }

    /** @return {@code true} for the folder of a server, {@code false} for a backup */
    boolean isServerFolder() {
        return isServerFolder;
    }

    /** @return the parts that the backup does not have; always empty for the folder of a server */
    List<String> findMissingParts() {
        return (isServerFolder || parts.containsKey(CAMPAIGN)) ? List.of()
              : CAMPAIGN_PARTS.stream().filter(part -> !parts.containsKey(part)).toList();
    }

    /**
     * @return {@code true} if the old server has a campaign that was running, and not only the files to start one
     *
     * @throws IOException if a file cannot be read
     */
    boolean hasCampaign() throws IOException {
        for (String saved : List.of("factions", "planets")) {
            boolean isInPart = parts.containsKey(saved) && hasSavedFiles(saved, parts.get(saved), "");
            if (isInPart || (parts.containsKey(CAMPAIGN)
                  && hasSavedFiles(CAMPAIGN, parts.get(CAMPAIGN), saved + "/"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reads a file with settings.
     *
     * @param path the file; relative to the folder of the server
     *
     * @return the settings, or {@code null} if there is no such file
     *
     * @throws IOException if the file cannot be read
     */
    @Nullable SettingsFile readSettings(Path path) throws IOException {
        Path file = path.normalize();
        Path part = parts.get(DATA);
        if (isServerFolder) {
            return Files.isRegularFile(source.resolve(file)) ? SettingsFile.read(source.resolve(file)) : null;
        }
        if ((part == null) || !file.startsWith(DATA) || (file.getNameCount() < 2)) {
            return null;
        }
        byte[] content = read(DATA, part, file.subpath(1, file.getNameCount()).toString().replace('\\', '/'));
        return (content == null) ? null : SettingsFile.parse(content);
    }

    /**
     * Gives access to all files of a part.
     *
     * @param part    the name of the part
     * @param scratch a folder for the content of archives; an archive is only unpacked once
     *
     * @return the folder with the files, or {@code null} if this part is missing
     *
     * @throws IOException if an archive cannot be unpacked
     */
    @Nullable Path open(String part, Path scratch) throws IOException {
        Path path = parts.get(part);
        if (path == null) {
            return null;
        }
        if (Files.isDirectory(path)) {
            return findContent(part, path);
        }
        Path target = scratch.resolve(part);
        if (Files.notExists(target)) {
            unpack(part, path, target);
        }
        return findContent(part, target);
    }

    /**
     * Skips the folders that only hold the folder of the part, such as {@code data2025.10.11.13.00/data}.
     *
     * @return the folder with the files
     */
    private static Path findContent(String part, Path folder) throws IOException {
        List<Path> files;
        try (Stream<Path> found = Files.list(folder)) {
            files = found.limit(2).toList();
        }
        boolean isWrapper = (files.size() == 1) && Files.isDirectory(files.getFirst())
              && isPart(part, files.getFirst().getFileName().toString());
        return isWrapper ? findContent(part, files.getFirst()) : folder;
    }

    private static boolean isPart(String part, String name) {
        Matcher matcher = PART_NAME.matcher(name);
        return matcher.matches() && matcher.group(1).equalsIgnoreCase(part);
    }

    private static byte @Nullable [] read(String part, Path path, String name) throws IOException {
        if (Files.isDirectory(path)) {
            Path file = findContent(part, path).resolve(name);
            return Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
        }
        try (ZipFile zipFile = openArchive(path)) {
            for (ZipEntry entry : Collections.list(zipFile.entries())) {
                if (!entry.isDirectory() && getName(part, entry).equalsIgnoreCase(name)) {
                    try (InputStream input = zipFile.getInputStream(entry)) {
                        return input.readAllBytes();
                    }
                }
            }
        }
        return null;
    }

    /** @return {@code true} if a folder of a part has a file with a saved faction or planet */
    private static boolean hasSavedFiles(String part, Path path, String folder) throws IOException {
        if (Files.isDirectory(path)) {
            Path saved = findContent(part, path).resolve(folder);
            if (!Files.isDirectory(saved)) {
                return false;
            }
            try (Stream<Path> files = Files.list(saved)) {
                return files.anyMatch(file -> file.getFileName().toString().endsWith(SAVED_FILE));
            }
        }
        try (ZipFile zipFile = openArchive(path)) {
            return zipFile.stream().map(entry -> getName(part, entry))
                         .filter(name -> name.startsWith(folder) && name.endsWith(SAVED_FILE))
                         .anyMatch(name -> name.indexOf('/', folder.length()) < 0);
        }
    }

    private static ZipFile openArchive(Path archive) throws IOException {
        try {
            // the names in old archives can have any encoding, and this one accepts all bytes
            return new ZipFile(archive.toFile(), StandardCharsets.ISO_8859_1);
        } catch (IOException exception) {
            throw new IOException(archive + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * @return the path of an entry in the folder of the part. The archives name the files of the data
     *       {@code ./data/planets.xml}, or {@code .\data\buildtables/list.txt} on Windows.
     */
    private static String getName(String part, ZipEntry entry) {
        List<String> names = new ArrayList<>(Stream.of(entry.getName().split("[/\\\\]+"))
                                                   .filter(name -> !name.isEmpty() && !name.equals(".")).toList());
        while ((names.size() > 1) && isPart(part, names.getFirst())) {
            names.removeFirst();
        }
        return String.join("/", names);
    }

    private static void unpack(String part, Path archive, Path target) throws IOException {
        Files.createDirectories(target);
        try (ZipFile zipFile = openArchive(archive)) {
            for (ZipEntry entry : Collections.list(zipFile.entries())) {
                // Windows writes folders as "data\name/", which is not a file
                if (entry.isDirectory()) {
                    continue;
                }
                Path file;
                try {
                    file = target.resolve(getName(part, entry)).normalize();
                } catch (InvalidPathException exception) {
                    throw new IOException(archive + ": " + exception.getMessage(), exception);
                }
                if (!file.startsWith(target) || file.equals(target)) {
                    throw new IOException(archive + ": " + entry.getName());
                }
                Files.createDirectories(file.getParent());
                try (InputStream input = zipFile.getInputStream(entry)) {
                    Files.copy(input, file);
                }
            }
        }
    }
}
