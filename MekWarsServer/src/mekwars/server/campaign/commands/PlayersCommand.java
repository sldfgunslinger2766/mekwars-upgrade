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

package mekwars.server.campaign.commands;

import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;

/**
 * Lists the players of all factions who are online, by their status. The setting {@code HideActiveStatus} decides
 * whether everybody can see who is active.
 */
public class PlayersCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

    //NOTE: There Are Problems WIth This Code and the display of MERCENARY PLAYERS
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

        String toSend = "";

        /*
         * Fighting players are always broken into a
         * separate grouping, so we'll do them first.
         */
        toSend += "<br><h2>Fighting Players:</h2><br>";
        for (House vh : CampaignMain.campaignMain.getData().getAllHouses()) {

            mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) vh;
            if (h.getFightingPlayers().size() > 0) {

                //alpha-sort the players
                java.util.TreeMap<String, mekwars.server.campaign.SPlayer> sortedPlayers = new java.util.TreeMap<String, mekwars.server.campaign.SPlayer>();
                sortedPlayers.putAll(h.getFightingPlayers());

                toSend += "<b>" + h.getColoredNameAsLink() + ":</b> ";
                for (mekwars.server.campaign.SPlayer currP : sortedPlayers.values()) {toSend += currP.getName() + ", ";}

                //strip the last comma
                toSend = toSend.substring(0, toSend.length() - 2) + "<br>";
            }
        }

        /*
         * Now, we care about whether or not activity status is
         * being hidden. If not, split reserve and active lists.
         */
        if (!(Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("HideActiveStatus")))) {

            toSend += ("<br><h2>Active Duty Players:</h2><br>");
            for (House vh : CampaignMain.campaignMain.getData().getAllHouses()) {

                mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) vh;
                if (h.getActivePlayers().size() > 0) {

                    //alpha-sort the players
                    java.util.TreeMap<String, mekwars.server.campaign.SPlayer> sortedPlayers = new java.util.TreeMap<String, mekwars.server.campaign.SPlayer>();
                    sortedPlayers.putAll(h.getActivePlayers());

                    toSend += ("<b>" + h.getColoredNameAsLink() + ":</b> ");
                    for (mekwars.server.campaign.SPlayer currP : sortedPlayers.values()) {toSend += (currP.getName() + ", ");}

                    //strip the last comma
                    toSend = toSend.substring(0, toSend.length() - 2) + "<br>";
                }
            }

            toSend += ("<br><h2>Reserve Duty Players:</h2><br>");
            for (House vh : CampaignMain.campaignMain.getData().getAllHouses()) {

                mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) vh;
                if (h.getReservePlayers().size() > 0) {

                    //alpha-sort the players
                    java.util.TreeMap<String, mekwars.server.campaign.SPlayer> sortedPlayers = new java.util.TreeMap<String, mekwars.server.campaign.SPlayer>();
                    sortedPlayers.putAll(h.getReservePlayers());
                    sortedPlayers.values().removeIf(SPlayer::isInvisible);
                    if (sortedPlayers.isEmpty()) {
                        continue;
                    }

                    toSend += ("<b>" + h.getColoredNameAsLink() + ":</b> ");
                    for (mekwars.server.campaign.SPlayer currP : sortedPlayers.values()) {
                        toSend += (currP.getName() + ", ");
                    }

                    //strip the last comma
                    toSend = toSend.substring(0, toSend.length() - 2) + "<br>";
                }
            }

        }//end if(split reserve and active)

        /*
         * Else, we're hiding the active status. Show Players who are online
         * in all houses, but not fighting. Italicize the active players in
         * the requestor's house.
         */
        else {

            java.util.TreeMap<String, mekwars.server.campaign.SPlayer> combinedTable;

            toSend += ("<br><h2>Online Players (Not Fighting):</h2><br>");
            for (House vh : CampaignMain.campaignMain.getData().getAllHouses()) {

                mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) vh;
                combinedTable = new java.util.TreeMap<String, mekwars.server.campaign.SPlayer>();
                combinedTable.putAll(h.getReservePlayers());
                combinedTable.putAll(h.getActivePlayers());
                combinedTable.values().removeIf(SPlayer::isInvisible);

                boolean playersFaction = h.equals(CampaignMain.campaignMain.getPlayer(Username).getMyHouse());
                boolean isAdmin = CampaignMain.campaignMain.getServer().isAdmin(Username);

                if (combinedTable.size() > 0) {

                    //add all players
                    toSend += ("<b>" + h.getColoredNameAsLink() + ":</b> ");
                    for (mekwars.server.campaign.SPlayer currP : combinedTable.values()) {

                        if ((playersFaction || isAdmin) &&
                                  currP.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
                            toSend += ("<i>" + currP.getName() + "</i>, ");
                        } else {toSend += (currP.getName() + ", ");}

                    }

                    //strip the last comma. send number of active players to mods and admins
                    toSend = toSend.substring(0, toSend.length() - 2);
                    if (isAdmin || playersFaction) {
                        toSend += " (Active: " + h.getActivePlayers().size() + ")<br>";
                    } else {toSend += "<br>";}
                }
            }

        }

        //send to the requestor
        CampaignMain.campaignMain.toUser("SM|" + toSend, Username, false);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end PlayersCommand
