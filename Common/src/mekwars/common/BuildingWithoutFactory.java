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

import java.util.function.UnaryOperator;

/**
 * The settings that let factions build units without owning a factory for them. There is one for each type of unit, and
 * {@link #ALL_TYPES} for all of them. The units cost as much money, influence and components as those of a factory.
 */
public final class BuildingWithoutFactory {
    /** The setting that allows it for all types of units, whatever the settings of the types are. */
    public static final String ALL_TYPES = "BuildAllWithoutFactory";

    private BuildingWithoutFactory() {}

    /**
     * @param unitType a type of unit, for example {@link Unit#INFANTRY}
     *
     * @return the name of the setting for this type, for example {@code BuildInfantryWithoutFactory}
     */
    public static String getSetting(int unitType) {
        return "Build" + Unit.getTypeClassDesc(unitType) + "WithoutFactory";
    }

    /**
     * Decides whether the settings allow it. The server must also have a build table for the units.
     *
     * @param unitType    a type of unit, for example {@link Unit#INFANTRY}
     * @param weightClass a weight class, for example {@link Unit#LIGHT}
     * @param settings    returns the value of a setting of the faction
     *
     * @return {@code true} if the units can be built without a factory
     */
    public static boolean isAllowed(int unitType, int weightClass, UnaryOperator<String> settings) {
        boolean isAllowed = isOn(ALL_TYPES, settings) || isOn(getSetting(unitType), settings);
        if (!isAllowed || !isOn("Use" + Unit.getTypeClassDesc(unitType), settings)) {
            return false;
        }
        boolean hasOnlyLightUnits = (unitType == Unit.INFANTRY) && isOn("UseOnlyLightInfantry", settings);
        return !hasOnlyLightUnits || (weightClass == Unit.LIGHT);
    }

    private static boolean isOn(String setting, UnaryOperator<String> settings) {
        return Boolean.parseBoolean(settings.apply(setting));
    }
}
