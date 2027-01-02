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

package mekwars.common.gui.starmap;

import java.awt.Color;
import java.util.List;

/**
 * A world as the galactic map draws it.
 *
 * @param id         the number of the world
 * @param name       its name
 * @param x          the position in light years
 * @param y          the position in light years
 * @param color      the color of the owner, or of disputed worlds
 * @param shares     the influence of each faction, the largest first; the rest of the world belongs to nobody
 * @param factories  the number of factories
 * @param warehouses the number of bays
 * @param homeWorld  whether it is the home world of a faction
 */
public record MapWorld(int id, String name, double x, double y, Color color, List<Share> shares, int factories,
      int warehouses, boolean homeWorld) {

    /**
     * The influence of a faction on a world.
     *
     * @param faction the name of the faction
     * @param color   the color of the faction
     * @param portion the share, with 1 for the whole world
     */
    public record Share(String faction, Color color, double portion) {}

    /** @return {@code true} if more than one faction has influence on the world */
    public boolean isContested() {
        return shares.size() > 1;
    }
}
