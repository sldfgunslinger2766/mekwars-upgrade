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

import megamek.logging.MMLogger;

/**
 * The warchest points (WP) and support points (SP) of one player, and what their exchange has to remember. It only keeps the
 * numbers; {@link WarchestExchange} has the rules.
 */
public final class PlayerPoints {
    private static final MMLogger LOGGER = MMLogger.create(PlayerPoints.class);
    private static final String SAVE_PREFIX = "wc:";
    private static final String SAVE_SEPARATOR = ":";
    private static final int SAVED_VALUES = 7;
    private static final int SAVED_VALUES_WITH_DEBT = 11;
    /** The player has not got the points of a new player yet. */
    private static final int NONE = -1;
    /** The same for WP, which can also be negative. */
    private static final int NO_WARCHEST = Integer.MIN_VALUE;
    private static final String SAVED_NO_WARCHEST = "-";
    private static final String NO_PERIOD = "-";

    private int supportPoints = NONE;
    private int warchestPoints = NO_WARCHEST;
    /** The number of lances or Stars at the first exchange, 0 before it. */
    private int forceSize = 0;
    /** The best modifier for technology with which the player ever exchanged, 0 before the first exchange. */
    private int bestTechnology = 0;
    private String period = NO_PERIOD;
    private int exchangedInPeriod = 0;
    /** The WP that the player has paid for battles without a result yet. */
    private int battleDeposit = 0;
    /** How many battles in a row the player has entered on debt. */
    private int debtBattles = 0;
    /** How often the player has sat out since they are in debt. */
    private int debtSkips = 0;
    /** The next battle pays less, because the player has sat out in debt. */
    private boolean hasSkippedInDebt = false;

    /** Forgets everything, so that the player gets the points of a new one. */
    synchronized void reset() {
        supportPoints = NONE;
        warchestPoints = NO_WARCHEST;
        forceSize = 0;
        bestTechnology = 0;
        period = NO_PERIOD;
        exchangedInPeriod = 0;
        battleDeposit = 0;
        debtBattles = 0;
        debtSkips = 0;
        hasSkippedInDebt = false;
    }

    /**
     * @param start the SP of a new player, for one who never had any
     *
     * @return the SP
     */
    public synchronized int getSupportPoints(int start) {
        if (supportPoints == NONE) {
            supportPoints = start;
        }
        return supportPoints;
    }

    /**
     * @param start the WP of a new player, for one who never had any
     *
     * @return the WP
     */
    public synchronized int getWarchestPoints(int start) {
        if (warchestPoints == NO_WARCHEST) {
            warchestPoints = start;
        }
        return warchestPoints;
    }

    /**
     * Changes the SP, but never to less than 0.
     *
     * @param amount how many to add, negative to take them away
     * @param start  the SP of a new player
     *
     * @return how many were really added
     */
    public synchronized int addSupportPoints(int amount, int start) {
        int before = getSupportPoints(start);
        supportPoints = add(before, amount);
        return supportPoints - before;
    }

    /**
     * Changes the WP. Taking them away never leads to debt or to more of it; only {@link #payForBattle} does.
     *
     * @param amount how many to add, negative to take them away
     * @param start  the WP of a new player
     *
     * @return how many were really added
     */
    public synchronized int addWarchestPoints(int amount, int start) {
        int before = getWarchestPoints(start);
        int least = Math.min(before, 0);
        warchestPoints = Math.clamp((long) before + amount, least, Integer.MAX_VALUE);
        if (warchestPoints >= 0) {
            debtSkips = 0;
        }
        return warchestPoints - before;
    }

    /** @return the WP that the player has paid for battles without a result yet */
    public synchronized int getBattleDeposit() {
        return battleDeposit;
    }

    /**
     * Takes WP for a battle and remembers them until it has a result.
     *
     * @param cost   how many the battle costs
     * @param start  the WP of a new player
     * @param mayOwe {@code true} if the WP can go below 0
     *
     * @return how many were really paid, without debt never more than the player has
     */
    synchronized int payForBattle(int cost, int start, boolean mayOwe) {
        int before = getWarchestPoints(start);
        int paid = mayOwe ? cost : Math.clamp(before, 0, cost);
        warchestPoints = Math.max(-Integer.MAX_VALUE, before - paid);
        battleDeposit += paid;
        return paid;
    }

    /**
     * Gives back WP that were paid for a battle.
     *
     * @param paid  how many were paid
     * @param start the WP of a new player
     *
     * @return how many were really given back, never more than what is remembered
     */
    synchronized int returnBattleDeposit(int paid, int start) {
        int returned = Math.min(paid, battleDeposit);
        battleDeposit -= returned;
        return addWarchestPoints(returned, start);
    }

    /** Forgets WP that were paid for a battle, because it has a result. */
    synchronized void spendBattleDeposit(int paid) {
        battleDeposit = Math.max(0, battleDeposit - paid);
    }

    /** @return how many battles in a row the player has entered on debt */
    synchronized int getDebtBattles() {
        return debtBattles;
    }

    /** @return how often the player has sat out since they are in debt */
    synchronized int getDebtSkips() {
        return debtSkips;
    }

