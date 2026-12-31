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

package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import javax.swing.JEditorPane;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import mekwars.common.SubFaction;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import mekwars.common.campaign.CCampaign;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.commands.Command;
import mekwars.common.commands.FactionStatusScreenUpdateCommand;
import mekwars.common.gui.CMainFrame;
import mekwars.common.gui.panels.CHSPanel;
import mekwars.common.gui.panels.CMainPanel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests what the server tells the players of a faction about its factories. */
class FactoryStatusTest {
    private static final String ADDED = "AF|2$1$Davion$Hesperus$Works$5$0$factory-1|";
    private static final String REMOVED = "RF|2$1$Hesperus$Works|";

    private final List<String> messages = new ArrayList<>();
    private CampaignMain previousCampaign;
    private SHouse davion;
    private SHouse steiner;
    private SPlanet planet;
    private SUnitFactory factory;

    @BeforeEach
    void createPlanetWithFactory() {
        DefaultServerOptions serverOptions = new DefaultServerOptions();
        serverOptions.createDefaults();
        Properties options = serverOptions.getServerDefaults();
        CampaignMain campaign = mock(CampaignMain.class, CALLS_REAL_METHODS);
        doAnswer(call -> options.getProperty(call.getArgument(0), "-1").trim()).when(campaign).getConfig(anyString());
        doAnswer(call -> messages.add(call.getArgument(0, SHouse.class).getName() + ": " + call.getArgument(1)))
              .when(campaign).doSendToAllOnlinePlayers(any(SHouse.class), anyString(), anyBoolean());
        previousCampaign = CampaignMain.campaignMain;
        CampaignMain.campaignMain = campaign;

        davion = new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS");
        steiner = new SHouse(2, "Steiner", "#0000FF", 4, 5, "LC");
        planet = new SPlanet();
        planet.setName("Hesperus");
        factory = new SUnitFactory("Works", planet, "Heavy", "Davion", 5, 100, UnitFactory.BUILD_MEK, "0", 0);
        factory.setID("factory-1");
        planet.getUnitFactories().add(factory);
        planet.setOwner(null, davion, false);
    }

    @AfterEach
    void restoreCampaign() {
        CampaignMain.campaignMain = previousCampaign;
    }

    @Test
    void bothFactionsLearnThatFactoriesChangeHands() {
        planet.setOwner(davion, steiner, true);

        assertEquals(List.of("Davion: HS|" + REMOVED, "Steiner: HS|" + ADDED), messages);
    }

    @Test
    void factionGetsFactoriesBackThatItLostToNobody() {
        planet.setOwner(davion, null, true);
        assertEquals(List.of("Davion: HS|" + REMOVED), messages);

        messages.clear();
        planet.setOwner(planet.getOwner(), davion, true);
        assertEquals(List.of("Davion: HS|" + ADDED), messages);

        messages.clear();
        planet.setOwner(planet.getOwner(), davion, true);
        assertTrue(messages.isEmpty(), "nothing has changed");
    }

    @Test
    void changedRefreshTimeHasTheIdOfTheFactory() {
        assertEquals("CF|2$1$Hesperus$Works$3$0$factory-1|", factory.addRefresh(-2, false));
    }

    @Test
    void factoryStatusReplacesTheListOfTheClient() {
        davion.sendFactoryStatus();
        steiner.sendFactoryStatus();

        assertTrue(messages.getFirst().startsWith("Davion: HS|FR|0|CC|"));
        assertTrue(messages.getFirst().endsWith("|" + ADDED));
        assertTrue(messages.getLast().startsWith("Steiner: HS|FR|0|CC|"));
        assertFalse(messages.getLast().contains("AF|"));
    }

