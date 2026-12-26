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

package mekwars.dedicatedhost;

import java.util.Comparator;
import java.util.List;

import megamek.common.units.Entity;

/**
 * Chooses the units that a bot hides. MegaMek's bot reveals hidden units by itself when an enemy comes into a good
 * range, but it never hides any.
 */
final class HiddenGarrison {
    private static final int PERCENT = 100;

    private HiddenGarrison() {}

    /**
     * Hides the slowest units, because they lose the least by waiting in ambush.
     *
     * @param garrison all units of the bot
     * @param percent  how many of them to hide
     *
     * @return the number of units that are hidden now
     */
    static int hide(List<Entity> garrison, int percent) {
        long count = Math.round(((double) garrison.size() * percent) / PERCENT);
        List<Entity> hidden = garrison.stream()
                                    .filter(HiddenGarrison::canHide)
                                    .sorted(Comparator.comparingInt(Entity::getOriginalWalkMP)
                                                  .thenComparingInt(Entity::getId))
                                    .limit(count)
                                    .toList();
        for (Entity unit : hidden) {
            unit.setHidden(true);
        }
        return hidden.size();
    }

    /** MegaMek does not hide units in the air, and its bot deploys units there that can fly. */
    private static boolean canHide(Entity unit) {
        boolean isFlying = unit.isAero() || unit.getMovementMode().isVTOL() || unit.getMovementMode().isWiGE();
        return unit.canHide() && !isFlying && !unit.isOffBoard();
    }
}
