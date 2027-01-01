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

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * What players do with their force between battles. With campaign months, this is only possible during a downtime.
 */
public enum DowntimeActivity {
    REARM("RELOADALLAMMO"),
    LOAD("SETUNITAMMO", "SETUNITAMMOBYCRIT", "REPOD"),
    REPAIR("REPAIRSHOP", "REPAIRUNIT", "SALVAGEUNIT", "SIMPLEREPAIR"),
    BUY("BID", "BUYBAYS", "BUYPARTS", "HIREANDREQUESTNEW", "HIREANDREQUESTUSED", "REQUEST", "REQUESTDONATED",
          "SOLCREATEUNIT", "USEREWARDPOINTS"),
    SELL("DIRECTSELLUNIT", "DONATE", "SCRAP", "SELL", "SELLBAYS", "TRANSFERUNIT"),
    HIRE("BUYPILOTSFROMHOUSE", "HIREANDMAINTAIN", "HIRETECHS"),
    TRAIN("DEMOTEPILOT", "PROMOTEPILOT"),
    EXCHANGE("EXCHANGEPOINTS");

    private final Set<String> commands;

    DowntimeActivity(String... commands) {
        this.commands = Set.of(commands);
    }

    /**
     * @return the names of the commands with which players do this
     */
    public Set<String> getCommands() {
        return commands;
    }

    /**
     * @param command the name of a command
     *
     * @return the activity to which the command belongs, or nothing if it is always possible
     */
    static Optional<DowntimeActivity> ofCommand(String command) {
        String name = command.toUpperCase(Locale.ROOT);
        for (DowntimeActivity activity : values()) {
            if (activity.commands.contains(name)) {
                return Optional.of(activity);
            }
        }
        return Optional.empty();
    }
}
