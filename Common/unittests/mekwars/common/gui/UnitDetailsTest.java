/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.swing.JButton;
import javax.swing.JPanel;

import megamek.client.ui.dialogs.unitSelectorDialogs.EntityReadoutPanel;
import megamek.common.enums.Gender;
import megamek.common.units.BipedMek;
import megamek.common.units.Crew;
import megamek.common.units.CrewType;
import megamek.common.units.Entity;
import org.junit.jupiter.api.Test;

/**
 * Checks the title of the window with the values of a unit.
 */
class UnitDetailsTest {
    private static Entity createUnit(String pilotName, int gunnery, int piloting) {
        Entity unit = new BipedMek();
        unit.setChassis("Atlas");
        unit.setModel("AS7-D");
        unit.setCrew(new Crew(CrewType.SINGLE, pilotName, 1, gunnery, piloting, Gender.FEMALE, false, null));
        return unit;
    }

    @Test
    void titleHasWhatIsKnownAboutThePilot() {
        assertEquals("Atlas AS7-D - Zoë \"Viper\" O'Brien (3/4)",
              UnitDetails.getTitleWithPilot(createUnit("Zoë \"Viper\" O'Brien", 3, 4)));
        assertEquals("Atlas AS7-D (4/5)", UnitDetails.getTitleWithPilot(createUnit("", 4, 5)));
        assertEquals("Atlas AS7-D", UnitDetails.getTitleWithPilot(createUnit("Vacant", 99, 99)));
        Entity unitWithoutCrew = createUnit("", 4, 5);
        unitWithoutCrew.setCrew(null);
        assertEquals("Atlas AS7-D", UnitDetails.getTitleWithPilot(unitWithoutCrew));
    }

    @Test
    void arrowsOnlyShowIfThereAreSeveralPictures() {
        JPanel window = new JPanel();
        EntityReadoutPanel readout = new EntityReadoutPanel();
        JButton arrow = new JButton("<");
        arrow.setEnabled(false);
        readout.add(arrow);
        JButton otherButton = new JButton("<");
        otherButton.setEnabled(false);
        window.add(readout);
        window.add(otherButton);

        UnitDetails.hideUselessArrows(window, false);
        assertFalse(arrow.isVisible());
        assertTrue(otherButton.isVisible());

        arrow.setEnabled(true);
        assertTrue(arrow.isVisible());

        arrow.setEnabled(false);
        assertFalse(arrow.isVisible());
    }
}
