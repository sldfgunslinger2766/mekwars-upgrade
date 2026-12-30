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

package mekwars.server.campaign.commands.leader;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

/**
 * Lets a leader mute a player of the same faction in the chat, or end this.
 */
public class FactionLeaderMuteCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(FactionLeaderMuteCommand.class);

    int accessLevel = CampaignMain.campaignMain.getIntegerConfig("factionLeaderLevel");
    String syntax = "";

    @Override
    public String getSyntax() {return syntax;}

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access level check
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        mekwars.server.campaign.SPlayer leader = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SPlayer p = null;

        try {
            p = CampaignMain.campaignMain.getPlayer(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper command. Try: /c factionleadermute#PlayerName",
                  Username,
                  true);
            return;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Couldn't find a player with that name.", Username, true);
            return;
        }

        if (!leader.getMyHouse().getName().equalsIgnoreCase(p.getMyHouse().getName())) {
            CampaignMain.campaignMain.toUser("AM:You are not in the same faction as " +
                                                   p.getName() +
                                                   ". You may not mute them!", Username, true);
            return;
        }


        java.util.Vector<String> factionIgnores = CampaignMain.campaignMain.getServer()
                                                        .getFactionLeaderIgnoreList();

        //do the actual mute
        if (factionIgnores.indexOf(p.getName()) == -1) {
            factionIgnores.add(p.getName());
            //server.MWLogger.modLog(Username + " faction muted " + p.getName());
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " faction muted " + p.getName());
            CampaignMain.campaignMain.getServer()
                  .sendChat(Username + " muted " + p.getName() + " (faction mute).");
        } else { //unmute
            factionIgnores.remove(p.getName());
            LOGGER.info(Username + " faction unmuted " + p.getName());
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " faction unmuted " + p.getName());
            CampaignMain.campaignMain.getServer()
                  .sendChat(Username + " unmuted " + p.getName() + " (faction mute).");
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
