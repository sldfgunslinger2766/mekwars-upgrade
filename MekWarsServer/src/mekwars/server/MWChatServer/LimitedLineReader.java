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
package mekwars.server.MWChatServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;

/**
 * Reads lines like its base class, but fails if one is too long. Otherwise, a single client could fill the memory of the
 * server with a line that never ends.
 */
public final class LimitedLineReader extends BufferedReader {
    private volatile int maximumLength;
    private boolean isAfterCarriageReturn = false;

    /**
     * @param reader        where the lines come from
     * @param maximumLength the characters that a line may have
     */
    public LimitedLineReader(Reader reader, int maximumLength) {
        super(reader);
        this.maximumLength = maximumLength;
    }

    /**
     * @param maximumLength the characters that a line may have from now on
     */
    public void setMaximumLength(int maximumLength) {
        this.maximumLength = maximumLength;
    }

    /**
     * @throws IOException if reading fails, or if the line is too long
     */
    @Override
    public String readLine() throws IOException {
        StringBuilder line = new StringBuilder();
        int character;
        while ((character = read()) != -1) {
            boolean isSecondHalf = isAfterCarriageReturn && (character == '\n');
            isAfterCarriageReturn = (character == '\r');
            if (isSecondHalf) {
                continue;
            }
            if ((character == '\n') || isAfterCarriageReturn) {
                return line.toString();
            }
            if (line.length() >= maximumLength) {
                throw new IOException("A line is longer than " + maximumLength + " characters");
            }
            line.append((char) character);
        }
        return line.isEmpty() ? null : line.toString();
    }
}
