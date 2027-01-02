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

package mekwars.common.campaign;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import mekwars.common.chaos.ContractTerms;

/**
 * What the client knows about the contract of its player. It never says how many battles later months have.
 *
 * @param state          how far the contract is
 * @param month          the present month of the contract, or 0 before the first one
 * @param length         how many months it has
 * @param battlesLeft    how many battles are left in this month
 * @param earned         the SP that it has paid
 * @param supportPercent what the employer pays of repairs, ammunition and healing
 * @param uncoveredUnits the units for which the player still pays everything
 */
public record PlayerContractInfo(State state, int month, int length, int battlesLeft, int earned, int supportPercent,
                                 Set<Integer> uncoveredUnits) {
    /** The number of the unit for pilots in the barracks. */
    public static final int NO_UNIT = -1;
    /** The server has no contracts, or none for this player. */
    public static final PlayerContractInfo UNKNOWN = new PlayerContractInfo(State.UNKNOWN, 0, 0, 0, 0, 0, Set.of());
    /** The player can sign a contract. */
    public static final PlayerContractInfo NONE = new PlayerContractInfo(State.NONE, 0, 0, 0, 0, 0, Set.of());
    private static final String SEPARATOR = "#";
    private static final String UNIT_SEPARATOR = ",";
    private static final int VALUES = 7;

    /** How far a contract is. */
    public enum State {
        UNKNOWN, NONE, SIGNED, RUNNING, FULFILLED
    }

    /** Copies the set. */
    public PlayerContractInfo {
        uncoveredUnits = Set.copyOf(uncoveredUnits);
    }

    /** @return {@code true} if battles of this player depend on contracts */
    public boolean isKnown() {
        return state != State.UNKNOWN;
    }

    /** @return {@code true} if the player is bound by a contract */
    public boolean isBinding() {
        return (state == State.SIGNED) || (state == State.RUNNING);
    }

    /**
     * @param unitId the number of a unit, or {@link #NO_UNIT}
     * @param price  the normal price of a repair, ammunition or healing
     *
     * @return what the player pays
     */
    public int getPrice(int unitId, int price) {
        boolean isCovered = ((state == State.RUNNING) || (state == State.FULFILLED)) && !uncoveredUnits.contains(unitId);
        return isCovered ? ContractTerms.getOwnShare(price, supportPercent) : price;
    }

    /** @return the message of the server to the client */
    public String toText() {
        String units = new TreeSet<>(uncoveredUnits).stream().map(String::valueOf)
                             .collect(Collectors.joining(UNIT_SEPARATOR));
        return Stream.of(state, month, length, battlesLeft, earned, supportPercent, units).map(String::valueOf)
                     .collect(Collectors.joining(SEPARATOR));
    }

    /**
     * Reads the message of the server.
     *
     * @param text the result of {@link #toText()}
     *
     * @return the contract, or {@link #UNKNOWN} if the text is not valid
     */
    public static PlayerContractInfo parse(String text) {
        String[] values = text.split(SEPARATOR, -1);
        if (values.length < VALUES) {
            return UNKNOWN;
        }
        try {
            Set<Integer> units = new TreeSet<>();
            for (String unit : values[6].split(UNIT_SEPARATOR)) {
                if (!unit.isEmpty()) {
                    units.add(Integer.valueOf(unit));
                }
            }
            return new PlayerContractInfo(State.valueOf(values[0]), Integer.parseInt(values[1]),
                  Integer.parseInt(values[2]), Integer.parseInt(values[3]), Integer.parseInt(values[4]),
                  Integer.parseInt(values[5]), units);
        } catch (IllegalArgumentException exception) {
            return UNKNOWN;
        }
    }
}
