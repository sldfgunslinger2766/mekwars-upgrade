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
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

/*
 * Created on 18.04.2004
 */
package mekwars.server.campaign.pilot.skills;

import java.util.Vector;

import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;

/**
 * Pilot traits for use with moding the gaining of other traits
 *
 * @author Torren (Jason Tighe)
 */
public class TraitSkill extends SPilotSkill {

    public TraitSkill(int id) {
        super(id, "Trait", "TN");
        setDescription("Pilot traits for use with moding the gaining of other skills");
    }

    public TraitSkill() {
        // TODO: replace with ReflectionProvider
    }

    @Override
    public int getChance(int unitType, Pilot pilot) {
        if (pilot.getSkills().has(this)) {
            return 0;
        }

        String chance = String.format("chancefor%sfor%s", getAbbreviation(), Unit.getTypeClassDesc(unitType));

        SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(pilot.getCurrentFaction());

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
    public boolean choose(@Nullable Entity entity, Pilot pilot) {
        assignTrait(pilot);
        return true;
    }

    public void assignTrait(Pilot pilot) {
        int size = 0;
        String Trait;
        String faction = pilot.getCurrentFaction();

        // MWLogger.errLog("Trait Skill Faction: "+faction);
        Vector<String> traitNames = CampaignMain.campaignMain.getFactionTraits(faction);

        size = traitNames.size();

        // MWLogger.errLog("Trait Skill size: "+size);

        if (size < 1) {
            return;
        }

        if (size == 1) {
            Trait = traitNames.elementAt(0);
        } else {
            Trait = traitNames.elementAt(CampaignMain.campaignMain.getRandomNumber(size));
        }
        if (Trait.contains("*")) {
            pilot.setTraitName(Trait.substring(0, Trait.indexOf("*")));
        } else {
            pilot.setTraitName(Trait);
        }
    }
}
