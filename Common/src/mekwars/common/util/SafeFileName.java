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

import java.io.File;

/**
 * Makes names that come from another computer safe to use as the name of a file. Without this, a name such as
 * {@code ../../data/x} would reach files outside the intended folder.
 */
public final class SafeFileName {
    /** Characters that separate folders, or that Windows does not allow in names */
    private static final String UNSAFE_CHARACTERS = "[/\\\\:*?\"<>|\\p{Cntrl}]";

    private SafeFileName() {}

    /**
     * Turns a name into one that stays in the folder it is used in. Usual names, also those with single dots and spaces,
     * are not changed. Use it for reading as well as for writing a file, so that both find the same one.
     *
     * @param name the name of a server or faction, for example, or a whole file name; not a path
     *
     * @return the name with {@code _} instead of the characters that are not safe; never empty
     */
    public static String of(String name) {
        String fileName = new File(name.replaceAll(UNSAFE_CHARACTERS, "_")).getName();
        if (fileName.contains("..")) {
            return fileName.replaceAll("[./\\\\]", "_");
        }
        return (fileName.isBlank() || fileName.equals(".")) ? "_" : fileName;
    }
}
