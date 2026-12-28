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
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megamek)
 * Original author Helge Richter (McWizard)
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

package mekwars.client.gui.commands;

import java.io.Serial;

import mekwars.client.MWClient;
import mekwars.common.campaign.clientutils.protocol.CConnector;
import mekwars.common.campaign.clientutils.protocol.IClient;

/**
 * Abstract class for GUI Commands
 */

public abstract class CGUICommand extends javax.swing.AbstractAction implements IGUICommand {
    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -8448209123971531879L;
    String name = "";
    String alias = "";
    String command = ""; // name of command sent to server (lyrisoft chat layer)
    String subcommand = ""; // name of command sent to server (MEKWARS layer)
    String guiPrefix = "";
    String delimiter = "";
    String prefix = "";
    MWClient mwclient;
    CConnector Connector;

    public CGUICommand(MWClient client) {
        super();
        this.mwclient = client;
        Connector = client.getConnector();
        guiPrefix = IClient.GUI_PREFIX;
        delimiter = MWClient.PROTOCOL_DELIMITER;
        prefix = MWClient.PROTOCOL_PREFIX;
    }

    @Override
    public boolean check(String tname) {
        if (tname.startsWith(guiPrefix)) {
            tname = tname.substring(guiPrefix.length());
        }
        return (name.equals(tname) || alias.equals(tname));
    }

    // execute command
    @Override
    public boolean execute(String input) {
        return true;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getAlias() {
        return alias;
    }

    @Override
    public boolean isAlias() {
        return (alias != null && !alias.equals(""));
    }

    // echo command in GUI
    protected void echo(String input) {
    }

    // send command to server (directly through connector)
    protected void send(String input) {
        Connector.send(prefix + command + delimiter + input);
    }

    // send command to server (directly through connector)
    protected void send() {
        Connector.send(prefix + command);
    }

    // remove prefix and name/alias from input
    protected String decompose(String input) {
        if (input.startsWith(guiPrefix)) {
            input = input.substring(guiPrefix.length()).trim();
        }
        if (input.startsWith(name)) {
            input = input.substring(name.length()).trim();
        } else if (input.startsWith(alias)) {
            input = input.substring(alias.length()).trim();
        }
        return input;
    }
}