    /** Passes the messages of the server to the faction status of a client. */
    @Test
    void clientShowsTheCurrentFactories() throws Exception {
        SubFaction subFaction = mock(SubFaction.class);
        when(subFaction.getConfig(anyString())).thenReturn("true");
        CPlayer player = mock(CPlayer.class);
        when(player.getSubFaction()).thenReturn(subFaction);
        CCampaign clientCampaign = mock(CCampaign.class);
        when(clientCampaign.getPlayer()).thenReturn(player);
        IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
        when(client.getCampaign()).thenReturn(clientCampaign);
        when(client.getPlayer()).thenReturn(player);
        when(client.getServerConfigs(anyString())).thenReturn("true");
        when(client.getConfigParam(anyString())).thenReturn("theme");
        CHSPanel panel = new CHSPanel(client);
        CMainPanel mainPanel = mock(CMainPanel.class);
        when(mainPanel.getHSPanel()).thenReturn(panel);
        CMainFrame mainFrame = mock(CMainFrame.class);
        when(mainFrame.getMainPanel()).thenReturn(mainPanel);
        when(client.getMainFrame()).thenReturn(mainFrame);
        Command command = new FactionStatusScreenUpdateCommand(client);

        davion.sendFactoryStatus();
        command.execute(getLastMessage());
        assertTrue(getText(panel).contains("Refresh Time: 5"));

        command.execute("HS|" + factory.addRefresh(-2, false));
        assertTrue(getText(panel).contains("Refresh Time: 3"));

        planet.setOwner(davion, null, true);
        command.execute(getLastMessage());
        assertFalse(getText(panel).contains("Hesperus"));

        planet.setOwner(davion, davion, true);
        command.execute(getLastMessage());
        assertTrue(getText(panel).contains("Hesperus"));

        // a tick also removes factories that the client was not told about
        planet.getUnitFactories().clear();
        davion.sendFactoryStatus();
        command.execute(getLastMessage());
        assertFalse(getText(panel).contains("Hesperus"));
    }

    @Test
    void clientOffersUnitsWithoutAFactoryWhenThereAreComponents() throws Exception {
        SubFaction subFaction = mock(SubFaction.class);
        when(subFaction.getConfig(anyString())).thenReturn("true");
        CPlayer player = mock(CPlayer.class);
        when(player.getSubFaction()).thenReturn(subFaction);
        when(player.getMyHouse()).thenReturn(davion);
        CCampaign clientCampaign = mock(CCampaign.class);
        when(clientCampaign.getPlayer()).thenReturn(player);
        IClient client = mock(IClient.class);
        when(client.getCampaign()).thenReturn(clientCampaign);
        when(client.getPlayer()).thenReturn(player);
        when(client.getConfigParam(anyString())).thenReturn("theme");
        when(client.getServerConfigs(anyString())).thenReturn("false");
        when(client.getServerConfigs("UseInfantry")).thenReturn("true");
        when(client.getServerConfigs("UseMek")).thenReturn("true");
        when(client.getServerConfigs("UseOnlyLightInfantry")).thenReturn("true");
        CHSPanel panel = new CHSPanel(client);
        for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
            panel.changeFactionComponents(weight + "$" + Unit.MEK + "$0$0");
            panel.changeFactionComponents(weight + "$" + Unit.INFANTRY + "$90$3");
        }

        panel.updateDisplay();
        assertFalse(getText(panel).contains("c request#"));

        when(client.getServerConfigs("BuildAllWithoutFactory")).thenReturn("true");
        panel.updateDisplay();
        String text = getText(panel);
        assertTrue(text.contains("MEKWARS/c request#" + Unit.LIGHT + "#" + Unit.INFANTRY + "\""), text);
        assertEquals(2, text.split("c request#", -1).length, "only light infantry has components and is in use");
    }

    private String getLastMessage() {
        return messages.getLast().substring("Davion: ".length());
    }

    private static String getText(CHSPanel panel) throws Exception {
        // the panel changes its text in the event thread
        SwingUtilities.invokeAndWait(() -> {});
        JScrollPane scrollPane = (JScrollPane) panel.getComponent(0);
        return ((JEditorPane) scrollPane.getViewport().getView()).getText();
    }
}
