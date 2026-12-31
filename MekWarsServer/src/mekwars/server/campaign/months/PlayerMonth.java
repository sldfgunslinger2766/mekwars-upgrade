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

/**
 * The campaign month of one player. Months are the abstract time between the battles of this player: they have nothing
 * to do with the calendar or the year of the campaign, and every player has their own.
 * <p>
 * A month begins ready for battle. The battle opens the downtime, in which the player repairs, buys and trains, and the
 * player ends the downtime by advancing to the next month. New players start in the downtime of month 1.
 */
public final class PlayerMonth {
    private static final MMLogger LOGGER = MMLogger.create(PlayerMonth.class);
    private static final String SAVE_PREFIX = "cm:";
    private static final String SAVE_SEPARATOR = ":";
    private static final int SAVED_VALUES = 4;
    private static final int SAVED_VALUES_WITH_GROUPS = 7;
    private static final int UNKNOWN = -1;

    private int number = 1;
    private boolean isDowntime = true;
    private boolean hasSatOut = false;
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

    /** Begins the downtime after a battle. */
    synchronized void openDowntime() {
        isDowntime = true;
        hasSatOut = false;
    }

    /**
     * Ends the downtime and begins the next month.
     *
     * @return {@code false} if there was no downtime, and nothing changed
     */
    synchronized boolean advance() {
        if (!isDowntime) {
            return false;
        }
        isDowntime = false;
        number++;
        return true;
    }

    /**
     * Begins a downtime without a battle, which is possible once between two battles.
     *
     * @return {@code false} if this is not possible now, and nothing changed
     */
    synchronized boolean sitOut() {
        if (isDowntime || hasSatOut) {
            return false;
        }
        isDowntime = true;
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
        isDowntime = true;
        return true;
    }

    /**
     * @param months how many months pass, without a change between downtime and ready
     */
    synchronized void add(int months) {
        number += months;
    }

    /**
     * @param number the corrected number of the month, from 1
     */
    synchronized void setNumber(int number) {
        this.number = number;
    }

    /**
     * Adds the months for the groups of the player that they have not received yet. Without earlier numbers, or in a
     * new faction, the player only remembers the present ones.
     *
     * @param forEveryone      all months for everyone so far
     * @param currentFactionId the faction of the player
     * @param forFaction       all months for this faction so far
     *
     * @return how many months were added
     */
    synchronized int receive(int forEveryone, int currentFactionId, int forFaction) {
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
        number += added;
        return added;
    }

    /**
     * @return the month as text for the file of the player
     */
    public synchronized String toSaveText() {
        return SAVE_PREFIX + number + SAVE_SEPARATOR + isDowntime + SAVE_SEPARATOR + hasSatOut + SAVE_SEPARATOR
                     + receivedForEveryone + SAVE_SEPARATOR + factionId + SAVE_SEPARATOR + receivedForFaction;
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
     * Reads a saved month. A damaged one changes nothing.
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
            if (values.length >= SAVED_VALUES_WITH_GROUPS) {
                int savedForEveryone = Integer.parseInt(values[4]);
                int savedFactionId = Integer.parseInt(values[5]);
                receivedForFaction = Integer.parseInt(values[6]);
                receivedForEveryone = savedForEveryone;
                factionId = savedFactionId;
            }
            number = savedNumber;
            isDowntime = Boolean.parseBoolean(values[2]);
            hasSatOut = Boolean.parseBoolean(values[3]);
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException exception) {
            LOGGER.warn("The saved campaign month \"{}\" is not valid. The player starts again in month {}.", text,
                  number);
        }
    }
}
