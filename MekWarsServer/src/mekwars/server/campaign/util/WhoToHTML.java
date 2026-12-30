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

package mekwars.server.campaign.util;
import megamek.logging.MMLogger;

/**
 * Writes a web page that shows which players are online. The setting {@code HTMLWhoPath} says where.
 */
public class WhoToHTML {
    private static final MMLogger LOGGER = MMLogger.create(WhoToHTML.class);
    private java.util.HashMap<String, mekwars.server.campaign.util.WhoToHTML.DataEntry> players = null;
    private String outputPath;

    public WhoToHTML(String outputPath) {
        players = new java.util.HashMap<String, mekwars.server.campaign.util.WhoToHTML.DataEntry>();
        this.outputPath = outputPath;
    }

    public void addPlayer(mekwars.server.campaign.SPlayer p) {
        players.put(p.getName(), new mekwars.server.campaign.util.WhoToHTML.DataEntry(p));
    }

    public void outputHTML() {
        StringBuilder output = new StringBuilder();

        output.append("<!DOCTYPE html PUBLIC \"-//W3C//DTD HTML 4.01//EN\" \"http://www.w3.org/TR/html4/strict.dtd\">");
        output.append(
              "<head><meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\"><title>Who is Online</title>");
        output.append("<LINK href='mw_who.css' rel='stylesheet' type='text/css'></head><body>");
        output.append(
              "<div class='header'><div class='playerStatusHeader'>Status</div><div class='playerNameHeader'>Player</div></div>");

        java.util.Map<String, mekwars.server.campaign.util.WhoToHTML.DataEntry> pMap = new java.util.TreeMap<String, mekwars.server.campaign.util.WhoToHTML.DataEntry>(
              players);

        for (String s : pMap.keySet()) {
            output.append(pMap.get(s).getHTML());
        }

        output.append("<p class='footer'>" +
                            new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()) +
                            "</p>");
        output.append("</body>");

        // Now write it to a file

        try {
            java.io.FileWriter fw;
            java.io.BufferedWriter out;
            fw = new java.io.FileWriter(outputPath);
            out = new java.io.BufferedWriter(fw);
            out.write(output.toString());
            out.close();
            fw.close();
        } catch (java.io.IOException e) {
            // TODO Auto-generated catch block
            LOGGER.error("IOException in WhoToHTML");
            LOGGER.error(e, "");
        }

        return;
    }

    private static class DataEntry {
        private String html;

        public DataEntry(mekwars.server.campaign.SPlayer p) {
            setHTML(p.getName(), p.getDutyStatus(), p.getMyHouse().getAbbreviation());
        }

        private void setHTML(String name, int status, String houseName) {
            StringBuilder output = new StringBuilder();
            output.append("<div class='playerLine'><div class='playerStatus'><img src='");
            if (status == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
                output.append("fighting_colored.gif");
            } else {
                output.append("reserve_colored.gif");
            }
            output.append("'></div><div class='playerEntry'><span class='" + houseName + "player'>");
            output.append(name);
            output.append("</span></div></div>");
            html = output.toString();
        }

        public String getHTML() {
            return html;
        }
    }
}
