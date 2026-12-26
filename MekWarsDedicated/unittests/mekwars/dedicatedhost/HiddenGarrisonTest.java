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

package mekwars.dedicatedhost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;

import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import megamek.common.units.EntityMovementMode;
import megamek.common.units.Mek;
import megamek.common.units.VTOL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests which units of a bot are hidden. */
class HiddenGarrisonTest {
    private final List<Entity> garrison = new ArrayList<>();

    @BeforeEach
    void createGarrison() {
        for (int walkMP : new int[] { 6, 3, 5, 4 }) {
            Mek mek = new BipedMek();
            mek.setOriginalWalkMP(walkMP);
            addUnit(mek);
        }
    }

    private void addUnit(Entity unit) {
        unit.setId(garrison.size());
        garrison.add(unit);
    }

    private List<Integer> getHiddenIds() {
        return garrison.stream().filter(Entity::isHidden).map(Entity::getId).toList();
    }

    @Test
    void hidesTheSlowestUnits() {
        assertEquals(2, HiddenGarrison.hide(garrison, 50));
        assertEquals(List.of(1, 3), getHiddenIds());
    }

    @Test
    void hidesNothingOrEverything() {
        assertEquals(0, HiddenGarrison.hide(garrison, 0));
        assertEquals(List.of(), getHiddenIds());
        assertEquals(4, HiddenGarrison.hide(garrison, 100));
    }

    @Test
    void doesNotHideFlyingUnits() {
        VTOL vtol = new VTOL();
        vtol.setMovementMode(EntityMovementMode.VTOL);
        addUnit(vtol);

        assertEquals(4, HiddenGarrison.hide(garrison, 100));
        assertFalse(vtol.isHidden());
    }
}
