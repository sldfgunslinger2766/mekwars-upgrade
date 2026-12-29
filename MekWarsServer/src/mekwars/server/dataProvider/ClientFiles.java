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

package mekwars.server.dataProvider;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * The files that all clients of this server must have, in the folder {@code client-files}. It has the same structure as
 * the folder of a client, but needs only the files that matter.
 * <p>
 * Their version is made from the version of the server and the content of all files, so it changes by itself when the
 * operator adds, replaces or removes a file. The server does not have to be started again for that.
 */
public class ClientFiles {
    private static final long SCAN_INTERVAL_MILLIS = 10_000;
    private static final int BUFFER_SIZE = 1 << 16;
    private static final int VERSION_BYTES = 4;
    /** Folders and files that belong to a player, or that the updater does not replace. */
    private static final Set<String> UNLISTED_FOLDERS =
          Set.of("logs", "servers", "campaign", "mmconf", "savegames", "runtime", "update-tmp");
    private static final Set<String> UNLISTED_FILES =
          Set.of("Thumbs.db", "mwconfig.txt", "mwconfig.txt.bak", "known-servers.txt", "files.txt", "Manifest.txt", "units.cache");

    /**
     * The files at one time.
     *
     * @param version  the version of the files together
     * @param manifest the list of the files, as the updater reads it: local path*server path*SHA-256*size
     * @param files    the files by their path in the manifest
     */
    public record Snapshot(String version, String manifest, Map<String, Path> files) {}

    private record Checksum(long size, long lastModified, String sha256) {}

    private final Path folder;
    private final String serverVersion;
    private Map<Path, Checksum> checksums = new HashMap<>();
    private Snapshot snapshot;
    private long lastScan;

    /**
     * @param folder        the folder with the files; does not have to exist
     * @param serverVersion the version of the server program
     */
    public ClientFiles(Path folder, String serverVersion) {
        this.folder = folder;
        this.serverVersion = serverVersion;
    }

    /**
     * Returns the current files. Looks for changes if the last time is a while ago, and then only reads the files that
     * are new or changed.
     *
     * @return the files with their version
     *
     * @throws IOException if a file cannot be read
     */
    public synchronized Snapshot getSnapshot() throws IOException {
        long now = System.currentTimeMillis();
        if ((snapshot == null) || (now - lastScan >= SCAN_INTERVAL_MILLIS)) {
            snapshot = scan();
            lastScan = now;
        }
        return snapshot;
    }

    private Snapshot scan() throws IOException {
        Map<Path, Checksum> newChecksums = new HashMap<>();
        Map<String, Path> files = new TreeMap<>();
        StringBuilder manifest = new StringBuilder();
        for (Path file : findFiles()) {
            files.put(folder.relativize(file).toString().replace('\\', '/'), file);
        }
        for (Map.Entry<String, Path> entry : files.entrySet()) {
            Checksum checksum = getChecksum(entry.getValue());
            newChecksums.put(entry.getValue(), checksum);
            manifest.append(entry.getKey()).append('*').append(entry.getKey()).append('*')
                  .append(checksum.sha256()).append('*').append(checksum.size()).append('\n');
        }
        checksums = newChecksums;

        // only a name for people; the updater compares every file
        MessageDigest digest = createDigest();
        digest.update(manifest.toString().getBytes(StandardCharsets.UTF_8));
        String version = serverVersion + "-" + HexFormat.of().formatHex(digest.digest(), 0, VERSION_BYTES);
        return new Snapshot(version, manifest.toString(), files);
    }

    private List<Path> findFiles() throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> tree = Files.walk(folder)) {
            return tree.filter(Files::isRegularFile).filter(file -> isListed(folder.relativize(file))).toList();
        } catch (UncheckedIOException ex) {
            throw ex.getCause();
        }
    }

    private static boolean isListed(Path file) {
        for (Path part : file) {
            if (UNLISTED_FOLDERS.contains(part.toString())) {
                return false;
            }
        }
        // the manifest separates its fields with this character
        boolean isValidName = !file.toString().contains("*");
        return isValidName && !UNLISTED_FILES.contains(file.getFileName().toString());
    }

    private Checksum getChecksum(Path file) throws IOException {
        BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
        long lastModified = attributes.lastModifiedTime().toMillis();
        Checksum known = checksums.get(file);
        if ((known != null) && (known.size() == attributes.size()) && (known.lastModified() == lastModified)) {
            return known;
        }
        MessageDigest digest = createDigest();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int length;
            while ((length = in.read(buffer)) != -1) {
                digest.update(buffer, 0, length);
            }
        }
        return new Checksum(attributes.size(), lastModified, HexFormat.of().formatHex(digest.digest()));
    }

    private static MessageDigest createDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Every Java has SHA-256", ex);
        }
    }
}
