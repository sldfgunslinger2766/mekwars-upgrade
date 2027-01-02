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
package mekwars.server.campaign.chaos;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;

import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.StartForceRules;
import mekwars.common.chaos.StartForceRules.Line;
import mekwars.common.chaos.StartForceRules.StartUnit;
import mekwars.common.chaos.StartForceState;
import mekwars.common.chaos.StartForceText;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.bot.BotPlayers;
import mekwars.server.campaign.contracts.Contracts;
import mekwars.server.campaign.months.CampaignMonths;
import mekwars.server.campaign.months.DowntimeActivity;

/**
 * The force with which a player begins the Chaos Campaign. When players leave the training faction, they choose free units
 * from the build tables of their new faction, within the limits of {@link StartForceRules}, and can give them back until they
 * say that the force is ready. Until then they can neither fight nor trade, because units and pilots are free.
 */
public final class StartForce {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.chaos.StartForce");
    /** Commands that move pilots between units and barracks, or leave the faction. */
    private static final Set<String> OTHER_REFUSED = Set.of("DEFECT", "DONATEPILOT", "EXCHANGEPILOTINUNIT", "RETIREPILOT",
          "TRANSFERPILOT");
    private static final String CREATE_COMMAND = "SOLCREATEUNIT";

    private StartForce() {}

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /** @return {@code true} if players of this campaign choose their force */
    public static boolean isEnabled() {
        return getRules().hasStartForce();
    }

    /**
     * @param player a player
     *
     * @return {@code true} if the player still chooses the force
     */
    public static boolean isOpen(SPlayer player) {
        return isEnabled() && player.getStartForce().isOpen();
    }

    /**
     * Takes all units, pilots in the barracks and points from a player, who then chooses a new force and gets the points of a
     * new player. The player must already be in the new faction.
     *
     * @param player the player
     */
    public static void begin(SPlayer player) {
        if (!isEnabled() || BotPlayers.isBot(player.getName())) {
            return;
        }
        player.stripOfAllUnits(false);
        if (CampaignMain.campaignMain.getBooleanConfig("AllowPersonalPilotQueues")) {
            player.getPersonalPilotQueue().flushQueue();
        }
        player.getPoints().reset();
        player.setContract(null);
        player.setStartForce(StartForceState.open());
        tell(player, "begin");
    }

    /**
     * Checks a command of a player who still chooses the force.
     *
     * @param command  the name of the command
     * @param userName who sent it
     *
     * @return the reason for the user if it is not possible yet, otherwise nothing
     */
    public static Optional<String> getRefusal(String command, String userName) {
        String name = command.toUpperCase(Locale.ROOT);
        boolean isLater = OTHER_REFUSED.contains(name) || CampaignMonths.isBattleCommand(name)
                                || DowntimeActivity.isActivity(name);
        if (!isLater || name.equals(CREATE_COMMAND) || !isEnabled()) {
            return Optional.empty();
        }
        SPlayer player = CampaignMain.campaignMain.getPlayer(userName);
        boolean isRefused = (player != null) && player.getStartForce().isOpen();
        return isRefused ? Optional.of("AM:" + getText("notReady")) : Optional.empty();
    }

    /**
     * Gives a player a free unit with its crew, if the limits allow it.
     *
     * @param player    a player who still chooses the force
     * @param fileName  the file of the unit
     * @param tableName the faction from whose tables the player wants it, or {@code null} for the own one
     */
    public static void addUnit(SPlayer player, String fileName, @Nullable String tableName) {
        SHouse house = player.getMyHouse();
        StartForceRules rules = getRules().getStartForceRules(house.isClan());
        SUnit unit = SUnit.create(fileName, getText("origin", player.getName()), rules.skills().gunnery(),
              rules.skills().piloting(), null, null);
        boolean isOwn = FactionTables.contains(house.getName(), unit);
        boolean isFromOthers = !isOwn && (tableName != null) && FactionTables.isTable(tableName)
                                     && FactionTables.contains(tableName, unit);
        if (!isOwn && !isFromOthers) {
            tell(player, "notInTable", fileName);
            return;
        }
        List<StartUnit> force = assess(player, rules);
        force.add(rules.assess(unit.getEntity(), isFromOthers));
        List<Line> exceeded = rules.getExceeded(force);
        if (!exceeded.isEmpty()) {
            tell(player, "tooMuch", unit.getModelName(), StartForceText.describe(exceeded));
            return;
        }

        unit.setPilot(house.getPilotQueues().createPilot(rules.skills().gunnery(), rules.skills().piloting()));
        player.addUnit(unit, true);
        if (isFromOthers) {
            player.setStartForce(player.getStartForce().with(unit.getId()));
        }
        send(player);
        tell(player, "added", unit.getModelName(), String.valueOf(unit.getId()));
    }

    /**
     * Takes back a unit of a player who still chooses the force.
     *
     * @param player the player
     * @param unit   a unit of the player
     */
    public static void removeUnit(SPlayer player, SUnit unit) {
        player.removeUnit(unit.getId(), true);
        player.setStartForce(player.getStartForce().without(unit.getId()));
        send(player);
        tell(player, "removed", unit.getModelName());
    }

    /**
     * Ends the choice, if the force has everything that it needs. After this, the player can fight, buy and sell.
     *
     * @param player the player
     */
    public static void finish(SPlayer player) {
        if (!isOpen(player)) {
            tell(player, "closed");
            return;
        }
        StartForceRules rules = getRules().getStartForceRules(player.getMyHouse().isClan());
        List<StartUnit> force = assess(player, rules);
        if (force.isEmpty()) {
            tell(player, "empty");
            return;
        }
        List<Line> broken = rules.getBroken(force);
        if (!broken.isEmpty()) {
            tell(player, "notAllowed", StartForceText.describe(broken));
            return;
        }
        player.setStartForce(StartForceState.CLOSED);
        send(player);
        Contracts.send(player);
        tell(player, "ready", force.size());
    }

    /**
     * Tells the client whether the player still chooses the force.
     *
     * @param player the player
     */
    public static void send(SPlayer player) {
        if (isEnabled()) {
            CampaignMain.campaignMain.toUser("PL|SSF|" + player.getStartForce().toText(), player.getName(), false);
        }
    }

    private static List<StartUnit> assess(SPlayer player, StartForceRules rules) {
        Set<Integer> fromOthers = player.getStartForce().fromOthers();
        List<StartUnit> force = new ArrayList<>();
        for (SUnit unit : List.copyOf(player.getUnits())) {
            Entity entity = unit.getEntity();
            force.add(rules.assess(entity, fromOthers.contains(unit.getId())));
        }
        return force;
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + getText(key, arguments), player.getName(), true);
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }
}
