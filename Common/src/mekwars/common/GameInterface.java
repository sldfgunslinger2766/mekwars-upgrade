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

package mekwars.common;

import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;

import megamek.common.units.Entity;

/**
 * Read-only contract for querying the outcome and unit state of a completed (or in-progress) MegaMek game/battle,
 * without exposing the full MegaMek {@code Game} API to MekWars callers.
 * <p>
 * {@link GameWrapper} is the sole production implementation, delegating each method to an underlying MegaMek
 * {@code Game} instance. Server- and client-side battle result processing code (e.g. victory/loss handling, unit
 * salvage/loss bookkeeping) depends on this interface rather than on MegaMek's {@code Game} class directly.
 *
 * @author Helge Richter
 */
public interface GameInterface {

    /**
     * @return the names of the players belonging to the winning team, or an empty list if there is no winner (see
     *       {@link #hasWinner()}).
     */
    List<String> getWinners();

    /**
     * @return {@code true} if the game has a victorious team (i.e. a team other than "no team" won).
     */
    boolean hasWinner();

    /**
     * @return the entities that were destroyed/devastated during the game.
     */
    Enumeration<Entity> getDevastatedEntities();

    /**
     * @return the entities that ended up in the "graveyard" (destroyed and removed from play).
     */
    Enumeration<Entity> getGraveyardEntities();

    /**
     * @return an iterator over all entities that took part in the game, regardless of outcome.
     */
    Iterator<Entity> getEntities();

    /**
     * @return the entities whose owning side retreated/withdrew from the game.
     */
    Enumeration<Entity> getRetreatedEntities();

}
