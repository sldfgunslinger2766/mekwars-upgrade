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
package mekwars.common.campaign.clientutils.protocol;

import java.io.IOException;
import java.net.Socket;
import java.util.Properties;

import megamek.logging.MMLogger;
import mekwars.connection.KnownServers;
import mekwars.connection.SecureConnector;
import mekwars.connection.TrustQuestion;

/**
 * Opens all connections of a client or dedicated host to its campaign server. They are encrypted, and the server must
 * have a certificate that this program trusts; see {@link SecureConnector}.
 */
public final class ServerConnections {
    private static final MMLogger LOGGER = MMLogger.create(ServerConnections.class);
    private static final int CONNECT_TIMEOUT = 20_000;

    /** Until a program decides otherwise, only servers that are already known are trusted. */
    private static volatile SecureConnector connector = createConnector(server -> false);

    private ServerConnections() {
    }

    private static SecureConnector createConnector(TrustQuestion question) {
        return new SecureConnector(new KnownServers(KnownServers.DEFAULT_FILE), question);
    }

    /**
     * Lets the player decide about servers that are new or have another certificate than before.
     *
     * @param question asks the player
     */
    public static void ask(TrustQuestion question) {
        connector = createConnector(question);
    }

    /**
     * For programs without a user: trusts a server when it is new, but never when its certificate has changed.
     */
    public static void acceptNewServers() {
        connector = createConnector(server -> {
            if (server.isChanged()) {
                LOGGER.error("{} has another certificate than before: {}. If the operator has replaced it, delete the "
                                   + "line of the server in {} and start again. Otherwise somebody else is pretending "
                                   + "to be this server.", server.getHost(), server.getFingerprint(),
                      KnownServers.DEFAULT_FILE);
                return false;
            }
            LOGGER.warn("Connecting to {} for the first time. Compare its fingerprint with the one in the log of the "
                              + "server: {}", server.getHost(), server.getFingerprint());
            return true;
        });
    }

    /**
     * Trusts one certificate and no other.
     *
     * @param fingerprint its fingerprint
     */
    public static void trustOnly(String fingerprint) {
        connector = new SecureConnector(KnownServers.only(fingerprint), server -> false);
    }

    /**
     * Moves the certificate that an operator has given to the players in {@code serverdata.dat} from the settings to
     * the list of known servers.
     *
     * @param settings the settings with the address of the server
     *
     * @return {@code true} if the settings had a certificate, so that they have to be saved without it
     */
    public static boolean importCertificate(Properties settings) {
        try {
            if (!new KnownServers(KnownServers.DEFAULT_FILE).importFrom(settings)) {
                return false;
            }
        } catch (IOException | IllegalArgumentException ex) {
            LOGGER.error(ex, "Unable to use the setting {}", KnownServers.CERTIFICATE_SETTING);
            return false;
        }
        settings.keySet().removeIf(key -> key.toString().replace("_", "")
                                                .equalsIgnoreCase(KnownServers.CERTIFICATE_SETTING));
        return true;
    }

    /**
     * Connects to the campaign server.
     *
     * @param host its address
     * @param port one of its ports
     *
     * @return the encrypted connection
     *
     * @throws IOException if the server does not answer or is not trusted
     */
    public static Socket open(String host, int port) throws IOException {
        return connector.connect(host, port, CONNECT_TIMEOUT);
    }
}
