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

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.StringTokenizer;

import mekwars.server.campaign.CampaignMain;

/**
 * A command that checks the rights of the user, whether the campaign uses what it belongs to, and missing or wrong
 * arguments, before it does anything.
 */
public abstract class CheckedCommand implements Command {
    private final String name;
    private final String syntax;
    private int accessLevel;

    /**
     * @param accessLevel the level that this command needs, unless the operator changes it
     * @param name        the name of the command
     * @param syntax      its arguments
     */
    protected CheckedCommand(int accessLevel, String name, String syntax) {
        this.accessLevel = accessLevel;
        this.name = name;
        this.syntax = syntax;
    }

    /**
     * Carries out the command. Missing arguments and wrong numbers need no check here.
     *
     * @param arguments the arguments
     * @param userName  who has sent the command
     */
    protected abstract void execute(StringTokenizer arguments, String userName);

    /** @return the message for the user if the campaign does not use what the command belongs to, otherwise nothing */
    protected abstract Optional<String> getRefusal();

    /**
     * @param usage the command with the names of its arguments
     *
     * @return the message for a user who has forgotten an argument or sent a wrong one
     */
    protected abstract String describeUsage(String usage);

    @Override
    public final void process(StringTokenizer command, String userName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        int userLevel = campaign.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            campaign.toUser("AM:Insufficient access level for command. Level: " + userLevel + ". Required: "
                                  + accessLevel + ".", userName, true);
            return;
        }
        Optional<String> refusal = getRefusal();
        if (refusal.isPresent()) {
            campaign.toUser(refusal.get(), userName, true);
            return;
        }
        try {
            execute(command, userName);
        } catch (NoSuchElementException | NumberFormatException exception) {
            campaign.toUser(describeUsage(name + "#" + syntax), userName, true);
        }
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
