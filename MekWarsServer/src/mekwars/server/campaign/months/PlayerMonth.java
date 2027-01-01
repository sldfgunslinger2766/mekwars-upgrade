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

import megamek.logging.MMLogger;
import mekwars.common.chaos.RepairTime;

/**
 * The campaign month of one player. Months are the abstract time between the battles of this player: they have nothing
 * to do with the calendar or the year of the campaign, and every player has their own.
 * <p>
 * A month begins ready for battle. The last battle of the month opens the downtime, in which the player repairs, buys and
 * trains, and the player ends the downtime by advancing to the next month. After any other battle there is only a pause,
 * which ends by itself with the next battle. A month without battles is a downtime from the start. New players start in
 * the downtime of month 1.
 */
public final class PlayerMonth {
    private static final MMLogger LOGGER = MMLogger.create(PlayerMonth.class);
    private static final String SAVE_PREFIX = "cm:";
    private static final String SAVE_SEPARATOR = ":";
    private static final int SAVED_VALUES = 4;
    private static final int SAVED_VALUES_WITH_GROUPS = 7;
    private static final int SAVED_VALUES_WITH_BATTLES = 9;
    private static final int SAVED_VALUES_WITH_REPAIR_TIME = 10;
    private static final int UNKNOWN = -1;

    private int number = 1;
    private boolean isDowntime = true;
    private boolean hasSatOut = false;
    /** How many battles are left in this month; always 0 in the downtime, and never 0 outside of it. */
    private int battlesLeft = 0;
    private int battlesFought = 0;
    /** Only has a meaning during a pause. */
    private RepairTime repairTime = RepairTime.STANDARD;
    /** How many months for everyone and for the faction this player has received; see {@link MonthGrants}. */
    private int receivedForEveryone = UNKNOWN;
    private int factionId = UNKNOWN;
    private int receivedForFaction = UNKNOWN;

    /**
     * @return the number of the month, from 1
     */
    public synchronized int getNumber() {
        return number;
    }

    /**
     * @return {@code true} during the downtime, {@code false} if the player is ready for battle
     */
    public synchronized boolean isDowntime() {
        return isDowntime;
    }

    /**
     * @return {@code true} if the player has taken a downtime without a battle since their last battle
     */
    public synchronized boolean hasSatOut() {
        return hasSatOut;
    }

    /**
     * @return how many battles the player can still fight in this month, 0 during the downtime
     */
    public synchronized int getBattlesLeft() {
        return battlesLeft;
    }

    /**
     * @return {@code true} between two battles of the same month
     */
    public synchronized boolean isPause() {
        return !isDowntime && (battlesFought > 0);
    }

    /**
     * @return how much time there is for repairs during a pause; always the standard at any other time
     */
    public synchronized RepairTime getRepairTime() {
        return repairTime;
    }

    private void beginDowntime() {
        isDowntime = true;
        repairTime = RepairTime.STANDARD;
        battlesLeft = 0;
    }

    /**
     * Counts a battle. The last one of the month begins the downtime.
     *
     * @param battlesPerMonth how many battles a month has now. If that is less than at the start of this month, the lower
     *                        number counts
     * @param pauseRepairTime how much time there is for repairs if a pause begins
     *
     * @return {@code true} if the downtime has begun, {@code false} if there is only a pause
     */
    synchronized boolean endBattle(int battlesPerMonth, RepairTime pauseRepairTime) {
        hasSatOut = false;
        battlesFought++;
        repairTime = pauseRepairTime;
        battlesLeft = Math.min(battlesLeft - 1, battlesPerMonth - battlesFought);
        if (battlesLeft <= 0) {
            beginDowntime();
        }
        return isDowntime;
    }

    /**
     * Begins the downtime during a pause. The battles that are left are lost.
     *
     * @return {@code false} if there is no pause, and nothing changed
     */
    synchronized boolean endEarly() {
        if (!isPause()) {
            return false;
        }
        beginDowntime();
        return true;
    }

    /**
     * Ends the downtime and begins the next month. If it has no battles, it is a downtime, too.
     *
     * @param battles how many battles the next month has
     *
     * @return {@code false} if there was no downtime, and nothing changed
     */
    synchronized boolean advance(int battles) {
        if (!isDowntime) {
            return false;
        }
        isDowntime = battles <= 0;
        number++;
        beginBattles(battles);
        return true;
    }

    private void beginBattles(int battles) {
        battlesFought = 0;
        repairTime = RepairTime.STANDARD;
        battlesLeft = isDowntime ? 0 : Math.max(1, battles);
    }

    /**
     * Begins a downtime without a battle, which is possible once between two battles, but not during a pause.
     *
     * @return {@code false} if this is not possible now, and nothing changed
     */
    synchronized boolean sitOut() {
        if (isDowntime || hasSatOut || isPause()) {
            return false;
        }
        beginDowntime();
        hasSatOut = true;
        return true;
    }

