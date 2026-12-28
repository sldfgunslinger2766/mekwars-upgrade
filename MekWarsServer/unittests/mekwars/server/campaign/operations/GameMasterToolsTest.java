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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import megamek.common.options.GameOptions;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests who may use the tools for game masters. */
class GameMasterToolsTest {
    private static final String REFEREE = "Referee";

    private TestCampaign campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new TestCampaign().set(GameMasterTools.ALLOW_KEY, true);
        setLevel(100);
    }

    @AfterEach
    void closeCampaign() {
        campaign.close();
    }

    private void setLevel(int level) {
        doReturn(level).when(campaign.server()).getUserLevel(REFEREE);
    }

    private static boolean isPermitted() {
        return GameMasterTools.getPermission(REFEREE).isPermitted();
    }

    @Test
    void toolsAreOffByDefault() {
        campaign.close();
        campaign = new TestCampaign();
        setLevel(200);
        assertFalse(isPermitted());
        assertEquals("allow_game_master|false|", GameMasterTools.getOption());
    }

    @ParameterizedTest
    @CsvSource({ "0, false", "2, false", "99, false", "100, true", "200, true" })
    void moderatorsArePermittedByDefault(int level, boolean isPermitted) {
        setLevel(level);
        assertEquals(isPermitted, isPermitted());
    }

    @Test
    void settingsCountAtOnce() {
        assertTrue(isPermitted());
        campaign.set(GameMasterTools.MINIMUM_LEVEL_KEY, 200);
        assertFalse(isPermitted());
        campaign.set(GameMasterTools.MINIMUM_LEVEL_KEY, 30);
        assertTrue(isPermitted());
        campaign.set(GameMasterTools.ALLOW_KEY, false);
        assertFalse(isPermitted());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "moderator", "0", "-1" })
    void invalidMinimumLevelPermitsNobody(String level) {
        setLevel(200);
        campaign.set(GameMasterTools.MINIMUM_LEVEL_KEY, level);
        assertFalse(isPermitted());
    }

    @Test
    void playersInAnOperationAreRefused() {
        SPlayer player = mock(SPlayer.class);
        campaign.addPlayer(REFEREE, player);
        assertTrue(isPermitted());
        doReturn(mock(ShortOperation.class)).when(campaign.operations()).getShortOpForPlayer(player);
        assertFalse(isPermitted());
    }

    @Test
    void megaMekKnowsTheOption() {
        String[] option = GameMasterTools.getOption().split("\\|");
        assertInstanceOf(Boolean.class, new GameOptions().getOption(option[0]).getValue());
        assertEquals("true", option[1]);
    }
}
