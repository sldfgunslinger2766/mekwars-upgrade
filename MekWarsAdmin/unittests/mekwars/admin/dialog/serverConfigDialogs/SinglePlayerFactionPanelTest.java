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
package mekwars.admin.dialog.serverConfigDialogs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.stream.Stream;
import javax.swing.JCheckBox;
import javax.swing.JTextField;

import org.junit.jupiter.api.Test;

/** Tests the page of the server configuration for single player factions. */
class SinglePlayerFactionPanelTest {
    private static Stream<Component> allComponents(Container container) {
        return Stream.of(container.getComponents())
                     .flatMap(component -> Stream.concat(Stream.of(component),
                           (component instanceof Container inner) ? allComponents(inner) : Stream.empty()));
    }

    private static boolean hasField(Class<? extends Component> type, String name) {
        return allComponents(new SinglePlayerFactionPanel())
                     .anyMatch(component -> type.isInstance(component) && name.equals(component.getName()));
    }

    /** The dialog finds the settings by the names of the fields. */
    @Test
    void planetsAndProtectionHaveFields() {
        for (String name : List.of("ReplacementPlanetDelay", "ReplacementPlanetSize", "NewFactionProtection",
              "ReplacementPlanetProtection")) {
            assertTrue(hasField(JTextField.class, name), name);
        }
        for (String name : List.of("NewFactionsGetNewPlanets", "ProtectionEndsWithAttack")) {
            assertTrue(hasField(JCheckBox.class, name), name);
        }
    }
}
