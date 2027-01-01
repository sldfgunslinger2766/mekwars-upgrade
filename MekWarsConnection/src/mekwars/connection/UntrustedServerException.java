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

/**
 * A server has a certificate that nobody has confirmed yet, or another one than before. Nothing was sent to it.
 */
public final class UntrustedServerException extends IOException {
    private static final long serialVersionUID = 1L;

    private final String host;
    private final int port;
    private final String fingerprint;
    private final boolean isChanged;

    /**
     * @param host        the address of the server
     * @param port        its port
     * @param fingerprint the fingerprint of its certificate
     * @param isChanged   {@code true} if the server had another certificate before
     */
    UntrustedServerException(String host, int port, String fingerprint, boolean isChanged) {
        super((isChanged ? "The certificate has changed: " : "Unknown certificate: ") + host + ":" + port
                    + ", fingerprint " + Fingerprint.format(fingerprint));
        this.host = host;
        this.port = port;
        this.fingerprint = fingerprint;
        this.isChanged = isChanged;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    /**
     * @return the fingerprint in the form that people compare
     */
    public String getFingerprint() {
        return Fingerprint.format(fingerprint);
    }

    /**
     * @return the fingerprint in two lines, for windows that cut off long ones
     */
    public String getFingerprintLines() {
        int half = fingerprint.length() / 2;
        return Fingerprint.format(fingerprint.substring(0, half)) + "\n"
                     + Fingerprint.format(fingerprint.substring(half));
    }

    /**
     * @return {@code true} if the server had another certificate before, which can mean that somebody else answers
     */
    public boolean isChanged() {
        return isChanged;
    }
}
