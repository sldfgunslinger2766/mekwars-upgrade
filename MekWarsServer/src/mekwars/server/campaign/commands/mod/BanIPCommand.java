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

package mekwars.server.campaign.commands.mod;


import mekwars.server.campaign.CampaignMain;

/**
 * Ban a specific IP for a period of time. Banning by name while a player is online automatically bans the IP he is
 * connected from, but if he is banned while offline an explicit banip must be used because /c ban detects the player's
 * IP as "localhost."
 * <p>
 * Note that banip will NOT disconnect any player's currently online from the targetted address. Always use /c ban for
 * online players.
 * <p>
 * Syntax  /c banip#address#duration
 */
public class BanIPCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Type banip with no arguments for syntax";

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

        long minute = 60000;
        long hour = minute * 60;
        long day = hour * 24;
        long week = day * 7;
        long month = day * 30;
        long year = day * 365;
        long howlong = year;

        String timeName = "minutes";
        String toKill = "";
        String banTime = "";

        //make sure that the an acceptably formatted ip was sent
        java.net.InetAddress ip = null;
        try {

            toKill = command.nextToken().trim();//ip to ban
            ip = java.net.InetAddress.getByName(toKill);
            if (ip.equals(java.net.InetAddress.getLocalHost())) {
                CampaignMain.campaignMain.toUser("AM:You may not ban the localhost.", Username);
                return;
            }

            //check length of the ban, which is one year if no time is given.
            banTime = command.hasMoreTokens() ? command.nextToken() : "1y";
            if (banTime.equalsIgnoreCase("perm")) {
                howlong = Long.MAX_VALUE / 1000;
                timeName = "permanently";
            } else {

                String banValue = banTime.substring(banTime.length() - 1);

                if (banValue.trim().equalsIgnoreCase("h")) {
                    howlong = Long.parseLong(banTime.substring(0, banTime.length() - 1)) * hour;
                    if (howlong / hour == 1) {timeName = "for 1 hour";} else {
                        timeName = "for " + Long.toString(howlong / hour) + " hours";
                    }
                } else if (banValue.trim().equalsIgnoreCase("d")) {
                    howlong = Long.parseLong(banTime.substring(0, banTime.length() - 1)) * day;
                    if (howlong / day == 1) {timeName = "for 1 day";} else {
                        timeName = "for " + Long.toString(howlong / day) + " days";
                    }
                } else if (banValue.trim().equalsIgnoreCase("w")) {
                    howlong = Long.parseLong(banTime.substring(0, banTime.length() - 1)) * week;
                    if (howlong / week == 1) {timeName = "for 1 week";} else {
                        timeName = "for " + Long.toString(howlong / week) + " weeks";
                    }
                } else if (banValue.trim().equalsIgnoreCase("m")) {
                    howlong = Long.parseLong(banTime.substring(0, banTime.length() - 1)) * month;
                    if (howlong / month == 1) {timeName = "for 1 month";} else {
                        timeName = "for " + Long.toString(howlong / month) + " months";
                    }
                } else if (banValue.trim().equalsIgnoreCase("y")) {
                    howlong = Long.parseLong(banTime.substring(0, banTime.length() - 1)) * year;
                    if (howlong / year == 1) {timeName = "for 1 year";} else {
                        timeName = "for " + Long.toString(howlong / year) + " years";
                    }
                } else {
                    howlong = Long.parseLong(banTime) * minute;
                    if (howlong / minute == 1) {timeName = "for 1 minute";} else {
                        timeName = "for " + Long.toString(howlong / minute) + " minutes";
                    }
                }
            }//end else(not perm)

        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Incorrect Syntax: Syntax is as follows<br>/c banip ip#time" +
                                                   "<br>Please note the time argument can be left off and will default to 1 year" +
                                                   "<br>also note that the time argument can be made in different ways" +
                                                   "<br>/c banip X.X.X.X#10 (address is banned for 10 mins)" +
                                                   "<br>/c banip X.X.X.X#10h (address is banned for 10 hours)" +
                                                   "<br>/c banip X.X.X.X#10d (address is banned for 10 days)" +
                                                   "<br>/c banip X.X.X.X#10w (address is banned for 10 weeks)" +
                                                   "<br>/c banip X.X.X.X#10m (address is banned for 10 months)" +
                                                   "<br>/c banip X.X.X.X#10y (address is banned for 10 years)" +
                                                   "<br>/c banip X.X.X.X#perm (address is banned for a very long time)",
                  Username);
            return;
        }

        long until = System.currentTimeMillis() + howlong;
        CampaignMain.campaignMain.getServer().getBanIps().put(ip, until);

        CampaignMain.campaignMain.getServer().bansUpdate();
        //MWLogger.modLog(Username + " banned " + toKill + " " +timeName+".");
        CampaignMain.campaignMain.getServer().sendChat(Username + " banned " + toKill + " " + timeName + ".");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}//end banipcommand.java
