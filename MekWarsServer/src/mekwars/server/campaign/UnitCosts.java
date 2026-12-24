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

import mekwars.common.Unit;
import megamek.common.units.Entity;
import megamek.common.loaders.MekFileParser;
import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;
import megamek.logging.MMLogger;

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

    public void loadUnitCosts() {

        String entityName = "";

        if (new java.io.File("./data/mechfiles").exists()) {
            try {
                MekSummary[] units = MekSummaryCache.getInstance().getAllMeks();
                for (MekSummary unit : units) {
                    Entity ent = new MekFileParser(unit.getSourceFile(), unit.getEntryName()).getEntity();
                    double cost = unit.getCost();
                    double maxCost = getMaxCostValue(Unit.getEntityWeight(ent), Unit.getEntityType(ent));
                    double minCost = getMinCostValue(Unit.getEntityWeight(ent), Unit.getEntityType(ent));
                    addMaxCost(Unit.getEntityWeight(ent), Unit.getEntityType(ent), Math.max(cost, maxCost));
                    addMinCost(Unit.getEntityWeight(ent), Unit.getEntityType(ent), Math.min(cost, minCost));
                }
            } catch (Exception ex) {

            }
            return;
        }
        try {
            java.io.FileInputStream in = new java.io.FileInputStream("./data/mechfiles/Meks.zip");
            java.util.zip.ZipInputStream zipFile = new java.util.zip.ZipInputStream(in);

            while (zipFile.available() == 1) {

                java.util.zip.ZipEntry entry = zipFile.getNextEntry();
                entityName = entry.getName();
                if (entityName.startsWith("Error")) {
                    continue;
                }

                SUnit unit = new SUnit("null", entityName, Unit.LIGHT);
                double cost = unit.getEntity().getCost(true);

                double maxCost = getMaxCostValue(unit.getWeightClass(), unit.getType());
                if (cost > maxCost) {
                    addMaxCost(unit.getWeightClass(), unit.getType(), cost);
                    continue;
                }

                double minCost = getMinCostValue(unit.getWeightClass(), unit.getType());
                if (minCost == 0 || cost < minCost) {
                    addMinCost(unit.getWeightClass(), unit.getType(), cost);
                }
            }

            zipFile.close();
            in.close();

        } catch (java.io.FileNotFoundException fnf) {
            LOGGER.error("Unable to load Meks.zip for UnitCosts.loadUnitCosts");
        } catch (Exception ex) {
            LOGGER.error("Error with Meks.zip file " + entityName);
            LOGGER.error(ex, "");
        }

        try {
            java.io.FileInputStream in = new java.io.FileInputStream("./data/mechfiles/Vehicles.zip");
            java.util.zip.ZipInputStream zipFile = new java.util.zip.ZipInputStream(in);

            while (zipFile.available() == 1) {
                java.util.zip.ZipEntry entry = zipFile.getNextEntry();
                entityName = entry.getName();
                SUnit unit = new SUnit("null", entityName, Unit.LIGHT);
                double cost = unit.getEntity().getCost(true);

                double maxCost = getMaxCostValue(unit.getWeightClass(), unit.getType());
                if (cost > maxCost) {
                    addMaxCost(unit.getWeightClass(), unit.getType(), cost);
                    continue;
                }

                double minCost = getMinCostValue(unit.getWeightClass(), unit.getType());
                if (minCost == 0 || cost < minCost) {
                    addMinCost(unit.getWeightClass(), unit.getType(), cost);
                }

            }

            zipFile.close();
            in.close();

        } catch (java.io.FileNotFoundException fnf) {
            LOGGER.error("Unable to load Vehicles.zip for UnitCosts.loadUnitCosts");
        } catch (Exception ex) {
            LOGGER.error("Error with Vehicles.zip file " + entityName);
            LOGGER.error(ex, "");
        }

        try {
            java.io.FileInputStream in = new java.io.FileInputStream("./data/mechfiles/Infantry.zip");
            java.util.zip.ZipInputStream zipFile = new java.util.zip.ZipInputStream(in);

            while (zipFile.available() == 1) {
                java.util.zip.ZipEntry entry = zipFile.getNextEntry();
                entityName = entry.getName();
                SUnit unit = new SUnit("null", entityName, Unit.LIGHT);
                double cost = unit.getEntity().getCost(true);

                double maxCost = getMaxCostValue(unit.getWeightClass(), unit.getType());
                if (cost > maxCost) {
                    addMaxCost(unit.getWeightClass(), unit.getType(), cost);
                    continue;
                }
                double minCost = getMinCostValue(unit.getWeightClass(), unit.getType());
                if (minCost == 0 || cost < minCost) {
                    addMinCost(unit.getWeightClass(), unit.getType(), cost);
                }

            }

            zipFile.close();
            in.close();

        } catch (java.io.FileNotFoundException fnf) {
            LOGGER.error("Unable to load Infantry.zip for UnitCosts.loadUnitCosts");
        } catch (Exception ex) {
            LOGGER.error("Error with Infantry.zip file " + entityName);
            LOGGER.error(ex, "");
        }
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
