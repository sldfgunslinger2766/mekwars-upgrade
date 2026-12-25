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
import mekwars.common.gui.panels.CCommPanel;

/**
 * Shows a line of a dedicated host's log in the misc chat channel. The player asks for the log from the menu of the
 * host in the battle list; the host then sends it line by line as {@code DMML|host name|text}.
 */
public class DedicatedHostLogCommand extends Command {

    /**
     * @see Command#Command(IClient)
     */
    public DedicatedHostLogCommand(IClient client) {
        super(client);
    }

    @Override
    public void execute(String input) {
        // the text may itself contain the delimiter, so only split off the message type and the host name
        String[] parts = input.split("\\|", 3);
        if (parts.length == 3) {
            client.addToChat(client.doEscape(parts[2]), CCommPanel.CHANNEL_MISC);
        }
    }

    /**
     * No reply arguments; intentionally a no-op.
     */
    @Override
    public void parseReplyArgs(String s) {}

    /**
     * This command is never sent by a client, so there is nothing to parse.
     */
    @Override
    public void parseArguments(String s) {}
}
