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

import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.CampaignMain;

/**
 * NOTE: This is a unofficial rule. A pilot with this skill receives only 1 pilot hit from ammunition explosions.
 *
 * @@author Torren (Jason Tighe)
 */
public class IronManSkill extends SPilotSkill {

    public IronManSkill(int id) {
        super(id, "Iron Man", "IM");
        setDescription(
              "NOTE: This is a unofficial rule. A pilot with this skill receives only 1 pilot hit from ammunition explosions.");
    }

    public IronManSkill() {
        //TODO: replace with ReflectionProvider
    }

    @Override
    public void modifyPilot(Pilot pilot) {
        pilot.addMegaMekOption(new MegaMekPilotOption("iron_man", true));
        // pilot.setBvMod(pilot.getBVMod() +  0.02);
    }

    @Override
    public boolean isMeantFor(int unitType) {
        return unitType == Unit.MEK;
    }

    @Override
    public int getChance(int unitType, Pilot pilot) {
        if (pilot.getSkills().has(this)) {
            return 0;
        }

        if (!isMeantFor(unitType)) {
            return 0;
        }

        String chance = "chancefor" + getAbbreviation() + "for" + Unit.getTypeClassDesc(unitType);

        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(pilot.getCurrentFaction());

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
    public int getBVMod(Entity unit, mekwars.server.campaign.pilot.SPilot pilot) {
        int IronManBVBaseMod = CampaignMain.campaignMain.getIntegerConfig("IronManBaseBVMod");

        if (pilot.getSkills().has(PilotSkill.PainResistanceSkillID)) {
            return 0;
        }
        //BK - changing PR costs to % of bv for CASE/CASEII units, 0 for other units
        //this is because in Megamek, IM reduces pilot hits from 2 to 1 for any ammo explosion
        //The previous IM costs were 30 or 40 per ammo bin which is silly if you have no
        //CASE (mek gets gutted anyways). PainResistance and IM do not stack so this costs 0 if the pilot also has PR
        boolean b = false;
        if (unit instanceof Mek) { //BK - this section of code is tested! ty STK9A
            Mek m = (Mek) unit;
            b = m.hasCASEII();
        }
        if (unit.hasCase() || b) {
            return (int) (unit.calculateBattleValue(false, true) * IronManBVBaseMod / 100);
        } else {
            return 0;
        }

    }

}
