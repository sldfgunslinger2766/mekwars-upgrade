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

package mekwars.server.campaign.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import megamek.codeUtilities.MathUtility;
import mekwars.common.Unit;
import mekwars.common.campaign.bot.PlayerBots;

/**
 * The settings of the bot players, from the campaign configuration. They are read for every use, because operators can
 * change them while the server runs.
 */
public class BotSettings {
    /** How the dedicated hosts of the bots are started */
    public enum HostMode {
        /** In a container, or as a process if there is no working container program */
        AUTO,
        /** Only in a container */
        CONTAINER,
        /** Only as a process */
        PROCESS
    }

    private static final String SEPARATOR = "\\$";
    private static final int LOWEST_PORT = 1024;
    private static final int HIGHEST_PORT = 65535;
    private static final int MINIMUM_MEMORY = 512;
    private static final int PERCENT = 100;

    private final UnaryOperator<String> configuration;

    /**
     * @param configuration returns the value of a key of the campaign configuration
     */
    public BotSettings(UnaryOperator<String> configuration) {
        this.configuration = configuration;
    }

    /**
     * @return {@code true} if bots may defend at all
     */
    public boolean isEnabled() {
        return isSet("BotDefenseEnabled");
    }

    /**
     * @return how many battles the bots of one faction can fight at once
     */
    public int getPlayersPerFaction() {
        return Math.max(1, getNumber("BotPlayersPerFaction", 1));
    }

    /**
     * @return {@code true} if a bot defends when no player took the defense within {@link #getDefenseDelay()}
     */
    public boolean isDefendingAfterTimeout() {
        return isSet("BotDefendsAfterTimeout");
    }

    /**
     * @return the seconds that players have to take the defense
     */
    public int getDefenseDelay() {
        return Math.max(1, getNumber("BotDefenseDelay", 180));
    }

    /**
     * @return {@code true} if a bot defends when no player can
     */
    public boolean isDefendingWithoutOpponents() {
        return isSet("BotDefendsWithoutOpponents");
    }

    /**
     * @return {@code true} if the attacker may choose to fight a bot at once
     */
    public boolean isAttackerChoosing() {
        return isSet("BotAttackerMayChoose");
    }

