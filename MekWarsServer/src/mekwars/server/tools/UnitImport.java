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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import megamek.common.loaders.EntityLoadingException;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import megameklab.util.UnitUtil;
import org.jspecify.annotations.Nullable;
import mekwars.common.util.SafeFileName;

/**
 * Finds the unit files of an operator that MegaMek does not have, also in ZIP archives, and saves them in the current
 * format of MegaMek. Only {@code .mtf} and {@code .blk} files count. The files keep their names, because players and
 * build tables refer to them. The folder with the files is only read.
 */
final class UnitImport {
    private static final String ARCHIVE = ".zip";
    private static final String MEK_FORMAT = ".mtf";
    /** The format of all units that are not Meks. */
    private static final String BLOCK_FORMAT = ".blk";
    private static final List<String> FORMATS = List.of(MEK_FORMAT, BLOCK_FORMAT);
    /** MegaMek does not read units from these folders. */
    private static final Set<String> SKIPPED_FOLDERS = Set.of("unsupported", ".mml_tmp", "_svn", ".svn");
    private static final double SMALLEST_DIFFERENCE = 0.001;

    private final Path officialUnits;
    private final UnaryOperator<String> unitFinder;
    private final boolean isConverting;
    private final BooleanSupplier isCancelled;

    private final Map<String, Path> officialFiles = new HashMap<>();
    private final Set<String> newFileNames = new HashSet<>();
    private final Map<String, String> importedNames = new HashMap<>();
    private final Map<String, String> otherNames = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> files = new HashSet<>();
    private final List<String> unchanged = new ArrayList<>();
    private final List<String> renamed = new ArrayList<>();
    private final List<String> unreadable = new ArrayList<>();
    private int knownCount;

    /**
     * What was imported.
     *
     * @param files      the names of the new files
     * @param unchanged  the files that MegaMek can read, but that were not converted
     * @param renamed    the files that got another name, because it was taken by another unit
     * @param unreadable the files that MegaMek cannot read, with the reason
     * @param knownCount the number of files that were left out because MegaMek has a unit with this name
     * @param otherNames the files that were left out although MegaMek has no unit in a file with this name, each with the
     *                   file that has the unit now; upper and lower case do not matter
     */
    record Result(Set<String> files, List<String> unchanged, List<String> renamed, List<String> unreadable,
          int knownCount, Map<String, String> otherNames) {}

    /**
     * @param officialUnits the folder with the unit files of MegaMek
     * @param unitFinder    finds the file of a unit of MegaMek by the name of the unit or by its file name; the result is
     *                      {@code null} if there is no such unit
     * @param isConverting  {@code true} to save the units in the current format, {@code false} to copy the files
     * @param isCancelled   says if the operator wants to stop
     */
    UnitImport(Path officialUnits, UnaryOperator<String> unitFinder, boolean isConverting,
          BooleanSupplier isCancelled) {
        this.officialUnits = officialUnits;
        this.unitFinder = unitFinder;
        this.isConverting = isConverting;
        this.isCancelled = isCancelled;
    }

    /**
     * Finds the folders with units.
     *
     * @param folder  the folder of a server or of its backup, or any other folder with unit files
     * @param scratch a folder for the content of a backup
     *
     * @return the folders to read
     *
     * @throws IOException if a backup cannot be read
     */
    private static List<Path> findUnitFolders(Path folder, Path scratch) throws IOException {
        if (Files.isDirectory(folder.resolve(OldServerFiles.DATA))) {
            return findServerUnits(folder);
        }
        Path data = OldServerFiles.find(folder).open(OldServerFiles.DATA, scratch);
        return (data == null) ? List.of(folder)
              : Stream.of("mekfiles", "mechfiles").map(data::resolve).filter(Files::isDirectory).toList();
    }

    private static List<Path> findServerUnits(Path folder) {
        return Stream.of("data/mekfiles", "data/mechfiles", "userdata/data/mekfiles")
                     .map(folder::resolve)
                     .filter(Files::isDirectory)
                     .toList();
    }

