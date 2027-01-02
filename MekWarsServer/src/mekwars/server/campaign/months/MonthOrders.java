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

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import megamek.logging.MMLogger;
import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.bot.BotPlayers;
import mekwars.server.campaign.chaos.PilotTraining;
import mekwars.server.campaign.contracts.Contracts;

/**
 * What the staff can do with the campaign months of players. The commands check the rights and the number of arguments
 * before they come here.
 */
public final class MonthOrders {
    /** The most months that one order can give. */
    static final int MAXIMUM_MONTHS = 12;
    private static final int MAXIMUM_NUMBER = 9999;
    private static final int HISTORY_LINES = 20;
    /** The same order within this time must be confirmed, because two moderators may mean the same event. */
    private static final long REPEAT_MILLISECONDS = 60_000;
    private static final MMLogger LOGGER = MMLogger.create(MonthOrders.class);
    private static final Map<String, Long> RECENT_ORDERS = new HashMap<>();

    private MonthOrders() {}

    /**
     * Gives a player months, whether they have a downtime or are ready. A downtime stays; otherwise the player has all
     * battles of the new month.
     *
     * @param staff       who gives the order
     * @param playerName  the player, who may be offline
     * @param months      how many months
     * @param isConfirmed {@code true} if the order may repeat the one before
     */
    public static void advancePlayer(String staff, String playerName, int months, boolean isConfirmed) {
        SPlayer player = findPlayer(staff, playerName);
        if ((player == null) || !isAllowed(staff, months, isConfirmed, "modadvancemonth#" + player.getName())) {
            return;
        }
        PlayerMonth month = player.getPlayerMonth();
        int before = month.getNumber();
        boolean isPause = month.isPause();
        month.add(months, CampaignMonths.getBattlesPerMonth(player));
        PilotTraining.noteIdleMonth(player);
        if (isPause) {
            RepairShop.endWaitsOfPause(player);
        }
        changed(staff, player, before, "staffAdvanced");
    }

    /**
     * Gives months to all players of a faction, also to those who are offline.
     *
     * @param staff       who gives the order
     * @param factionName the full name of the faction
     * @param months      how many months
     * @param isConfirmed {@code true} if the order may repeat the one before
     */
    public static void advanceFaction(String staff, String factionName, int months, boolean isConfirmed) {
        // A part of the name is not enough for an order that concerns many players
        House faction = CampaignMain.campaignMain.getData().getHouseByName(factionName);
        if (faction instanceof SHouse house) {
            advanceGroup(staff, house, months, isConfirmed, "adminadvancemonthfaction#" + house.getName());
        } else {
            tell(staff, CampaignMonths.getText("noFaction", factionName));
        }
    }

    /**
     * Gives months to all players, also to those who are offline.
     *
     * @param staff       who gives the order
     * @param months      how many months
     * @param isConfirmed {@code true} if the order may repeat the one before
     */
    public static void advanceAll(String staff, int months, boolean isConfirmed) {
        advanceGroup(staff, null, months, isConfirmed, "adminadvancemonthall");
    }

    private static void advanceGroup(String staff, SHouse faction, int months, boolean isConfirmed, String order) {
        if (!isAllowed(staff, months, isConfirmed, order)) {
            return;
        }
        List<SPlayer> players = findOnlinePlayers(faction);
        // Players who have no numbers yet would otherwise start with the new ones and miss this order
        players.forEach(CampaignMonths::receiveGroupMonths);
        try {
            MonthGrants.add(faction, months);
        } catch (IOException exception) {
            LOGGER.error(exception, "Unable to save the months for a group of players");
            forget(order, months);
            tell(staff, CampaignMonths.getText("notSaved"));
            return;
        }
        for (SPlayer player : players) {
            CampaignMonths.receiveGroupMonths(player);
            CampaignMonths.sendMonth(player);
        }

        String group = (faction == null) ? CampaignMonths.getText("everyone") : faction.getName();
        MonthHistory.addGroup(group, CampaignMonths.getText("historyGroup", String.valueOf(months), staff));
        tell(staff, CampaignMonths.getText("groupAdvanced", group, String.valueOf(months),
              String.valueOf(players.size())));
        CampaignMain.campaignMain.doSendModMail("NOTE",
              CampaignMonths.getText("groupNote", staff, group, String.valueOf(months)));
    }

    /**
     * Gives a player a downtime, for example after a mistake. It does not count as sitting out.
     *
     * @param staff      who gives the order
     * @param playerName the player, who may be offline
     */
    public static void openDowntime(String staff, String playerName) {
        SPlayer player = findPlayer(staff, playerName);
        if (player == null) {
            return;
        }
        int status = player.getDutyStatus();
        if ((status == SPlayer.STATUS_ACTIVE) || (status == SPlayer.STATUS_FIGHTING)) {
            tell(staff, CampaignMonths.getText("staffOnDuty", player.getName()));
            return;
        }
        PlayerMonth month = player.getPlayerMonth();
        boolean isPause = month.isPause();
        if (month.reopenDowntime()) {
            Contracts.giveUpBattles(player);
            if (isPause) {
                RepairShop.endWaitsOfPause(player);
            } else {
                PilotTraining.noteIdleMonth(player);
            }
            changed(staff, player, month.getNumber(), "staffDowntime");
            Contracts.report(player);
        } else {
            tell(staff, CampaignMonths.getText("staffHasDowntime", player.getName()));
        }
    }

