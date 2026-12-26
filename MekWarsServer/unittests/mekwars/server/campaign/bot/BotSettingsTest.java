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

package mekwars.server.campaign.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Properties;

import mekwars.common.Unit;
import mekwars.server.campaign.DefaultTestOptions;
import mekwars.server.campaign.bot.BotSettings.HostMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how the settings of the bots are read. */
class BotSettingsTest {
    private Properties configuration;
    private BotSettings settings;

    @BeforeEach
    void useDefaults() {
        configuration = DefaultTestOptions.create();
        settings = new BotSettings(configuration::getProperty);
    }

    @Test
    void isOffByDefault() {
        assertFalse(settings.isEnabled());
        assertFalse(settings.isBotOnly("Attack"));
        assertEquals(List.of(Unit.MEK, Unit.VEHICLE), settings.getUnitTypes());
        assertEquals(10, settings.getPorts().size());
        assertEquals(HostMode.AUTO, settings.getHostMode());
    }

    @Test
    void scalesRewards() {
        assertEquals(500, settings.scalePay(1000));
        configuration.setProperty("BotPayPercent", "0");
        assertEquals(0, settings.scalePay(1000));
        configuration.setProperty("BotInfluencePercent", "150");
        assertEquals(15, settings.scaleInfluence(10));
        configuration.setProperty("BotXPPercent", "-5");
        assertEquals(0, settings.scaleExperience(10));
    }

    @Test
    void hidesUnitsOnlyIfAllowed() {
        assertEquals(0, settings.getHiddenUnitsPercent());
        configuration.setProperty("BotHiddenUnits", "true");
        assertEquals(50, settings.getHiddenUnitsPercent());
        configuration.setProperty("BotHiddenUnitsPercent", "150");
        assertEquals(100, settings.getHiddenUnitsPercent());
        configuration.setProperty("BotHiddenUnitsPercent", "-1");
        assertEquals(0, settings.getHiddenUnitsPercent());
    }

    @Test
    void readsLists() {
        configuration.setProperty("BotOnlyOperations", "Raid$ Planetary Assault");
        assertTrue(settings.isBotOnly("raid"));
        assertTrue(settings.isBotOnly("Planetary Assault"));
        assertFalse(settings.isBotOnly("Planetary"));
        configuration.setProperty("BotUnitTypes", "aero$Unknown$BattleArmor");
        assertEquals(List.of(Unit.BATTLEARMOR, Unit.AERO).size(), settings.getUnitTypes().size());
    }

    @Test
    void survivesInvalidValues() {
        configuration.setProperty("BotHostPorts", "none");
        assertTrue(settings.getPorts().isEmpty());
        configuration.setProperty("BotHostPorts", "2400");
        assertEquals(List.of(2400), settings.getPorts());
        configuration.setProperty("BotGunnery", "99");
        assertEquals(8, settings.getGunnery());
        configuration.setProperty("BotHostMode", "Spaceship");
        assertEquals(HostMode.AUTO, settings.getHostMode());
    }

    @Test
    void allowsOnlyKnownContainerPrograms() {
        configuration.setProperty("BotContainerCommand", "cmd /c del");
        assertEquals("docker", settings.getContainerCommand());
        configuration.setProperty("BotContainerCommand", "Podman");
        assertEquals("podman", settings.getContainerCommand());
    }
}
