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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.StringTokenizer;

import megamek.common.enums.BuildingType;
import mekwars.common.campaign.Buildings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the text forms of an open game and of the buildings of a battle. */
class MMGameTest {
    @ParameterizedTest
    @ValueSource(strings = { "Host~10.0.0.1~2346~8~0.51~ ~", "Host~10.0.0.1~2346~8~0.51~My game~Ann~Bob~" })
    void aGameIsTheSameAfterSendingIt(String text) {
        assertEquals(text, new MMGame(text).toString());
    }

    @Test
    void gamesOfTheSameHostAreEqual() {
        MMGame game = new MMGame("Host", "10.0.0.1", 2346, 8, "0.51", "");

        assertEquals(new MMGame("host~other~1~2~x"), game);
        assertEquals(List.of(), List.copyOf(game.getCurrentPlayers()));
    }

    @Test
    void buildingsAreTheSameAfterSendingThem() {
        Buildings buildings = new Buildings();
        buildings.setTotalBuildings(10);
        buildings.setMinBuildings(2);
        buildings.setMinFloors(1);
        buildings.setMaxFloors(4);
        buildings.setMinCF(20);
        buildings.setMaxCF(40);
        buildings.setBuildingType(BuildingType.HEAVY);
        buildings.setStartingEdge(Buildings.SOUTH);

        Buildings copy = new Buildings();
        copy.fromString(new StringTokenizer(buildings.toString(), "|"));

        assertEquals(buildings.toString(), copy.toString());
    }
}
