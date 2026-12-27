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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedConstruction;

/** Tests which artillery and gun emplacements a defender gets for a battle value. */
class AutoArmyTest {
    private static final String[] WEIGHTS = {"Light", "Medium", "Heavy", "Assault"};

    private final List<String> files = new ArrayList<>();
    private TestCampaign campaign;
    private MockedConstruction<SUnit> units;

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        for (String weight : WEIGHTS) {
            for (String kind : new String[] {"Artillery", "GunEmplacement"}) {
                campaign.set("BVFor" + weight + kind, 100)
                      .set("Max" + weight + kind, 0)
                      .set(weight + kind + "File", weight + ".blk");
            }
        }
        // the units would need unit files, so only remember which were asked for
        units = mockConstruction(SUnit.class, (unit, context) -> {
            files.add((String) context.arguments().get(1));
            when(unit.getBVForMatch()).thenReturn(100);
        });
    }

    @AfterEach
    void tearDown() {
        units.close();
        campaign.close();
    }

    @ParameterizedTest
    @CsvSource({"false, Artillery", "true, GunEmplacement"})
    void unitsAreAddedWhileTheBattleValueIsEnough(boolean guns, String kind) {
        campaign.set("MaxLight" + kind, 10);

        AutoArmy army = new AutoArmy(350, guns);

        assertEquals(List.of("Light.blk", "Light.blk", "Light.blk"), files);
        assertEquals(300, army.getBV());
    }

    @ParameterizedTest
    @CsvSource({"false, Artillery", "true, GunEmplacement"})
    void noMoreThanTheMaximumOfEachWeight(boolean guns, String kind) {
        for (String weight : WEIGHTS) {
            campaign.set("Max" + weight + kind, 1);
        }
        campaign.set("MaxHeavy" + kind, 2);

        AutoArmy army = new AutoArmy(10_000, guns);

        assertEquals(List.of("Assault.blk", "Heavy.blk", "Heavy.blk", "Light.blk", "Medium.blk"),
              files.stream().sorted().toList());
        assertEquals(5, army.getUnits().size());
    }

    @ParameterizedTest
    @CsvSource({"0", "-100"})
    void noBattleValueGivesNoUnits(int battleValue) {
        campaign.set("MaxLightArtillery", 10);

        assertEquals(0, new AutoArmy(battleValue, false).getUnits().size());
    }

    @ParameterizedTest
    @CsvSource({"0, first.blk", "1, second.blk"})
    void oneOfSeveralFilesIsChosenByChance(int roll, String expected) {
        campaign.set("MaxLightArtillery", 1).set("LightArtilleryFile", "first.blk$second.blk");
        doReturn(roll).when(campaign.main()).getRandomNumber(2);

        new AutoArmy(100, false);

        assertEquals(List.of(expected), files);
    }
}
