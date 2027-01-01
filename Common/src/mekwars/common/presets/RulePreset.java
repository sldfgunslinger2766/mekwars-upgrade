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

package mekwars.common.presets;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server settings that an operator has saved under a name. It knows nothing about the format of its file, see
 * {@link RulePresetXml}.
 *
 * @param name        the name that the operator sees
 * @param description what the preset is for; can be empty
 * @param group       the group that the settings belong to
 * @param values      the values by the names of the settings, all of them valid for the group
 */
public record RulePreset(String name, String description, RulePresetGroup group, Map<String, String> values) {

    /** Copies the values and puts them into the order of the group. */
    public RulePreset {
        Map<String, String> sorted = new LinkedHashMap<>();
        for (String setting : group.getSettings()) {
            if (values.containsKey(setting)) {
                sorted.put(setting, values.get(setting));
            }
        }
        boolean isComplete = sorted.size() == values.size();
        boolean isValid = sorted.entrySet().stream().allMatch(value -> group.isValid(value.getKey(), value.getValue()));
        if (!isComplete || !isValid) {
            throw new IllegalArgumentException("Settings that do not fit the group " + group + ": " + values);
        }
        values = Collections.unmodifiableMap(sorted);
    }

    /** @return the settings of the group for which this preset has no value; loading the preset does not change them */
    public List<String> getMissingSettings() {
        return group.getSettings().stream().filter(setting -> !values.containsKey(setting)).toList();
    }
}
