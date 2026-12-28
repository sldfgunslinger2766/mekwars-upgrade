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
 * MekWars - Copyright (C) 2005
 *
 * Original author - Torren (torren@users.sourceforge.net)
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


/*
 * Derived from NFCChat, a GPL chat client/server.
 * Original code can be found @ http://nfcchat.sourceforge.net
 * Our thanks to the original authors.
 */
/**
 *
 * @author Torren (Jason Tighe) 11.5.05
 *
 */
package mekwars.server.MWChatServer.commands;

/**
 * An object that can process a message that came from the client side.
 *
 * Originally: com.lyrisoft.chat.server.remote.command
 */
public interface ICommandProcessorRemote {
    /**
     * @return true if this message should be distributed to other clients
     */
    public boolean process(mekwars.server.MWChatServer.MWChatClient client, String[] args);

    /**
     * Construct a usage line (e.g., "usage: /msg [user] [message]")
     * <p>
     * The reason we pass name here is because this object doesn't have a particular name.  The name is really
     * determined by the CommandProcessorRemote class. A command could possibly have aliases, or it's name may change.
     * To play it safe then, we will pass the name here in order to derive the usage string.
     * <p>
     * Note: the output of this command might not be completely accurate.  The output should reflect what the user has
     * to type, not the actual parameters according to the protocol. (The client program knows how to add implicit
     * paramaters, such as the time argument for ping)
     *
     * @param myName the name to use in constructing the usage line
     *
     * @return the usage line
     */
    public String getUsage(String myName);

    /**
     * Get a help line about this command
     *
     * @return a short blurb about what this command does, or null if this command should not show up in a help message
     */
    public String getHelp();

    // Setter methods
    public void setHelp(String help);

    /**
     * Return the minimum access level required to carry out this command.  Access levels are defined as constants in
     * IAuthenticator.
     *
     * @return the minimum access level required to carry out this command.
     *
     * Originally: com.lyrisoft.chat.server.remote.IAuthenticator
     */
    public int accessRequired();

    public void setAccessRequired(int access);

    public void setUsage(String usage);
}
