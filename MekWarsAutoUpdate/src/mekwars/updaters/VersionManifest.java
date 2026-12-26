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

package mekwars.updaters;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.stream.Stream;
import javax.swing.JFileChooser;

import mekwars.updaters.utils.IOUtil;

/**
 * The list of the files that belong to a version, with their checksums. A campaign server makes it by itself; for a
 * folder on a web server, {@link #createManifest(Path)} does.
 */
public class VersionManifest {
    private static final String CLEANUP = "<CLEANUP>";
    /** Folders and files that differ between players, or that the updater cannot replace while it runs. */
    private static final Set<String> UNLISTED_FOLDERS =
          Set.of("logs", "servers", "campaign", "mmconf", "savegames", "runtime", "update-tmp");
    private static final Set<String> UNLISTED_FILES =
          Set.of("Thumbs.db", "mwconfig.txt", "mwconfig.txt.bak", "files.txt", "Manifest.txt", "units.cache");

    public static String separator = "*";
    protected List<FileInfo> fileList_ = new ArrayList<>();
    protected List<String> dirsToCleanUp_ = new ArrayList<>();

    /**
     * Reads a manifest.
     *
     * @param manifestStream the manifest; is not closed
     *
     * @throws IOException if it cannot be read completely
     */
    public VersionManifest(BufferedReader manifestStream) throws IOException {
        String line;
        while ((line = manifestStream.readLine()) != null) {
            if (line.isBlank()) {
                continue;
            }
            try {
                if (line.startsWith(CLEANUP)) {
                    StringTokenizer toker = new StringTokenizer(line, separator);
                    toker.nextToken();
                    dirsToCleanUp_.add(toker.nextToken());
                } else {
                    fileList_.add(new FileInfo(line));
                }
            } catch (NoSuchElementException | NumberFormatException ex) {
                throw new IOException("The manifest has an invalid line: " + line, ex);
            }
        }
    }

    /** Lets the user select a folder, and creates its manifest. */
    protected static void createListFile() throws IOException {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setCurrentDirectory(new File("./"));
        if (fc.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            createManifest(fc.getSelectedFile().toPath());
        }
    }

    /**
     * Writes {@code Manifest.txt} into a folder with the files of a client.
     *
     * @param root the folder
     *
     * @throws IOException if a file cannot be read or written
     */
    public static void createManifest(Path root) throws IOException {
        List<Path> files;
        try (Stream<Path> tree = Files.walk(root)) {
            files = tree.filter(Files::isRegularFile).filter(file -> isListed(root.relativize(file))).sorted().toList();
        }

        List<String> lines = new ArrayList<>();
        for (Path file : files) {
            String name = root.relativize(file).toString().replace('\\', '/');
            long crc32 = IOUtil.getCRC32(Files.newInputStream(file));
            lines.add(String.join(separator, name, name, String.valueOf(crc32), String.valueOf(Files.size(file))));
        }
        // Basic folders that should be cleaned up regularly.
        for (String folder : List.of("data/mekfiles", "data/images", "data/boards", "lib")) {
            if (Files.isDirectory(root.resolve(folder))) {
                lines.add(CLEANUP + separator + folder);
            }
        }
        Files.write(root.resolve("Manifest.txt"), lines, StandardCharsets.UTF_8);
    }

    private static boolean isListed(Path file) {
        for (Path part : file) {
            if (UNLISTED_FOLDERS.contains(part.toString())) {
                return false;
            }
        }
        return !UNLISTED_FILES.contains(file.getFileName().toString());
    }

    /**
     * Creates a manifest without a window.
     *
     * @param args the folder with the files
     */
    public static void main(String[] args) throws Exception {
        createManifest(Path.of(args[0]));
    }

    /**
     * Finds the files that are missing or different in the folder of the updater. Files that are already downloaded are
     * marked, see {@link FileInfo#getTempFileUpToDate()}.
     *
     * @param updater the updater of the local folder
     *
     * @return the files to replace
     *
     * @throws IOException if a file cannot be read, or the manifest has a file outside the local folder
     */
    public List<FileInfo> getDiffInfos(AutoUpdater updater) throws IOException {
        List<FileInfo> changes = new ArrayList<>();
        for (FileInfo file : fileList_) {
            Path localFile = updater.getLocalFile(file.getLocalOffset());
            if (updater.isProtected(localFile) || hasContent(localFile, file)) {
                continue;
            }
            file.setTempFileUpToDate(hasContent(updater.getStagedFile(file.getLocalOffset()), file));
            changes.add(file);
        }
        return changes;
    }

    private static boolean hasContent(Path path, FileInfo expected) throws IOException {
        try {
            // comparing the size first saves reading most of the changed files
            boolean isOtherSize = (expected.getSize() > 0) && (Files.size(path) != expected.getSize());
            return !isOtherSize && (IOUtil.getCRC32(Files.newInputStream(path)) == expected.getCRC32());
        } catch (NoSuchFileException ex) {
            return false;
        }
    }

    /**
     * @return {@code true} if the version has no files, which is so on servers that do not offer updates
     */
    public boolean isEmpty() {
        return fileList_.isEmpty();
    }

    /**
     * Returns a list of all the files that this manifest specifies should be on the client.
     */
    public List<String> getClientFileStructure() {
        List<String> retVal = new ArrayList<>();
        for (FileInfo file : fileList_) {
            retVal.add(file.getLocalOffset());
        }
        return retVal;
    }

    /**
     * Returns a list of directories that this manifest specifies must be cleaned up; i.e. all files in one of these
     * directories that is not also in the manifest should be deleted.
     */
    public List<String> getDirectoriesToCleanUp() {
        return dirsToCleanUp_;
    }
}
