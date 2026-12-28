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
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Helge Richter
 */
public class EnhancedInterfaceSkill extends SPilotSkill {

    public EnhancedInterfaceSkill() {
        // TODO: replace with ReflectionProvider
    }

    public EnhancedInterfaceSkill(int id) {
        super(id, "Enhanced Interface", "EI");
        setDescription(
              "Neural interface to the clan enhanced imaging system -1 To PSR +2 when targeting with TC instead of +3 Can Target without TC at +6 Reduces all forest and Smoke mods to 1 Pilot receives 1 point of damage every time Units IS is hit, If you fail a roll of 7+ BA's recieve 1 extra point of damage every time they are hit.");
    }

    @Override
    public void modifyPilot(Pilot p) {
        // super.addToPilot(p);
        p.addMegaMekOption(new MegaMekPilotOption("ei_implant", true));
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

        int EnhancedInterfaceBVBaseMod = CampaignMain.campaignMain.getIntegerConfig("EnhancedInterfaceBaseBVMod");

        return EnhancedInterfaceBVBaseMod;

    }

    @Override
    public int getBVMod(Entity unit, mekwars.server.campaign.pilot.SPilot p) {
        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(p.getCurrentFaction());

        if (house != null) {
            return house.getIntegerConfig("EnhancedInterfaceBaseBVMod");
        }
        return CampaignMain.campaignMain.getIntegerConfig("EnhancedInterfaceBaseBVMod");
    }

}
