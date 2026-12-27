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

package mekwars.server.campaign;

import mekwars.common.House;

/** Says which names players of the campaign may have, for new players and for those who get another name. */
public final class PlayerNames {
    private static final String FORBIDDEN_CHARACTERS = "$#^@*&%.,!<>+=|";

    private PlayerNames() {}

    /**
     * Checks a name, but not whether another player has it already.
     *
     * @param name the wanted name
     *
     * @return the reason why nobody may have this name, or {@code null} if it is allowed
     */
    public static String getRefusal(String name) {
        if (name.startsWith("Nobody")) {
            return "Nobodies are not allowed to enroll. If you're signing on for the " +
                         "first time and were labelled a Nobody, you're probably using a name someone else " +
                         "has already registered. If you've registered this name previously, you're either not " +
                         "sending a password or sending an incorrect password. Try changing/removing your password in " +
                         "the configuration menu and connecting again.";
        }

        if (name.equalsIgnoreCase("DRAW")) {
            return "The name DRAW is reserved for system use. Try another name.";
        }

        if (name.startsWith("[Dedicated]")) {
            return "Dedicated hosts may not enroll in the campaign.";
        }

        // The market and some commands of administrators take the names of factions and players alike.
        for (House faction : CampaignMain.campaignMain.getData().getAllHouses()) {
            if (name.equalsIgnoreCase(faction.getName())) {
                return "You may not enroll in the campaign using the name of an existing faction.";
            }
        }

        if (name.trim().equalsIgnoreCase("SERVER")) {
            return "The name SERVER is reserved for system use. Try another name.";
        }

        // Separators of the protocol and the saved files, or reserved for special players
        boolean hasForbiddenCharacters = (name.indexOf('~') > 0)
                                               || name.chars().anyMatch(letter -> FORBIDDEN_CHARACTERS.indexOf(letter) > -1);
        if (hasForbiddenCharacters) {
            return "Your name contains one or more illegal charachters. These are " +
                         " reserved for system use or high-level players (mods, admins). Remove any of " +
                         " the following and try enrolling again: ~ @ # $ % ^ + = & < > * . , ! |";
        }

        return null;
    }
}
