/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.server.campaign.commands.mod;

import java.util.Locale;
import java.util.StringTokenizer;

import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.commands.Answers;
import mekwars.server.campaign.contracts.Contracts;
import mekwars.server.campaign.months.MonthStaffCommand;

/** Shows or ends the contract of a player: {@code /c modcontract#Player Name#[status/end]} */
public class ModContractCommand extends MonthStaffCommand {
    /** Creates the command with its usual access level. */
    public ModContractCommand() {
        super(IAuthenticator.MODERATOR, "modcontract", "Player Name#[status/end]");
    }

    @Override
    protected void execute(StringTokenizer arguments, String staff) {
        SPlayer player = Answers.findPlayer(arguments.nextToken(), staff);
        if (player == null) {
            return;
        }
        String action = arguments.hasMoreTokens() ? arguments.nextToken().trim().toLowerCase(Locale.ROOT) : "status";
        switch (action) {
            case "status" -> Contracts.show(staff, player);
            case "end" -> Contracts.end(staff, player);
            default -> CampaignMain.campaignMain.toUser(Contracts.getText("staffSyntax"), staff, true);
        }
    }
}
