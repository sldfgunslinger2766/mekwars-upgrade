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

import mekwars.common.House;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.util.OpponentListHelper;

/**
 * Players who fight a bot and can still be attacked by other players, because the operation of their battle allows them
 * to leave it. They are not in the lists of opponents, which only have active players, so they are looked up for each
 * attack.
 */
public final class BotBattleGuests {
    /** The setting of an operation that allows it */
    public static final String KEY = "LeaveBotBattleAllowed";

    private BotBattleGuests() {}

    /**
     * @param player a player
     *
     * @return the battle with a bot that the player may leave for an attack of another player, or {@code null}
     */
    public static ShortOperation findBattle(SPlayer player) {
        CampaignMain campaign = CampaignMain.campaignMain;
        ShortOperation battle = campaign.getOpsManager().getShortOpForPlayer(player);
        boolean isRunningBotBattle = (battle != null) && battle.isBotBattle()
                                           && (battle.getStatus() == ShortOperation.STATUS_IN_PROGRESS);
        return (isRunningBotBattle && campaign.getOpsManager().getOperation(battle.getName()).getBooleanValue(KEY))
                     ? battle : null;
    }

    /**
     * @param attackingArmy an army
     * @param attacker      its player
     *
     * @return the armies that the army can attack: its opponents, and those of players who may leave their battle with a
     *       bot
     */
    public static List<SArmy> getOpponents(SArmy attackingArmy, SPlayer attacker) {
        List<SArmy> opponents = new ArrayList<>();
        if (attackingArmy.getOpponents() != null) {
            opponents.addAll(attackingArmy.getOpponents());
        }
        for (House house : CampaignMain.campaignMain.getData().getAllHouses()) {
            for (SPlayer player : ((SHouse) house).getFightingPlayers().values()) {
                if (!BotPlayers.isBot(player.getName()) && !player.equals(attacker) && (findBattle(player) != null)
                          && OpponentListHelper.isPossibleOpponent(attacker, player)) {
                    addArmies(opponents, attackingArmy, attacker, player);
                }
            }
        }
        return opponents;
    }

    private static void addArmies(List<SArmy> opponents, SArmy attackingArmy, SPlayer attacker, SPlayer player) {
        boolean isSameFaction = player.getHouseFightingFor().equals(attacker.getHouseFightingFor());
        for (SArmy army : player.getArmies()) {
            if (!army.isDisabled() && !opponents.contains(army) && isMatching(attackingArmy, army, isSameFaction)) {
                opponents.add(army);
            }
        }
    }

    private static boolean isMatching(SArmy attackingArmy, SArmy army, boolean isSameFaction) {
        for (String name : attackingArmy.getLegalOperations().keySet()) {
            Operation operation = CampaignMain.campaignMain.getOpsManager().getOperation(name);
            boolean isAllowed = !isSameFaction || operation.getBooleanValue("AllowInFaction");
            if (isAllowed && attackingArmy.matches(army, operation)) {
                return true;
            }
        }
        return false;
    }
}
