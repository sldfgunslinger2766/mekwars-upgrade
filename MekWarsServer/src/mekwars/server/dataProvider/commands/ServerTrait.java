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

package mekwars.server.dataProvider.commands;

import java.util.Date;

import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.common.persistence.BinWriter;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.dataProvider.ServerCommand;

/**
 * Retrieve all planet information (if the data cache is lost at client side)
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */
public class ServerTrait implements mekwars.server.dataProvider.ServerCommand {

    /**
     * @see ServerCommand#execute(Date, java.io.PrintWriter, mekwars.common.CampaignData)
     */
    public void execute(java.util.Date timestamp, BinWriter out, CampaignData data)
          throws Exception {
        String factionName = "common";
        java.util.Vector<String> traits = CampaignMain.campaignMain.getFactionTraits(factionName);
        out.println(factionName, "TraitLine");
        out.println(traits.size(), "TraitLine");
        for (int i = 0; i < traits.size(); i++) {
            out.println(traits.elementAt(i), "TraitLine");
        }


        for (House f : CampaignMain.campaignMain.getData().getAllHouses()) {
            SHouse faction = (SHouse) f;
            factionName = faction.getName().toLowerCase();
            traits = CampaignMain.campaignMain.getFactionTraits(factionName);
            out.println(factionName, "TraitLine");
            out.println(traits.size(), "TraitLine");
            for (int i = 0; i < traits.size(); i++) {
                out.println(traits.elementAt(i), "TraitLine");
            }
        }
    }
}
