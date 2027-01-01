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

package mekwars.common.campaign.clientutils;

import java.io.Serial;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Player settings whose names match regardless of case and underscores.
 * <p>
 * The code uses two spellings for many settings, such as {@code MAPTABVISIBLE} and {@code MAP_TAB_VISIBLE}, and players'
 * existing files may contain either one. Both spellings always refer to the same value here. A setting keeps the
 * spelling that it was first stored with, which is normally the one used for its default value.
 */
public class ClientProperties extends Properties {
    @Serial
    private static final long serialVersionUID = 1L;

    /** The spelling in use for each setting, by simplified name. */
    private Map<String, String> spellings = new HashMap<>();

    @Override
    public synchronized Object put(Object key, Object value) {
        String name = (String) key;
        String spelling = spellings.computeIfAbsent(simplify(name), simplified -> name);
        return super.put(spelling, value);
    }

    @Override
    public synchronized String getProperty(String key) {
        return super.getProperty(spellings.getOrDefault(simplify(key), key));
    }

    /** The copy has spellings of its own, so that changes of one do not affect the other. */
    @Override
    public synchronized Object clone() {
        ClientProperties copy = (ClientProperties) super.clone();
        copy.spellings = new HashMap<>(spellings);
        return copy;
    }

    private static String simplify(String name) {
        return name.replace("_", "").toUpperCase(Locale.ROOT);
    }
}
