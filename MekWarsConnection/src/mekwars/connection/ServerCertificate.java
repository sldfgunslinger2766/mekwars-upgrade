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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;

/**
 * The certificate and the secret key of a server, from a file in the format PKCS #12. With them it opens ports that only
 * accept encrypted connections.
 */
public final class ServerCertificate {
    private static final String PASSWORD_VARIABLE = "MEKWARS_CERTIFICATE_PASSWORD";
    private static final int CREATION_TIMEOUT_SECONDS = 60;

    private final SSLContext context;
    private final String fingerprint;

    private ServerCertificate(SSLContext context, String fingerprint) {
        this.context = context;
        this.fingerprint = fingerprint;
    }

    /**
     * Reads a certificate.
     *
     * @param file     the file with the certificate and its key
     * @param password the password of the file
     *
     * @return the certificate
     *
     * @throws IOException if the file cannot be read, the password is wrong or there is no key in it
     */
    public static ServerCertificate load(Path file, String password) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            KeyStore store = KeyStore.getInstance("PKCS12");
            store.load(in, password.toCharArray());
            String alias = null;
            for (String name : Collections.list(store.aliases())) {
                alias = store.isKeyEntry(name) ? name : alias;
            }
            if (alias == null) {
                throw new IOException("There is no secret key in " + file);
            }
            KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            factory.init(store, password.toCharArray());
            SSLContext context = SSLContext.getInstance(SecureConnector.PROTOCOL);
            context.init(factory.getKeyManagers(), null, null);
            return new ServerCertificate(context, Fingerprint.of(store.getCertificate(alias)));
        } catch (GeneralSecurityException ex) {
            throw new IOException("The certificate in " + file + " cannot be used", ex);
        }
    }

    /**
     * Makes a new certificate with the program {@code keytool} of Java.
     *
     * @param file     the file to write; must not exist
     * @param password the password of the file, at least six characters
     *
     * @throws IOException if it cannot be made
     */
    public static void create(Path file, String password) throws IOException {
        create(file, password, List.of());
    }

    static void create(Path file, String password, List<String> options) throws IOException {
        if (Files.exists(file)) {
            throw new IOException(file + " exists already");
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path newFile = file.resolveSibling(file.getFileName() + ".new");
        Files.deleteIfExists(newFile);
        List<String> command = new ArrayList<>(List.of(
              Path.of(System.getProperty("java.home"), "bin", "keytool").toString(), "-genkeypair",
              "-alias", "mekwars", "-dname", "CN=MekWars", "-keyalg", "EC", "-groupname", "secp256r1",
              "-sigalg", "SHA256withECDSA", "-validity", "36500", "-storetype", "PKCS12",
              "-storepass:env", PASSWORD_VARIABLE, "-keystore", newFile.toString()));
        command.addAll(options);
        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        // other users can see the arguments of a program, but not its environment
        builder.environment().put(PASSWORD_VARIABLE, password);
        File log = File.createTempFile("mekwars-certificate", ".log");
        try {
            Process process = builder.redirectOutput(log).start();
            if (!process.waitFor(CREATION_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("Making the certificate took too long");
            }
            if (process.exitValue() != 0) {
                throw new IOException("Unable to make a certificate: "
                                            + Files.readString(log.toPath(), StandardCharsets.UTF_8));
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while making a certificate", ex);
        } finally {
            Files.deleteIfExists(log.toPath());
        }
        if (newFile.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(newFile, PosixFilePermissions.fromString("rw-------"));
        }
        Files.move(newFile, file);
    }

    /**
     * @return the fingerprint by which clients recognize this server, in the form that people compare
     */
    public String getFingerprint() {
        return Fingerprint.format(fingerprint);
    }

    /**
     * Opens a port.
     *
     * @param port    the port, or 0 for any free one
     * @param address the address to listen on, or {@code null} for all
     *
     * @return the port; the connections that it accepts agree on their encryption when they are first read or written
     *
     * @throws IOException if the port is in use
     */
    public ServerSocket createServerSocket(int port, InetAddress address) throws IOException {
        SSLServerSocket socket = (SSLServerSocket) context.getServerSocketFactory().createServerSocket(port, 0, address);
        socket.setEnabledProtocols(new String[] { SecureConnector.PROTOCOL });
        return socket;
    }
}
