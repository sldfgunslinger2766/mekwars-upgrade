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
 * MekWars - Copyright (C) 2005
 *
 * Original author - nmorris (urgru@users.sourceforge.net)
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

package mekwars.server.campaign;

import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;
import megamek.common.units.EntityWeightClass;
import megamek.common.units.UnitType;
import megamek.logging.MMLogger;
import mekwars.common.Unit;

/**
 * @version 2016.10.26
 */
public class UnitCosts {
    private static final MMLogger LOGGER = MMLogger.create(UnitCosts.class);

    java.util.Vector<java.util.Vector<Double>> minCostUnitList = new java.util.Vector<java.util.Vector<Double>>(4, 1);
    java.util.Vector<java.util.Vector<Double>> maxCostUnitList = new java.util.Vector<java.util.Vector<Double>>(4, 1);

    public UnitCosts() {
        for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
            java.util.Vector<Double> maxVector = new java.util.Vector<Double>(4, 1);
            java.util.Vector<Double> minVector = new java.util.Vector<Double>(4, 1);
            for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
                maxVector.add(0.0);
                minVector.add(0.0);
            }
            maxCostUnitList.add(maxVector);
            minCostUnitList.add(minVector);
        }
    }

    /**
     * Finds the lowest and highest price of each unit type and weight class. Waits until all unit files are read.
     * Units without a price, and types that MekWars does not have, such as buildings, are left out.
     */
    public void loadUnitCosts() {
        int pricedUnits = 0;
        for (MekSummary unit : MekSummaryCache.getInstance().getAllMeks()) {
            int type = getType(unit);
            double cost = unit.getCost();
            if ((type < 0) || (cost <= 0)) {
                continue;
            }

            int weight = getWeight(unit);
            double minCost = getMinCostValue(weight, type);
            addMaxCost(weight, type, Math.max(cost, getMaxCostValue(weight, type)));
            // 0 means that no unit was found so far
            addMinCost(weight, type, (minCost == 0) ? cost : Math.min(cost, minCost));
            pricedUnits++;
        }

        if (pricedUnits == 0) {
            LOGGER.error("No unit prices found. Check the unit files in data/mekfiles.");
        } else {
            LOGGER.info("Calculated the price ranges from {} units.", pricedUnits);
        }
    }

    /** @return the MekWars type of a unit, as in {@link Unit#getEntityType}, or -1 if MekWars has no such type */
    private static int getType(MekSummary unit) {
        return switch (UnitType.determineUnitTypeCode(unit.getUnitType())) {
            case UnitType.MEK -> Unit.MEK;
            case UnitType.TANK, UnitType.VTOL, UnitType.NAVAL, UnitType.GUN_EMPLACEMENT -> Unit.VEHICLE;
            case UnitType.BATTLE_ARMOR -> Unit.BATTLEARMOR;
            case UnitType.INFANTRY -> Unit.INFANTRY;
            case UnitType.PROTOMEK -> Unit.PROTOMEK;
            case UnitType.CONV_FIGHTER, UnitType.AEROSPACE_FIGHTER, UnitType.AERO, UnitType.SMALL_CRAFT,
                 UnitType.DROPSHIP, UnitType.JUMPSHIP, UnitType.WARSHIP, UnitType.SPACE_STATION -> Unit.AERO;
            default -> -1;
        };
    }

    /** @return the MekWars weight class of a unit, as in {@link Unit#getEntityWeight} */
    private static int getWeight(MekSummary unit) {
        return switch (unit.getWeightClass()) {
            case EntityWeightClass.WEIGHT_MEDIUM -> Unit.MEDIUM;
            case EntityWeightClass.WEIGHT_HEAVY -> Unit.HEAVY;
            case EntityWeightClass.WEIGHT_ASSAULT, EntityWeightClass.WEIGHT_SUPER_HEAVY -> Unit.ASSAULT;
            default -> Unit.LIGHT;
        };
    }

    public Double getMaxCostValue(int weight, int type) {
        java.util.Vector<Double> maxCostVector = maxCostUnitList.get(weight);
        return maxCostVector.get(type);
    }

    public Double getMinCostValue(int weight, int type) {
        java.util.Vector<Double> minCostVector = minCostUnitList.get(weight);
        return minCostVector.get(type);
    }

    public void addMaxCost(int weight, int type, double amount) {
        java.util.Vector<Double> maxCost = getMaxCost(weight);
        maxCost.removeElementAt(type);
        maxCost.add(type, amount);
        setMaxCost(weight, maxCost);
    }

    public void addMinCost(int weight, int type, double amount) {
        java.util.Vector<Double> minCost = getMinCost(weight);
        minCost.removeElementAt(type);
        minCost.add(type, amount);
        setMinCost(weight, minCost);
    }

    public java.util.Vector<Double> getMaxCost(int weight) {
        return maxCostUnitList.get(weight);
    }

    public void setMaxCost(int weight, java.util.Vector<Double> cost) {
        maxCostUnitList.removeElementAt(weight);
        maxCostUnitList.add(weight, cost);
    }

    public java.util.Vector<Double> getMinCost(int weight) {
        return minCostUnitList.get(weight);
    }

    public void setMinCost(int weight, java.util.Vector<Double> cost) {
        minCostUnitList.removeElementAt(weight);
        minCostUnitList.add(weight, cost);
    }

    public String displayUnitCostsLists() {
        StringBuilder result = new StringBuilder("<b>Max Costs</b><br>");
        for (int weight = 0; weight <= Unit.ASSAULT; weight++) {
            for (int type = 0; type < Unit.MAX_BUILD; type++) {
                result.append(Unit.getWeightClassDesc(weight) +
                                    " " +
                                    Unit.getTypeClassDesc(type) +
                                    " MaxCost: " +
                                    getMaxCostValue(weight, type) +
                                    " MinCost: " +
                                    getMinCostValue(weight, type) +
                                    ".<br>");
            }
        }
        return result.toString();
    }
}
