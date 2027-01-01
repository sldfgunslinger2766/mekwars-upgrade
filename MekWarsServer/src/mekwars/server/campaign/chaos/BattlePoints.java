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

package mekwars.server.campaign.chaos;

import java.text.MessageFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import megamek.logging.MMLogger;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.chaos.BattleRules;
import mekwars.common.chaos.BattleRules.Objective;
import mekwars.common.chaos.BattleRules.Outcome;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.DebtRules;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.months.CampaignMonths;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.operations.ShortOperation;

/**
 * Takes the warchest points (WP) for battles and pays the rewards, by the rules of the Chaos Campaign. They replace CBills,
 * influence and reward points as cost and pay of battles.
 * <p>
 * What a player pays is noted twice: in the battle, so that a cancelled one returns exactly this, and with the points of the
 * player, because running battles are not saved and the payment must return after a restart of the server.
 */
public final class BattlePoints {
    private static final MMLogger LOGGER = MMLogger.create(BattlePoints.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.chaos.BattlePoints");

    private BattlePoints() {}

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /** @return {@code true} if battles cost and pay WP in this campaign */
    public static boolean isEnabled() {
        return WarchestExchange.isEnabled();
    }

    /**
     * @param operation the operation
     * @param name      the name of a cost in CBills, influence or reward points
     *
     * @return this cost, or 0 if the campaign uses WP or SP instead
     */
    public static int getClassicCost(Operation operation, String name) {
        return isEnabled() ? 0 : SupportEconomy.getClassicPrice(operation.getIntValue(name));
    }

    /** @return the WP for taking part, 0 for battles without effects and in campaigns without WP */
    private static int getCost(Operation operation, boolean isAttacker) {
        if (!isEnabled() || operation.getBooleanValue("NoDestructionMode")) {
            return 0;
        }
        return getRules().getBattleRules(operation::getIntValue).getCost(isAttacker);
    }

    /**
     * @param player    a player who wants to attack
     * @param operation the operation
     *
     * @return {@code true} if the player has enough WP, or can enter the battle on debt
     */
    public static boolean canAttack(SPlayer player, Operation operation) {
        return canPay(player, getCost(operation, true), false);
    }

    /**
     * @param player    a player who wants to defend, or to join the attackers of a battle with teams
     * @param operation the operation
     *
     * @return {@code true} if the player has enough WP, or can enter the battle on debt
     */
    public static boolean canJoin(SPlayer player, Operation operation) {
        if (operation.getBooleanValue("TeamOperation")) {
            // the team is not known yet
            int cost = Math.max(getCost(operation, true), getCost(operation, false));
            return canPay(player, cost, false);
        }
        // an own attack that has not begun ends when its player defends, and its payment returns
        return canPay(player, getCost(operation, false), true);
    }

    private static boolean canPay(SPlayer player, int cost, boolean usesDeposit) {
        if (cost == 0) {
            return true;
        }
        int available = player.getWarchestPoints() + (usesDeposit ? player.getPoints().getBattleDeposit() : 0);
        return (available >= cost) || getRules().getDebtRules().isPossible(player.getPoints().getDebtBattles());
    }

    /**
     * @param key       the key of a text that refuses a battle
     * @param arguments its values
     *
     * @return the text, and if the campaign allows debt, why it does not help now
     */
    public static String getRefusal(String key, Object... arguments) {
        DebtRules rules = getRules().getDebtRules();
        return getText(key, arguments) + (rules.isAllowed() ? (" " + getText("debtLimit", rules.battlesInARow())) : "");
    }

    /**
     * @param player a player
     *
     * @return {@code true} if the campaign uses WP and the player has less than 0
     */
    public static boolean isInDebt(SPlayer player) {
        return isEnabled() && (player.getWarchestPoints() < 0);
    }

    /**
     * @param player a player
     *
     * @return {@code true} if the player cannot repair units now because of their debt
     */
    public static boolean isRepairForbidden(SPlayer player) {
        if (getRules().getDebtRules().allowsRepairs() || !isInDebt(player)) {
            return false;
        }
        PlayerMonth month = player.getPlayerMonth();
        return !CampaignMonths.isEnabled() || !month.isDowntime() || !month.hasSatOut();
    }

    /**
     * @param player    a player
     * @param isDamaged {@code true} if the unit is damaged
     *
     * @return {@code true} if the player cannot sell such a unit now because of their debt
     */
    static boolean isSaleForbidden(SPlayer player, boolean isDamaged) {
        return isDamaged && !getRules().getDebtRules().sellsDamaged() && isInDebt(player);
    }

    /**
     * @param player a player who wants to sit out
     *
     * @return the reason if the rules about debt do not allow it, otherwise nothing
     */
    public static Optional<String> getSkipRefusal(SPlayer player) {
        DebtRules rules = getRules().getDebtRules();
        if (!isEnabled() || (!rules.isSkipOnlyInDebt() && !rules.isSkippedOnce())) {
            return Optional.empty();
        }
        boolean isInDebt = isInDebt(player);
        if (rules.isSkipOnlyInDebt() && !isInDebt) {
            return Optional.of(getText("skipOnlyInDebt"));
        }
        boolean isRepeated = rules.isSkippedOnce() && isInDebt && (player.getPoints().getDebtSkips() > 0);
        return isRepeated ? Optional.of(getText("skippedBefore")) : Optional.empty();
    }

    /**
     * Notes that a player sits out. If they are in debt, their next battle pays less.
     *
     * @param player the player
     */
    public static void noteSkip(SPlayer player) {
        if (isEnabled() && player.getPoints().skipBattle(getRules().getWarchestRules().startWarchestPoints())) {
            tell(player, "skipped", getRules().getDebtRules().skipPercent());
        }
    }

    /**
     * Tells a player what a battle costs before they accept it.
     *
     * @param player    a player who can defend
     * @param operation the operation
     *
     * @return the text, or an empty one if the battle is free
     */
    public static String describeCost(SPlayer player, Operation operation) {
        int cost = getJoinCost(operation);
        return (cost == 0) ? "" : ("<br>" + getText(isSideOpen(operation) ? "costsUpTo" : "costs", cost,
              player.getWarchestPoints()));
    }

    /**
     * @param operation the operation
     *
     * @return the cost for the window in which a player chooses an army for the defense: a part of the message that begins
     *       with {@code |}, or an empty text if the battle is free
     */
    public static String getCostMessage(Operation operation) {
        int cost = getJoinCost(operation);
        return (cost == 0) ? "" : ((isSideOpen(operation) ? "|WPMAX=" : "|WP=") + cost);
    }

    /** @return the WP that a player needs to defend; if their side is open, those of the more expensive one */
    private static int getJoinCost(Operation operation) {
        int cost = getCost(operation, false);
        return operation.getBooleanValue("TeamOperation") ? Math.max(cost, getCost(operation, true)) : cost;
    }

    /** @return {@code true} if the sides have different costs and the player does not know theirs yet */
    private static boolean isSideOpen(Operation operation) {
        return operation.getBooleanValue("TeamOperation") && (getCost(operation, true) != getCost(operation, false));
    }

    /**
     * Takes the WP for a battle. Check first whether the player has enough.
     *
     * @param player     the player, never a bot
     * @param battle     the battle
     * @param operation  its operation
     * @param isAttacker {@code true} if the player attacks
     */
    public static void pay(SPlayer player, ShortOperation battle, Operation operation, boolean isAttacker) {
        take(player, battle, getCost(operation, isAttacker));
    }

    /**
     * @param operation the operation of a battle on a front
     * @param trackCost the cost of its track
     *
     * @return the WP that each side pays, 0 for battles without effects and in campaigns without WP
     */
    public static int getTrackCost(Operation operation, int trackCost) {
        return (isEnabled() && !operation.getBooleanValue("NoDestructionMode")) ? trackCost : 0;
    }

    /**
     * @param player    a player who wants to fight on a front
     * @param operation the operation
     * @param trackCost the cost of the track
     *
     * @return the reason if the player does not have enough WP and cannot enter the battle on debt, otherwise nothing
     */
    public static Optional<String> getTrackRefusal(SPlayer player, Operation operation, int trackCost) {
        int cost = getTrackCost(operation, trackCost);
        return canPay(player, cost, false) ? Optional.empty()
                     : Optional.of("AM:" + getRefusal("trackTooExpensive", cost, player.getWarchestPoints()));
    }

    /**
     * Takes the WP for a battle on a front, where the track has the cost and not the operation. Check first whether the
     * player has enough.
     *
     * @param player    the player, never a bot
     * @param battle    the battle
     * @param operation its operation
     * @param trackCost the cost of its track
     */
    public static void payTrack(SPlayer player, ShortOperation battle, Operation operation, int trackCost) {
        take(player, battle, getTrackCost(operation, trackCost));
    }

    private static void take(SPlayer player, ShortOperation battle, int cost) {
        if (cost == 0) {
            return;
        }
        int paid = player.getPoints().payForBattle(cost, getRules().getWarchestRules().startWarchestPoints(),
              getRules().getDebtRules().isAllowed());
        battle.getWarchestPayments().merge(player.getName().toLowerCase(), paid, Integer::sum);
        update(player);
        LOGGER.info("{} paid {} WP for operation #{}.", player.getName(), paid, battle.getShortID());
        int left = player.getWarchestPoints();
        tell(player, (left < 0) ? "paidOnDebt" : "paid", paid, battle.getShortID(), Math.abs(left));
    }

    /**
     * Gives a player back what they have paid for a battle that they leave before it begins, or that is cancelled.
     *
     * @param player the player
     * @param battle the battle
     */
    public static void refund(SPlayer player, ShortOperation battle) {
        Integer paid = battle.getWarchestPayments().remove(player.getName().toLowerCase());
        if ((paid == null) || (paid == 0)) {
            return;
        }
        int returned = player.getPoints().returnBattleDeposit(paid, getRules().getWarchestRules().startWarchestPoints());
        update(player);
        LOGGER.info("{} got {} WP back for operation #{}.", player.getName(), returned, battle.getShortID());
        tell(player, "returned", returned, battle.getShortID());
    }

    /**
     * Gives all players back what they have paid for a battle without a result.
     *
     * @param battle the battle
     */
    public static void refundAll(ShortOperation battle) {
        for (String name : List.copyOf(battle.getWarchestPayments().keySet())) {
            SPlayer player = CampaignMain.campaignMain.getPlayer(name);
            if (player != null) {
                refund(player, battle);
            }
        }
    }

    /**
     * Gives a player back what they have paid for a battle that no longer exists, because the server was restarted.
     *
     * @param player a player who logs in
     */
    public static void returnLostPayment(SPlayer player) {
        int deposit = player.getPoints().getBattleDeposit();
        if (!isEnabled() || (deposit == 0)
                  || (CampaignMain.campaignMain.getOpsManager().getShortOpForPlayer(player) != null)) {
            return;
        }
        int returned = player.getPoints()
                             .returnBattleDeposit(deposit, getRules().getWarchestRules().startWarchestPoints());
        update(player);
        LOGGER.info("{} got {} WP back for a battle that the server has lost.", player.getName(), returned);
        tell(player, "lost", returned);
    }

    /**
     * Keeps what a player has paid for a battle with a result, and pays the rewards.
     *
     * @param player     the player, never a bot
     * @param battle     the battle
     * @param operation  its operation
     * @param outcome    how the battle ended for the side of the player
     * @param payPercent how much of the rewards the player gets in percent, less than 100 after a disconnection
     *
     * @return the text for the report of the battle
     */
    public static String reward(SPlayer player, ShortOperation battle, Operation operation, Outcome outcome,
          int payPercent) {
        Integer paid = battle.getWarchestPayments().remove(player.getName().toLowerCase());
        if (paid != null) {
            player.getPoints().spendBattleDeposit(paid);
        }
        boolean paysLess = player.getPoints().endBattle((paid != null) && (paid > 0));
        BattleRules rules = getRules().getBattleRules(operation::getIntValue);
        int percent = battle.isBotBattle() ? ((payPercent * rules.botPercent()) / 100) : payPercent;
        if (paysLess) {
            percent = (percent * getRules().getDebtRules().skipPercent()) / 100;
        }
        Map<Objective, Integer> rewards = rules.getRewards(outcome, percent);
        int sum = rewards.values().stream().mapToInt(Integer::intValue).sum();
        if (sum == 0) {
            player.setSave();
            return getText("noReward");
        }
        player.addWarchestPoints(sum);
        String details = rewards.entrySet().stream()
                               .map(entry -> getText("objective." + entry.getKey(), entry.getValue()))
                               .collect(Collectors.joining(", "));
        LOGGER.info("{} earned {} WP in operation #{}.", player.getName(), sum, battle.getShortID());
        return getText("reward", sum, details);
    }

    private static void update(SPlayer player) {
        WarchestExchange.send(player);
        player.setSave();
    }

    /**
     * @param key       the key of a text
     * @param arguments its values
     *
     * @return the text
     */
    public static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + getText(key, arguments), player.getName(), true);
    }
}
