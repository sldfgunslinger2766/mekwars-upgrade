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
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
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

/*
 * Created on 18.04.2004
 *
 */
package mekwars.server.campaign.pilot.skills;

import megamek.common.battleArmor.BattleArmor;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Helge Richter
 */
public class MeleeSpecialistSkill extends SPilotSkill {

    public MeleeSpecialistSkill(int id) {
        super(id, "Melee Specialist", "MS");
        setDescription(
              "Enables the unit to do 1 additional point of damage with physical attacks and subtracts one from the attacker movement modifier (to a minimum of zero). Note: This ability is only used for BattleMeks.");
    }

    public MeleeSpecialistSkill() {
        // TODO: replace with ReflectionProvider
    }

    @Override
    public void modifyPilot(Pilot p) {
        p.addMegaMekOption(new MegaMekPilotOption("melee_specialist", true));
        // p.setBvMod(p.getBVMod() + 0.03);
    }

    @Override
    public boolean isMeantFor(int unitType) {
        return unitType == Unit.MEK;
    }

    @Override
    public int getChance(int unitType, Pilot p) {
        if (p.getSkills().has(this)) {
            return 0;
        }

        if (!isMeantFor(unitType)) {
            return 0;
        }

        String chance = "chancefor" + getAbbreviation() + "for" + Unit.getTypeClassDesc(unitType);

        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(p.getCurrentFaction());

        if (house == null) {
            return CampaignMain.campaignMain.getIntegerConfig(chance);
        }

        return house.getIntegerConfig(chance);
    }

    @Override
    public int getBVMod(Entity unit) {
        return 0;
    }

    @Override
    public int getBVMod(Entity unit, mekwars.server.campaign.pilot.SPilot p) {
        double tonnage = unit.getWeight();
        double numberOfHatchets = 0;
        double hatchetMod = CampaignMain.campaignMain.getDoubleConfig("HatchetRating");
        double baseBV = CampaignMain.campaignMain.getDoubleConfig("MeleeSpecialistBaseBVMod");
        double speedFactor;
        if (CampaignMain.campaignMain.getBooleanConfig("MeleeSpecialistUseSpeedFactor")) {
            // Adds a BV malus based on unit movement capability
            speedFactor = Math.pow(1 +
                                         ((((double) unit.getRunMP() +
                                                  (Math.round(Math.max(unit.getJumpMP(), unit.getActiveUMUCount()) /
                                                                    2.0))) - 5) / 10), 1.2);
        } else {
            speedFactor = 1.0;
        }

        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(p.getCurrentFaction());

        if (house == null) {
            hatchetMod = CampaignMain.campaignMain.getDoubleConfig("HatchetRating");
            baseBV = CampaignMain.campaignMain.getDoubleConfig("MeleeSpecialistBaseBVMod");
        } else {
            hatchetMod = house.getDoubleConfig("HatchetRating");
            baseBV = house.getDoubleConfig("MeleeSpecialistBaseBVMod");
        }

        if (!(unit instanceof Mek) && !(unit instanceof BattleArmor)) {
            return 0;
        }

        numberOfHatchets = unit.getClubs().size();

        double total = baseBV * ((tonnage / 10) * speedFactor) + (hatchetMod * numberOfHatchets);
        return (int) total;
    }
}
