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
 * MekWars - Copyright (C) 2005
 *
 * Original author - nmorris (urgru@users.sourceforge.net)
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
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;


/**
 * Adds a pilot trait with its skills to a faction, or to the common traits, or replaces the trait of that name. The
 * administrator must confirm this with {@code CONFIRM}.
 */
public class AddTraitCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AddTraitCommand.class);

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Faction#TraitName#Skill$Skill$Skill$Skill";

    @Override
    public String getSyntax() {return syntax;}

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

        //Syntax AddTrait Faction#TraitName#SkillList($)


        String faction = "common";
        String traitName = "none";
        String skillList = "";
        String confirmString = "";

        try {
            faction = command.nextToken();
            traitName = command.nextToken();
            skillList = command.nextToken();
            confirmString = command.nextToken();
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }

        //MWLogger.errLog("faction: "+faction+" Trait: "+traitName+" skills: "+skillList+" Confirm: "+confirmString);

        if (!confirmString.equals("CONFIRM")) {return;}

        java.util.Vector<String> traits = CampaignMain.campaignMain.getFactionTraits(faction.toLowerCase());

        for (int pos = 0; pos < traits.size(); pos++) {
            java.util.StringTokenizer traitToken = new java.util.StringTokenizer(traits.elementAt(pos), "*");
            if (traitName.equalsIgnoreCase(traitToken.nextToken())) {
                traits.removeElementAt(pos);
                traits.add(traitName + "*" + skillList);
                CampaignMain.campaignMain.toUser("Trait " +
                                                       traitName +
                                                       " has been added with skills " +
                                                       skillList +
                                                       ".", Username, true);
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " has added trait " + traitName + " with skills " + skillList + ".");
                CampaignMain.campaignMain.saveFactionTraits(faction, traits);
                return;
            }
        }
        traits.add(traitName + "*" + skillList);
        CampaignMain.campaignMain.saveFactionTraits(faction, traits);
        CampaignMain.campaignMain.toUser("Trait " + traitName + " has been added with skills " + skillList + ".",
              Username,
              true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has added trait " + traitName + " with skills " + skillList + ".");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}