    /**
     * Checks that units can be read from a folder.
     *
     * @param folder the folder
     * @param server the folder of the new server
     *
     * @return what is wrong, or {@code null} if the folder can be used
     */
    static @Nullable String findProblem(Path folder, Path server) {
        try {
            boolean isServer = Files.isDirectory(folder.resolve(OldServerFiles.DATA));
            if (!Files.isDirectory(folder) || (isServer && findServerUnits(folder).isEmpty())) {
                return FactionGeneratorMessages.get("wizard.units.noUnits", folder.toAbsolutePath());
            }
            // its units are those that it has already
            if (server.toRealPath().startsWith(folder.toRealPath())) {
                return FactionGeneratorMessages.get("wizard.units.sameServer");
            }
        } catch (IOException exception) {
            return FactionGeneratorMessages.get("wizard.units.noUnits", folder.toAbsolutePath());
        }
        return null;
    }

    /**
     * Imports the units.
     *
     * @param folder       the folder of a server or of its backup, or any other folder with unit files
     * @param target       the folder for the new files
     * @param sameArchives a folder with archives that come with every server; their units are not imported again
     * @param scratch      a folder for the content of a backup
     *
     * @return what was imported
     *
     * @throws IOException if a file or folder cannot be read or written
     */
    Result run(Path folder, Path target, Path sameArchives, Path scratch) throws IOException {
        try (Stream<Path> found = Files.walk(officialUnits)) {
            found.filter(Files::isRegularFile).forEach(file -> officialFiles.put(toKey(file.getFileName().toString()),
                  file));
        }
        for (Path unitFolder : findUnitFolders(folder, scratch)) {
            List<Path> candidates;
            try (Stream<Path> found = Files.walk(unitFolder)) {
                candidates = found.filter(Files::isRegularFile).filter(file -> !isSkipped(unitFolder.relativize(file)))
                                   .sorted().toList();
            }
            for (Path file : candidates) {
                checkCancelled();
                String name = file.getFileName().toString();
                if (hasExtension(name, List.of(ARCHIVE))) {
                    Path sameArchive = sameArchives.resolve(name);
                    boolean isNew = Files.notExists(sameArchive) || (Files.mismatch(file, sameArchive) >= 0);
                    importArchive(file, isNew ? target : null);
                } else if (hasExtension(name, FORMATS)) {
                    importUnit(name, Files.readAllBytes(file), file.toString(), target);
                }
            }
        }
        otherNames.keySet().removeIf(this::isTaken);
        return new Result(files, unchanged, renamed, unreadable, knownCount, otherNames);
    }

    private void checkCancelled() {
        if (isCancelled.getAsBoolean()) {
            throw new CancellationException();
        }
    }

