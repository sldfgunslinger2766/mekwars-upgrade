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
package mekwars.server.MWChatServer.auth;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;

import mekwars.server.util.ConnectionLimits;

/**
 * Makes guessing passwords slow. After some wrong ones, the server does not check any others for a while.
 * <p>
 * This counts for one player from one address, so that nobody can lock out a player from elsewhere, and with a higher
 * limit for all players together from one address.
 */
public final class SignOnThrottle {
    private static final int ADDRESS_FACTOR = 4;
    private static final int MAXIMUM_DOUBLINGS = 4;
    private static final long FORGET_MILLIS = 60 * 60 * 1000L;
    private static final int MAXIMUM_RECORDS = 10_000;

    private static final class Failures {
        private int count;
        private long last;
        private long blockedUntil;
    }

    private final int limit;
    private final long pauseMillis;
    private final LongSupplier clock;
    private final Map<String, Failures> records = new HashMap<>();

    /**
     * @param limits the limits to use
     */
    public SignOnThrottle(ConnectionLimits limits) {
        this(limits, System::currentTimeMillis);
    }

    SignOnThrottle(ConnectionLimits limits, LongSupplier clock) {
        limit = limits.wrongPasswords();
        pauseMillis = limits.pauseSeconds() * 1000L;
        this.clock = clock;
    }

    /**
     * @param address where somebody wants to sign on from
     * @param userId  the name
     *
     * @return the seconds to wait until a password is checked again, or 0
     */
    public synchronized long getSecondsToWait(String address, String userId) {
        long blockedUntil = Math.max(getBlockedUntil(address), getBlockedUntil(getKey(address, userId)));
        long millis = blockedUntil - clock.getAsLong();
        return (millis <= 0) ? 0 : (millis + 999) / 1000;
    }

    private long getBlockedUntil(String key) {
        Failures failures = records.get(key);
        return (failures == null) ? 0 : failures.blockedUntil;
    }

    /**
     * Counts a wrong password.
     *
     * @param address where it came from
     * @param userId  the name
     */
    public synchronized void addFailure(String address, String userId) {
        long now = clock.getAsLong();
        records.values().removeIf(failures -> now - failures.last > FORGET_MILLIS);
        if (records.size() >= MAXIMUM_RECORDS) {
            // An attack from thousands of addresses must not fill the memory
            records.values().removeIf(failures -> failures.blockedUntil <= now);
        }
        addFailure(address, limit * ADDRESS_FACTOR, now);
        addFailure(getKey(address, userId), limit, now);
    }

    private void addFailure(String key, int limitOfKey, long now) {
        Failures failures = records.computeIfAbsent(key, name -> new Failures());
        failures.count++;
        failures.last = now;
        if (failures.count >= limitOfKey) {
            int doublings = Math.min(failures.count - limitOfKey, MAXIMUM_DOUBLINGS);
            failures.blockedUntil = now + (pauseMillis << doublings);
        }
    }

    /**
     * Forgets the wrong passwords for a player after the right one. Those of the address stay, because somebody could
     * otherwise sign on with an own account between guesses.
     *
     * @param address where it came from
     * @param userId  the name
     */
    public synchronized void addSuccess(String address, String userId) {
        records.remove(getKey(address, userId));
    }

    private static String getKey(String address, String userId) {
        return address + " " + userId.toLowerCase(Locale.ROOT);
    }
}
