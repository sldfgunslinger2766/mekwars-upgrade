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
 * MekWars - Copyright (C) 2007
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
import megamek.logging.MMLogger;

/**
 * Writes the data that a client sends about itself, such as the checksums of its programs, to the log of the server.
 */
public class SendClientDataCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(SendClientDataCommand.class);

    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        try {

            StringBuilder userData = new StringBuilder("USERDATA:");
            StringBuilder verifyData = new StringBuilder("File Info for " + Username + ": ");
            userData.append(Username);
            userData.append(";");

            int count = 0;

            while (command.hasMoreElements()) {
                if (count == 0) {
                    // what file we're running
                    verifyData.append(command.nextToken());
                } else if (count == 1) {
                    // SHA-256
                    verifyData.append("  SHA-256: " + command.nextToken());
                } else if (count == 2) {
                    // MegaMek SHA-256
                    verifyData.append("  MegaMek SHA-256: " + command.nextToken());
                } else {
                    userData.append(command.nextToken() + ";");
                }
                count++;
            }
            LOGGER.info(userData.toString());
            LOGGER.info(verifyData.toString());
        } catch (Exception ex) {
            //do nothing
        }
    }//end process

    @Override
    public int getExecutionLevel() {return 0;}

    @Override
    public void setExecutionLevel(int i) {}

    @Override
    public String getSyntax() {return syntax;}

}//end AttackFromReserveCommand
