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

package mekwars.server.campaign.operations;

import megamek.common.options.OptionsConstants;
import mekwars.common.campaign.operations.GameMasterPermission;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;

/**
 * Decides who may use MegaMek's tools for game masters in the battles of the campaign. The operator allows them and sets
 * the lowest level of the users who get them. Players never get them while they take part in an operation, because a
 * game master sees and can change everything.
 */
public final class GameMasterTools {
    /** The setting that allows the tools */
    public static final String ALLOW_KEY = "AllowGameMasterTools";
    /** The setting for the lowest level of a user who may be the game master */
    public static final String MINIMUM_LEVEL_KEY = "GameMasterMinLevel";

    private GameMasterTools() {}

    /**
     * @return {@code true} if the operator allows the tools
     */
    private static boolean areAllowed() {
        return CampaignMain.campaignMain.getBooleanConfig(ALLOW_KEY);
    }

    /**
     * @param playerName the name of a player on a host
     *
     * @return the permission for the host. A minimum level that is no positive number permits nobody.
     */
    public static GameMasterPermission getPermission(String playerName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        int minimumLevel = campaign.getIntegerConfig(MINIMUM_LEVEL_KEY);
        boolean isPermitted = areAllowed() && (minimumLevel > 0)
              && (campaign.getServer().getUserLevel(playerName) >= minimumLevel) && !isFighting(playerName);
        return new GameMasterPermission(playerName, isPermitted);
    }

    /**
     * @param playerName the name of a player
     *
     * @return {@code true} if the player takes part in an operation
     */
    static boolean isFighting(String playerName) {
        SPlayer player = CampaignMain.campaignMain.getPlayer(playerName);
        return (player != null) && (CampaignMain.campaignMain.getOpsManager().getShortOpForPlayer(player) != null);
    }

    /**
     * @return MegaMek's option for the tools, with a {@code |} after the name and after the value. It must follow the
     *       other options of the server, because the last value of an option counts.
     */
    public static String getOption() {
        return OptionsConstants.GAME_MASTER_ALLOW + "|" + areAllowed() + "|";
    }
}
