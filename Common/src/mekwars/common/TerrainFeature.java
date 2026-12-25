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
 * The random map settings that MegaMek added after MekWars got its terrains: jungle, foliage, snow, tundra, and ultra
 * woods, rough and rubble. A {@link PlanetEnvironment} holds one value for each of them.
 * <p>
 * The order of the constants is part of the protocol between server and client. Add new constants only at the end.
 */
public enum TerrainFeature {
    FOREST_ULTRA_PROB,
    JUNGLE_MIN_SPOTS,
    JUNGLE_MAX_SPOTS,
    JUNGLE_MIN_HEXES,
    JUNGLE_MAX_HEXES,
    JUNGLE_HEAVY_PROB,
    JUNGLE_ULTRA_PROB,
    FOLIAGE_MIN_SPOTS,
    FOLIAGE_MAX_SPOTS,
    FOLIAGE_MIN_HEXES,
    FOLIAGE_MAX_HEXES,
    FOLIAGE_HEAVY_PROB,
    ROUGH_ULTRA_PROB,
    SNOW_MIN_SPOTS,
    SNOW_MAX_SPOTS,
    SNOW_MIN_HEXES,
    SNOW_MAX_HEXES,
    TUNDRA_MIN_SPOTS,
    TUNDRA_MAX_SPOTS,
    TUNDRA_MIN_HEXES,
    TUNDRA_MAX_HEXES,
    RUBBLE_ULTRA_PROB;

    /**
     * @return the name of the element for this setting in {@code terrain.xml}, for example {@code JUNGLEMINSPOTS}. The
     *       files in MegaMek's {@code data/mapgen} use the same names.
     */
    public String getXmlTag() {
        return name().replace("_", "");
    }
}
