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
 */
package mekwars.server.campaign.pilot.skills;

import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import megamek.common.units.Entity;
import mekwars.server.campaign.CampaignMain;

//import mekwars.common.Unit;

/**
 * Reduces the bay-consume of the unit.
 *
 * @author Helge Richter
 */
public class AstechSkill extends SPilotSkill {

    public AstechSkill(int id) {
        super(id, "Astech", "AT");
        setDescription("Reduces the number of techs needed to repair a unit by 1");
    }

    public AstechSkill() {
        //TODO: Remove when no longer necessary
    }

    @Override
    public void modifyPilot(Pilot p) {
        if (!CampaignMain.campaignMain.isUsingAdvanceRepair()) {p.setBayModifier(p.getBayModifier() - 1);}
    }

    @Override
    public void addToPilot(Pilot pilot) {
        //this.setLevel(-1);
        pilot.getSkills().add(this);
    }

    @Override
    public int getChance(int unitType, Pilot p) {
        if (p.getSkills().has(PilotSkill.AsTechSkillID)) {return 0;}

        String chance = "chancefor" + this.getAbbreviation() + "for" + Unit.getTypeClassDesc(unitType);

        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(p.getCurrentFaction());

        if (house == null) {return CampaignMain.campaignMain.getIntegerConfig(chance);}

        return house.getIntegerConfig(chance);
    }

    @Override
    public int getBVMod(Entity unit) {
        return 0;
    }

    /**
     * @param level The level to set.
     */
    @Override
    public void setLevel(int level) {

        if (CampaignMain.campaignMain.isUsingAdvanceRepair()) {
            if (level == -1) {super.setLevel(0);}
            //if ( level > super.getLevel() )
            else {super.setLevel(level);}
        } else {
            super.setLevel(-1);
        }
    }
}
