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

package mekwars.common.chaos;

/**
 * What a contract pays and costs, in SP for its Scale. A signed contract keeps these numbers, so that it does not change
 * with the settings of the server.
 *
 * @param type              the type of the contract
 * @param scale             its Scale
 * @param basePay           what the player gets each month
 * @param maintenance       what the player pays each month
 * @param travelPrice       the share of the player in the price of the travel, once
 * @param successPay        the combat pay for a success
 * @param unsuccessfulPay   the combat pay without success
 * @param allObjectivesPay  the combat pay for all objectives
 * @param supportPercent    what the employer pays of repairs, ammunition and healing
 * @param salvagePercent    the share of the player in the value of the salvage
 */
public record ContractTerms(ContractType type, int scale, int basePay, int maintenance, int travelPrice, int successPay,
                            int unsuccessfulPay, int allObjectivesPay, int supportPercent, int salvagePercent) {
    /** Refuses terms that make no sense. */
    public ContractTerms {
        boolean isPayImpossible = (basePay < 0) || (maintenance < 0) || (travelPrice < 0) || (successPay < 0)
                                        || (unsuccessfulPay < 0) || (allObjectivesPay < 0);
        boolean isShareImpossible = (supportPercent < 0) || (supportPercent > 100) || (salvagePercent < 0)
                                          || (salvagePercent > 100);
        if ((type == null) || (scale < 1) || isPayImpossible || isShareImpossible) {
            throw new IllegalArgumentException("Impossible terms of a contract");
        }
    }

    /**
     * @param result the result of a battle
     *
     * @return the combat pay
     */
    public int getCombatPay(TrackResult result) {
        return switch (result) {
            case NOTHING_DONE -> 0;
            case UNSUCCESSFUL -> unsuccessfulPay;
            case SUCCESSFUL -> successPay;
            case ALL_OBJECTIVES -> allObjectivesPay;
        };
    }

    /**
     * @param price the normal price of a repair, ammunition or healing
     *
     * @return what the player pays of it, rounded up
     */
    public int getOwnShare(int price) {
        return getOwnShare(price, supportPercent);
    }

    /**
     * @param price          the normal price
     * @param supportPercent what the employer pays of it
     *
     * @return what the player pays, rounded up
     */
    public static int getOwnShare(int price, int supportPercent) {
        return Math.toIntExact(Math.ceilDiv((long) price * (100 - supportPercent), 100L));
    }
}
