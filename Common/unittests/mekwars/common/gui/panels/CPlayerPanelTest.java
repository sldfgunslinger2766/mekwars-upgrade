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
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Component;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;

import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.PlayerContractInfo;
import mekwars.common.campaign.PlayerMonthInfo;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests what the panel of the player says about the month and the contract. */
class CPlayerPanelTest {
    private final Map<String, String> settings = new HashMap<>(Map.of("UseCampaignMonths", "true", "UseContracts",
          "true", "CampaignSystem", "ChaosCampaignMercenaries", "FreeBuild_Limit", "0"));
    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private final CPlayer player = mock(CPlayer.class, RETURNS_DEEP_STUBS);

    @BeforeEach
    void createClient() {
        when(client.getServerConfigs(anyString())).thenAnswer(call -> settings.get(call.<String>getArgument(0)));
        when(client.getPlayer()).thenReturn(player);
        when(player.getName()).thenReturn("Hanse");
        when(client.moneyOrFluMessage(anyBoolean(), anyBoolean(), anyInt())).thenReturn("");
        when(player.getCampaignMonth()).thenReturn(PlayerMonthInfo.parse("4#false#false#1#false#STANDARD"));
        when(player.getContract()).thenReturn(PlayerContractInfo.parse("RUNNING#2#3#1#500#100#"));
    }

    private List<String> getVisibleTexts() {
        CPlayerPanel panel = new CPlayerPanel(client);
        panel.refresh();
        List<String> texts = new ArrayList<>();
        for (Component component : panel.InfoPanel.getComponents()) {
            if (component.isVisible() && (component instanceof JLabel label)) {
                texts.add(label.getText());
            } else if (component.isVisible() && (component instanceof JButton button)) {
                texts.add(button.getText());
            }
        }
        return texts;
    }

    @ParameterizedTest
    @CsvSource({ "NONE, No contract", "SIGNED, Contract signed", "RUNNING, Contract: month 2 of 3",
                 "FULFILLED, Contract fulfilled" })
    void theContractHasALineAndAButton(String state, String text) {
        when(player.getContract()).thenReturn(PlayerContractInfo.parse(state + "#2#3#1#500#100#"));

        List<String> texts = getVisibleTexts();

        assertEquals(text, texts.get(texts.indexOf("Contract...") - 1));
    }

    @Test
    void battlesOfAContractCanBeGivenUp() {
        assertEquals(1, getVisibleTexts().stream().filter("End month"::equals).count());

        when(player.getContract()).thenReturn(PlayerContractInfo.UNKNOWN);
        assertEquals(0, getVisibleTexts().stream().filter("End month"::equals).count());
    }

    @Test
    void withoutContractsNothingIsShown() {
        settings.put("UseContracts", "false");
        when(player.getContract()).thenReturn(PlayerContractInfo.UNKNOWN);

        assertEquals(0, getVisibleTexts().stream().filter(text -> text.contains("ontract")).count());
    }
}
