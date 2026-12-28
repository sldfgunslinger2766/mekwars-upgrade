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
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.CampaignMain;

//import mekwars.common.Unit;

/**
 * Reduces the bay-consume of the unit.
 *
 * @author Helge Richter
 */
public class EdgeSkill extends SPilotSkill {

    boolean edge_when_tac = true;
    boolean edge_when_ko = true;
    boolean edge_when_headhit = true;
    boolean edge_when_explosion = true;

    public EdgeSkill(int id) {
        super(id, "Edge", "ED");
        setDescription("Allows Pilot to reroll 1 roll(per level) per game.");
    }

    public EdgeSkill() {
        // TODO: Remove when no longer necessary
    }

    @Override
    public void modifyPilot(Pilot p) {
        p.addMegaMekOption(new MegaMekPilotOption("edge", true));
    }

    @Override
    public void addToPilot(Pilot pilot) {
        // this.setLevel(1);
        pilot.getSkills().add(this);
    }

    @Override
    public boolean isMeantFor(int unitType) {
        return unitType == Unit.MEK;
    }

    @Override
    public int getChance(int unitType, Pilot p) {

        if (!isMeantFor(unitType)) {
            return 0;
        }

        if (p.getSkills().has(PilotSkill.EdgeSkillID) &&
                  (p.getSkills().getPilotSkill(PilotSkill.EdgeSkillID).getLevel() >=
                         CampaignMain.campaignMain.getIntegerConfig("MaxEdgeChanges"))) {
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
        return CampaignMain.campaignMain.getIntegerConfig("EdgeBaseBVMod");
    }

    @Override
    public int getBVMod(Entity unit, mekwars.server.campaign.pilot.SPilot p) {
        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(p.getCurrentFaction());

        if (house != null) {
            return house.getIntegerConfig("EdgeBaseBVMod");
        }
        return CampaignMain.campaignMain.getIntegerConfig("EdgeBaseBVMod");
    }

    /**
     * @param level The level to set.
     */
    @Override
    public void setLevel(int level) {

        if (level < 1) {
            super.setLevel(1);
        } else {
            super.setLevel(level);
        }
    }

    public boolean getTac() {
        return edge_when_tac;
    }

    public void setTac(boolean value) {
        edge_when_tac = value;
    }

    public boolean getKO() {
        return edge_when_ko;
    }

    public void setKO(boolean value) {
        edge_when_ko = value;
    }

    public boolean getHeadHit() {
        return edge_when_headhit;
    }

    public void setHeadHit(boolean value) {
        edge_when_headhit = value;
    }

    public boolean getExplosion() {
        return edge_when_explosion;
    }

    public void setExplosion(boolean value) {
        edge_when_explosion = value;
    }
}
