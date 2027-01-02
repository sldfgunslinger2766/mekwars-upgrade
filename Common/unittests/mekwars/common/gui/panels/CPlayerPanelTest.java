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

package mekwars.common.gui.panels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Component;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.PlayerMonthInfo;
import mekwars.common.campaign.WarchestInfo;
import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosSetting;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests which values the bar at the top of the window shows on servers with different settings. */
class CPlayerPanelTest {
    private final IClient client = mock(IClient.class);
    private final CPlayer player = mock(CPlayer.class);

    @BeforeEach
    void preparePlayer() {
        for (ChaosSetting setting : ChaosSetting.values()) {
            when(client.getServerConfigs(setting.getKey())).thenReturn(setting.getDefaultValue());
        }
        for (String name : List.of("MoneyLongName", "FluLongName", "RPLongName")) {
            when(client.getServerConfigs(name)).thenReturn(name);
        }
        when(client.getServerConfigs("FreeBuild_Limit")).thenReturn("0");
        IClientConfig config = mock(IClientConfig.class);
        when(client.getConfig()).thenReturn(config);
        when(client.getPlayer()).thenReturn(player);
        when(client.moneyOrFluMessage(anyBoolean(), anyBoolean(), anyInt())).thenReturn("5 CB");
        when(player.getName()).thenReturn("Player");
        when(player.getMyLogo()).thenReturn("");
        when(player.getMoney()).thenReturn(42);
        when(player.getWarchest()).thenReturn(new WarchestInfo(7, 0, 0, 0));
        when(player.getSupportPoints()).thenReturn(9);
        when(player.getAvailableTechs()).thenReturn(new ArrayList<>());
        when(player.getCampaignMonth()).thenReturn(PlayerMonthInfo.UNKNOWN);
    }

    private CPlayerPanel createPanel() {
        CPlayerPanel panel = new CPlayerPanel(client);
        panel.refresh();
        return panel;
    }

    private static List<String> getValues(CPlayerPanel panel) {
        return Stream.of(panel.getTiles().getComponents()).filter(Component::isVisible)
                     .filter(StatTile.class::isInstance).map(tile -> ((StatTile) tile).getValue()).toList();
    }

    @ParameterizedTest
    @CsvSource({ "Classic, true, false, false", "ChaosCampaign, false, true, true",
                 "ChaosCampaignMercenaries, false, false, true" })
    void showsTheCurrenciesOfTheServer(String system, boolean hasMoney, boolean hasWarchest, boolean hasSupport) {
        when(client.getServerConfigs("CampaignSystem")).thenReturn(system);
        List<String> values = getValues(createPanel());
        assertEquals(hasMoney, values.contains("42"), values.toString());
        assertEquals(hasWarchest, values.contains("7"), values.toString());
        assertEquals(hasSupport, values.contains("9"), values.toString());
    }

    @Test
    void monthIsHiddenUntilTheServerHasToldIt() {
        when(client.getServerConfigs("UseCampaignMonths")).thenReturn("true");
        CPlayerPanel panel = createPanel();
        assertFalse(panel.getMonthButton().isVisible());
        int tileCount = getValues(panel).size();

        when(player.getCampaignMonth()).thenReturn(new PlayerMonthInfo(3, true, false, 0, false,
              PlayerMonthInfo.UNKNOWN.repairTime()));
        panel.refresh();
        assertTrue(panel.getMonthButton().isVisible());
        assertEquals(panel.getTiles().getComponent(0).getPreferredSize().height,
              panel.getMonthButton().getPreferredSize().height);
        assertEquals(tileCount + 1, getValues(panel).size());
        assertTrue(getValues(panel).contains("3 (downtime)"), getValues(panel).toString());
    }

    @ParameterizedTest
    @CsvSource({ "https://example.org/a.png, true", "file:///C:/a.png, false", "a.png, false" })
    void logosAreOnlyLoadedFromTheWeb(String address, boolean isLoaded) {
        assertEquals(isLoaded, LogoView.isWebAddress(address));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void logoOnlyHasABackgroundIfThePlayerWantsIt(boolean isWanted) {
        LogoView view = new LogoView();
        view.setLogo(new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB));
        view.setBackgroundVisible(isWanted);
        view.setSize(LogoView.LARGE, LogoView.LARGE);
        BufferedImage picture = new BufferedImage(LogoView.LARGE, LogoView.LARGE, BufferedImage.TYPE_INT_ARGB);

        view.paint(picture.createGraphics());

        assertEquals(isWanted, (picture.getRGB(LogoView.LARGE / 2, LogoView.LARGE / 2) >>> 24) > 0);
    }

    @Test
    void experienceCanBeHidden() {
        when(player.getExp()).thenReturn(777);
        CPlayerPanel panel = createPanel();
        assertFalse(getValues(panel).contains("777"));

        when(client.getConfig().isParam("SHOW_EXPERIENCE")).thenReturn(true);
        panel.refresh();
        assertTrue(getValues(panel).contains("777"), getValues(panel).toString());
    }

    @Test
    void classicCampaignHasExperienceNextToTheMoney() {
        when(client.getServerConfigs("CampaignSystem")).thenReturn("Classic");
        when(player.getExp()).thenReturn(777);
        when(client.getConfig().isParam(anyString())).thenReturn(true);
        List<String> values = getValues(createPanel());
        assertFalse(values.contains("\u2013"), "Reputation does not exist: " + values);
        assertEquals(values.indexOf("777") + 1, values.indexOf("42"), values.toString());
    }

    @Test
    void reputationHasAnEmptyBoxThatCanBeHidden() {
        when(client.getServerConfigs("CampaignSystem")).thenReturn("ChaosCampaign");
        CPlayerPanel panel = createPanel();
        assertFalse(getValues(panel).contains("\u2013"));

        when(client.getConfig().isParam("SHOW_REPUTATION")).thenReturn(true);
        panel.refresh();
        assertTrue(getValues(panel).contains("\u2013"), getValues(panel).toString());
    }

    @Test
    void ratingCanBeHidden() {
        when(player.getRating()).thenReturn(1603.0);
        CPlayerPanel panel = createPanel();
        assertFalse(getValues(panel).contains("1603"));

        when(client.getConfig().isParam("SHOW_RATING")).thenReturn(true);
        panel.refresh();
        assertTrue(getValues(panel).contains("1603"), getValues(panel).toString());
    }
}
