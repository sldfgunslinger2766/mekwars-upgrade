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

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.StringTokenizer;

import jakarta.annotation.Nullable;
import megamek.common.equipment.AmmoType;
import megamek.common.equipment.AmmoType.Munitions;
import megamek.common.equipment.Mounted;
import megamek.logging.MMLogger;

/**
 * Helpers for the munition names used in ammo bans, both in saved files and in messages between client and server.
 */
public final class MunitionUtils {
    private static final MMLogger LOGGER = MMLogger.create(MunitionUtils.class);

    private MunitionUtils() {}

    /**
     * Finds a munition by the name used in ammo bans.
     *
     * @param name the {@link Munitions#name()} to look up
     *
     * @return the munition, or {@code null} if MegaMek does not know the name
     */
    public static @Nullable Munitions fromName(String name) {
        try {
            return Munitions.valueOf(name);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * Reads the remaining tokens as munition names. Names that MegaMek does not know, such as the numeric IDs used by
     * older versions, are skipped so that they do not discard the rest of the list.
     *
     * @param tokenizer the source of the names, positioned after the server or faction name
     *
     * @return the recognized munitions
     */
    public static EnumSet<Munitions> parseMunitions(StringTokenizer tokenizer) {
        EnumSet<Munitions> munitions = EnumSet.noneOf(Munitions.class);
        List<String> unknownNames = new ArrayList<>();
        while (tokenizer.hasMoreTokens()) {
            String name = tokenizer.nextToken();
            Munitions munition = fromName(name);
            if (munition == null) {
                unknownNames.add(name);
            } else {
                munitions.add(munition);
            }
        }

        if (!unknownNames.isEmpty()) {
            LOGGER.warn("Ignored unknown banned ammo {}. The server operator must set these bans again.",
                  unknownNames);
        }
        return munitions;
    }

    /**
     * Checks an ammo type against a set of banned munitions.
     *
     * @param bannedMunitions the banned munitions
     * @param ammoType        the ammo type to check
     *
     * @return {@code true} if every munition property of the ammo type is banned
     */
    public static boolean isBanned(EnumSet<Munitions> bannedMunitions, AmmoType ammoType) {
        return bannedMunitions.containsAll(ammoType.getMunitionType());
    }

    /**
     * Checks whether an ammo bin was created with its own number of shots, as for capital weapons, instead of the
     * normal number for its ammo type.
     *
     * @param ammo the ammo bin
     *
     * @return {@code true} if {@link Mounted#getOriginalShots()} holds the size of a full bin
     */
    public static boolean hasOwnShotCount(Mounted<?> ammo) {
        return ammo.getOriginalShots() > 0;
    }
}
