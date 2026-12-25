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
import java.util.Arrays;
import java.util.regex.Pattern;

import jakarta.annotation.Nullable;
import megamek.common.Configuration;
import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;

/**
 * Translates between the files of units, for example {@code Atlas AS7-D.mtf}, and the names of units, for example
 * {@code Atlas AS7-D}. MekWars stores files, and the build tables in the syntax of MegaMek have names.
 */
public final class UnitFileNames {
    private static final Pattern EXTENSION =
          Pattern.compile("\\.(?:mtf|blk|mep|hmp|hmv|xml|mul)$", Pattern.CASE_INSENSITIVE);

    private UnitFileNames() {}

    /**
     * @param text a unit file or the name of a unit
     *
     * @return {@code true} if it ends with the extension of a unit file
     */
    public static boolean isFileName(String text) {
        return EXTENSION.matcher(text).find();
    }

    /**
     * Shortens a unit file for display.
     *
     * @param text a unit file or the name of a unit
     *
     * @return the text without the extension of a unit file
     */
    public static String removeExtension(String text) {
        return EXTENSION.matcher(text).replaceFirst("");
    }

    /**
     * Finds the file of a unit. Waits until MegaMek has read its units.
     *
     * @param name the name of a unit, or a unit file, which is returned as it is
     *
     * @return the file without its folder, or the name if there is no such unit
     */
    public static String toFileName(String name) {
        if (isFileName(name)) {
            return name;
        }
        MekSummary summary = find(name);
        return (summary == null) ? name : toFileName(summary);
    }

    /**
     * Finds the name of a unit. Waits until MegaMek has read its units.
     *
     * @param fileName the file of a unit without its folder
     *
     * @return the name, or the file if there is no such unit or if the name leads to another file
     */
    public static String toUnitName(String fileName) {
        MekSummary summary = find(fileName);
        if (summary == null) {
            return fileName;
        }
        String name = summary.getName();
        // which of several units with one name MegaMek finds depends on the order in which it reads them
        long sameNames = Arrays.stream(MekSummaryCache.getInstance().getAllMeks())
                               .filter(unit -> !unit.isBattlefieldSupportAsset() && name.equals(unit.getName()))
                               .count();
        boolean isUsable = (sameNames == 1) && !isFileName(name) && name.equals(name.strip());
        return (isUsable && fileName.equals(toFileName(name))) ? name : fileName;
    }

    private static @Nullable MekSummary find(String name) {
        // servers can still have only the old archives in data/mechfiles
        return Configuration.unitsDir().exists() ? MekSummaryCache.getInstance().getMek(name) : null;
    }

    /**
     * @param summary a unit of MegaMek
     *
     * @return the file of the unit without its folder
     */
    public static String toFileName(MekSummary summary) {
        // the entry is the path of a unit in an archive
        String path = (summary.getEntryName() == null) ? summary.getSourceFile().getName() : summary.getEntryName();
        return new File(path.replace('\\', '/')).getName();
    }
}
