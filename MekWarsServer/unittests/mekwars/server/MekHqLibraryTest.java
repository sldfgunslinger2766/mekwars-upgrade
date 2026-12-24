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
package mekwars.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import mekhq.campaign.universe.Faction;
import mekhq.campaign.universe.Factions;
import mekhq.campaign.universe.PlanetarySystem;
import mekhq.campaign.universe.Systems;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Shows that MekWars can call MekHQ and that MekHQ finds its data.
 */
class MekHqLibraryTest {
    private static final LocalDate SUCCESSION_WARS_DATE = LocalDate.of(3025, 1, 1);
    /** The data has more than 3,000 systems; a much lower number means that files were not read. */
    private static final int MINIMUM_SYSTEM_COUNT = 2_000;

    @BeforeAll
    static void loadUniverse() throws Exception {
        Factions.setInstance(Factions.loadDefault(false));
        Systems.setInstance(Systems.loadDefault());
    }

    @Test
    void findsFactions() {
        Faction davion = Factions.getInstance().getFaction("FS");

        assertEquals("FS", davion.getShortName());
        assertEquals("Federated Suns", davion.getFullName(SUCCESSION_WARS_DATE.getYear()));
    }

    @Test
    void findsPlanetarySystems() {
        Systems systems = Systems.getInstance();
        assertTrue(systems.getSystems().size() > MINIMUM_SYSTEM_COUNT);

        PlanetarySystem newAvalon = systems.getSystemByName("New Avalon", SUCCESSION_WARS_DATE);
        assertNotNull(newAvalon);
        boolean isDavionSystem = newAvalon.getFactionSet(SUCCESSION_WARS_DATE).stream()
              .anyMatch(faction -> "FS".equals(faction.getShortName()));
        assertTrue(isDavionSystem);
    }
}
