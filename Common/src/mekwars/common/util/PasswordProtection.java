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
package mekwars.common.util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import megamek.logging.MMLogger;

/**
 * Encrypts the passwords in the settings file of a client or dedicated host with AES-256.
 * <p>
 * The key is in the home folder of the user, not in the folder of the program. So nobody can read a password in a copy
 * or backup of that folder, or in a settings file that a player sends to somebody. A program that runs under the same
 * user can still read it; no program that signs on by itself can prevent that.
 * <p>
 * The system property {@code mekwars.keyFolder} moves the key, for users without a home folder.
 */
public final class PasswordProtection {
    private static final MMLogger LOGGER = MMLogger.create(PasswordProtection.class);
    private static final Path DEFAULT_KEY_FILE = Path.of(System.getProperty("mekwars.keyFolder",
          Path.of(System.getProperty("user.home"), ".mekwars").toString()), "password.key");
    private static final Set<String> PASSWORD_SETTINGS = Set.of("NAMEPASSWORD", "GAMEPASSWORD");
    private static final String PREFIX = "encrypted:";
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int KEY_BYTES = 32;
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Path keyFile;

    /** Uses the key of the current user. */
    public PasswordProtection() {
        this(DEFAULT_KEY_FILE);
    }

    PasswordProtection(Path keyFile) {
        this.keyFile = keyFile;
    }

    /**
     * Decrypts the passwords after the settings were loaded. A password that cannot be decrypted, for example because
     * the folder comes from another computer, is empty afterwards.
     *
     * @param settings the settings, which are changed
     *
     * @return {@code true} if a password was not encrypted, so that the file has to be written again
     */
    public boolean decrypt(Properties settings) {
        boolean hasPlainPassword = false;
        for (String name : settings.stringPropertyNames()) {
            String value = settings.getProperty(name);
            if (!isPassword(name) || value.isEmpty()) {
                continue;
            }
            if (value.startsWith(PREFIX)) {
                settings.setProperty(name, decryptOrForget(value));
            } else {
                hasPlainPassword = true;
            }
        }
        return hasPlainPassword;
    }

    /**
     * Writes settings to a file, with encrypted passwords. If they cannot be encrypted, they are left out.
     *
     * @param settings the settings, which stay as they are
     * @param out      the file
     * @param comment  the first line of the file
     *
     * @throws IOException if the file cannot be written
     */
    public void store(Properties settings, OutputStream out, String comment) throws IOException {
        Properties stored = new Properties();
        for (String name : settings.stringPropertyNames()) {
            String value = settings.getProperty(name);
            stored.setProperty(name, (isPassword(name) && !value.isEmpty()) ? encryptOrForget(value) : value);
        }
        stored.store(out, comment);
    }

    private static boolean isPassword(String name) {
        return PASSWORD_SETTINGS.contains(name.replace("_", "").toUpperCase(Locale.ROOT));
    }

    private String encryptOrForget(String password) {
        try {
            return encrypt(password);
        } catch (IOException | GeneralSecurityException ex) {
            LOGGER.error(ex, "The password is not saved, because it cannot be encrypted with the key in {}", keyFile);
            return "";
        }
    }

    private String decryptOrForget(String text) {
        try {
            return decrypt(text);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            LOGGER.warn("The saved password belongs to another user or computer and must be entered again: {}",
                  ex.toString());
            return "";
        }
    }

    private String encrypt(String password) throws IOException, GeneralSecurityException {
        byte[] nonce = new byte[NONCE_BYTES];
        RANDOM.nextBytes(nonce);
        Cipher cipher = createCipher(Cipher.ENCRYPT_MODE, readOrCreateKey(), nonce);
        byte[] encrypted = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));
        byte[] all = Arrays.copyOf(nonce, NONCE_BYTES + encrypted.length);
        System.arraycopy(encrypted, 0, all, NONCE_BYTES, encrypted.length);
        return PREFIX + Base64.getEncoder().encodeToString(all);
    }

    private String decrypt(String text) throws IOException, GeneralSecurityException {
        byte[] all = Base64.getDecoder().decode(text.substring(PREFIX.length()));
        if (all.length < NONCE_BYTES) {
            throw new IOException("The encrypted password is not complete");
        }
        Cipher cipher = createCipher(Cipher.DECRYPT_MODE, readKey(), Arrays.copyOf(all, NONCE_BYTES));
        return new String(cipher.doFinal(all, NONCE_BYTES, all.length - NONCE_BYTES), StandardCharsets.UTF_8);
    }

    private static Cipher createCipher(int mode, byte[] key, byte[] nonce) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BITS, nonce));
        return cipher;
    }

    private byte[] readKey() throws IOException {
        byte[] key = Files.readAllBytes(keyFile);
        if (key.length != KEY_BYTES) {
            throw new IOException("The key is damaged: " + keyFile);
        }
        return key;
    }

    private byte[] readOrCreateKey() throws IOException {
        if (!Files.exists(keyFile)) {
            Files.createDirectories(keyFile.toAbsolutePath().getParent());
            byte[] key = new byte[KEY_BYTES];
            RANDOM.nextBytes(key);
            // Complete before it has its name, because a second program can start at the same time
            Path newFile = Files.createTempFile(keyFile.toAbsolutePath().getParent(), "password", ".new",
                  ownerOnly(keyFile));
            try {
                Files.write(newFile, key);
                Files.move(newFile, keyFile);
            } catch (FileAlreadyExistsException ex) {
                LOGGER.debug("Another program has just made the key");
            } finally {
                Files.deleteIfExists(newFile);
            }
        }
        return readKey();
    }

    /** On Windows, other users have no access to a home folder anyway. */
    private static FileAttribute<?>[] ownerOnly(Path file) {
        if (!file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            return new FileAttribute<?>[0];
        }
        return new FileAttribute<?>[] {
              PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")) };
    }
}
