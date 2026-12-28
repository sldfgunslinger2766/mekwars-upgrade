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
 * MekWars - Copyright (C) 2014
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
 *
 */
package mekwars.server.campaign.commands;

import mekwars.common.campaign.operations.Operation;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

public class GetOpsCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(GetOpsCommand.class);

    int accessLevel = 2;
    String syntax = "/getops [getall, md5, getsome#list]";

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

        if (command.hasMoreTokens()) {
            String cmd = command.nextToken();
            switch (cmd.toLowerCase()) {
                case "getall":
                    for (Operation o : CampaignMain.campaignMain.getOpsManager().getOperations().values()) {
                        CampaignMain.campaignMain.toUser("OP|add|" + o.getName() + "|" + o.getXmlString(),
                              Username,
                              false);
                    }
                    CampaignMain.campaignMain.toUser("OP|view", Username, false);
                    break;

                case "getsome":
                    java.util.Vector<Operation> opsToSend = new java.util.Vector<Operation>();
                    while (command.hasMoreTokens()) {
                        opsToSend.add(CampaignMain.campaignMain.getOpsManager()
                                            .getOperation(command.nextToken()));
                    }
                    for (Operation o : opsToSend) {
                        CampaignMain.campaignMain.toUser("OP|add|" + o.getName() + "|" + o.getXmlString(),
                              Username,
                              false);
                    }
                    CampaignMain.campaignMain.toUser("OP|view", Username, false);
                    break;

                case "md5":
                    java.io.File md5File = new java.io.File("./data/operations/opsmd5.txt");
                    if (!md5File.exists() || !hasSha256Checksums(md5File)) {
                        // Calculate SHA-256 checksums and write the file
                        java.io.FileWriter fw = null;
                        try {
                            fw = new java.io.FileWriter(md5File);
                            for (Operation o : CampaignMain.campaignMain.getOpsManager()
                                                     .getOperations()
                                                     .values()) {
                                java.security.MessageDigest md = null;
                                try {
                                    md = java.security.MessageDigest.getInstance("SHA-256");
                                } catch (java.security.NoSuchAlgorithmException e) {
                                    // TODO Auto-generated catch block
                                    e.printStackTrace();
                                }
                                byte[] array = md.digest(o.getXmlString().getBytes("UTF-8"));
                                StringBuffer sb = new StringBuffer();
                                for (int i = 0; i < array.length; ++i) {
                                    sb.append(Integer.toHexString((array[i] & 0xFF) | 0x100).substring(1, 3));
                                }
                                fw.write(o.getName() + "#" + sb.toString() + "\n");
                            }
                        } catch (java.io.IOException e) {
                            // TODO Auto-generated catch block
                            e.printStackTrace();
                        } finally {
                            try {
                                fw.close();
                            } catch (java.io.IOException e) {
                                // TODO Auto-generated catch block
                                e.printStackTrace();
                            }
                        }
                    }
                    // Now, send it to them
                    StringBuffer toReturn = new StringBuffer();
                    try {
                        java.io.FileInputStream in = new java.io.FileInputStream(md5File);
                        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(in));
                        try {
                            while (br.ready()) {
                                toReturn.append(br.readLine() + "#");
                            }
                            br.close();
                            in.close();
                        } catch (java.io.IOException ex) {

                        }
                    } catch (java.io.FileNotFoundException e) {
                        // TODO Auto-generated catch block
                        LOGGER.error(e, "");
                    }
                    CampaignMain.campaignMain.toUser("OP|md5|" + toReturn.toString(), Username, false);

                    break;

                default:
                    CampaignMain.campaignMain.toUser("AM: invalid syntax, use: " + getSyntax(), Username, true);
                    break;
            }
        } else {
            CampaignMain.campaignMain.toUser("AM: invalid syntax, use: " + getSyntax(), Username, true);
        }
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    @Override
    public String getSyntax() {return syntax;}

    private static boolean hasSha256Checksums(java.io.File file) {
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("#");
                if ((parts.length != 2) || !parts[1].matches("[a-fA-F0-9]{64}")) {
                    return false;
                }
            }
            return true;
        } catch (java.io.IOException exception) {
            return false;
        }
    }

}
