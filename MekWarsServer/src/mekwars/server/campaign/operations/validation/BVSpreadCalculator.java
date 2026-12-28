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
 * MekWars - Copyright (C) 2013
 *
 * Original author - Spork (billypinhead@users.sourceforge.net)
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
package mekwars.server.campaign.operations.validation;

import mekwars.common.Unit;

/**
 * @author Spork
 * @version 1.0
 * @since 2013-06-19
 */
public class BVSpreadCalculator extends AbstractSpreadCalculator implements I_SpreadCalculator {

    /**
     * Calculates the maximum BV of any unit in the army
     *
     * @param a             The army
     * @param countSupport  Do support units count?
     * @param countInfantry Do infantry and BA count?
     * @param countVehicles Do vehicles count?
     * @param countAero     Do aero units count?
     * @param countProtos   Do protomeks count?
     * @param ignorePilot   Use BaseBV or BV modified by pilot skill?
     *
     * @return Maximum BV
     */
    public static int calcMax(mekwars.server.campaign.SArmy a, boolean countSupport, boolean countInfantry,
          boolean countVehicles, boolean countAero, boolean countProtos, boolean ignorePilot) {
        int max = 0;

        for (Unit u : a.getUnits()) {
            if (countUnit(u, countSupport, countInfantry, countVehicles, countAero, countProtos)) {
                if (ignorePilot) {
                    max = Math.max(max, ((mekwars.server.campaign.SUnit) u).getBaseBV());
                } else {
                    max = Math.max(max, ((mekwars.server.campaign.SUnit) u).getBVForMatch());
                }
            }
        }
        return max;
    }

    /**
     * Calculates the minimum BV of any unit in the army
     *
     * @param a             The army
     * @param countSupport  Do support units count?
     * @param countInfantry Do infantry and BA count?
     * @param countVehicles Do vehicles count?
     * @param countAero     Do aero units count?
     * @param countProtos   Do protomeks count?
     * @param ignorePilot   Use BaseBV or BV modified by pilot skill?
     *
     * @return Minimum BV, or 0 if no unit counts
     */
    public static int calcMin(mekwars.server.campaign.SArmy a, boolean countSupport, boolean countInfantry,
          boolean countVehicles, boolean countAero, boolean countProtos, boolean ignorePilot) {
        int min = Integer.MAX_VALUE;

        for (Unit u : a.getUnits()) {
            if (countUnit(u, countSupport, countInfantry, countVehicles, countAero, countProtos)) {
                if (ignorePilot) {
                    min = Math.min(min, ((mekwars.server.campaign.SUnit) u).getBaseBV());
                } else {
                    min = Math.min(min, ((mekwars.server.campaign.SUnit) u).getBVForMatch());
                }
            }
        }
        return (min == Integer.MAX_VALUE) ? 0 : min;
    }
}
