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

import java.security.cert.CertificateEncodingException;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;

/**
 * A server that the player trusts, for programs that use HTTPS. It is recognized by its certificate, because the
 * certificates that servers make themselves do not contain their address.
 */
public final class TrustedServer {
    private final String fingerprint;
    private final SSLSocketFactory socketFactory;

    /**
     * @param fingerprint   the fingerprint of its certificate, without separators
     * @param socketFactory opens connections that only work with this certificate
     */
    TrustedServer(String fingerprint, SSLSocketFactory socketFactory) {
        this.fingerprint = fingerprint;
        this.socketFactory = socketFactory;
    }

    /**
     * Makes sure that a connection only works with this server.
     *
     * @param connection a connection that is not open yet
     */
    public void secure(HttpsURLConnection connection) {
        connection.setSSLSocketFactory(socketFactory);
        // Java asks this if the address is not in the certificate
        connection.setHostnameVerifier((host, session) -> hasCertificate(session));
    }

    /**
     * @param session an encrypted connection
     *
     * @return {@code true} if the other side is this server
     */
    boolean hasCertificate(SSLSession session) {
        try {
            return fingerprint.equals(Fingerprint.of(session.getPeerCertificates()[0]));
        } catch (SSLPeerUnverifiedException | CertificateEncodingException ex) {
            return false;
        }
    }
}
