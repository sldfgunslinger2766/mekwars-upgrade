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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.common.util;

import java.io.IOException;
import java.io.Writer;

import jakarta.annotation.Nonnull;

/**
 * Splits a stream into two: a {@link Writer} decorator that forwards every {@code write}/{@code flush}/{@code close}
 * call to two underlying writers, so output written to this "tee" is duplicated to both destinations (e.g. writing
 * simultaneously to a log file and to the console). Named after the Unix {@code tee} command.
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */
public final class TeePrinter extends Writer {
    /** The two underlying writers that every write on this instance is forwarded to, in order. */
    Writer tee, too;

    /**
     * @param tee the first destination writer
     * @param too the second destination writer
     */
    public TeePrinter(Writer tee, Writer too) {
        this.tee = tee;
        this.too = too;
    }

    /**
     * Writes the given character range to both underlying writers, {@code tee} first then {@code too}. Note: if
     * writing to {@code tee} throws, {@code too} is never written to for this call.
     *
     * @see java.io.Writer#write(char[], int, int)
     */
    @Override
    public void write(@Nonnull char[] charBuff, int off, int len) throws IOException {
        tee.write(charBuff, off, len);
        too.write(charBuff, off, len);
    }

    /**
     * Flushes both underlying writers, {@code tee} first then {@code too}. Note: if flushing {@code tee} throws,
     * {@code too} is never flushed for this call.
     *
     * @see java.io.Writer#flush()
     */
    @Override
    public void flush() throws IOException {
        tee.flush();
        too.flush();
    }

    /**
     * Closes both underlying writers, {@code tee} first then {@code too}. Note: if closing {@code tee} throws,
     * {@code too} is never closed for this call.
     *
     * @see java.io.Writer#close()
     */
    @Override
    public void close() throws IOException {
        tee.close();
        too.close();
    }
}
