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

import java.util.EnumSet;
import java.util.ResourceBundle;
import java.util.Set;

/** What a player can show and hide on the galactic map. The order is that of the saved settings: only add at the end. */
public enum MapLayer {
    NAMES(true),
    INFLUENCE(true),
    FACTORIES(true),
    WAREHOUSES(false),
    RANGES(true),
    CHANGES(true),
    /** The lines of the file {@code data/mapoverlay.txt}. The one that comes with the client is only an example. */
    LINES(false),
    TOOLTIPS(true),
    TERRITORIES(true),
    GRID(true),
    /** The picture that an operator can put behind the worlds. */
    PICTURE(true),
    LEGEND(false),
    /** The names over the territories, while the map shows a large part of space. */
    FACTION_NAMES(true);

    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.starmap.StarMap");

    private final boolean shownByDefault;

    MapLayer(boolean shownByDefault) {
        this.shownByDefault = shownByDefault;
    }

    /** @return whether each layer is shown before the player changes it, in the order of the layers */
    public static boolean[] createDefaults() {
        boolean[] result = new boolean[values().length];
        for (MapLayer layer : values()) {
            result[layer.ordinal()] = layer.shownByDefault;
        }
        return result;
    }

    /**
     * @param saved the saved state of each layer
     *
     * @return the layers that are shown
     */
    public static Set<MapLayer> getShown(boolean[] saved) {
        Set<MapLayer> result = EnumSet.noneOf(MapLayer.class);
        for (MapLayer layer : values()) {
            if ((layer.ordinal() < saved.length) && saved[layer.ordinal()]) {
                result.add(layer);
            }
        }
        return result;
    }

    /** @return the name that the player sees */
    @Override
    public String toString() {
        return MESSAGES.getString("layer." + name());
    }
}
