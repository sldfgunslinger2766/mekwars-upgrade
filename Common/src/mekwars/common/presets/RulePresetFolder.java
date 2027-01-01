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

package mekwars.common.presets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

/** The folder with the preset files. All reading, saving and deleting of presets goes through this class. */
public final class RulePresetFolder {
    /** Where the presets are, relative to the folder of the program. */
    public static final Path DEFAULT_PATH = Path.of("data", "rulepresets");

    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.presets.RulePresets");
    private static final String EXTENSION = ".xml";
    /** Names become file names, so they must not lead out of the folder or be forbidden on Windows. */
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}]([\\p{L}\\p{N} ._,()+-]{0,58}[\\p{L}\\p{N})+])?");
    private static final Pattern DEVICE = Pattern.compile("(?i)(con|prn|aux|nul|com\\p{N}|lpt\\p{N})( *\\..*)?");

    private final Path path;

    /**
     * A file of the folder.
     *
     * @param file    the file
     * @param content the preset in it, or {@code null} if it cannot be read
     * @param problem why it cannot be read, or {@code null} if it can
     */
    public record Entry(Path file, RulePresetXml.Content content, String problem) {

        /** @return {@code true} if the preset can be loaded */
        public boolean isReadable() {
            return content != null;
        }

        /** @return the name to show: that of the preset, or the name of a file that cannot be read */
        public String getName() {
            return isReadable() ? content.preset().name() : file.getFileName().toString();
        }
    }

    /** @param path the folder; it does not have to exist yet */
    public RulePresetFolder(Path path) {
        this.path = path;
    }

    /**
     * Gives the folder to show it to the operator, and creates it if it is missing.
     *
     * @return the folder
     *
     * @throws IOException if the folder cannot be created
     */
    public Path open() throws IOException {
        return Files.createDirectories(path);
    }

    /**
     * Reads all presets of a group. A file that cannot be read is listed with the reason and does not hide the others.
     *
     * @param group the group; readable presets of other groups are left out
     *
     * @return the files, sorted by name; empty if there is no folder
     *
     * @throws IOException if the folder itself cannot be read
     */
    public List<Entry> list(RulePresetGroup group) throws IOException {
        List<Entry> entries = new ArrayList<>();
        if (!Files.isDirectory(path)) {
            return entries;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(path, "*" + EXTENSION)) {
            for (Path file : files) {
                if (Files.isRegularFile(file)) {
                    Entry entry = read(file);
                    if (!entry.isReadable() || (entry.content().preset().group() == group)) {
                        entries.add(entry);
                    }
                }
            }
        }
        entries.sort(Comparator.comparing(Entry::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::file));
        return entries;
    }

    private static Entry read(Path file) {
        try {
            return new Entry(file, RulePresetXml.read(Files.readAllBytes(file)), null);
        } catch (RulePresetException ex) {
            return new Entry(file, null, ex.getMessage());
        } catch (IOException ex) {
            return new Entry(file, null, MESSAGES.getString("damaged"));
        }
    }

    /**
     * Tells whether a preset can be saved under a name.
     *
     * @param name the name
     *
     * @return {@code true} if it is also a safe file name
     */
    public static boolean isValidName(String name) {
        return NAME.matcher(name).matches() && !DEVICE.matcher(name).matches();
    }

    /**
     * Tells whether saving under a name would replace a file.
     *
     * @param name a valid name
     *
     * @return {@code true} if there is a file for this name
     *
     * @throws RulePresetException if the name is not valid
     */
    public boolean exists(String name) throws RulePresetException {
        return Files.exists(getFile(name));
    }

    private Path getFile(String name) throws RulePresetException {
        if (!isValidName(name)) {
            throw new RulePresetException(MESSAGES.getString("invalidName"));
        }
        return path.resolve(name + EXTENSION);
    }

    /**
     * Saves a preset and replaces the file of the same name. The old file stays as it is until the new one is complete.
     *
     * @param preset the preset
     *
     * @throws IOException if the name is not valid or the file cannot be written
     */
    public void save(RulePreset preset) throws IOException {
        Path file = getFile(preset.name());
        String text = RulePresetXml.write(preset);
        Path unfinished = Files.createTempFile(open(), "preset", ".tmp");
        try {
            Files.writeString(unfinished, text, StandardCharsets.UTF_8);
            try {
                Files.move(unfinished, file, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(unfinished, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(unfinished);
        }
    }

    /**
     * Deletes a preset.
     *
     * @param entry an entry of {@link #list}
     *
     * @throws IOException if the file cannot be deleted
     */
    public void delete(Entry entry) throws IOException {
        Files.deleteIfExists(entry.file());
    }
}
