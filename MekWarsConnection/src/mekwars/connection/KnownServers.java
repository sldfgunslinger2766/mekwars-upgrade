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
package mekwars.connection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * The servers whose certificates were confirmed, in a text file with lines like {@code example.com=AB:CD:...}. The
 * client and its updater use the same file.
 * <p>
 * An address has one certificate for all its ports. Otherwise somebody who pretends to be a known server could count as a
 * new one, on a port that was not in use before.
 */
public final class KnownServers {
    /** Where the programs keep the file, in their folder */
    public static final Path DEFAULT_FILE = Path.of("data", "known-servers.txt");
    /** The setting with which an operator gives players the fingerprint of the server beforehand */
    public static final String CERTIFICATE_SETTING = "SERVERCERTIFICATE";

    private final Path file;
    private final String onlyFingerprint;

    /**
     * @param file the file, which does not have to exist
     */
    public KnownServers(Path file) {
        this(file, null);
    }

    private KnownServers(Path file, String onlyFingerprint) {
        this.file = file;
        this.onlyFingerprint = onlyFingerprint;
    }

    /**
     * @param fingerprint the fingerprint of a certificate
     *
     * @return a list that accepts this certificate, under every address, and no other
     */
    public static KnownServers only(String fingerprint) {
        return new KnownServers(null, Fingerprint.parse(fingerprint));
    }

    /**
     * @return {@code true} if only one fixed certificate counts, so that nobody has to be asked about others
     */
    boolean isFixed() {
        return onlyFingerprint != null;
    }

    /**
     * @param host the address of a server
     *
     * @return the fingerprint of its certificate, or {@code null} if it is not known
     *
     * @throws IOException if the file cannot be read
     */
    synchronized String getFingerprint(String host) throws IOException {
        return isFixed() ? onlyFingerprint : read().get(getKey(host));
    }

    /**
     * Remembers the certificate of a server, instead of an older one.
     *
     * @param host        the address of the server
     * @param fingerprint the fingerprint of the certificate
     *
     * @throws IOException if the file cannot be written
     */
    public synchronized void add(String host, String fingerprint) throws IOException {
        if (isFixed()) {
            throw new IllegalStateException("The certificate is fixed");
        }
        Map<String, String> servers = read();
        String plainFingerprint = Fingerprint.parse(fingerprint);
        if (plainFingerprint.equals(servers.put(getKey(host), plainFingerprint))) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add("# Certificates of the servers that this program trusts. Delete a line to be asked again.");
        servers.forEach((server, known) -> lines.add(server + "=" + Fingerprint.format(known)));
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path newFile = file.resolveSibling(file.getFileName() + ".new");
        Files.write(newFile, lines, StandardCharsets.UTF_8);
        Files.move(newFile, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Remembers the certificate that an operator has given to the players in the settings.
     *
     * @param settings the settings of a client; underscores in the names do not matter
     *
     * @return {@code true} if the settings had a certificate
     *
     * @throws IOException              if the file cannot be written
     * @throws IllegalArgumentException if the certificate is not valid
     */
    public boolean importFrom(Properties settings) throws IOException {
        String fingerprint = getSetting(settings, CERTIFICATE_SETTING);
        String host = getSetting(settings, "SERVERIP");
        if (fingerprint.isEmpty() || host.isEmpty()) {
            return false;
        }
        add(host, fingerprint);
        return true;
    }

    private static String getSetting(Properties settings, String name) {
        for (String key : settings.stringPropertyNames()) {
            if (key.replace("_", "").equalsIgnoreCase(name)) {
                return settings.getProperty(key).trim();
            }
        }
        return "";
    }

    private Map<String, String> read() throws IOException {
        Map<String, String> servers = new TreeMap<>();
        if (!Files.exists(file)) {
            return servers;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            int separator = line.lastIndexOf('=');
            if (line.startsWith("#") || (separator < 0)) {
                continue;
            }
            try {
                servers.put(line.substring(0, separator).trim(), Fingerprint.parse(line.substring(separator + 1)));
            } catch (IllegalArgumentException ex) {
                // A damaged line must not count as "never seen before", because then a wrong server could take its place
                throw new IOException("Correct or delete this line in " + file + ": " + line, ex);
            }
        }
        return servers;
    }

    private static String getKey(String host) {
        return host.trim().toLowerCase(Locale.ROOT);
    }
}
