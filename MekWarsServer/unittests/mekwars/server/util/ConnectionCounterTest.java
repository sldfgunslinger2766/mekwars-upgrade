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
package mekwars.server.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Tests the limits for connections. */
class ConnectionCounterTest {
    private final ConnectionCounter counter = new ConnectionCounter(new ConnectionLimits(3, 2, 1, 1, 1, 1));

    private static InetAddress address(String address) throws UnknownHostException {
        return InetAddress.getByName(address);
    }

    @Test
    void anAddressCannotUseUpAllConnections() throws UnknownHostException {
        assertTrue(counter.tryAdd(address("192.0.2.1")));
        assertTrue(counter.tryAdd(address("192.0.2.1")));
        assertFalse(counter.tryAdd(address("192.0.2.1")));
        assertTrue(counter.tryAdd(address("192.0.2.2")));
        // the limit for all
        assertFalse(counter.tryAdd(address("192.0.2.3")));

        counter.remove(address("192.0.2.1"));
        assertTrue(counter.tryAdd(address("192.0.2.1")));
        // hosts of bots on the computer of the server
        assertTrue(counter.tryAdd(address("127.0.0.1")));
    }

    @Test
    void allIpv6AddressesOfACustomerCountTogether() throws UnknownHostException {
        assertTrue(counter.tryAdd(address("2001:db8::1")));
        assertTrue(counter.tryAdd(address("2001:db8::ffff:2")));
        assertFalse(counter.tryAdd(address("2001:db8::3")));
        assertTrue(counter.tryAdd(address("2001:db8:0:1::1")));
    }

    @Test
    void missingAndInvalidSettingsHaveDefaults() {
        ConnectionLimits limits = ConnectionLimits.of(
              Map.of("MAX_CONNECTIONS", "7", "SIGN_ON_TIMEOUT", "0", "MAX_LINE_LENGTH", "x")::get);

        assertEquals(new ConnectionLimits(7, 20, 30, 4_000_000, 5, 60), limits);
    }
}
