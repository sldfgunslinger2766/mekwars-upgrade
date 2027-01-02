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
 * MekWars - Copyright (C) 2006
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

package mekwars.server.campaign.commands;
import java.nio.file.Path;
import java.util.ResourceBundle;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.util.FirstAdministrator;
import mekwars.server.util.MWPasswd;


/**
 * Moving the Register command from MWServ into the normal command structure.
 * <p>
 * Syntax  /c Register#Name,Password
 */
public class RegisterCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(RegisterCommand.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");
    private static final int SHORTEST_PASSWORD = FirstAdministrator.SHORTEST_PASSWORD;
    private static final int LONGEST_PASSWORD = FirstAdministrator.LONGEST_PASSWORD;
    private static final Path DATA = Path.of("data");

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        /*
         * Never check access level for register, but DO check
         * to ensure that a player is enrolled in the campaign.
         */
        if (CampaignMain.campaignMain.getPlayer(Username) == null) {
            CampaignMain.campaignMain.toUser(
                  "<font color=\"navy\"><br>---<br>You must have a campaign account in order to register a nickname. [<a href=\"MEKWARS/c enroll\">Click to get started</a>]<br>---<br></font>",
                  Username,
                  true);
            return;
        }

        try {
            java.util.StringTokenizer str = new java.util.StringTokenizer(command.nextToken(), ",");
            String regname = "";
            String pw = "";
            mekwars.server.campaign.SPlayer player = null;

            try {
                regname = str.nextToken().trim().toLowerCase();
                pw = str.nextToken();
            } catch (Exception ex) {
                LOGGER.error("Failure to register: " + regname);
                return;
            }

            if (!regname.equalsIgnoreCase(Username)) {
                CampaignMain.campaignMain.toUser(
                      "AM:You may only register your own nickname.",
                      Username,
                      true);
                return;
            }


            //Check to see if the Username is already registered
            boolean regged = false;
            try {
                //MWPasswd.getRecord(regname, null);
                player = CampaignMain.campaignMain.getPlayer(regname);
                if (player.getPassword() != null && player.getPassword().access >= 2) {regged = true;}
            } catch (Exception ex) {
                //Username already registered, ignore error.
                //MWLogger.errLog(ex);
                regged = true;
            }

            if (regged && !CampaignMain.campaignMain.getServer().isAdmin(Username)) {
                CampaignMain.campaignMain.toUser("AM:Nickname \"" + regname + "\" is already registered!",
                      Username);
                //MWLogger.modLog(Username + " tried to register the nickname \"" + regname + "\", which was already registered.");
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " tried to register the nickname \"" + regname + "\", which was already registered.");
                return;
            }

            //check passwd length
            if ((pw.length() < SHORTEST_PASSWORD) || (pw.length() > LONGEST_PASSWORD)) {
                CampaignMain.campaignMain.toUser("AM:Passwords must be between 4 and 10 characters!", Username);
                return;
            }

            // the operator has named the first administrator in the server creation wizard
            FirstAdministrator administrator = FirstAdministrator.read(DATA);
            boolean isFirstAdministrator = (administrator != null) && administrator.hasName(regname);
            if (isFirstAdministrator && !administrator.hasPassword(pw)) {
                LOGGER.info("Wrong password for the name of the first administrator: {}", regname);
                CampaignMain.campaignMain.toUser("AM:" + MESSAGES.getString("register.administrator.password"), Username);
                return;
            }

            //change userlevel
            int level = -1;
            if (isFirstAdministrator || CampaignMain.campaignMain.getServer().isAdmin(Username)) {
                MWPasswd.writeRecord(regname, mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN, pw);
                level = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
            } else {
                MWPasswd.writeRecord(regname, mekwars.server.MWChatServer.auth.IAuthenticator.REGISTERED, pw);
                level = mekwars.server.MWChatServer.auth.IAuthenticator.REGISTERED;
            }

            if (isFirstAdministrator) {
                // the player is saved with the new password already
                FirstAdministrator.delete(DATA);
            }

            //send the userlevel change to all players
            CampaignMain.campaignMain.getServer().getClient(regname).setAccessLevel(level);
            CampaignMain.campaignMain.getServer().getUser(regname).setLevel(level);
            CampaignMain.campaignMain.getServer().sendRemoveUserToAll(regname, false);
            CampaignMain.campaignMain.getServer().sendNewUserToAll(regname, false);

            if (player != null) {
                CampaignMain.campaignMain.doSendToAllOnlinePlayers("PI|DA|" +
                                                                         CampaignMain.campaignMain.getPlayerUpdateString(
                                                                               player), false);
            }

            //acknowledge registration
            CampaignMain.campaignMain.toUser("AM:\"" + regname + "\" successfully registered.", Username);
            if (isFirstAdministrator) {
                CampaignMain.campaignMain.toUser("AM:" + MESSAGES.getString("register.administrator.done"), Username);
            }
            LOGGER.info("New nickname registered: " + regname);
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  "New nickname registered: " + regname + " by: " + Username);

        } catch (Exception e) {
            LOGGER.error(e, "");
            LOGGER.error("^ Not supposed to happen! ^");
            LOGGER.error(e, "");
            LOGGER.error("Not supposed to happen");
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
