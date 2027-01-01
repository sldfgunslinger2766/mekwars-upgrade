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

package mekwars.server.campaign.commands;

import java.util.function.UnaryOperator;

import mekwars.common.Unit;
import mekwars.common.campaign.pilot.PilotUpgradeCost;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.SPilotSkills;
import mekwars.server.campaign.pilot.skills.AstechSkill;
import mekwars.server.campaign.pilot.skills.EdgeSkill;
import mekwars.server.campaign.pilot.skills.SPilotSkill;

/**
 * Takes a skill or an upgrade away from a pilot. The pilot gets a part of its cost back as experience.
 */
public class DemotePilotCommand implements Command {

    int accessLevel = 0;
    String syntax = "demotepilot#unitid#skill";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        if (accessLevel != 0) {
            int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
            if (userLevel < getExecutionLevel()) {
                CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                       userLevel +
                                                       ". Required: " +
                                                       accessLevel +
                                                       ".", Username, true);
                return;
            }
        }

        mekwars.server.campaign.SUnit unit;
        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        String skill;
        double cost = 0;
        SPilot pilot;
        SPilotSkill ps = null;

        if (!player.getMyHouse().getBooleanConfig("PlayersCanBuyPilotUpgrades")) {
            return;
        }

        if (!player.getMyHouse().getBooleanConfig("PlayersCanSellPilotUpgrades")) {
            return;
        }

        try {
            unit = player.getUnit(Integer.parseInt(command.nextToken()));
            skill = command.nextToken();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c " + syntax, Username);
            return;
        }

        if (unit == null) {
            CampaignMain.campaignMain.toUser("AM:Cannot find that unit!", Username);
            return;
        }

        if (unit.hasVacantPilot()) {
            CampaignMain.campaignMain.toUser("AM:Unit " + unit.getModelName() + " has no pilot to promote!",
                  Username);
            return;
        }

        pilot = (SPilot) unit.getPilot();
        UnaryOperator<String> settings = player.getMyHouse()::getConfig;

        if (skill.trim().length() < 1) {
            CampaignMain.campaignMain.toUser("AM:A skill needs to be provided", Username, true);
            return;
        }

        // the same check as in PromotePilotCommand
        boolean isInArmy = player.getArmies().stream().anyMatch(army -> army.isUnitInArmy(unit));
        if (isInArmy && (player.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_RESERVE)) {
            CampaignMain.campaignMain.toUser(
                  "AM:Your pilot is on patrol or fighting and needs to return to base before losing a skill.",
                  Username,
                  true);
            return;
        }

        ps = SPilotSkills.getPilotSkill(skill);
        if (ps == null) {
            CampaignMain.campaignMain.toUser("AM:There is no skill " + skill + ".", Username, true);
            return;
        }

        if (!pilot.getSkills().has(ps)) {
            CampaignMain.campaignMain.toUser("AM:" + pilot.getName() + " does not have " + ps.getName() + ".",
                  Username,
                  true);
            return;
        }

        skill = ps.getName();
        if (pilot.getSkills().has(ps.getId()) && pilot.getSkills().getPilotSkill(ps.getId()).getLevel() >= 0) {
            if (ps.getId() == PilotSkill.AsTechSkillID) {

                ps = (SPilotSkill) pilot.getSkills().getPilotSkill(PilotSkill.AsTechSkillID);
                cost = player.getMyHouse()
                             .getIntegerConfig("chancefor" +
                                                     ps.getAbbreviation() +
                                                     "for" +
                                                     Unit.getTypeClassDesc(unit.getType()));
                cost = PilotUpgradeCost.forAbility((int) cost, ps.getLevel() + 1, settings);
            } else if (ps.getId() == PilotSkill.EdgeSkillID) {
                ps = (SPilotSkill) pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID);
                cost = player.getMyHouse()
                             .getIntegerConfig("chancefor" +
                                                     ps.getAbbreviation() +
                                                     "for" +
                                                     Unit.getTypeClassDesc(unit.getType()));
                cost = PilotUpgradeCost.forAbility((int) cost, ps.getLevel(), settings);
            } else {
                CampaignMain.campaignMain.toUser("AM:Your pilot already has that skill!", Username);
                return;
            }
        } else {
            cost = player.getMyHouse()
                         .getIntegerConfig("chancefor" +
                                                 ps.getAbbreviation() +
                                                 "for" +
                                                 Unit.getTypeClassDesc(unit.getType()));
            cost = PilotUpgradeCost.forAbility((int) cost, 1, settings);
        }

        cost *= player.getMyHouse().getDoubleConfig("PilotUpgradeSellBackPercent");

        if (ps instanceof EdgeSkill) {
            if (((EdgeSkill) ps).getLevel() > 1) {
                ((EdgeSkill) ps).setLevel(ps.getLevel() - 1);
            } else {
                (ps).removeFromPilot(pilot);
            }
        } else if (ps instanceof AstechSkill) {
            // unlike Edge, Astech begins with level 0
            if (((AstechSkill) ps).getLevel() > 0) {
                ((AstechSkill) ps).setLevel(ps.getLevel() - 1);
            } else {
                (ps).removeFromPilot(pilot);
            }
        } else {
            (ps).removeFromPilot(pilot);
        }

        boolean isPaidWithSupportPoints = PilotUpgradeCost.isPaidWithSupportPoints(settings);
        if (isPaidWithSupportPoints) {
            player.addSupportPoints((int) cost);
        } else {
            pilot.setExperience(pilot.getExperience() + (int) cost);
        }

        unit.setPilot(pilot);
        player.setSave();

        CampaignMain.campaignMain.toUser("AM:Skill " +
                                               skill +
                                               " removed from pilot " +
                                               pilot.getName() +
                                               " for " +
                                               (int) cost +
                                               (isPaidWithSupportPoints ? " SP." : " exp."), Username);
        CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(), Username, false);

        // correct the BV of any army which contains the unit
        for (mekwars.server.campaign.SArmy army : player.getArmies()) {
            if (army.isUnitInArmy(unit)) {
                army.setBV(0);
                CampaignMain.campaignMain.toUser("PL|SAD|" + army.toClientText("%"), player.getName(), false);
                CampaignMain.campaignMain.getOpsManager().checkOperations(army, true);
            }
        }
    }// end process()

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    @Override
    public String getSyntax() {
        return syntax;
    }

}
