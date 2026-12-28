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

package mekwars.server.campaign.commands.admin;

import megamek.logging.MMLogger;
import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;

public class SingASongCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(SingASongCommand.class);

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Song Name";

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

        String startHouse = "";
        String request = "";
        mekwars.server.campaign.SHouse faction = null;

        if (command.hasMoreTokens()) {request = command.nextToken();}

        if (command.hasMoreTokens()) {startHouse = command.nextToken();}

        if (request.equalsIgnoreCase("list")) {
            listSongs(Username);
            return;
        }

        String song = getSong(request);

        if (song == null) {
            listSongs(Username);
            return;
        }

        if (!startHouse.equals("")) {
            faction = CampaignMain.campaignMain.getHouseFromPartialString(startHouse, null);
        }

        CampaignMain.campaignMain.doSendToAllOnlinePlayers("AM:" +
                                                                 Username +
                                                                 " forces you all to sing " +
                                                                 request, true);
        java.util.StringTokenizer songLyrics = new java.util.StringTokenizer(song, "#");

        try {
            while (songLyrics.hasMoreTokens()) {
                String songLine = "";

                if (faction != null) {
                    for (mekwars.server.campaign.SPlayer player : faction.getAllOnlinePlayers().values()) {
                        if (player.getDutyStatus() < mekwars.server.campaign.SPlayer.STATUS_RESERVE) {continue;}
                        if (CampaignMain.campaignMain.getServer().isAdmin(player.getName())) {continue;}
                        if (player.getName().equalsIgnoreCase("Spork")) {continue;}
                        songLine = songLyrics.nextToken();
                        CampaignMain.campaignMain.doSendToAllOnlinePlayers(player.getName() + "|" + songLine,
                              true);
                        Thread.sleep(1000);
                    }
                }
                java.util.Iterator<House> factions = CampaignMain.campaignMain.getData()
                                                           .getAllHouses()
                                                           .iterator();
                while (factions.hasNext()) {
                    faction = (mekwars.server.campaign.SHouse) factions.next();
                    for (mekwars.server.campaign.SPlayer player : faction.getAllOnlinePlayers().values()) {
                        if (player.getDutyStatus() < mekwars.server.campaign.SPlayer.STATUS_RESERVE) {continue;}
                        if (CampaignMain.campaignMain.getServer().isAdmin(player.getName())) {continue;}
                        if (player.getName().equalsIgnoreCase("Spork")) {continue;}
                        songLine = songLyrics.nextToken();
                        CampaignMain.campaignMain.doSendToAllOnlinePlayers(player.getName() + "|" + songLine,
                              true);
                        Thread.sleep(1000);
                    }
                }

            }
        } catch (Exception ex) {

        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    public void listSongs(String user) {
        java.io.File songList = new java.io.File("./data/songs.txt");
        CampaignMain.campaignMain.toUser("SM|Current song List", user, false);
        CampaignMain.campaignMain.toUser("SM|teapot", user, false);
        java.io.BufferedReader dis = null;
        try {
            java.io.FileInputStream fis = new java.io.FileInputStream(songList);
            dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
            while (dis.ready()) {
                java.util.StringTokenizer song = new java.util.StringTokenizer(dis.readLine(), "|");
                CampaignMain.campaignMain.toUser("SM|" + song.nextToken(), user, false);
            }
        } catch (Exception ex) {
            //No song list found;
            return;
        } finally {
            try {
                dis.close();
            } catch (java.io.IOException e) {
                LOGGER.error(e, "");
            }
        }

    }

    public String getSong(String songName) {

        //default song of torcher --Torren
        String Song = "I'm a little teapot!#Short and Stout#Here is my handle#Here is my Spout#When I get all steamed up#Hear me shout!#Tip me over#And pour me out!";
        if (songName.equalsIgnoreCase("teapot")) {return Song;}
        java.io.File songList = new java.io.File("./data/songs.txt");
        java.io.BufferedReader dis = null;
        try {
            java.io.FileInputStream fis = new java.io.FileInputStream(songList);
            dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
            while (dis.ready()) {
                java.util.StringTokenizer song = new java.util.StringTokenizer(dis.readLine(), "|");
                if (song.nextToken().equalsIgnoreCase(songName)) {
                    Song = song.nextToken();
                    return Song;
                }
            }
        } catch (Exception ex) {
            return null;
        } finally {
            try {
                dis.close();
            } catch (java.io.IOException e) {
                LOGGER.error(e, "");
            }
        }

        return null;
    }

}
