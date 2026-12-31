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

import java.util.function.UnaryOperator;

import megamek.codeUtilities.MathUtility;

/**
 * How much a client may demand from the server before the server hangs up. The settings are in
 * {@code serverconfig.txt}; missing ones and those below 1 have their default.
 *
 * @param connections           all connections to one port at the same time
 * @param connectionsPerAddress those from one address; the computer of the server itself has no limit
 * @param signOnSeconds         the time to sign on, or to send the first request to the data port
 * @param lineLength            the characters in one message
 * @param wrongPasswords        the wrong passwords for one player from one address before a pause
 * @param pauseSeconds          the first pause; every further wrong password doubles it
 */
public record ConnectionLimits(int connections, int connectionsPerAddress, int signOnSeconds, int lineLength,
      int wrongPasswords, int pauseSeconds) {
    /** The characters in a message of somebody who has not signed on yet */
    public static final int LINE_LENGTH_BEFORE_SIGN_ON = 4_096;

    /**
     * @param settings returns a setting by its name
     *
     * @return the limits
     */
    public static ConnectionLimits of(UnaryOperator<String> settings) {
        return new ConnectionLimits(read(settings, "MAX_CONNECTIONS", 500),
              read(settings, "MAX_CONNECTIONS_PER_ADDRESS", 20),
              read(settings, "SIGN_ON_TIMEOUT", 30),
              read(settings, "MAX_LINE_LENGTH", 4_000_000),
              read(settings, "WRONG_PASSWORD_LIMIT", 5),
              read(settings, "WRONG_PASSWORD_PAUSE", 60));
    }

    private static int read(UnaryOperator<String> settings, String name, int defaultValue) {
        String text = settings.apply(name);
        int value = (text == null) ? defaultValue : MathUtility.parseInt(text.trim(), defaultValue);
        return (value < 1) ? defaultValue : value;
    }
}
