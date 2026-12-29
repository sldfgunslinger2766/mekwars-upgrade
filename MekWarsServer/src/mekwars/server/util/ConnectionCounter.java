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

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

/**
 * Counts the open connections of a port, so that nobody can use up all of them.
 */
public final class ConnectionCounter {
    /** The part of an IPv6 address that a provider gives to one customer */
    private static final int IPV6_NETWORK_BYTES = 8;

    private final int maximum;
    private final int maximumPerAddress;
    private final Map<String, Integer> counts = new HashMap<>();
    private int total = 0;

    /**
     * @param limits the limits to use
     */
    public ConnectionCounter(ConnectionLimits limits) {
        maximum = limits.connections();
        maximumPerAddress = limits.connectionsPerAddress();
    }

    /**
     * Counts a new connection.
     *
     * @param address where it comes from
     *
     * @return {@code false} if there are too many, so that it must be closed; then it does not count
     */
    public synchronized boolean tryAdd(InetAddress address) {
        String key = getKey(address);
        int count = counts.getOrDefault(key, 0);
        boolean isOverLimit = !address.isLoopbackAddress() && ((total >= maximum) || (count >= maximumPerAddress));
        if (isOverLimit) {
            return false;
        }
        counts.put(key, count + 1);
        total++;
        return true;
    }

    /**
     * Must be called once when a connection that counts has ended.
     *
     * @param address where it came from
     */
    public synchronized void remove(InetAddress address) {
        counts.computeIfPresent(getKey(address), (key, count) -> (count > 1) ? count - 1 : null);
        total--;
    }

    /**
     * @param address an address
     *
     * @return the name under which it counts; all IPv6 addresses of a customer have the same
     */
    static String getKey(InetAddress address) {
        byte[] bytes = address.getAddress();
        return HexFormat.of().formatHex((address instanceof Inet6Address)
                                              ? Arrays.copyOf(bytes, IPV6_NETWORK_BYTES) : bytes);
    }
}
