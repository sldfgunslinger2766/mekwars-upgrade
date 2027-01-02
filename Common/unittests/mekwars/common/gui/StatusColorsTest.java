/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

import mekwars.common.gui.StatusColors.Meaning;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

/** Tests the colors for the states of units and players. */
class StatusColorsTest {
    @ParameterizedTest
    @EnumSource(StatusColors.class)
    void settingIsReadAgain(StatusColors colors) {
        assertSame(colors, StatusColors.parse(colors.getSettingValue()));
    }

    @Test
    void unknownSettingGivesTheStandard() {
        assertSame(StatusColors.STANDARD, StatusColors.parse("unknown"));
        assertSame(StatusColors.STANDARD, StatusColors.parse(null));
    }

    @ParameterizedTest
    @EnumSource(StatusColors.class)
    void meaningsDifferOnLightAndDarkWindows(StatusColors colors) {
        for (Color background : new Color[] { Color.BLACK, Color.WHITE }) {
            Set<Color> found = new HashSet<>();
            for (Meaning meaning : new Meaning[] { Meaning.GOOD, Meaning.WARNING, Meaning.DANGER }) {
                found.add(colors.getColor(meaning, background));
            }
            assertEquals(3, found.size());
        }
    }
}
