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

import java.util.HashMap;
import java.util.Map;

import mekwars.common.Influences;

/**
 * Forgets the changes of worlds when the player has seen them for long enough. Otherwise, the map would mark them until the
 * player asks for new data, which is not necessary any more. Only for the thread of the windows.
 */
public final class RecentChanges {
    private final Map<Integer, Influences> changes;
    private final int duration;
    private final Map<Integer, Seen> seen = new HashMap<>();

    private record Seen(Influences change, int count) {}

    /**
     * @param changes  the changes by the number of the world; old ones are removed from it
     * @param duration how often {@link #countSeen} is called before a change is old
     */
    public RecentChanges(Map<Integer, Influences> changes, int duration) {
        this.changes = changes;
        this.duration = duration;
    }

    /** Call this regularly, but only while the player sees the map. A world that changes again starts anew. */
    public void countSeen() {
        seen.keySet().retainAll(changes.keySet());
        for (Map.Entry<Integer, Influences> entry : Map.copyOf(changes).entrySet()) {
            Seen last = seen.get(entry.getKey());
            boolean isSame = (last != null) && (last.change() == entry.getValue());
            int count = isSame ? last.count() + 1 : 1;
            if (count > duration) {
                changes.remove(entry.getKey());
                seen.remove(entry.getKey());
            } else {
                seen.put(entry.getKey(), new Seen(entry.getValue(), count));
            }
        }
    }
}
