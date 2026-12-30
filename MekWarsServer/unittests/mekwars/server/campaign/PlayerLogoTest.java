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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests how messages show the logos of players, also those that were saved before the server checked them. */
class PlayerLogoTest {
    private final SPlayer player = mock(SPlayer.class);
    private final SHouse house = mock(SHouse.class);

    @Test
    void logoOfThePlayerIsShown() {
        assertEquals("<img height=\"150\" width=\"150\" src =\"https://example.com/a.jpg\">",
              show("https://example.com/a.jpg"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "a.jpg\"><b>Hello</b>", "a.jpg' width='9999", "<b>", "a>b" })
    void harmfulOldLogoIsReplacedByThatOfTheFaction(String logo) {
        assertEquals("<img height=\"150\" width=\"150\" src =\"faction.jpg\">", show(logo));
    }

    private String show(String logo) {
        when(house.getLogo()).thenReturn("faction.jpg");
        when(player.getMyHouse()).thenReturn(house);
        when(player.getMyLogo()).thenReturn(logo);
        return PlayerLogo.toHtml(player);
    }
}
