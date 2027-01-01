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
 * What players can do who do not have enough warchest points (WP) for a battle. Debt only ever pays for battles.
 *
 * @param isAllowed        {@code true} if the WP can go below 0 to enter a battle
 * @param battlesInARow    how many battles in a row a player can enter on debt
 * @param sellsDamaged     {@code true} if players in debt can also sell damaged units
 * @param allowsRepairs    {@code true} if players in debt can repair units at any time, {@code false} if only in a
 *                         downtime without a battle before it
 * @param skipPercent      how much of the rewards the next battle pays after a player in debt has sat out, in percent
 * @param isSkipOnlyInDebt {@code true} if only players in debt can sit out
 * @param isSkippedOnce    {@code true} if a player can sit out only once until the debt is paid off
 */
public record DebtRules(boolean isAllowed, int battlesInARow, boolean sellsDamaged, boolean allowsRepairs,
                        int skipPercent, boolean isSkipOnlyInDebt, boolean isSkippedOnce) {
    /**
     * @param debtBattles how many battles in a row the player has entered on debt
     *
     * @return {@code true} if the player can enter another one on debt
     */
    public boolean isPossible(int debtBattles) {
        return isAllowed && (debtBattles < battlesInARow);
    }
}
