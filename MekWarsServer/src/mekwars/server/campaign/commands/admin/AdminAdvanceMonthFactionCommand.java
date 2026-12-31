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

package mekwars.server.campaign.commands.admin;

import java.util.StringTokenizer;

import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.months.MonthOrders;
import mekwars.server.campaign.months.MonthStaffCommand;

/** Gives all players of a faction campaign months: {@code /c adminadvancemonthfaction#Faction Name#Months} */
public class AdminAdvanceMonthFactionCommand extends MonthStaffCommand {
    /** Creates the command with its usual access level. */
    public AdminAdvanceMonthFactionCommand() {
        super(IAuthenticator.ADMIN, "adminadvancemonthfaction", "Faction Name#Months");
    }

    @Override
    protected void execute(StringTokenizer arguments, String staff) {
        String factionName = arguments.nextToken();
        int months = readNumber(arguments);
        MonthOrders.advanceFaction(staff, factionName, months, readConfirmation(arguments));
    }
}
