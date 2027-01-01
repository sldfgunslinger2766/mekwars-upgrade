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
 * MekWars - Copyright (C) 2007
 *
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

/**
 * @author jtighe This command is used to set Black Market Settings for max/min cost and production.
 *
 */
package mekwars.server.campaign.commands.admin;

import megamek.common.TechConstants;
import megamek.common.equipment.AmmoType;
import megamek.common.equipment.ArmorType;
import megamek.common.equipment.EquipmentType;
import megamek.common.equipment.MiscType;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.Equipment;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * Fills in the settings of the black market for all equipment: it calculates the costs from modifiers and sets the
 * limits of the production.
 */
public class AutoFillBlackMarketSettingCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Min Cost Modifer#Max Cost Modifer#Min Production#Max Production#Unit Weight(optional)";

    @Override
    public String getSyntax() {
        return syntax;
    }

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        // access level check
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        // get config var and new setting
        double minCost = 1.0;
        double maxCost = 1.0;
        double maxCostMod = 1.0;
        double minCostMod = 1.0;
        double baseCost = 1.0;

        int year = CampaignMain.campaignMain.getIntegerConfig("CampaignYear");

        Entity ent = UnitUtils.createOMG();

        int minProduction = 0;
        int maxProduction = 0;

        minCostMod = Double.parseDouble(command.nextToken());
        maxCostMod = Double.parseDouble(command.nextToken());
        minProduction = Integer.parseInt(command.nextToken());
        maxProduction = Integer.parseInt(command.nextToken());

        if (command.hasMoreElements()) {
            ent.setWeight(Float.parseFloat(command.nextToken()));
        }

        java.util.Enumeration<EquipmentType> list = EquipmentType.getAllTypes();
        double crits = 1;

        while (list.hasMoreElements()) {

            EquipmentType eq = list.nextElement();

            String key = eq.getInternalName();

            if (eq instanceof AmmoType) {
                crits = ((AmmoType) eq).getRackSize();
            } else if (isArmor(eq)) {
                crits = 16.0 * ((ArmorType) eq).getArmorPointsMultiplier();
            } else if (isStructure(eq)) {
                crits = 8;
            } else {
                try {
                    crits = eq.getNumCriticalSlots(ent);
                } catch (Exception ex) {
                    crits = 1;
                }
            }

            crits = Math.max(crits, 1);
            baseCost = eq.getCost(ent, false, -1);

            if (isArmor(eq)) {
                baseCost = ((ArmorType) eq).getCost();
            } else if (isStructure(eq)) {
                baseCost = EquipmentType.getStructureCost(EquipmentType.getStructureType(eq));
            } else if (eq instanceof MiscType) {
                if (eq.hasFlag(MiscType.F_HEAT_SINK) || eq.hasFlag(MiscType.F_DOUBLE_HEAT_SINK)) {
                    if (eq.getName().equals("1 Compact Heat Sink")) {
                        baseCost = 3000;
                    } else if (eq.getName().equals("Heat Sink")) {
                        baseCost = 2000;
                    } else {
                        baseCost = 6000;
                    }
                } else if (eq.hasFlag(MiscType.F_JUMP_BOOSTER)) {
                    baseCost = 6.0 * ent.getWeight() * 150;
                } else if (eq.hasFlag(MiscType.F_JUMP_JET)) {
                    if (eq.getTechLevel(year) > TechConstants.T_IS_TW_ALL) {
                        baseCost = 6.0 * ent.getWeight() * 500;
                    } else {
                        baseCost = 6.0 * ent.getWeight() * 200;
                    }
                } else if (eq.hasFlag(MiscType.F_UMU)) {
                    baseCost = 6.0 * ent.getWeight() * 200;
                }
            }

            baseCost /= crits;
            baseCost = Math.max(0, baseCost);

            minCost = baseCost * minCostMod;
            maxCost = baseCost * maxCostMod;

            Equipment bme = CampaignMain.campaignMain.getBlackMarketEquipmentTable().get(key);

            if (bme == null) {
                bme = new Equipment();
                bme.setEquipmentInternalName(eq.getInternalName());
            }

            bme.setMinCost(minCost);
            bme.setMaxCost(maxCost);
            if (maxCost <= 0) {
                bme.setMinProduction(0);
                bme.setMaxProduction(0);
            } else {
                bme.setMinProduction(minProduction);
                bme.setMaxProduction(maxProduction);
            }
            CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(key, bme);
        }

        Equipment bme = new Equipment();
        bme.setEquipmentInternalName("Armor (STD)");
        baseCost = EquipmentType.getStructureCost(EquipmentType.T_ARMOR_STANDARD);
        baseCost /= 16;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName("IS (STD)");
        baseCost = EquipmentType.getStructureCost(EquipmentType.T_STRUCTURE_STANDARD) * ent.getWeight();
        baseCost /= 8;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.systemNames[Mek.SYSTEM_LIFE_SUPPORT]);
        baseCost = 25000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.systemNames[Mek.SYSTEM_SENSORS]);
        baseCost = 1000 * ent.getWeight();
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getCockpitTypeString(Mek.COCKPIT_TORSO_MOUNTED));
        baseCost = 750000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getCockpitTypeString(Mek.COCKPIT_COMMAND_CONSOLE));
        baseCost = 700000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getCockpitTypeString(Mek.COCKPIT_DUAL));
        baseCost = 700000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getCockpitTypeString(Mek.COCKPIT_STANDARD));
        baseCost = 200000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getCockpitTypeString(Mek.COCKPIT_SMALL));
        baseCost = 175000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getCockpitTypeString(Mek.COCKPIT_SMALL));
        baseCost = 175000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName("Actuator");
        baseCost = 100 * ent.getWeight();
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getGyroTypeString(Mek.GYRO_STANDARD));
        baseCost = 300000 * (int) Math.ceil((ent.getOriginalWalkMP() * ent.getWeight()) / 100f);
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getGyroTypeString(Mek.GYRO_HEAVY_DUTY));
        baseCost = 500000 * (int) Math.ceil((ent.getOriginalWalkMP() * ent.getWeight()) / 100f) * 2;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getGyroTypeString(Mek.GYRO_XL));
        baseCost = 750000 * (int) Math.ceil((ent.getOriginalWalkMP() * ent.getWeight()) / 100f) * 0.5;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(Mek.getGyroTypeString(Mek.GYRO_COMPACT));
        baseCost = 400000 * (int) Math.ceil((ent.getOriginalWalkMP() * ent.getWeight()) / 100f) * 1.5;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(UnitUtils.ENGINE_TECH_STRING[UnitUtils.STANDARD_ENGINE]);
        baseCost = (5000 * ent.getEngine().getRating() * ent.getWeight()) / 75.0;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(UnitUtils.ENGINE_TECH_STRING[UnitUtils.IS_LIGHT_ENGINE]);
        baseCost = (15000 * ent.getEngine().getRating() * ent.getWeight()) / 75.0;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(UnitUtils.ENGINE_TECH_STRING[UnitUtils.IS_XL_ENGINE]);
        baseCost = (20000 * ent.getEngine().getRating() * ent.getWeight()) / 75.0;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(UnitUtils.ENGINE_TECH_STRING[UnitUtils.IS_XXL_ENGINE]);
        baseCost = (100000 * ent.getEngine().getRating() * ent.getWeight()) / 75.0;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(UnitUtils.ENGINE_TECH_STRING[UnitUtils.CLAN_XL_ENGINE]);
        baseCost = (20000 * ent.getEngine().getRating() * ent.getWeight()) / 75.0;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName(UnitUtils.ENGINE_TECH_STRING[UnitUtils.CLAN_XXL_ENGINE]);
        baseCost = (100000 * ent.getEngine().getRating() * ent.getWeight()) / 75.0;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName("ISTargeting Computer");
        baseCost = 10000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        bme = new Equipment();
        bme.setEquipmentInternalName("CLTargeting Computer");
        baseCost = 10000;
        minCost = baseCost * minCostMod;
        maxCost = baseCost * maxCostMod;
        bme.setMinCost(minCost);
        bme.setMaxCost(maxCost);
        bme.setMinProduction(minProduction);
        bme.setMaxProduction(maxProduction);
        CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(bme.getEquipmentInternalName(), bme);

        CampaignMain.campaignMain.toUser("AM:Done setting equipment costs for the black market.", Username);
    }// end process

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    private boolean isArmor(EquipmentType eq) {
        return eq instanceof ArmorType;
    }

    private boolean isStructure(EquipmentType eq) {
        for (String IS : EquipmentType.structureNames) {
            if (eq.getName().equalsIgnoreCase(IS)) {
                return true;
            }
        }
        return false;
    }
}
