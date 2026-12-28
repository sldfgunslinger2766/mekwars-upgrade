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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import mekwars.common.Influences;
import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.DefaultTestOptions;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the life of the bot players, and which faction they fight for. */
class BotPlayersTest {
    private CampaignMain previousCampaign;

    @BeforeEach
    void useDefaultOptions() {
        Properties options = DefaultTestOptions.create();
        CampaignMain campaign = mock(CampaignMain.class, CALLS_REAL_METHODS);
        doAnswer(call -> options.getProperty(call.getArgument(0), "-1").trim()).when(campaign).getConfig(anyString());
        doNothing().when(campaign).releaseLostSoul(anyString());
        doReturn(createHouse("Training", 9)).when(campaign).getHouseFromPartialString(anyString());
        previousCampaign = CampaignMain.campaignMain;
        CampaignMain.campaignMain = campaign;
    }

    @AfterEach
    void restoreCampaign() {
        CampaignMain.campaignMain = previousCampaign;
    }

    @Test
    void recognizesNames() {
        assertTrue(BotPlayers.isBot("[bot] davion"));
        assertFalse(BotPlayers.isBot("Davion [Bot]"));
        assertFalse(BotPlayers.isBot(null));
    }

    @Test
    void tickDoesNotLogABotOut() {
        SHouse house = createHouse("Davion", 1);
        SPlayer bot = BotPlayers.create(house, 1);
        doReturn(bot).when(CampaignMain.campaignMain).getPlayer(bot.getName());

        // the tick does this with all players who have no client
        CampaignMain.campaignMain.doLogoutPlayer(bot.getName());

        assertSame(bot, house.getPlayer(bot.getName()));
    }

    @Test
    void createsAsManyAsAllowedAndRemovesThem() {
        SHouse house = createHouse("Davion", 1);

        SPlayer first = BotPlayers.create(house, 2);
        SPlayer second = BotPlayers.create(house, 2);

        assertEquals("[Bot] Davion", first.getName());
        assertEquals("[Bot] Davion 2", second.getName());
        assertNull(BotPlayers.create(house, 2));
        assertSame(first, house.getPlayer("[Bot] Davion"));

        BotPlayers.remove(first);
        assertNull(house.getPlayer("[Bot] Davion"));
        assertFalse(house.getSmallPlayers().containsKey("[bot] davion"));
        assertNotNull(BotPlayers.create(house, 2));
    }

    @Test
    void strongestOtherFactionDefends() {
        SHouse attacker = createHouse("Davion", 1);
        SHouse weak = createHouse("Liao", 2);
        SHouse strong = createHouse("Marik", 3);
        SHouse nobody = createHouse("None", -1);

        assertSame(strong, BotPlayers.findDefender(createPlanet(Map.of(attacker, 50, weak, 10, strong, 15, nobody,
              25)), attacker));
        assertNull(BotPlayers.findDefender(createPlanet(Map.of(attacker, 60, nobody, 40)), attacker));
    }

    private static SHouse createHouse(String name, int id) {
        SHouse house = new SHouse(id, name, "#0000FF", 4, 5, name.substring(0, 2));
        house.setId(id);
        return house;
    }

    private static SPlanet createPlanet(Map<SHouse, Integer> influence) {
        Influences influences = mock(Influences.class);
        when(influences.getHouses()).thenReturn(new java.util.HashSet<House>(influence.keySet()));
        Map<Integer, Integer> amounts = new HashMap<>();
        influence.forEach((house, amount) -> amounts.put(house.getId(), amount));
        when(influences.getInfluence(org.mockito.ArgumentMatchers.anyInt()))
              .thenAnswer(call -> amounts.getOrDefault(call.<Integer>getArgument(0), 0));
        SPlanet planet = mock(SPlanet.class);
        when(planet.getInfluence()).thenReturn(influences);
        return planet;
    }
}
