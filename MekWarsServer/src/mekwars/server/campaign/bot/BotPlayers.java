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

import java.util.Locale;

import mekwars.common.House;
import mekwars.common.campaign.bot.PlayerBots;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;

/**
 * Makes and removes the bot players of the factions. A bot player is a normal {@link SPlayer}, so that battles with it
 * are resolved like all others, but it only exists during a battle, is never saved, and has no client.
 */
public final class BotPlayers {
    /** The start of the names of all bot players; players cannot use it */
    public static final String NAME_PREFIX = PlayerBots.CAMPAIGN_BOT_PREFIX;
    /** Operations with these settings have no single defender with an army of its own */
    private static final String[] UNSUITABLE = { "TeamOperation", "FreeForAllOperation", "MULArmiesOnly",
                                                 "AutoResolveBattle", "AttackerUnitsTakenBeforeFightStarts" };

    private BotPlayers() {}

    /**
     * @param playerName the name of a player
     *
     * @return {@code true} if it is a bot player
     */
    public static boolean isBot(String playerName) {
        return (playerName != null) && playerName.toLowerCase(Locale.ROOT)
                                             .startsWith(NAME_PREFIX.toLowerCase(Locale.ROOT));
    }

    /**
     * @param operation the kind of an attack
     *
     * @return {@code true} if a bot can defend against it
     */
    static boolean isSuitable(Operation operation) {
        for (String setting : UNSUITABLE) {
            if (operation.getBooleanValue(setting)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Finds the faction whose bot defends a planet.
     *
     * @param planet   the target of the attack
     * @param attacker the attacking faction
     *
     * @return the other faction with the most influence, or {@code null} if there is none that can defend
     */
    static SHouse findDefender(SPlanet planet, SHouse attacker) {
        SHouse defender = null;
        int highestInfluence = 0;
        for (House house : planet.getInfluence().getHouses()) {
            int influence = planet.getInfluence().getInfluence(house.getId());
            // the influence that nobody has belongs to a faction with a negative ID
            boolean isFaction = (house instanceof SHouse) && (house.getId() >= 0) && !house.equals(attacker);
            if (isFaction && (influence > highestInfluence) && !((SHouse) house).isNewbieHouse()) {
                defender = (SHouse) house;
                highestInfluence = influence;
            }
        }
        return defender;
    }

    /**
     * Creates a bot player and adds it to its faction.
     *
     * @param house   the faction
     * @param maximum how many bot players the faction can have
     *
     * @return the player, or {@code null} if the faction already has all of them
     */
    static SPlayer create(SHouse house, int maximum) {
        for (int number = 1; number <= maximum; number++) {
            String name = getName(house, number);
            if (house.getPlayer(name) == null) {
                SPlayer player = new SPlayer();
                player.setName(name);
                player.setMyHouse(house);
                player.setLastOnline(System.currentTimeMillis());
                house.getReservePlayers().put(name.toLowerCase(), player);
                return player;
            }
        }
        return null;
    }

    static String getName(SHouse house, int number) {
        String name = NAME_PREFIX + " " + house.getName();
        return (number == 1) ? name : (name + " " + number);
    }

    /**
     * Removes a bot player and its units from the campaign.
     *
     * @param player the bot player
     */
    static void remove(SPlayer player) {
        SHouse house = player.getMyHouse();
        String key = player.getName().toLowerCase();
        house.getReservePlayers().remove(key);
        house.getActivePlayers().remove(key);
        house.getFightingPlayers().remove(key);
        house.getSmallPlayers().remove(key);
        CampaignMain.campaignMain.releaseLostSoul(key);
    }
}
