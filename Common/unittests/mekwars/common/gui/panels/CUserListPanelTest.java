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

package mekwars.common.gui.panels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.StatusColors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests how the list of users follows the settings of the player. */
class CUserListPanelTest {
    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void activityButtonFollowsTheSettingThatItsMenuSaves(boolean visible) {
        CUserListPanel panel = createPanel(visible);
        assertEquals(visible, panel.getActivateButton().isVisible());
    }

    @Test
    void activityButtonSaysWhatThePlayerCanDoNext() {
        CUserListPanel panel = createPanel(true);
        panel.setLoggedIn(false);
        assertEquals("Login", panel.getActivateButton().getText());
        panel.setLoggedIn(true);
        assertEquals("Activate", panel.getActivateButton().getText());
        panel.setActivityButton(false);
        assertEquals("Deactivate", panel.getActivateButton().getText());
        assertNull(panel.getActivateButton().getIcon());
    }

    @Test
    void numberOfPlayersStaysHiddenInANewTheme() {
        CUserListPanel panel = createPanel(true);
        panel.getCountLabel().setVisible(false);

        panel.refreshTheme();

        assertFalse(panel.getCountLabel().isVisible());
        assertEquals("Players (0)", panel.getCountLabel().getText());
    }

    @Test
    void sliderShowsTheStateAfterTheLogin() {
        CUserListPanel panel = createPanel(true);
        DutySlider slider = (DutySlider) panel.getActivateButton();
        panel.setLoggedIn(false);
        assertFalse(slider.isSlider());

        panel.setLoggedIn(true);
        assertTrue(slider.isSlider());
        assertFalse(slider.isPvp());
        panel.setActivityButton(false);
        assertTrue(slider.isPvp());
        panel.setActivateButtonText("Disconnected");
        assertFalse(slider.isSlider());
    }

    @ParameterizedTest
    @CsvSource({"false, garrison", "true, reserve"})
    void serverChoosesTheNamesOfTheStates(boolean isClassic, String name) {
        DutySlider slider = new DutySlider(() -> StatusColors.STANDARD, () -> isClassic);
        slider.showSlider(false, "Activate");
        assertTrue(slider.getToolTipText().contains("in " + name), slider.getToolTipText());
    }

    /** The slider waits for the server, so a click does not move it. */
    @ParameterizedTest
    @CsvSource({ "true, 150, 1", "true, 20, 0", "false, 150, 0" })
    void onlyTheOtherSideOfTheSliderCanBeClicked(boolean isEnabled, int x, int clicks) {
        DutySlider slider = new DutySlider(() -> StatusColors.STANDARD, () -> false);
        AtomicInteger count = new AtomicInteger();
        slider.addActionListener(event -> count.incrementAndGet());
        slider.setSize(180, 32);
        slider.showSlider(false, "Activate");
        slider.setEnabled(isEnabled);

        slider.dispatchEvent(new MouseEvent(slider, MouseEvent.MOUSE_RELEASED, 0, 0, x, 10, 1, false,
              MouseEvent.BUTTON1));

        assertEquals(clicks, count.get());
        assertFalse(slider.isPvp());
    }

    private static CUserListPanel createPanel(boolean visible) {
        IClientConfig config = mock(IClientConfig.class);
        when(config.getParam(anyString())).thenReturn("");
        when(config.isParam("USER_LIST_ACTIVITY_BUTTON")).thenReturn(visible);
        IClient client = mock(IClient.class);
        when(client.getConfig()).thenReturn(config);
        when(client.getConfigParam(anyString())).thenReturn("");
        when(client.getServerConfigs(anyString())).thenReturn("false");
        when(client.getUsers()).thenReturn(List.of());
        return new CUserListPanel(client);
    }
}