    private static boolean isSkipped(Path path) {
        for (Path part : path) {
            if (SKIPPED_FOLDERS.contains(part.toString().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasExtension(String name, List<String> extensions) {
        String lowerCaseName = name.toLowerCase(Locale.ROOT);
        return extensions.stream().anyMatch(lowerCaseName::endsWith);
    }

    private static String toKey(String fileName) {
        // Windows does not distinguish names by their case
        return fileName.toLowerCase(Locale.ROOT);
    }

    private void importArchive(Path archive, @Nullable Path target) throws IOException {
        // the names in old archives can have any encoding, and this one accepts all bytes
        try (ZipFile zipFile = new ZipFile(archive.toFile(), StandardCharsets.ISO_8859_1)) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String path = entry.getName().replace('\\', '/');
                String name = path.substring(path.lastIndexOf('/') + 1);
                boolean isUnit = hasExtension(name, FORMATS);
                // an entry is never used as a path, so it cannot lead out of the target
                if (!entry.isDirectory() && isUnit && !name.matches(".*[:*?\"<>|\\p{Cntrl}].*")
                      && !isSkipped(Path.of(name)) && !path.toLowerCase(Locale.ROOT).contains("unsupported/")) {
                    checkCancelled();
                    try (InputStream input = zipFile.getInputStream(entry)) {
                        importUnit(SafeFileName.of(name), input.readAllBytes(), archive + ": " + path, target);
                    }
                }
            }
        } catch (ZipException exception) {
            unreadable.add(archive + ": " + exception.getMessage());
        }
    }

    /** @param target the folder for the new file, or {@code null} to only look for units that have another file now */
    private void importUnit(String fileName, byte[] content, String source, @Nullable Path target)
          throws IOException {
        Path official = officialFiles.get(toKey(fileName));
        if ((official != null) && (Files.size(official) == content.length)
              && Arrays.equals(Files.readAllBytes(official), content)) {
            knownCount++;
            return;
        }
        Entity unit;
        try {
            unit = load(fileName, content);
        } catch (EntityLoadingException | RuntimeException exception) {
            unreadable.add(source + ": " + exception.getMessage());
            return;
        }
        String unitName = (unit == null) ? "" : unit.getShortNameRaw();
        if (unitName.isBlank()) {
            unreadable.add(source + ": " + FactionGeneratorMessages.get("wizard.units.noName"));
            return;
        }
        String knownFile = unitFinder.apply(unitName);
        if (knownFile == null) {
            knownFile = importedNames.get(unitName);
        }
        if (knownFile != null) {
            knownCount++;
            if (unitFinder.apply(fileName) == null) {
                otherNames.putIfAbsent(fileName, knownFile);
            }
            return;
        }
        if (target == null) {
            return;
        }

        byte[] newContent = content;
        if (isConverting) {
            byte[] converted = convert(fileName, unit);
            if (converted == null) {
                unchanged.add(fileName);
            } else {
                newContent = converted;
            }
        }
        String newName = findFreeName(fileName);
        if (!newName.equals(fileName)) {
            renamed.add(fileName + " -> " + newName);
        }
        Files.createDirectories(target);
        Files.write(target.resolve(newName), newContent);
        files.add(newName);
        importedNames.put(unitName, newName);
    }

    private String findFreeName(String fileName) {
        String name = fileName;
        int dot = fileName.lastIndexOf('.');
        for (int number = 2; isTaken(name); number++) {
            name = "%s (%d)%s".formatted(fileName.substring(0, dot), number, fileName.substring(dot));
        }
        newFileNames.add(toKey(name));
        return name;
    }

    private boolean isTaken(String fileName) {
        return officialFiles.containsKey(toKey(fileName)) || newFileNames.contains(toKey(fileName));
    }

    private static Entity load(String fileName, byte[] content) throws EntityLoadingException {
        return new MekFileParser(new ByteArrayInputStream(content), fileName).getEntity();
    }

    /**
     * Saves a unit in the current format, and reads it again to check that it is still the same.
     *
     * @return the new content of the file, or {@code null} if the old one has to stay
     */
    private static byte @Nullable [] convert(String fileName, Entity unit) {
        String format = (unit instanceof Mek) ? MEK_FORMAT : BLOCK_FORMAT;
        if (!hasExtension(fileName, List.of(format))) {
            // the file would need another name, and then players and build tables do not find it
            return null;
        }
        try {
            String text = UnitUtil.saveUnitToString(unit, true);
            if (text == null) {
                return null;
            }
            byte[] content = text.getBytes(StandardCharsets.UTF_8);
            return isSame(unit, load(fileName, content)) ? content : null;
        } catch (EntityLoadingException | RuntimeException exception) {
            return null;
        }
    }

    private static boolean isSame(Entity unit, Entity copy) {
        return (unit.getClass() == copy.getClass())
              && unit.getShortNameRaw().equals(copy.getShortNameRaw())
              && (Math.abs(unit.getWeight() - copy.getWeight()) < SMALLEST_DIFFERENCE)
              && (unit.getTotalOArmor() == copy.getTotalOArmor())
              && (unit.getOriginalWalkMP() == copy.getOriginalWalkMP())
              && (unit.getOriginalJumpMP() == copy.getOriginalJumpMP())
              && (unit.getYear() == copy.getYear())
              && (unit.getTechLevel() == copy.getTechLevel())
              && getEquipment(unit).equals(getEquipment(copy))
              && (unit.calculateBattleValue() == copy.calculateBattleValue());
    }

    /** @return what is mounted where, without an order */
    private static List<String> getEquipment(Entity unit) {
        return unit.getEquipment().stream()
                     .map(mounted -> mounted.getType().getInternalName() + "@" + mounted.getLocation()
                           + (mounted.isRearMounted() ? "R" : ""))
                     .sorted()
                     .toList();
    }
}