    /**
     * Begins a downtime by order of the staff. Unlike a battle, it does not allow the player to sit out again.
     *
     * @return {@code false} if there already was a downtime, and nothing changed
     */
    synchronized boolean reopenDowntime() {
        if (isDowntime) {
            return false;
        }
        beginDowntime();
        return true;
    }

    /**
     * Lets months pass. A player in the downtime stays there. One who is ready or in a pause has all battles of the new
     * month, and at least one: they may be in a battle right now.
     *
     * @param months  how many months pass
     * @param battles how many battles the new month has
     */
    synchronized void add(int months, int battles) {
        number += months;
        beginBattles(battles);
    }

    /**
     * @param number the corrected number of the month, from 1
     */
    synchronized void setNumber(int number) {
        this.number = number;
    }

    /**
     * Adds the months for the groups of the player that they have not received yet. Without earlier numbers, or in a
     * new faction, the player only remembers the present ones. The battles change as in {@link #add(int, int)}.
     *
     * @param forEveryone      all months for everyone so far
     * @param currentFactionId the faction of the player
     * @param forFaction       all months for this faction so far
     * @param battles          how many battles the new month has
     *
     * @return how many months were added
     */
    synchronized int receive(int forEveryone, int currentFactionId, int forFaction, int battles) {
        int added = 0;
        if (receivedForEveryone != UNKNOWN) {
            added += Math.max(0, forEveryone - receivedForEveryone);
        }
        if ((receivedForFaction != UNKNOWN) && (factionId == currentFactionId)) {
            added += Math.max(0, forFaction - receivedForFaction);
        }
        receivedForEveryone = forEveryone;
        factionId = currentFactionId;
        receivedForFaction = forFaction;
        if (added > 0) {
            add(added, battles);
        }
        return added;
    }

    /**
     * @return the month as text for the file of the player
     */
    public synchronized String toSaveText() {
        return SAVE_PREFIX + number + SAVE_SEPARATOR + isDowntime + SAVE_SEPARATOR + hasSatOut + SAVE_SEPARATOR
                     + receivedForEveryone + SAVE_SEPARATOR + factionId + SAVE_SEPARATOR + receivedForFaction
                     + SAVE_SEPARATOR + battlesLeft + SAVE_SEPARATOR + battlesFought + SAVE_SEPARATOR + repairTime;
    }

    /**
     * @param text a value from the file of the player
     *
     * @return {@code true} if this value is a month
     */
    public static boolean isSaveText(String text) {
        return text.startsWith(SAVE_PREFIX);
    }

    /**
     * Reads a saved month. A damaged one changes nothing. In older files a month that is ready has one battle left,
     * and the time for repairs is the standard.
     *
     * @param text the result of {@link #toSaveText()}
     */
    public synchronized void load(String text) {
        String[] values = text.split(SAVE_SEPARATOR);
        try {
            int savedNumber = Integer.parseInt(values[1]);
            if ((values.length < SAVED_VALUES) || (savedNumber < 1)) {
                throw new IllegalArgumentException("incomplete or impossible");
            }
            boolean isSavedDowntime = Boolean.parseBoolean(values[2]);
            int savedBattlesLeft = isSavedDowntime ? 0 : 1;
            int savedBattlesFought = 0;
            if (values.length >= SAVED_VALUES_WITH_BATTLES) {
                savedBattlesLeft = Integer.parseInt(values[7]);
                savedBattlesFought = Integer.parseInt(values[8]);
            }
            RepairTime savedRepairTime = (values.length >= SAVED_VALUES_WITH_REPAIR_TIME) ? RepairTime.valueOf(values[9])
                                               : RepairTime.STANDARD;
            if (isSavedDowntime ? (savedBattlesLeft != 0) : (savedBattlesLeft < 1)) {
                throw new IllegalArgumentException("impossible number of battles");
            }
            if (values.length >= SAVED_VALUES_WITH_GROUPS) {
                int savedForEveryone = Integer.parseInt(values[4]);
                int savedFactionId = Integer.parseInt(values[5]);
                receivedForFaction = Integer.parseInt(values[6]);
                receivedForEveryone = savedForEveryone;
                factionId = savedFactionId;
            }
            number = savedNumber;
            isDowntime = isSavedDowntime;
            battlesLeft = savedBattlesLeft;
            battlesFought = savedBattlesFought;
            repairTime = savedRepairTime;
            hasSatOut = Boolean.parseBoolean(values[3]);
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException exception) {
            LOGGER.warn("The saved campaign month \"{}\" is not valid. The player starts again in month {}.", text,
                  number);
        }
    }
}
