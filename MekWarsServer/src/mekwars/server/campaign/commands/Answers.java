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

import java.util.ResourceBundle;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SUnitFactory;

/**
 * Sends the answers of commands from {@code messages.properties}. It also finds what a command names, or says that it is
 * missing.
 */
public final class Answers {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");

    private Answers() {}

    /**
     * Sends an answer.
     *
     * @param userName  who gets it
     * @param key       the key of the text
     * @param arguments what replaces the placeholders in the text
     */
    public static void send(String userName, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + MESSAGES.getString(key).formatted(arguments), userName, true);
    }

    /**
     * Finds a unit of a player, or tells the user that there is none.
     *
     * @param player   the player
     * @param unitId   the ID of the unit
     * @param userName who gets the answer
     *
     * @return the unit; {@code null} if the player does not have it
     */
    public static SUnit findUnit(SPlayer player, int unitId, String userName) {
        SUnit unit = player.getUnit(unitId);
        if (unit == null) {
            send(userName, "unit.notFound", unitId);
        }
        return unit;
    }

    /**
     * Finds a player, or tells the user that there is none.
     *
     * @param name     the name of the player
     * @param userName who gets the answer
     *
     * @return the player; {@code null} if there is none
     */
    public static SPlayer findPlayer(String name, String userName) {
        SPlayer player = CampaignMain.campaignMain.getPlayer(name);
        if (player == null) {
            send(userName, "player.notFound", name);
        }
        return player;
    }

    /**
     * Refuses to give away or scrap a unit whose file could not be loaded, and tells the user why. The unit comes back
     * with all its details when the file is there again.
     *
     * @param unit     the unit
     * @param userName who gets the answer
     *
     * @return {@code true} if the file of the unit is missing
     */
    public static boolean refuseMissingFile(SUnit unit, String userName) {
        boolean isMissing = unit.isOMGUnit();
        if (isMissing) {
            send(userName, "unit.fileMissing", unit.getId(), unit.getUnitFilename());
        }
        return isMissing;
    }

    /**
     * Checks the name of a new factory, and tells the user if it is not allowed.
     *
     * @param name     the name
     * @param userName who gets the answer
     *
     * @return {@code true} if the name is allowed
     */
    public static boolean checkFactoryName(String name, String userName) {
        boolean isAllowed = SUnitFactory.isAllowedName(name);
        if (!isAllowed) {
            send(userName, "factory.badName");
        }
        return isAllowed;
    }
}
