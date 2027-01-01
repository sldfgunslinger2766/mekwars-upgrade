/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.common.chaos;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The commands that do not exist if players pay with support points (SP), because they need CBills, influence, reward points,
 * technicians or parts. The server refuses them, and the client does not show them.
 */
public final class ClosedCommands {
    /** Why a command does not exist. The names are keys in the texts of the server. */
    public enum Reason {
        /** Units need no technicians, bays or parts. */
        TECHNICIANS("BUYBAYS", "BUYPARTS", "FIRETECHS", "HIREANDMAINTAIN", "HIREANDREQUESTNEW", "HIREANDREQUESTUSED",
              "HIRETECHS", "SELLBAYS", "SETMAINTAINED", "SETUNMAINTAINED"),
        /** The Repair Shop does this. */
        REPAIRS("REPAIRUNIT", "SALVAGEUNIT", "SIMPLEREPAIR"),
        /** There are no influence and reward points. */
        CURRENCIES("REFRESHFACTORY", "TRANSFERINFLUENCE", "TRANSFERREWARDPOINTS", "USEINFLUENCE", "USEREWARDPOINTS"),
        /** Players do not trade for CBills. */
        TRADE("BID", "DIRECTSELLUNIT", "SELL", "TRANSFERMONEY"),
        /** Factions do not pay with CBills. */
        FACTION("PURCHASEFACTORY", "RESEARCHTECHLEVEL", "RESEARCHUNIT"),
        /** Contracts of MekWars are paid in CBills. */
        CONTRACTS("ACCEPTCONTRACT", "OFFERCONTRACT"),
        /** The staff cannot give CBills. */
        GRANT("GRANTMONEY");

        private final String[] commands;

        Reason(String... commands) {
            this.commands = commands;
        }
    }

    private static final Map<String, Reason> COMMANDS = collect();

    private ClosedCommands() {}

    private static Map<String, Reason> collect() {
        Map<String, Reason> closed = new TreeMap<>();
        for (Reason reason : Reason.values()) {
            for (String command : reason.commands) {
                closed.put(command, reason);
            }
        }
        return Map.copyOf(closed);
    }

    /**
     * @param command the name of a command, in any case
     *
     * @return why it does not exist if players pay with SP, or empty if it does
     */
    public static Optional<Reason> find(String command) {
        return Optional.ofNullable(COMMANDS.get(command.toUpperCase(Locale.ROOT)));
    }
}
