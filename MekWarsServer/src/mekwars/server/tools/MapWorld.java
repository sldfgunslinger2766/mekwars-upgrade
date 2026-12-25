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

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import megamek.common.planetaryConditions.Atmosphere;
import megamek.common.planetaryConditions.AtmosphericTaint;

/**
 * One world of a generated map, with everything that MegaMek's data says about it in the chosen year.
 *
 * @param name        the unique name for MekWars
 * @param x           the distance from Terra in light years, positive towards the periphery of the Federated Suns
 * @param y           the distance from Terra in light years, positive towards the Clan homeworlds
 * @param owners      MegaMek's codes of the owners, in a fixed order
 * @param population  the number of people, or 0 if it is not known
 * @param temperature the mean temperature in degrees Celsius
 * @param gravity     the gravity in g
 * @param water       the part of the surface that is water, in percent
 * @param pressure    the density of the air
 * @param taint       what is wrong with the air
 * @param isConnector {@code true} for a system without people that only links distant regions; it has no owners
 */
record MapWorld(String name, double x, double y, List<String> owners, long population, int temperature,
      double gravity, int water, Atmosphere pressure, AtmosphericTaint taint, boolean isConnector) {

    /**
     * @param newOwners the new owners
     * @param isHidden  {@code true} to make it a system that players do not see, like a connector system
     *
     * @return the same world with other owners
     */
    MapWorld withOwners(Collection<String> newOwners, boolean isHidden) {
        return new MapWorld(name, x, y, List.copyOf(newOwners), population, temperature, gravity, water, pressure, taint,
              isHidden);
    }

    /**
     * @return {@code true} if there is too little air for weather, plants or open water
     */
    boolean isAirless() {
        return pressure.isLighterThan(Atmosphere.THIN);
    }

    /**
     * Divides 100 percent between several candidates.
     *
     * @param weights the candidates with their weights; at least one weight must be above 0
     * @param <T>     the kind of candidate
     *
     * @return the candidates that get at least 1 percent; the shares always add up to 100
     */
    static <T> Map<T, Integer> toPercent(Map<T, Integer> weights) {
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        Map<T, Integer> shares = new LinkedHashMap<>();
        int previousSum = 0;
        int weightSum = 0;
        for (Map.Entry<T, Integer> weight : weights.entrySet()) {
            weightSum += weight.getValue();
            // rounding the running sum instead of each share keeps the total at 100
            int sum = Math.round((100f * weightSum) / total);
            if (sum > previousSum) {
                shares.put(weight.getKey(), sum - previousSum);
            }
            previousSum = sum;
        }
        return shares;
    }
}
