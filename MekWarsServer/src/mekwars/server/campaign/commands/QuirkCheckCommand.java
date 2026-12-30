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

package mekwars.server.campaign.commands;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

//@salient a command to make sure hosts are using same quirk files
/**
 * Compares the quirk files of a player who hosts a battle with those of the server, and warns the player if they
 * differ. The client sends the lengths of its files.
 */
public class QuirkCheckCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(QuirkCheckCommand.class);
    int accessLevel = 0;
    String syntax = "/c quirkCheck#canon#custom";
    private mekwars.server.campaign.SPlayer player;
    private String username;
    private int userLevel;
    private long clientCanonQuirkLength;
    private long clientCustomQuirkLength;
    private boolean enableQuirks;

    @Override
    public void process(java.util.StringTokenizer command, String Username) {
        username = Username;

        initVars();

        if (checkAccess() == false) {return;}

        if (command.hasMoreTokens() == false) {
            player.toSelf("AM:Missing Quirk File Lengths. Syntax: " + syntax);
            return;
        } else {clientCanonQuirkLength = Long.parseLong(command.nextToken());}

        if (command.hasMoreTokens() == false) {
            player.toSelf("AM:Missing Custom Quirk File Length. Syntax: " + syntax);
            return;
        } else {clientCustomQuirkLength = Long.parseLong(command.nextToken());}

        compareLengths();
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

    private void initVars() {
        enableQuirks = CampaignMain.campaignMain.getBooleanConfig("EnableQuirks");
        player = CampaignMain.campaignMain.getPlayer(username);
        userLevel = CampaignMain.campaignMain.getServer().getUserLevel(username);
    }

    private boolean checkAccess() {
        if (accessLevel != 0) {
            if (userLevel < getExecutionLevel()) {
                player.toSelf("AM:Insufficient access level. Level: " + userLevel + ". Required: " + accessLevel + ".");
                return false;
            }
        }

        if (enableQuirks == false) {
            player.toSelf("AM:Quirks have been disabled, the SO does NOT like fun.");
            return false;
        }

        return true;
    }

    private void compareLengths() {
        if (clientCanonQuirkLength == 0L) {
            player.toSelf("AM: canon quirk file is missing!");
            LOGGER.info(username + " is missing canon quirk file on client!");
            return;
        }

        if (clientCustomQuirkLength == 0L) {
            player.toSelf("AM: canon quirk file is missing!");
            LOGGER.info(username + " is missing canon quirk file on client!");
            return;
        }

        java.io.File canon = new java.io.File("data" + java.io.File.separator + "canonUnitQuirks.xml");
        java.io.File custom = new java.io.File("data" +
                                                     java.io.File.separator +
                                                     "mmconf" +
                                                     java.io.File.separator +
                                                     "unitQuirksOverride.xml");
        long serverCanonQuirkLength = canon.length(); // returns 0L if does not exist
        long serverCustomQuirkLength = custom.length();

        if (serverCanonQuirkLength != clientCanonQuirkLength || serverCustomQuirkLength != clientCustomQuirkLength) {
            CampaignMain.campaignMain.doSendModMail(username,
                  " is hosting with quirk files that do not match server!");
            LOGGER.error(username + " is hosting with quirk files that do not match server!");
            CampaignMain.campaignMain.doSendErrLog(username +
                                                         " is hosting with quirk files that do not match server!");
            player.toSelf("AM: Your files do not match the server, run autoupdate before hosting a match!");
        }

        //player.toSelf("AM: DEBUG: " + serverCanonQuirkLength + clientCanonQuirkLength + serverCustomQuirkLength + clientCustomQuirkLength);
    }
}
