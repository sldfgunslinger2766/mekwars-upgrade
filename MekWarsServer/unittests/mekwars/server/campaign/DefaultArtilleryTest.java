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

package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import megamek.common.equipment.EquipmentType;
import megamek.common.equipment.WeaponType;
import megamek.common.loaders.EntityLoadingException;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests that the units of the free artillery exist. Without its file, players get the error unit instead. */
class DefaultArtilleryTest {
    private static final Path UNIT_FILES = Path.of(System.getProperty("mekwars.unitFiles"));

    @ParameterizedTest
    @CsvSource({ "LightArtilleryFile, ISThumper", "MediumArtilleryFile, ISSniper", "HeavyArtilleryFile, ISLongTom",
                 "AssaultArtilleryFile, ISArrowIV" })
    void theSuppliedUnitHasTheWeapon(String setting, String weapon) throws IOException, EntityLoadingException {
        EquipmentType.initializeTypes();
        DefaultServerOptions options = new DefaultServerOptions();
        options.createDefaults();
        String fileName = options.getServerDefaults().getProperty(setting);
        List<Path> files;
        try (Stream<Path> all = Files.walk(UNIT_FILES)) {
            files = all.filter(file -> file.getFileName().toString().equals(fileName)).toList();
        }
        assertEquals(1, files.size(), fileName);

        Entity entity = new MekFileParser(files.getFirst().toFile()).getEntity();

        List<WeaponType> artillery = entity.getWeaponList().stream().map(mounted -> mounted.getType())
                                           .filter(type -> type.hasFlag(WeaponType.F_ARTILLERY)).toList();
        assertEquals(List.of(EquipmentType.get(weapon)), artillery);
        assertTrue(entity.getAmmo().stream().anyMatch(ammo -> ammo.getType().getAmmoType()
                                                                    == artillery.getFirst().getAmmoType()));
    }
}
