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

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Keeps an error that repeats from using up the monthly quota of a Sentry account. Two errors are the same if they have
 * the same type and come from the same line of code.
 */
class ErrorReportLimit {
    static final int SAME_ERROR_PER_HOUR = 3;
    static final int ERRORS_PER_DAY = 50;

    private static final long HOUR = 60 * 60 * 1000L;
    private static final long DAY = 24 * HOUR;

    private final LongSupplier clock;
    private final Map<String, Integer> reportsOfThisHour = new HashMap<>();
    private long hourStart;
    private long dayStart;
    private int reportsOfThisDay;

    /**
     * @param clock returns the current time in milliseconds
     */
    ErrorReportLimit(LongSupplier clock) {
        this.clock = clock;
        this.hourStart = clock.getAsLong();
        this.dayStart = hourStart;
    }

    /**
     * Counts an error.
     *
     * @return {@code true} if it may be reported
     */
    synchronized boolean allows(Throwable error) {
        long now = clock.getAsLong();
        if ((now - hourStart) >= HOUR) {
            hourStart = now;
            reportsOfThisHour.clear();
        }
        if ((now - dayStart) >= DAY) {
            dayStart = now;
            reportsOfThisDay = 0;
        }

        if (reportsOfThisDay >= ERRORS_PER_DAY) {
            return false;
        }
        if (reportsOfThisHour.merge(getKey(error), 1, Integer::sum) > SAME_ERROR_PER_HOUR) {
            return false;
        }
        reportsOfThisDay++;
        return true;
    }

    private static String getKey(Throwable error) {
        if (error == null) {
            return "";
        }
        StackTraceElement[] trace = error.getStackTrace();
        return error.getClass().getName() + ((trace.length > 0) ? trace[0] : "");
    }
}
