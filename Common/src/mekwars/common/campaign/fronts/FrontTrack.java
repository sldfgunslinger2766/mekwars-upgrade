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
package mekwars.common.campaign.fronts;

import jakarta.annotation.Nullable;

/**
 * A kind of battle on a front.
 *
 * @param key             the name in files, which never changes
 * @param name            the name for players
 * @param cost            the warchest points that each side pays for it
 * @param fixedAttacker   the side that always attacks, or {@code null} if the dice decide
 * @param isOnlyOnce      {@code true} if it is played only once in a region
 * @param isDefenderFirst {@code true} if the defender of the battle chooses an army first, {@code false} for the attacker
 * @param percent         the part of its whole force that the first side can bring, or 0 for the setting of the server
 * @param opposingPercent the size of the other side in percent of the first one, or 0 for the setting of the server
 * @param operation       the name of the operation with which it is fought, or an empty text for that of the front
 */
public record FrontTrack(String key, String name, int cost, @Nullable FrontSide fixedAttacker, boolean isOnlyOnce,
                         boolean isDefenderFirst, int percent, int opposingPercent, String operation) {
    /**
     * @param attacker the side that attacks
     *
     * @return the side that chooses its army first
     */
    public FrontSide getFirst(FrontSide attacker) {
        return isDefenderFirst ? attacker.getOpponent() : attacker;
    }
}
