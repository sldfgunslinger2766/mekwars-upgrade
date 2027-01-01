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

package mekwars.common.campaign.clientutils;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import megamek.common.Player;
import megamek.common.game.Game;
import megamek.common.options.OptionsConstants;
import megamek.common.units.Entity;
import mekwars.common.campaign.operations.BotSurrenderRule;

/**
 * Decides for the bots in a battle whether they give up. MegaMek's bots admit defeat as soon as a player claims the
 * victory, even if they are undamaged, and never on their own.
 * <p>
 * A bot gives up when all units of its side are destroyed, crippled, withdrawing or gone, but not before the minimum
 * number of rounds. If the battle has conditions of MegaMek for a victory, these decide instead. A bot on the side of a
 * player does what the player does.
 */
class BotSurrender {
    /** Conditions that say how to win. A limit of the rounds is none of them, because it ends in a draw. */
    private static final List<String> VICTORY_CONDITIONS = List.of(OptionsConstants.VICTORY_USE_BV_DESTROYED,
          OptionsConstants.VICTORY_USE_BV_RATIO, OptionsConstants.VICTORY_USE_KILL_COUNT,
          OptionsConstants.VICTORY_COMMANDER_KILLED, OptionsConstants.VICTORY_USE_OBJECTIVES);

    /** Why a bot does not give up. The keys are those of the messages. */
    enum Refusal {
        /** Units can still fight */
        CAN_FIGHT("bot.canFight"),
        /** The minimum number of rounds has not been played */
        TOO_EARLY("bot.tooEarly"),
        /** MegaMek's conditions for a victory decide */
        CONDITIONS("bot.conditions");

        private final String messageKey;

        Refusal(String messageKey) {
            this.messageKey = messageKey;
        }

        String messageKey() {
            return messageKey;
        }
    }

    private final Predicate<Player> isObserver;
    /** The units that each bot withdraws, by the ID of the bot, as it reports them */
    private final Map<Integer, Set<Integer>> withdrawingUnits = new ConcurrentHashMap<>();
    private volatile BotSurrenderRule rule = BotSurrenderRule.ANY_TIME;

    /**
     * @param isObserver tells who only watches the battle
     */
    BotSurrender(Predicate<Player> isObserver) {
        this.isObserver = isObserver;
    }

    void setRule(BotSurrenderRule rule) {
        this.rule = rule;
    }

    BotSurrenderRule getRule() {
        return rule;
    }

    void setWithdrawingUnits(int botId, Set<Integer> unitIds) {
        withdrawingUnits.put(botId, Set.copyOf(unitIds));
    }

    /**
     * @param game the battle
     *
     * @return the players who take part in it, bots included
     */
    List<Player> getFighters(Game game) {
        return game.getPlayersList().stream()
                     .filter(player -> !player.isObserver() && !isObserver.test(player)).toList();
    }

    /**
     * @param game the battle
     * @param bot  a bot in it
     *
     * @return the players on the side of the bot, without bots. If there are any, the bot does what they do.
     */
    List<Player> getLeaders(Game game, Player bot) {
        return getFighters(game).stream().filter(player -> !player.isBot() && !player.isEnemyOf(bot)).toList();
    }

    /**
     * @param game the battle
     * @param bot  a bot without a player on its side
     *
     * @return why the bot does not give up, or {@code null} if it does
     */
    Refusal findRefusal(Game game, Player bot) {
        boolean hasConditions = VICTORY_CONDITIONS.stream().anyMatch(game.getOptions()::booleanOption);
        if (hasConditions) {
            return Refusal.CONDITIONS;
        }
        boolean canFight = getFighters(game).stream().filter(player -> !player.isEnemyOf(bot))
                                 .flatMap(player -> game.getPlayerEntities(player, false).stream())
                                 .anyMatch(this::canFight);
        if (canFight) {
            return Refusal.CAN_FIGHT;
        }
        return (game.getRoundCount() < rule.minimumRounds()) ? Refusal.TOO_EARLY : null;
    }

    private boolean canFight(Entity unit) {
        boolean isWithdrawing = withdrawingUnits.getOrDefault(unit.getOwnerId(), Set.of()).contains(unit.getId());
        boolean isCrewDead = (unit.getCrew() != null) && unit.getCrew().isDead();
        return !isWithdrawing && !isCrewDead && !unit.isDestroyed() && !unit.isDoomed() && !unit.isCrippled();
    }

    /**
     * @param game the battle
     *
     * @return the bots that give up now, because no player leads them and their side is beaten
     */
    Set<Player> findBeatenBots(Game game) {
        Set<Player> beaten = new HashSet<>();
        for (Player player : getFighters(game)) {
            if (player.isBot() && getLeaders(game, player).isEmpty() && (findRefusal(game, player) == null)) {
                beaten.add(player);
            }
        }
        return beaten;
    }

    /**
     * @param players players in a battle
     *
     * @return {@code true} if there are any, and all of them are on the same side
     */
    static boolean isOneSide(List<Player> players) {
        return !players.isEmpty() && players.stream().noneMatch(players.getFirst()::isEnemyOf);
    }
}
