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
 * MekWars - Copyright (C) 2005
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

package mekwars.server.dataProvider.commands;

import megamek.logging.MMLogger;
import mekwars.common.CampaignData;
import mekwars.common.persistence.BinWriter;

/**
 * Command which calcaulates and returns the timestamp of the current OpList.txt file.
 */
public class OpListTimestamp implements mekwars.server.dataProvider.ServerCommand {
    private static final MMLogger LOGGER = MMLogger.create(OpListTimestamp.class);

    @Override
    public void execute(java.util.Date timestamp, BinWriter out, CampaignData data) throws Exception {

        String oplistTimestamp = "-1";
        java.io.File opList = new java.io.File("./data/operations/OpList.txt");
        if (opList.exists()) {

            try {
                java.io.FileInputStream in = new java.io.FileInputStream("./data/operations/OpList.txt");
                java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(in));
                String tempTime = br.readLine();
                br.close();
                in.close();

                oplistTimestamp = tempTime.substring(11);//remove "#Timestamp="
            } catch (Exception e) {
                LOGGER.info("Error reading first line from OpList.txt");
            }

        }//end if(oplist exists)

        else {LOGGER.info("OpList.txt didn't exist. Returning falsified timestamp to requesting client.");}

        out.println(oplistTimestamp, "OpListTimestamp");
        out.flush();
    }
}
