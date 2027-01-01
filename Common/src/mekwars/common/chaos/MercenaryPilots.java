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

package mekwars.common.chaos;

import java.util.Optional;

/** Which pilots can improve in Chaos Campaign: Mercenaries. The operator chooses one for the server. */
public enum MercenaryPilots {
    /**
     * Only a few named pilots improve, with points from the combat pay. A handicap pays for it. These are the rules of
     * Hot Spots: Draconis Reach, see {@link NamedPilotRules}.
     */
    NAMED_PILOTS("NamedPilots"),
    /**
     * All pilots can be trained for support points, as in Campaign Operations. These are the rules of Hot Spots:
     * Hinterlands, see {@link PilotTrainingRules}.
     */
    ALL_PILOTS("AllPilots");

    private final String key;

    MercenaryPilots(String key) {
        this.key = key;
    }

    /** @return the name in settings and saved files, which never changes */
    public String getKey() {
        return key;
    }

    /**
     * Finds a choice by its name in settings and saved files.
     *
     * @param key the name
     *
     * @return the choice, or empty if the name is unknown
     */
    public static Optional<MercenaryPilots> find(String key) {
        for (MercenaryPilots pilots : values()) {
            if (pilots.key.equals(key)) {
                return Optional.of(pilots);
            }
        }
        return Optional.empty();
    }
}
