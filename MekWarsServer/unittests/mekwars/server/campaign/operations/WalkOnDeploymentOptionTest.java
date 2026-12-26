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
import org.junit.jupiter.params.provider.ValueSource;

class WalkOnDeploymentOptionTest {
    private static String getOption(String value) {
        Properties parameters = new Properties();
        parameters.setProperty("WalkOnDeployment", value);
        return WalkOnDeploymentOption.get(new Operation("Raid", new DefaultOperation(), parameters));
    }

    @Test
    void megaMekOptionsCountByDefault() {
        Operation operation = new Operation("Raid", new DefaultOperation(), new Properties());
        assertEquals("", WalkOnDeploymentOption.get(operation));
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "3", "-1", "yes", "" })
    void otherValuesLeaveItToTheServer(String value) {
        assertEquals("", getOption(value));
    }

    @Test
    void operationSwitchesItOnOrOff() {
        assertEquals("|walk_on_deployment|true", getOption("1"));
        assertEquals("|walk_on_deployment|false", getOption("2"));
    }

    @Test
    void megaMekKnowsTheOption() {
        String name = getOption("1").split("\\|")[1];
        // the server sends all of these options, so this is also what makes its own setting work
        assertInstanceOf(Boolean.class, new GameOptions().getOption(name).getValue());
    }
}
