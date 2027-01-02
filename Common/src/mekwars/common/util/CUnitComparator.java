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
 *  MekWars - Copyright (C) 2004
 *
 *  original author - Nathan Morris (urgru@users.sourceforge.net)
 *
 *  This program is free software; you can redistribute it and/or modify it
 *  under the terms of the GNU General Public License as published by the Free
 *  Software Foundation; either version 2 of the License, or (at your option)
 *  any later version.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 *  or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 *  for more details.
 */

package mekwars.common.util;

import java.util.List;

import mekwars.common.campaign.CUnit;

/**
 * Comparator used to sort {@link CUnit} instances (a single unit in a player's hangar/campaign roster) by one of a
 * fixed set of criteria, selected by an integer code passed to the constructor. Used by the campaign hangar UI
 * (e.g. {@code CPLayer.sortHangar()}) wherever the user can choose a sort column/option.
 */
public class CUnitComparator implements java.util.Comparator<CUnit> {

    //NOTE: This order must match order of
    //sort options in CPLayer.sortHangar()'s
    //"choices" array.
    /** Sort alphabetically by the unit's filename. */
    public static final int HQ_SORT_NAME = 0;
    /** Sort by the unit's Battle Value as used for matchmaking. */
    public static final int HQ_SORT_BV = 1;
    /** Sort by the assigned pilot's gunnery skill. */
    public static final int HQ_SORT_GUNNERY = 2;
    /** Sort by the unit's unique numeric ID. */
    public static final int HQ_SORT_ID = 3;
    /** Sort by the unit's jump movement points. */
    public static final int HQ_SORT_JUMP_MP = 4;
    /** Sort by the unit's walking movement points. */
    public static final int HQ_SORT_WALK_MP = 5;
    /** Sort by the assigned pilot's total kill count. */
    public static final int HQ_SORT_PILOT_KILLS = 6;
    /** Sort by unit type (Mek, vehicle, infantry, etc.). */
    public static final int HQ_SORT_TYPE = 7;
    /** Sort by weight class (light/medium/heavy/assault, etc.). */
    public static final int HQ_SORT_WEIGHT_CLASS = 8;
    /** Sort by the unit's exact tonnage. */
    public static final int HQ_SORT_WEIGHT_TONS = 9;
    /** No sorting is applied; {@link #compare} always reports the two units as equal. */
    public static final int HQ_SORT_NONE = 10;
    /** The names of the sort options, in the order of their numbers. The configuration of the client has these names. */
    public static final List<String> HQ_SORT_NAMES = List.of("Name", "Battle Value", "Gunnery Skill", "ID Number",
          "MP (Jumping)", "MP (Walking)", "Pilot Kills", "Unit Type", "Weight (Class)", "Weight (Tons)", "No Sort");

    /**
     * @param setting the value of a setting such as {@code PRIMARY_HQ_SORT_ORDER}, in any case
     *
     * @return the sort option, or {@link #HQ_SORT_NONE} if there is none with this name
     */
    public static int findHangarSort(String setting) {
        for (int option = 0; option < HQ_SORT_NAMES.size(); option++) {
            if (HQ_SORT_NAMES.get(option).equalsIgnoreCase(setting)) {
                return option;
            }
        }
        return HQ_SORT_NONE;
    }

    /** One of the {@code HQ_SORT_*} constants selecting which field to compare on. */
    private final int sortOrder;

    /**
     * @param sortOrder one of the {@code HQ_SORT_*} constants declared on this class, selecting the comparison
     *                  criterion used by {@link #compare(CUnit, CUnit)}.
     */
    public CUnitComparator(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    /**
     * Compares two units according to the criterion chosen via the constructor's {@code sortOrder} argument.
     * Any {@code sortOrder} value not matching one of the declared {@code HQ_SORT_*} constants falls through to
     * the {@code default} case and is treated as "equal" (returns 0), the same as {@link #HQ_SORT_NONE}.
     *
     * @param lhs the first unit to compare
     * @param rhs the second unit to compare
     * @return a negative, zero, or positive value per the {@link java.util.Comparator} contract, based on the
     *     selected field
     */
    @Override
    public int compare(CUnit lhs, CUnit rhs) {
        switch (sortOrder) {
            case HQ_SORT_NAME: //the name
                return lhs.getUnitFilename().compareTo(rhs.getUnitFilename());

            case HQ_SORT_BV: //self-evident
                return Integer.compare(lhs.getBVForMatch(), rhs.getBVForMatch());

            case HQ_SORT_GUNNERY: //gunnery
                return Integer.compare(lhs.getPilot().getGunnery(), rhs.getPilot().getGunnery());

            case HQ_SORT_ID: //the unique unit ID
                return Integer.compare(lhs.getId(), rhs.getId());

            case HQ_SORT_JUMP_MP: //unit's jump movement
                return Integer.compare(lhs.getEntity().getJumpMP(), rhs.getEntity().getJumpMP());

            case HQ_SORT_WALK_MP: //unit's jump movement
                return Integer.compare(lhs.getEntity().getWalkMP(), rhs.getEntity().getWalkMP());

            case HQ_SORT_PILOT_KILLS: //Pilot's Kills
                return Integer.compare(lhs.getPilot().getKills(), rhs.getPilot().getKills());

            case HQ_SORT_TYPE: //type as in Mek, Veh, Inf, etc.
                return Integer.compare(lhs.getType(), rhs.getType());

            case HQ_SORT_WEIGHT_CLASS: //sort by general class
                return Integer.compare(lhs.getWeightClass(), rhs.getWeightClass());

            case HQ_SORT_WEIGHT_TONS: //sort by entity weight
                return Double.compare(lhs.getEntity().getWeight(), rhs.getEntity().getWeight());

            default:
                return 0;
        }//end switch
    }//end compare()

}
