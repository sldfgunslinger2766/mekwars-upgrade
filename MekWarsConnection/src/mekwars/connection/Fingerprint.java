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

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * The SHA-256 fingerprint of a certificate, by which people and programs recognize a server.
 */
public final class Fingerprint {
    private static final int LENGTH = 64;

    private Fingerprint() {
    }

    /**
     * @param certificate the certificate of a server
     *
     * @return its fingerprint, without separators
     */
    static String of(Certificate certificate) throws CertificateEncodingException {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded());
            return HexFormat.of().withUpperCase().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Every Java has SHA-256", ex);
        }
    }

    /**
     * Reads a fingerprint that somebody has written, with or without separators.
     *
     * @param text the text
     *
     * @return the fingerprint without separators
     *
     * @throws IllegalArgumentException if it is not a SHA-256 fingerprint
     */
    public static String parse(String text) {
        String fingerprint = text.replaceAll("[\\s:-]", "").toUpperCase(Locale.ROOT);
        if ((fingerprint.length() != LENGTH) || !fingerprint.matches("[0-9A-F]+")) {
            throw new IllegalArgumentException("Not a SHA-256 fingerprint: " + text);
        }
        return fingerprint;
    }

    /**
     * @param fingerprint a fingerprint without separators
     *
     * @return the same with a colon after every two characters
     */
    static String format(String fingerprint) {
        return fingerprint.replaceAll("(..)(?=.)", "$1:");
    }
}