    /**
     * @param operationName the name of an operation
     *
     * @return {@code true} if only bots defend against it
     */
    public boolean isBotOnly(String operationName) {
        for (String name : configuration.apply("BotOnlyOperations").split(SEPARATOR)) {
            if (name.trim().equalsIgnoreCase(operationName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param attackerBattleValue the battle value of the attacking army
     *
     * @return the battle value that the garrison should have
     */
    public int getGarrisonBattleValue(int attackerBattleValue) {
        return scale(attackerBattleValue, Math.max(1, getNumber("BotForceBVPercent", PERCENT)));
    }

    /**
     * @param battleValue the battle value that the garrison should have
     *
     * @return how far it may be away from that
     */
    public int getTolerance(int battleValue) {
        return scale(battleValue, Math.max(0, getNumber("BotForceBVTolerance", 5)));
    }

    /**
     * @return the types of units that a garrison can have, for example {@link Unit#MEK}
     */
    public List<Integer> getUnitTypes() {
        List<Integer> types = new ArrayList<>();
        for (String name : configuration.apply("BotUnitTypes").split(SEPARATOR)) {
            for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
                if (Unit.getTypeClassDesc(type).equalsIgnoreCase(name.trim())) {
                    types.add(type);
                }
            }
        }
        return types;
    }

    /**
     * @return the gunnery skill of the pilots
     */
    public int getGunnery() {
        return Math.clamp(getNumber("BotGunnery", 4), 0, 8);
    }

    /**
     * @return the piloting skill of the pilots
     */
    public int getPiloting() {
        return Math.clamp(getNumber("BotPiloting", 5), 0, 8);
    }

    /**
     * @return the name of the bot of MegaMek that plays, Princess or Caspar
     */
    public String getType() {
        return configuration.apply(PlayerBots.TYPE_KEY).trim();
    }

    /**
     * @return the name of the behavior settings of MegaMek's bot
     */
    public String getBehavior() {
        return configuration.apply("BotBehavior").trim();
    }

    /**
     * @return how much of the garrison the bot hides, in percent of its units; 0 if bots may not hide units
     */
    public int getHiddenUnitsPercent() {
        return isSet("BotHiddenUnits") ? Math.clamp(getNumber("BotHiddenUnitsPercent", 50), 0, PERCENT) : 0;
    }

    /**
     * @param amount money or reward points
     *
     * @return what the player gets of it for a battle with a bot
     */
    public int scalePay(int amount) {
        return scale(amount, getRewardPercent("BotPayPercent"));
    }

    /**
     * @param amount the experience of a player or a pilot
     *
     * @return what they get of it for a battle with a bot
     */
    public int scaleExperience(int amount) {
        return scale(amount, getRewardPercent("BotXPPercent"));
    }

    /**
     * @param amount influence of the player, or on the planet
     *
     * @return what changes hands of it after a battle with a bot
     */
    public int scaleInfluence(int amount) {
        return scale(amount, getRewardPercent("BotInfluencePercent"));
    }

    /**
     * @return {@code true} if a player can salvage the units of a bot
     */
    public boolean isSalvageAllowed() {
        return isSet("BotAllowSalvage");
    }

    /**
     * @return {@code true} if no unit and no pilot is harmed by a battle with a bot
     */
    public boolean isWithoutDamage() {
        return isSet("BotNoDamage");
    }

    /**
     * @return how the dedicated hosts are started
     */
    public HostMode getHostMode() {
        String value = configuration.apply("BotHostMode").trim();
        for (HostMode mode : HostMode.values()) {
            if (mode.name().equalsIgnoreCase(value)) {
                return mode;
            }
        }
        return HostMode.AUTO;
    }

    /**
     * Only two programs are possible, because administrators can change this setting from their client, and must not be
     * able to run other programs on the server with it.
     *
     * @return the program that runs containers
     */
    public String getContainerCommand() {
        return configuration.apply("BotContainerCommand").trim().equalsIgnoreCase("podman") ? "podman" : "docker";
    }

    /**
     * @return the address under which players reach the hosts, or an empty text for the address of this computer
     */
    public String getHostAddress() {
        return configuration.apply("BotHostAddress").trim();
    }

    /**
     * @return the ports for the battles, from a range such as {@code 2360-2369}; empty if the setting is invalid
     */
    public List<Integer> getPorts() {
        String[] range = configuration.apply("BotHostPorts").split("-");
        int first = MathUtility.parseInt(range[0].trim(), 0);
        int last = MathUtility.parseInt(range[range.length - 1].trim(), 0);
        List<Integer> ports = new ArrayList<>();
        if ((first >= LOWEST_PORT) && (last <= HIGHEST_PORT)) {
            for (int port = first; port <= last; port++) {
                ports.add(port);
            }
        }
        return ports;
    }

    /**
     * @return how many hosts can run at once
     */
    public int getMaximumHosts() {
        return Math.max(1, getNumber("BotMaxHosts", 2));
    }

    /**
     * @return the memory of a host in MB
     */
    public int getHostMemory() {
        return Math.max(MINIMUM_MEMORY, getNumber("BotHostMemory", 2048));
    }

    /**
     * @return the seconds that a host may take to open the battle
     */
    public int getStartTimeout() {
        return Math.max(10, getNumber("BotHostStartTimeout", 300));
    }

    /**
     * @return the seconds that a host waits for the attacker
     */
    public int getJoinTimeout() {
        return Math.max(10, getNumber("BotHostJoinTimeout", 600));
    }

    private int getRewardPercent(String key) {
        return Math.max(0, getNumber(key, 50));
    }

    private static int scale(int amount, int percent) {
        return (int) Math.round(((double) amount * percent) / PERCENT);
    }

    private boolean isSet(String key) {
        return Boolean.parseBoolean(configuration.apply(key).trim());
    }

    private int getNumber(String key, int defaultValue) {
        return MathUtility.parseInt(configuration.apply(key).trim(), defaultValue);
    }
}