    /**
     * Corrects the number of the month of a player. Nothing else changes.
     *
     * @param staff      who gives the order
     * @param playerName the player, who may be offline
     * @param number     the new number
     */
    public static void setMonth(String staff, String playerName, int number) {
        SPlayer player = findPlayer(staff, playerName);
        if (player == null) {
            return;
        }
        if ((number < 1) || (number > MAXIMUM_NUMBER)) {
            tell(staff, CampaignMonths.getText("wrongNumber", "1", String.valueOf(MAXIMUM_NUMBER)));
            return;
        }
        PlayerMonth month = player.getPlayerMonth();
        int before = month.getNumber();
        month.setNumber(number);
        changed(staff, player, before, "staffSet");
    }

    /**
     * Shows the month of a player and the latest changes.
     *
     * @param staff      who asks
     * @param playerName the player, or {@code null} for the changes of all players
     */
    public static void show(String staff, String playerName) {
        String name = null;
        StringBuilder text = new StringBuilder();
        if (playerName == null) {
            text.append(CampaignMonths.getText("history"));
        } else {
            SPlayer player = findPlayer(staff, playerName);
            if (player == null) {
                return;
            }
            name = player.getName();
            PlayerMonth month = player.getPlayerMonth();
            String key = month.isPause() ? "staffStatusPause" : "staffStatusReady";
            text.append(CampaignMonths.getText(month.isDowntime() ? "staffStatusDowntime" : key, name,
                  String.valueOf(month.getNumber()), String.valueOf(month.getBattlesLeft())));
        }
        for (String line : MonthHistory.read(name, HISTORY_LINES)) {
            text.append("<br>").append(line);
        }
        tell(staff, text.toString());
    }

    /** Saves a change by the staff, and tells everybody concerned. */
    private static void changed(String staff, SPlayer player, int before, String key) {
        String number = String.valueOf(player.getPlayerMonth().getNumber());
        player.setSave();
        CampaignMain.campaignMain.toUser(CampaignMonths.getText(key, staff, number), player.getName(), true);
        CampaignMonths.sendMonth(player);
        String change = CampaignMonths.getText(key + "Note", staff, player.getName(), String.valueOf(before), number);
        MonthHistory.add(player.getName(), change);
        tell(staff, CampaignMonths.getText("done", change));
        CampaignMain.campaignMain.doSendModMail("NOTE", change);
    }

    private static SPlayer findPlayer(String staff, String playerName) {
        SPlayer player = BotPlayers.isBot(playerName) ? null : CampaignMain.campaignMain.getPlayer(playerName);
        if (player == null) {
            tell(staff, CampaignMonths.getText("noPlayer", playerName));
        } else {
            CampaignMonths.receiveGroupMonths(player);
        }
        return player;
    }

    private static List<SPlayer> findOnlinePlayers(SHouse faction) {
        List<SPlayer> players = new ArrayList<>();
        for (House house : CampaignMain.campaignMain.getData().getAllHouses()) {
            if (((faction == null) || (faction == house)) && (house instanceof SHouse serverHouse)) {
                players.addAll(serverHouse.getAllOnlinePlayers().values());
            }
        }
        players.removeIf(player -> BotPlayers.isBot(player.getName()));
        return players;
    }

    private static boolean isAllowed(String staff, int months, boolean isConfirmed, String order) {
        if ((months < 1) || (months > MAXIMUM_MONTHS)) {
            tell(staff, CampaignMonths.getText("wrongNumber", "1", String.valueOf(MAXIMUM_MONTHS)));
            return false;
        }
        synchronized (RECENT_ORDERS) {
            long now = System.currentTimeMillis();
            RECENT_ORDERS.values().removeIf(time -> (now - time) > REPEAT_MILLISECONDS);
            String key = order + "#" + months;
            if (!isConfirmed && RECENT_ORDERS.containsKey(key)) {
                tell(staff, CampaignMonths.getText("repeated", key));
                return false;
            }
            RECENT_ORDERS.put(key, now);
        }
        return true;
    }

    private static void forget(String order, int months) {
        synchronized (RECENT_ORDERS) {
            RECENT_ORDERS.remove(order + "#" + months);
        }
    }

    /** Forgets all orders, for tests. */
    static void forgetAll() {
        synchronized (RECENT_ORDERS) {
            RECENT_ORDERS.clear();
        }
    }

    private static void tell(String staff, String text) {
        CampaignMain.campaignMain.toUser(text, staff, true);
    }
}