    /**
     * Counts a battle with a result, before its rewards are paid.
     *
     * @param hasCost {@code true} if the player has paid for it
     *
     * @return {@code true} if it pays less, because the player has sat out in debt before it
     */
    synchronized boolean endBattle(boolean hasCost) {
        boolean isOnDebt = hasCost && (warchestPoints != NO_WARCHEST) && (warchestPoints < 0);
        debtBattles = isOnDebt ? (debtBattles + 1) : 0;
        boolean paysLess = hasSkippedInDebt;
        hasSkippedInDebt = false;
        return paysLess;
    }

    /**
     * Notes that the player sits out. After that they can enter a battle on debt again.
     *
     * @param start the WP of a new player
     *
     * @return {@code true} if the player is in debt
     */
    synchronized boolean skipBattle(int start) {
        debtBattles = 0;
        if (getWarchestPoints(start) >= 0) {
            return false;
        }
        debtSkips++;
        hasSkippedInDebt = true;
        return true;
    }

    private static int add(int points, int amount) {
        return Math.clamp((long) points + amount, 0, Integer.MAX_VALUE);
    }

    /** @return the number of formations at the first exchange, or 0 before it */
    synchronized int getForceSize() {
        return forceSize;
    }

    /** @return the best modifier for technology with which the player ever exchanged, or 0 */
    synchronized int getBestTechnology() {
        return bestTechnology;
    }

    /**
     * @param currentPeriod the present month
     *
     * @return how many WP the player has exchanged for SP in it
     */
    synchronized int getExchanged(String currentPeriod) {
        return period.equals(currentPeriod) ? exchangedInPeriod : 0;
    }

    /**
     * Notes an exchange.
     *
     * @param size          the number of formations, which never changes after the first exchange
     * @param technology    the modifier for technology in percent
     * @param currentPeriod the present month
     * @param exchanged     the WP that count for the limit of the month
     */
    synchronized void noteExchange(int size, int technology, String currentPeriod, int exchanged) {
        if (forceSize == 0) {
            forceSize = size;
        }
        bestTechnology = Math.max(bestTechnology, technology);
        exchangedInPeriod = getExchanged(currentPeriod) + exchanged;
        period = currentPeriod;
    }

    /** @return {@code true} if there is something to save; never in a Classic campaign */
    public synchronized boolean isUsed() {
        return (supportPoints != NONE) || (warchestPoints != NO_WARCHEST);
    }

    /** @return the text for the file of the player */
    public synchronized String toSaveText() {
        String savedWarchest = (warchestPoints == NO_WARCHEST) ? SAVED_NO_WARCHEST : String.valueOf(warchestPoints);
        return SAVE_PREFIX + supportPoints + SAVE_SEPARATOR + savedWarchest + SAVE_SEPARATOR + forceSize + SAVE_SEPARATOR
                     + bestTechnology + SAVE_SEPARATOR + period + SAVE_SEPARATOR + exchangedInPeriod
                     + SAVE_SEPARATOR + battleDeposit + SAVE_SEPARATOR + debtBattles + SAVE_SEPARATOR + debtSkips
                     + SAVE_SEPARATOR + hasSkippedInDebt;
    }

    /**
     * @param text a value from the file of the player
     *
     * @return {@code true} if it holds these points
     */
    public static boolean isSaveText(String text) {
        return text.startsWith(SAVE_PREFIX);
    }

    /**
     * Reads saved points. Damaged ones change nothing.
     *
     * @param text the result of {@link #toSaveText()}
     */
    public synchronized void load(String text) {
        String[] values = text.split(SAVE_SEPARATOR);
        try {
            if (values.length < SAVED_VALUES) {
                throw new IllegalArgumentException("incomplete");
            }
            int savedSupportPoints = Integer.parseInt(values[1]);
            boolean hasDebtValues = values.length >= SAVED_VALUES_WITH_DEBT;
            int savedWarchestPoints = values[2].equals(SAVED_NO_WARCHEST) ? NO_WARCHEST : Integer.parseInt(values[2]);
            if (!hasDebtValues && (savedWarchestPoints < 0)) {
                // before there was debt, a negative number meant that the player had no WP yet
                savedWarchestPoints = NO_WARCHEST;
            }
            int savedDebtBattles = hasDebtValues ? Integer.parseInt(values[8]) : 0;
            int savedDebtSkips = hasDebtValues ? Integer.parseInt(values[9]) : 0;
            int savedForceSize = Integer.parseInt(values[3]);
            int savedTechnology = Integer.parseInt(values[4]);
            // players who were saved before battles cost WP have no such value
            int savedDeposit = (values.length > SAVED_VALUES) ? Integer.parseInt(values[SAVED_VALUES]) : 0;
            exchangedInPeriod = Integer.parseInt(values[6]);
            supportPoints = Math.max(NONE, savedSupportPoints);
            warchestPoints = savedWarchestPoints;
            forceSize = Math.max(0, savedForceSize);
            bestTechnology = Math.max(0, savedTechnology);
            period = values[5];
            battleDeposit = Math.max(0, savedDeposit);
            debtBattles = Math.max(0, savedDebtBattles);
            debtSkips = Math.max(0, savedDebtSkips);
            hasSkippedInDebt = hasDebtValues && Boolean.parseBoolean(values[10]);
        } catch (IllegalArgumentException exception) {
            LOGGER.warn("The saved points \"{}\" are not valid. The player gets those of a new one. "
                              + "Correct them with grantsupportpoints and grantwarchestpoints.", text);
        }
    }
}
