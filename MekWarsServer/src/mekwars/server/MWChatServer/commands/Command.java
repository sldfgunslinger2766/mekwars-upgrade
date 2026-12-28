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
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet),
 * which based its code on classes from NFCChat, a GPL chat client/server.
 * Original NFC code can be found @ http://nfcchat.sourceforge.net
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
package mekwars.server.MWChatServer.commands;

import megamek.logging.MMLogger;
import mekwars.common.campaign.clientutils.protocol.CConnector;

/**
 *
 * @author Administrator
 */
public class Command extends CommandBase implements ICommands {
    private static final MMLogger LOGGER = MMLogger.create(Command.class);

    /**
     * @return true if this message should be distributed to other clients
     */
    @Override
    public boolean process(mekwars.server.MWChatServer.MWChatClient client, String[] args) {
        boolean isSignedOn = client.isAuthenticated()
                                   && (client.getServer().getClient(client.getUserId()) == client);
        if (!isSignedOn) {
            client.generalError("You must sign on before using campaign commands.");
            return false;
        }
        try {
            ((mekwars.server.ServerWrapper) client.getServer()).processCommand(client.getUserId(),
                  CConnector.decodeText(args[1]));
        } catch (Exception e) {
            LOGGER.error(e, "");
            LOGGER.error("Not supposed to happen");
        }
        return false;
    }

    public void processDistributed(String client, String origin, String[] args,
          mekwars.server.MWChatServer.MWChatServer server) {
    }
}
