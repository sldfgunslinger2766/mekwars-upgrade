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

package mekwars.server.campaign.months;

import java.util.NoSuchElementException;
import java.util.StringTokenizer;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.commands.Command;

/** What all commands of the staff about campaign months have in common: rights, the setting, and wrong arguments. */
public abstract class MonthStaffCommand implements Command {
    private static final String CONFIRM = "CONFIRM";

    private final String name;
    private final String syntax;
    private int accessLevel;

    /**
     * @param accessLevel the level that this command needs, unless the operator changes it
     * @param name        the name of the command
     * @param syntax      its arguments
     */
    protected MonthStaffCommand(int accessLevel, String name, String syntax) {
        this.accessLevel = accessLevel;
        this.name = name;
        this.syntax = syntax;
    }

    /**
     * Carries out the command. Missing arguments and wrong numbers need no check here.
     *
     * @param arguments the arguments
     * @param staff     who has sent the command
     */
    protected abstract void execute(StringTokenizer arguments, String staff);

    @Override
    public final void process(StringTokenizer command, String userName) {
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " + userLevel
                                                   + ". Required: " + accessLevel + ".", userName, true);
            return;
        }
        if (!CampaignMonths.isEnabled()) {
            CampaignMain.campaignMain.toUser(CampaignMonths.getText("disabled"), userName, true);
            return;
        }
        try {
            execute(command, userName);
        } catch (NoSuchElementException | NumberFormatException exception) {
            CampaignMain.campaignMain.toUser(CampaignMonths.getText("wrongSyntax", name + "#" + syntax), userName, true);
        }
    }

    /**
     * @param arguments the remaining arguments
     *
     * @return the next argument as a number
     */
    protected static int readNumber(StringTokenizer arguments) {
        return Integer.parseInt(arguments.nextToken().trim());
    }

    /**
     * @param arguments the remaining arguments
     *
     * @return {@code true} if the next argument confirms that the command may be repeated
     */
    protected static boolean readConfirmation(StringTokenizer arguments) {
        return arguments.hasMoreTokens() && CONFIRM.equalsIgnoreCase(arguments.nextToken().trim());
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int level) {
        accessLevel = level;
    }

    @Override
    public String getSyntax() {
        return syntax;
    }
}
