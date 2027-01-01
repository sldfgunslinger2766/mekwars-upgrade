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
package mekwars.server.campaign.saves;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import jakarta.annotation.Nullable;

/**
 * The new content of one file of the campaign. Two threads can save the same thing at the same time, so it also knows
 * which content is the newer one.
 *
 * @param file    the file
 * @param content the complete new content, or {@code null} to delete the file
 * @param order   a higher number means a newer content
 */
record FileChange(Path file, @Nullable byte[] content, long order) {
    /** What {@link java.io.PrintStream} and {@link java.io.FileReader} use, with which older versions saved and read */
    static final Charset CHARSET = Charset.defaultCharset();

    private static final AtomicLong LAST_ORDER = new AtomicLong();

    /**
     * Makes the content of something that the campaign saves.
     *
     * @param saved the object. It is locked, so that a newer content always gets a higher number.
     * @param file  its file
     * @param text  makes the text. It must not take locks that other threads hold while they save.
     */
    static FileChange of(Object saved, Path file, Supplier<String> text) {
        synchronized (saved) {
            long order = LAST_ORDER.incrementAndGet();
            return new FileChange(file, text.get().getBytes(CHARSET), order);
        }
    }

    static FileChange write(Path file, String text) {
        return new FileChange(file, text.getBytes(CHARSET), LAST_ORDER.incrementAndGet());
    }

    static FileChange delete(Path file) {
        return new FileChange(file, null, LAST_ORDER.incrementAndGet());
    }
}
