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

package mekwars.server.campaign.pilot.skills;

import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Helge Richter
 */
public class PainResistanceSkill extends SPilotSkill {

    public PainResistanceSkill() {
        // TODO: replace with ReflectionProvider
    }

    public PainResistanceSkill(int id) {
        super(id, "Pain Resistance", "PR");
        setDescription(
              "When making consciousness rolls, 1 is added to all rolls. Also, damage received from ammo explosions is reduced to 1. Note: This ability is only used for BattleMeks.");
    }

    @Override
    public void modifyPilot(Pilot p) {
        // super.addToPilot(p);
        p.addMegaMekOption(new MegaMekPilotOption("pain_resistance", true));
        p.setBVMod(p.getBVMod() + 0.01);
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
        //BK - changing PR costs to % of bv, doubled for CASE/CASEII units
        //this is because in Megamek, PR gives +1 on any KO roll (hidden modifier) and reduces pilot hits from 2 to 1 for any ammo explosion
        //The previous PR costs were 30 or 40 per ammo bin which is silly if you have no
        //CASE (mek gets gutted anyways) and silly if you have nothing to explode (free +1 on KO rolls)
        int PainResistanceBVBaseMod = CampaignMain.campaignMain.getIntegerConfig("PainResistanceBaseBVMod");
        boolean b = false;
        if (unit instanceof Mek) { //BK - this section of code is tested! ty STK9A
            Mek m = (Mek) unit;
            b = m.hasCASEII();
        }
        if (unit.hasCase() || b) {
            return (int) (2 * unit.calculateBattleValue(false, true) * PainResistanceBVBaseMod / 100);
        } else {
            return (int) (unit.calculateBattleValue(false, true) * PainResistanceBVBaseMod / 100);
        }
    }

    @Override
    public int getBVMod(Entity unit, mekwars.server.campaign.pilot.SPilot p) {
        //BK repeat of comments in getBVMod(Entity unit)
        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(p.getCurrentFaction());
        int PainResistanceBVBaseMod = (house == null)
                                            ? CampaignMain.campaignMain.getIntegerConfig("PainResistanceBaseBVMod")
                                            : house.getIntegerConfig("PainResistanceBaseBVMod");
        boolean b = false;
        if (unit instanceof Mek) {
            Mek m = (Mek) unit;
            b = m.hasCASEII();
        }
        if (unit.hasCase() || b) {
            return (int) (2 * unit.calculateBattleValue(false, true) * PainResistanceBVBaseMod / 100);
        } else {
            return (int) (unit.calculateBattleValue(false, true) * PainResistanceBVBaseMod / 100);
        }
    }
}
