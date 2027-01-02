/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.server.campaign.commands;


import java.nio.file.Path;
import java.util.ResourceBundle;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.PlayerNames;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SinglePlayerFactions;
import mekwars.server.campaign.chaos.SupportEconomy;
import mekwars.server.campaign.saves.PlayerFiles;
import mekwars.server.util.FirstAdministrator;

/**
 * Signs up a new player for the campaign, who starts in the training faction.
 */
public class EnrollCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(EnrollCommand.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");

    private static final Path DATA = Path.of("data");

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        /*
         * Never check access level for Enroll.
         */

        String refusal = PlayerNames.getRefusal(Username);
        if (refusal != null) {
            CampaignMain.campaignMain.toUser("AM:" + refusal, Username, true);
            return;
        }

        //make sure the player isn't alread enrolled
        if (CampaignMain.campaignMain.getHouseForPlayer(Username) != null) {
            CampaignMain.campaignMain.toUser("AM:You are already enrolled in the campaign. Nice try though.",
                  Username,
                  true);
            return;
        }

        // a new account would replace the one that cannot be read
        if (PlayerFiles.isLocked(Username)) {
            CampaignMain.campaignMain.toUser(PlayerFiles.getText("locked"), Username, true);
            return;
        }

        //this shouldn't ever happen, but still needs to be checked ...
        mekwars.server.campaign.SHouse h = CampaignMain.campaignMain.getHouseFromPartialString(
              CampaignMain.campaignMain.getConfig("NewbieHouseName"), null);
        if (h == null) {
            CampaignMain.campaignMain.toUser("AM:Training faction is null. Contact an admin immediately.",
                  Username,
                  true);
            return;
        }

        //cast the house into a newbie house
        mekwars.server.campaign.NewbieHouse nh = null;
        if (h instanceof mekwars.server.campaign.NewbieHouse) {nh = (mekwars.server.campaign.NewbieHouse) h;}

        if (nh == null) {
            CampaignMain.campaignMain.toUser(
                  "AM:Named training faction is not a NewbieHouse. Contact an admin immediately.",
                  Username,
                  true);
            return;
        }

        /*
         * break outs passed. enroll the player in a newbie faction,
         * give him some units, give him some money, and send him a
         * pleasant welcome msg.
         */
        mekwars.server.campaign.SPlayer newPlayer = new mekwars.server.campaign.SPlayer();
        newPlayer.setName(Username);
        newPlayer.setMyHouse(nh);

        String unitInfo = nh.getNewSOLUnits(newPlayer, null);
        newPlayer.addMoney(SupportEconomy.getClassicPrice(CampaignMain.campaignMain.getIntegerConfig("PlayerBaseMoney")));
        newPlayer.addReward(CampaignMain.campaignMain.getIntegerConfig("PlayerBaseRP"));  //@Salient adding option to give new player RP
        newPlayer.addInfluence(CampaignMain.campaignMain.getIntegerConfig("PlayerBaseFlu")); //@Salient adding option to give new player Flu

        String result = ("AM:<font color=\"navy\">WELCOME TO MEKWARS!</font>"
                                         +
                                         "<br><br>You've been assigned to " +
                                         nh.getNameAsLink() +
                                         ", "
                                         +
                                         "a training faction. Take some time here to learn about the server rules, "
                                         +
                                         "the unique qualities of the factions that you may join, and the software "
                                         +
                                         "in general. If you're looking for helpful hints, many servers include "
                                         +
                                         "a short <b>New Player Guide</b>. Most have active forums. All have veteran "
                                         +
                                         "players, moderators and admins willing to help new folks learn the ropes.<br><br>"
                                         +
                                         "You've been assigned a starting force: " +
                                         unitInfo +
                                         ".<br><br>Have fun!"
                                         +
                                         "</font><br>");
        CampaignMain.campaignMain.toUser(result, Username, true);

        if (CampaignMain.campaignMain.getServer().getUserLevel(Username) <
                  mekwars.server.MWChatServer.auth.IAuthenticator.REGISTERED) {
            CampaignMain.campaignMain.toUser(
                  "AM:<font color=\"navy\"><br>---<br>NOTE: Your account will not be password protected until you [<a href=\"MWREG\">register</a>] your nickname.<br>---<br></font>",
                  Username,
                  true);
        }

        CampaignMain.campaignMain.doLoginPlayer(Username);
        registerAdministrator(Username, DATA);
        if (SinglePlayerFactions.isSinglePlayerServer()) {
            CampaignMain.campaignMain.toUser("AM:" + MESSAGES.getString("faction.howToFound"), Username, true);
        }

        //tell the mods and add to the IP log
        java.net.InetAddress ip = CampaignMain.campaignMain.getServer().getIP(Username);
        //MWLogger.modLog(Username + " enrolled in the campaign (IP: " + ip + ").");
        LOGGER.info("ENROLL: " + Username + " IP: " + ip);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " enrolled in the campaign (IP: " + ip + ").");

    }//end process()

    /**
     * Registers the administrator of the server creation wizard, who has signed on with the right password, or would not
     * be here. Call this after the login: it reads the player from their file, so the object from before the login is not
     * the one that the server saves later.
     *
     * @param username the name of the player
     * @param data     the data folder of the server
     */
    static void registerAdministrator(String username, Path data) {
        FirstAdministrator administrator = FirstAdministrator.read(data);
        boolean isAdministrator = (administrator != null) && administrator.hasName(username)
                                        && CampaignMain.campaignMain.getServer().isAdmin(username);
        SPlayer player = isAdministrator ? CampaignMain.campaignMain.getPlayer(username) : null;
        if (player != null) {
            administrator.register(player, data);
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end EnrollCommand
