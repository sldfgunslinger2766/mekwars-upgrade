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
 * Original author - Jason Tighe (torren@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.server.campaign.commands.admin;

import mekwars.server.campaign.CampaignMain;

/**
 * Creates an army for a player from the units of a MUL file in {@code data/armies}.
 */
public class CreateArmyFromMulCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;

    String syntax = "Filename#Army Name#[Target Player]";

    @Override
    public String getSyntax() {
        return syntax;
    }

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        // access level check
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser(
                  "AM:Insufficient access level for command. Level: "
                        + userLevel + ". Required: " + accessLevel + ".",
                  Username, true);
            return;
        }

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        String filename;
        String armyname;

        try {
            filename = command.nextToken();
            armyname = command.nextToken();
            if (command.hasMoreTokens()) {p = CampaignMain.campaignMain.getPlayer(command.nextToken());}
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Syntax Error: /createarmyfrommul " + syntax, Username);
            return;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("Unable to find target player", Username);
            return;
        }

        if (p.getArmies().size() >= CampaignMain.campaignMain.getIntegerConfig("MaxLancesPerPlayer")) {
            CampaignMain.campaignMain.toUser(p.getName() + " has too many armies already!", Username);
            return;
        }

        if (!new java.io.File("./data/armies").exists()) {
            CampaignMain.campaignMain.toUser("directory ./data/armies does not exist", Username);
            new java.io.File("./data/armies").mkdir();
            return;
        }

        java.util.Vector<mekwars.server.campaign.SUnit> units = new java.util.Vector<mekwars.server.campaign.SUnit>(1, 1);
        units.addAll(mekwars.server.campaign.SUnit.createMULUnits(filename));

        mekwars.server.campaign.SArmy army = new mekwars.server.campaign.SArmy(p.getName());

        army.setID(p.getFreeArmyId());
        army.setName(armyname);
        for (mekwars.server.campaign.SUnit cm : units) {
            cm.setProducer("Mul Army Unit " + armyname);
            p.addUnit(cm, true);
            army.addUnit(cm);
        }
        p.getArmies().add(army);
        army.getBV();
        army.setOpForceSize(army.getAmountOfUnits());

        CampaignMain.campaignMain.toUser("PL|SAD|" + army.toString(true, "%"), p.getName(), false);
        CampaignMain.campaignMain.toUser("army created: " + armyname, p.getName(), true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has created an army from file " + filename);

    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }
}
