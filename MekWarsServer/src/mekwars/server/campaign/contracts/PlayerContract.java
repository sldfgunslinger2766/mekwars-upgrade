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

package mekwars.server.campaign.contracts;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.ContractType;

/**
 * The signed contract of a player. Each change gives a new object.
 *
 * <p>Only the server may know the {@link #schedule()}: players learn the battles of a month when it begins. Never send
 * {@link #toText()} to a client.</p>
 *
 * <p>The contract counts its own months and battles. The campaign month of the player can move without it, for example if
 * the staff gives months.</p>
 *
 * @param employerId    the number of the faction that pays
 * @param terms         the terms on the day of signing
 * @param schedule      the number of battles in each month
 * @param month         the present month of the contract from 1, or 0 if it begins with the next month
 * @param battlesLeft   how many battles the player can still fight in this month
 * @param earned        the SP that the contract has paid, without what the player paid for it
 * @param victories     how many battles the player has won
 * @param uncoveredUnits the units with damage from outside of the contract: their next repair is not covered
 */
public record PlayerContract(int employerId, ContractTerms terms, List<Integer> schedule, int month, int battlesLeft,
                             int earned, int victories, Set<Integer> uncoveredUnits) {
    private static final int FORMAT = 1;
    private static final String SEPARATOR = ":";
    private static final String MONTH_SEPARATOR = "-";
    private static final String UNIT_SEPARATOR = ",";
    private static final int SAVED_VALUES = 18;

    /** Refuses contracts that cannot exist. */
    public PlayerContract {
        schedule = List.copyOf(schedule);
        uncoveredUnits = Set.copyOf(uncoveredUnits);
        boolean isScheduleImpossible = schedule.isEmpty() || schedule.stream().anyMatch(battles -> battles < 0);
        boolean isMonthImpossible = (month < 0) || (month > schedule.size());
        if (isScheduleImpossible || isMonthImpossible || (earned < 0) || (victories < 0)) {
            throw new IllegalArgumentException("Impossible contract");
        }
        int mostBattles = (month == 0) ? 0 : schedule.get(month - 1);
        if ((battlesLeft < 0) || (battlesLeft > mostBattles)) {
            throw new IllegalArgumentException("Impossible number of battles");
        }
    }

    /**
     * Makes the contract of a player who signs now. It begins with their next month.
     *
     * @param employerId   the number of the faction that pays
     * @param terms        the terms
     * @param schedule     the number of battles in each month
     * @param damagedUnits the units of the player that are already damaged
     *
     * @return the contract
     */
    public static PlayerContract sign(int employerId, ContractTerms terms, List<Integer> schedule,
          Collection<Integer> damagedUnits) {
        return new PlayerContract(employerId, terms, schedule, 0, 0, 0, 0, Set.copyOf(damagedUnits));
    }

    /** @return how many months the contract has */
    public int length() {
        return schedule.size();
    }

    /** @return {@code true} if nothing is left to do: the last month has no more battles */
    public boolean isFulfilled() {
        return (month == schedule.size()) && (battlesLeft == 0);
    }

    /**
     * @return the contract in its next month
     *
     * @throws IllegalStateException if this was the last one
     */
    public PlayerContract withNextMonth() {
        if (month >= schedule.size()) {
            throw new IllegalStateException("The contract is over");
        }
        return new PlayerContract(employerId, terms, schedule, month + 1, schedule.get(month), earned, victories,
              uncoveredUnits);
    }

    /**
     * @return the contract after a battle
     *
     * @throws IllegalStateException if this month has no more battles
     */
    public PlayerContract withBattle() {
        if (battlesLeft == 0) {
            throw new IllegalStateException("No battle is left in this month of the contract");
        }
        return new PlayerContract(employerId, terms, schedule, month, battlesLeft - 1, earned,
              victories, uncoveredUnits);
    }

    /** @return the contract with one more victory */
    public PlayerContract withVictory() {
        return new PlayerContract(employerId, terms, schedule, month, battlesLeft, earned, victories + 1, uncoveredUnits);
    }

    /** @return the contract if the player gives up the battles that are left in this month */
    public PlayerContract withoutBattlesLeft() {
        return new PlayerContract(employerId, terms, schedule, month, 0, earned, victories, uncoveredUnits);
    }

    /**
     * @param supportPoints the SP that the contract pays now
     *
     * @return the contract with a higher sum
     */
    public PlayerContract withPay(int supportPoints) {
        return new PlayerContract(employerId, terms, schedule, month, battlesLeft,
              Math.addExact(earned, supportPoints), victories, uncoveredUnits);
    }

    /**
     * @param unitId the number of a unit
     *
     * @return {@code true} if the employer pays for its next repair
     */
    public boolean isCovered(int unitId) {
        return !uncoveredUnits.contains(unitId);
    }

    /**
     * @param unitId    the number of a unit
     * @param isCovered {@code false} if it comes damaged to the player, {@code true} if this damage is repaired or the unit
     *                  is gone
     *
     * @return the contract with this unit
     */
    public PlayerContract withUnit(int unitId, boolean isCovered) {
        Set<Integer> units = new TreeSet<>(uncoveredUnits);
        boolean isChanged = isCovered ? units.remove(unitId) : units.add(unitId);
        return isChanged ? new PlayerContract(employerId, terms, schedule, month, battlesLeft, earned, victories, units)
                     : this;
    }

    /** @return the text for the file of the player on the server; it holds secrets, see above */
    public String toText() {
        return Stream.of(FORMAT, terms.type(), terms.scale(), employerId, join(schedule, MONTH_SEPARATOR), month,
                    battlesLeft, terms.basePay(), terms.maintenance(), terms.travelPrice(), terms.successPay(),
                    terms.unsuccessfulPay(), terms.allObjectivesPay(), terms.supportPercent(), terms.salvagePercent(),
                    earned, victories, join(new TreeSet<>(uncoveredUnits), UNIT_SEPARATOR))
                     .map(String::valueOf).collect(Collectors.joining(SEPARATOR));
    }

    private static String join(Collection<Integer> numbers, String separator) {
        return numbers.stream().map(String::valueOf).collect(Collectors.joining(separator));
    }

    /**
     * Reads a saved contract. Values that a later version adds at the end are ignored.
     *
     * @param text the result of {@link #toText()}
     *
     * @return the contract
     *
     * @throws IllegalArgumentException if the text is damaged or has an unknown format
     */
    public static PlayerContract parse(String text) {
        String[] values = text.split(SEPARATOR, -1);
        if ((values.length < SAVED_VALUES) || (Integer.parseInt(values[0]) != FORMAT)) {
            throw new IllegalArgumentException("incomplete, or of an unknown format");
        }
        ContractTerms terms = new ContractTerms(ContractType.valueOf(values[1]), Integer.parseInt(values[2]),
              Integer.parseInt(values[7]), Integer.parseInt(values[8]), Integer.parseInt(values[9]),
              Integer.parseInt(values[10]), Integer.parseInt(values[11]), Integer.parseInt(values[12]),
              Integer.parseInt(values[13]), Integer.parseInt(values[14]));
        Set<Integer> units = new TreeSet<>(split(values[17], UNIT_SEPARATOR));
        return new PlayerContract(Integer.parseInt(values[3]), terms, split(values[4], MONTH_SEPARATOR),
              Integer.parseInt(values[5]), Integer.parseInt(values[6]), Integer.parseInt(values[15]),
              Integer.parseInt(values[16]), units);
    }

    private static List<Integer> split(String text, String separator) {
        return text.isEmpty() ? List.of() : Stream.of(text.split(separator, -1)).map(Integer::valueOf).toList();
    }
}
