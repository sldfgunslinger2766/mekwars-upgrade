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
package mekwars.server.tools;

import java.util.Map;

/**
 * Says which units a faction has. The build tables are made from this.
 */
interface UnitSource {
    /**
     * What kind of table is wanted.
     *
     * @param faction     MegaMek's code of the faction, for example {@code FS}
     * @param unitType    the type of the units, for example {@link mekwars.common.Unit#MEK}
     * @param weightClass the weight class, for example {@link mekwars.common.Unit#LIGHT}
     * @param quality     from 1 for the worst equipment of the faction to 5 for the best, or {@link #ANY_QUALITY}
     */
    record Query(String faction, int unitType, int weightClass, int quality) {}

    /** The quality for units as they are in the whole faction. */
    int ANY_QUALITY = 0;
    /** The worst quality. */
    int WORST_QUALITY = 1;
    /** The best quality. */
    int BEST_QUALITY = 5;

    /**
     * @param faction MegaMek's code of a faction
     *
     * @return {@code true} if there is data for the faction in the year of this source
     */
    boolean hasFaction(String faction);

    /**
     * @param faction MegaMek's code of a faction
     *
     * @return {@code true} if it is a Clan
     */
    boolean isClan(String faction);

    /**
     * Finds the units of a faction, including salvage.
     *
     * @param query what is wanted
     *
     * @return the chance of each unit, by its file; the sum is 1, or the map is empty if there are no such units
     */
    Map<String, Double> getChances(Query query);
}
