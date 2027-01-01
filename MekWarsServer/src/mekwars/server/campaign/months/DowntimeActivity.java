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

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import megamek.codeUtilities.MathUtility;
import megamek.common.units.Entity;
import mekwars.common.util.UnitUtils;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.server.campaign.RepairShop.Service;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;

/**
 * What players do with their force between battles. With campaign months, this is only possible during a downtime. Between
 * two battles of the same month, players can only reload ammunition and repair armor, and the Repair Shop may have more time.
 */
public enum DowntimeActivity {
    REARM("RELOADALLAMMO"),
    LOAD("SETUNITAMMO", "SETUNITAMMOBYCRIT", "REPOD"),
    REPAIR("REPAIRSHOP", "REPAIRUNIT", "SALVAGEUNIT", "SIMPLEREPAIR"),
    BUY("BID", "BUYBAYS", "BUYPARTS", "HIREANDREQUESTNEW", "HIREANDREQUESTUSED", "REQUEST", "REQUESTDONATED",
          "SOLCREATEUNIT", "USEREWARDPOINTS"),
    SELL("DIRECTSELLUNIT", "DONATE", "SCRAP", "SELL", "SELLBAYS", "TRANSFERUNIT"),
    HIRE("BUYPILOTSFROMHOUSE", "HIREANDMAINTAIN", "HIRECREW", "HIRETECHS"),
    HEAL("HEALPILOT"),
    TRAIN("DEMOTEPILOT", "PROMOTEPILOT"),
    EXCHANGE("EXCHANGEPOINTS");

    /** The commands for ammunition, which are possible between two battles of a month. To change pods takes longer. */
    private static final Set<String> AMMUNITION_COMMANDS = Set.of("RELOADALLAMMO", "SETUNITAMMO", "SETUNITAMMOBYCRIT");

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

    /**
     * @param command the name of a command
     *
     * @return {@code true} if players change their force with it
     */
    public static boolean isActivity(String command) {
        return ofCommand(command).isPresent();
    }

    /**
     * Checks a command of a player between two battles of the same month.
     *
     * @param command   the name of a command that belongs to an activity
     * @param arguments what follows the name
     * @param player    who sent it
     *
     * @return {@code true} if the command only reloads ammunition or repairs armor, or if there is time for it
     */
    static boolean isPossibleInPause(String command, List<String> arguments, SPlayer player) {
        String name = command.toUpperCase(Locale.ROOT);
        return switch (name) {
            case "REPAIRUNIT" -> isArmorRepair(arguments);
            case "REPAIRSHOP" -> isPossibleInShop(arguments, player);
            case "SIMPLEREPAIR" -> !arguments.isEmpty() && hasOnlyArmorDamage(player, arguments.getFirst());
            default -> AMMUNITION_COMMANDS.contains(name);
        };
    }

    /** The arguments are the unit, the location, the slot, and whether the slot stands for armor or structure. */
    private static boolean isArmorRepair(List<String> arguments) {
        return (arguments.size() > 3)
                     && (MathUtility.parseInt(arguments.get(2), 0) < UnitUtils.LOC_INTERNAL_ARMOR)
                     && MathUtility.parseBoolean(arguments.get(3), false);
    }

    /** The arguments are the service and the unit. The command itself explains wrong ones. */
    private static boolean isPossibleInShop(List<String> arguments, SPlayer player) {
        boolean isRepair = !arguments.isEmpty() && Service.REPAIR.isCalled(arguments.getFirst());
        if (!isRepair || (arguments.size() < 2)) {
            return true;
        }
        SUnit unit = player.getUnit(MathUtility.parseInt(arguments.get(1).trim(), -1));
        Entity entity = (unit == null) ? null : unit.getEntity();
        return (entity == null)
                     || player.getPlayerMonth().getRepairTime().isCompleteRepairPossible(UnitAssessment.assess(entity));
    }

    /** This command repairs everything at once, so there must be nothing else to repair. */
    private static boolean hasOnlyArmorDamage(SPlayer player, String unitId) {
        SUnit unit = player.getUnit(MathUtility.parseInt(unitId, -1));
        Entity entity = (unit == null) ? null : unit.getEntity();
        return (entity != null) && !UnitUtils.hasISDamage(entity) && !UnitUtils.hasCriticalDamage(entity);
    }
}
