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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.Properties;

import megamek.common.options.GameOptions;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests how operations set MegaMek's walk-on deployment and hidden units. */
class DeploymentOptionsTest {
    private static String getOptions(String... settings) {
        Properties parameters = new Properties();
        for (int index = 0; index + 1 < settings.length; index += 2) {
            parameters.setProperty(settings[index], settings[index + 1]);
        }
        return DeploymentOptions.get(new Operation("Raid", new DefaultOperation(), parameters));
    }

    @Test
    void megaMekOptionsCountByDefault() {
        assertEquals("", getOptions());
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "3", "-1", "yes", "" })
    void otherValuesLeaveItToTheServer(String value) {
        assertEquals("", getOptions("WalkOnDeployment", value, "HiddenUnits", value));
    }

    @ParameterizedTest
    @CsvSource({ "WalkOnDeployment, walk_on_deployment", "HiddenUnits, hidden_units" })
    void operationSwitchesItOnOrOff(String key, String option) {
        assertEquals("|" + option + "|true", getOptions(key, "1"));
        assertEquals("|" + option + "|false", getOptions(key, "2"));
    }

    @Test
    void optionsAreIndependent() {
        assertEquals("|walk_on_deployment|false|hidden_units|true",
              getOptions("WalkOnDeployment", "2", "HiddenUnits", "1"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "WalkOnDeployment", "HiddenUnits" })
    void megaMekKnowsTheOption(String key) {
        String name = getOptions(key, "1").split("\\|")[1];
        // the server sends all of these options, so this is also what makes its own setting work
        assertInstanceOf(Boolean.class, new GameOptions().getOption(name).getValue());
    }
}
