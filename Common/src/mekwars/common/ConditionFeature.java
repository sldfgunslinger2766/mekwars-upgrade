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

package mekwars.common;

/**
 * The chances for the planetary conditions that MegaMek added after MekWars got its weather. An
 * {@link AdvancedTerrain} holds one value for each of them, in tenths of a percent like its other chances.
 * <p>
 * The order of the constants is part of the protocol between server and client. Add new constants only at the end.
 */
public enum ConditionFeature {
    GLARE_CHANCE,
    SOLAR_FLARE_CHANCE,
    GUSTING_RAIN_CHANCE,
    SNOW_FLURRIES_CHANCE,
    LIGHTNING_STORM_CHANCE,
    BLOWING_SAND_CHANCE;

    /**
     * @return the name of the element for this chance in {@code advterr.xml}; upper and lower case do not matter there
     */
    public String getXmlTag() {
        return name().replace("_", "");
    }
}
