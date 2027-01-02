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
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.ChaosValue;
import mekwars.common.chaos.RepairTimeSetting;

/**
 * Server settings that belong together and are saved in one {@link RulePreset}. Only settings that are listed here are
 * ever written to or read from a preset file.
 *
 * <p>Never list passwords, tokens, paths, addresses or values that the server changes itself: operators pass these files
 * on to others.</p>
 */
public enum RulePresetGroup {
    /** The campaign months, the own barracks and the training of pilots, and all settings of {@link ChaosSetting}. */
    CHAOS_CAMPAIGN("ChaosCampaign", getChaosSettings());

    private final String key;
    private final Map<String, Predicate<String>> settings;

    RulePresetGroup(String key, Map<String, Predicate<String>> settings) {
        this.key = key;
        this.settings = Collections.unmodifiableMap(settings);
    }

    private static Map<String, Predicate<String>> getChaosSettings() {
        Map<String, Predicate<String>> settings = new LinkedHashMap<>();
        for (String name : List.of("UseCampaignMonths", "AllowSittingOut", "AllowPersonalPilotQueues",
              "PlayersCanBuyPilotUpgrades")) {
            settings.put(name, ChaosValue.SWITCH::isValid);
        }
        settings.put("BattlesPerMonth", ChaosValue.BATTLES_PER_MONTH::isValid);
        for (RepairTimeSetting setting : RepairTimeSetting.values()) {
            settings.put(setting.getKey(), setting.getValue()::isValid);
        }
        for (ChaosSetting setting : ChaosSetting.values()) {
            settings.put(setting.getKey(), setting.getValue()::isValid);
        }
        return settings;
    }

    /** @return the name of the group in a preset file */
    public String getKey() {
        return key;
    }

    /** @return the names of the server settings of this group, in the order in which they are shown and saved */
    public Set<String> getSettings() {
        return settings.keySet();
    }

    /**
     * @param setting the name of a server setting
     *
     * @return the name of the part to which it belongs, or empty if it is only loaded together with everything
     */
    public Optional<String> getPart(String setting) {
        for (ChaosSetting chaosSetting : ChaosSetting.values()) {
            if (chaosSetting.getKey().equals(setting)) {
                return chaosSetting.getPart().map(Enum::name);
            }
        }
        return Optional.empty();
    }

    /** @return the names of the parts that can be loaded alone */
    public List<String> getParts() {
        return getSettings().stream().flatMap(setting -> getPart(setting).stream()).distinct().sorted().toList();
    }

    /**
     * Checks a value before it gets into a preset or out of one.
     *
     * @param setting the name of a server setting
     * @param value   its value, or {@code null}
     *
     * @return {@code true} if the setting belongs to this group and can have this value
     */
    public boolean isValid(String setting, String value) {
        Predicate<String> check = settings.get(setting);
        return (check != null) && (value != null) && check.test(value);
    }

    /**
     * Finds a group by its name in a preset file.
     *
     * @param key the name of the group
     *
     * @return the group, or empty if this version does not know it
     */
    public static Optional<RulePresetGroup> find(String key) {
        for (RulePresetGroup group : values()) {
            if (group.key.equals(key)) {
                return Optional.of(group);
            }
        }
        return Optional.empty();
    }
}
