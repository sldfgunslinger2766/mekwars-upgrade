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

import java.util.StringTokenizer;

import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.fronts.FrontBattles;
import mekwars.server.campaign.fronts.FrontCommand;

/**
 * A player is ready for a battle on a front, or no longer: {@code /c frontready#Front} or {@code /c frontready#CANCEL}
 */
public class FrontReadyCommand extends FrontCommand {
    private static final String CANCEL = "CANCEL";

    /** Creates the command with its usual access level. */
    public FrontReadyCommand() {
        super(IAuthenticator.NONE, "frontready", "Front or CANCEL");
    }

    @Override
    protected void execute(StringTokenizer arguments, String userName) {
        String front = arguments.nextToken().trim();
        SPlayer player = CampaignMain.campaignMain.getPlayer(userName);
        if (player == null) {
            return;
        }
        FrontBattles battles = CampaignMain.campaignMain.getFronts().getBattles();
        if (CANCEL.equalsIgnoreCase(front)) {
            battles.cancelReady(player);
        } else {
            battles.setReady(player, front);
        }
    }
}
