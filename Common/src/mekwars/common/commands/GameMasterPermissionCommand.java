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

package mekwars.common.commands;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.operations.GameMasterPermission;

/**
 * Tells a host whether a player may become the game master. The campaign server sends it when a player joins or leaves
 * the host, and when the battle of a player on the host begins.
 */
public class GameMasterPermissionCommand extends Command {
    /**
     * @param client the client that hosts the battle
     */
    public GameMasterPermissionCommand(IClient client) {
        super(client);
    }

    @Override
    public void execute(String input) {
        client.setGameMasterPermission(GameMasterPermission.parse(input.substring(input.indexOf('|') + 1)));
    }

    @Override
    public void parseReplyArgs(String s) {}

    @Override
    public void parseArguments(String s) {}
}
