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

package mekwars.server.campaign;

/**
 * A battle that a player in reserve has proposed to another one. Only the invited player may answer, and only with these
 * values. {@link SPlayer} keeps the latest proposal of the attacker; it is not saved.
 *
 * @param invitedPlayer the name of the player who may answer
 * @param armyId        the army of the attacker
 * @param operation     the name of the operation
 * @param planet        the name of the planet
 */
public record ReserveProposal(String invitedPlayer, int armyId, String operation, String planet) {

    /**
     * @param player the name of a player
     *
     * @return {@code true} if this player may answer
     */
    public boolean isFor(String player) {
        return invitedPlayer.equalsIgnoreCase(player);
    }
}
