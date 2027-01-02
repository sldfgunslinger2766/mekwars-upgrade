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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.ArrowSplitPane;
import mekwars.common.gui.CMainFrame;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

/** Tests which parts of the main window are visible. */
class CMainPanelTest {
    private final Set<String> activeSettings = new TreeSet<>(Set.of("SHOW_CHAT", "SHOW_PLAYER_LIST", "RULES_TAB_VISIBLE"));
    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private final CMainFrame mainFrame = mock(CMainFrame.class);

    @BeforeEach
    void prepareClient() {
        IClientConfig config = mock(IClientConfig.class);
        when(config.getParam(anyString())).thenReturn("Rules");
        when(config.isParam(anyString())).thenAnswer(call -> activeSettings.contains(call.<String>getArgument(0)));
        doAnswer(call -> "NO".equals(call.getArgument(1))
                                     ? activeSettings.remove(call.<String>getArgument(0))
                                     : activeSettings.add(call.getArgument(0))).when(config).setParam(anyString(), anyString());
        when(client.getConfig()).thenReturn(config);
        when(client.getConfigParam(anyString())).thenReturn("");
        when(client.getServerConfigs(anyString())).thenReturn("0");
        when(client.getUsers()).thenReturn(List.of());
    }

    private CMainPanel createConnectedPanel() {
        CMainPanel panel;
        // the map needs the planets of a server
        try (MockedConstruction<CMapPanel> map = mockConstruction(CMapPanel.class)) {
            panel = new CMainPanel(client, mainFrame);
            assertEquals(1, map.constructed().size());
        }
        panel.changeStatus(IClient.STATUS_LOGGED_OUT, IClient.STATUS_DISCONNECTED);
        return panel;
    }

    @Test
    void chatAndPlayersAreVisibleIfChosen() {
        CMainPanel panel = createConnectedPanel();
        assertTrue(panel.getCommPanel().isVisible());
        assertTrue(panel.getUserListPanel().isVisible());
        assertTrue(panel.getCommPanel().CommTPane.indexOfTab("Rules") >= 0, "The tab belongs to the chat area");
    }

    @Test
    void tabsOfTheHiddenChatMoveToTheMainRow() {
        activeSettings.remove("SHOW_CHAT");
        CMainPanel panel = createConnectedPanel();
        assertFalse(panel.getCommPanel().isVisible());
        assertEquals(1, panel.MainTPane.getTabCount());
    }

    @Test
    void playerListCanBeHidden() {
        activeSettings.remove("SHOW_PLAYER_LIST");
        CMainPanel panel = createConnectedPanel();
        assertFalse(panel.getUserListPanel().isVisible());
    }

    @Test
    void logoIsAboveThePlayerListIfThereIsOne() {
        activeSettings.add("PLAYER_PANEL");
        CMainPanel panel = createConnectedPanel();
        LogoView logo = panel.getPlayerPanel().getLogoView();
        assertTrue(SwingUtilities.isDescendingFrom(logo, panel.getUserListPanel()));

        activeSettings.remove("SHOW_PLAYER_LIST");
        panel.changeStatus(IClient.STATUS_RESERVE, IClient.STATUS_LOGGED_OUT);
        assertTrue(SwingUtilities.isDescendingFrom(logo, panel.getPlayerPanel()));
    }

    @Test
    void activateButtonIsBelowThePlayerList() {
        activeSettings.add("PLAYER_PANEL");
        CMainPanel panel = createConnectedPanel();
        panel.changeStatus(IClient.STATUS_RESERVE, IClient.STATUS_LOGGED_OUT);

        JButton button = panel.getUserListPanel().getActivateButton();
        assertTrue(SwingUtilities.isDescendingFrom(button, panel.getUserListPanel()));
    }

    @Test
    void activateButtonIsInTheBarWithoutThePlayerList() {
        activeSettings.add("PLAYER_PANEL");
        activeSettings.remove("SHOW_PLAYER_LIST");
        CMainPanel panel = createConnectedPanel();
        JButton button = panel.getUserListPanel().getActivateButton();
        assertFalse(panel.getPlayerPanel().isVisible());
        assertTrue(SwingUtilities.isDescendingFrom(button, panel.getUserListPanel()), "The button is for the login now");

        panel.changeStatus(IClient.STATUS_RESERVE, IClient.STATUS_LOGGED_OUT);
        assertTrue(panel.getPlayerPanel().isVisible());
        assertSame(panel.getPlayerPanel().getButtons(), button.getParent());

        panel.changeStatus(IClient.STATUS_LOGGED_OUT, IClient.STATUS_RESERVE);
        assertTrue(SwingUtilities.isDescendingFrom(button, panel.getUserListPanel()));
    }

    @Test
    void hiddenChatIsVisibleWithoutConnection() {
        activeSettings.remove("SHOW_CHAT");
        CMainPanel panel = createConnectedPanel();
        panel.changeStatus(IClient.STATUS_DISCONNECTED, IClient.STATUS_LOGGED_OUT);
        assertTrue(panel.getCommPanel().isVisible());
    }

    @Test
    void dividerKnowsIfTheLowerPartIsHidden() {
        CMainPanel panel = createConnectedPanel();
        ArrowSplitPane parts = new ArrowSplitPane(JSplitPane.VERTICAL_SPLIT, new JPanel(), new JPanel());
        parts.setSize(400, 300);
        parts.setDividerLocation(300 - parts.getDividerSize());
        assertTrue(parts.isSecondPartHidden());
        parts.setDividerLocation(200);
        assertFalse(parts.isSecondPartHidden());
        assertFalse(panel.getChatButton().getParent().isVisible(), "The divider has its own arrows");
    }

    @Test
    void newMessagesBringBackTheChat() {
        activeSettings.remove("SHOW_CHAT");
        CMainPanel panel = createConnectedPanel();
        assertFalse(panel.getChatButton().getText().contains("1"));

        panel.getCommPanel().setChat("Hello", CCommPanel.CHANNEL_MAIN);
        assertTrue(panel.getChatButton().getText().contains("1"));

        panel.getChatButton().doClick();
        assertTrue(panel.getCommPanel().isVisible());
        assertFalse(panel.getChatButton().getParent().isVisible(), "The arrows of the divider hide the chat");
    }

    @Test
    void logoMovesToTheBarIfThePlayerListIsCollapsed() {
        activeSettings.add("PLAYER_PANEL");
        CMainPanel panel = createConnectedPanel();
        panel.setSize(1000, 700);
        layOut(panel);
        panel.componentResized(null);
        LogoView logo = panel.getPlayerPanel().getLogoView();
        int divider = panel.getMainSPane().getDividerLocation();
        assertTrue(SwingUtilities.isDescendingFrom(logo, panel.getUserListPanel()));

        panel.getMainSPane().setDividerLocation(panel.getMainSPane().getWidth());
        assertTrue(SwingUtilities.isDescendingFrom(logo, panel.getPlayerPanel()));

        panel.getMainSPane().setDividerLocation(divider);
        assertTrue(SwingUtilities.isDescendingFrom(logo, panel.getUserListPanel()));
    }

    /** Lays out the panel without a window. */
    private static void layOut(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container part) {
                layOut(part);
            }
        }
    }

    private static void resize(CMainPanel panel, int width, int height) {
        panel.setSize(width, height);
        layOut(panel);
        panel.componentResized(null);
        layOut(panel);
    }

    @Test
    void largerWindowGivesItsRoomToTheTabsAndTheChat() throws Exception {
        // like the events for a new size, which come at any time
        SwingUtilities.invokeAndWait(() -> {
            CMainPanel panel = createConnectedPanel();
            resize(panel, 1000, 700);
            int listWidth = panel.getUserListPanel().getWidth();
            assertTrue(listWidth < 300, "Width of the list: " + listWidth);
            assertTrue(panel.MainTPane.getHeight() > panel.getCommPanel().getHeight());

            resize(panel, 1900, 1000);
            assertEquals(listWidth, panel.getUserListPanel().getWidth());
            assertTrue(panel.MainTPane.getHeight() > panel.getCommPanel().getHeight());
        });
    }

    @Test
    void dividerStaysWhereThePlayerDragsIt() throws Exception {
        // like the events for a new size, which come at any time
        SwingUtilities.invokeAndWait(() -> {
            CMainPanel panel = createConnectedPanel();
            resize(panel, 1000, 700);
            panel.getMainSPane().setDividerLocation(600);
            layOut(panel);
            int listWidth = panel.getUserListPanel().getWidth();

            resize(panel, 1200, 700);
            assertEquals(listWidth, panel.getUserListPanel().getWidth());
        });
    }

    @Test
    void hiddenChatStaysHiddenInALargerWindow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CMainPanel panel = createConnectedPanel();
            resize(panel, 1000, 700);
            JSplitPane parts = panel.getTabSPane();
            parts.setDividerLocation(parts.getHeight() - parts.getDividerSize());
            layOut(panel);

            resize(panel, 1900, 1100);
            assertEquals(parts.getHeight() - parts.getDividerSize(), parts.getDividerLocation());
        });
    }

    private static String getTitles(JTabbedPane row) {
        StringBuilder titles = new StringBuilder();
        for (int tab = 0; tab < row.getTabCount(); tab++) {
            titles.append(row.getTitleAt(tab)).append(';');
        }
        return titles.toString();
    }

    private static JTextField getField(JPanel channel) {
        return (JTextField) ((BorderLayout) channel.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
    }

    @Test
    void channelInTheTopRowHasItsOwnInputField() {
        activeSettings.addAll(Set.of("HOUSE_MAIL_VISIBLE", "HOUSE_MAIL_IN_TOP_ROW"));
        CMainPanel panel = createConnectedPanel();
        CCommPanel chat = panel.getCommPanel();
        assertTrue(panel.MainTPane.indexOfComponent(chat.HMailPanel) >= 0);
        assertTrue(chat.CommTPane.indexOfComponent(chat.MChannelPanel) >= 0);

        JTextField field = getField(chat.HMailPanel);
        field.setText("Hello");
        field.postActionEvent();
        verify(client).processGUIInput(IClient.GUI_PREFIX + "c hm#Hello");
        assertEquals("", field.getText());

        chat.sendChat("All");
        verify(client).processGUIInput("All");
    }

    @Test
    void chatAreaIsHiddenWhenAllTabsAreInTheTopRow() {
        activeSettings.addAll(Set.of("MAIN_CHANNEL_IN_TOP_ROW", "RULES_IN_TOP_ROW"));
        CMainPanel panel = createConnectedPanel();
        CCommPanel chat = panel.getCommPanel();
        assertFalse(chat.isVisible());
        assertSame(getField(chat.MChannelPanel), chat.getInputField());

        // without a connection, the top row is not visible
        panel.changeStatus(IClient.STATUS_DISCONNECTED, IClient.STATUS_LOGGED_OUT);
        assertTrue(chat.isVisible());
        assertEquals(0, chat.CommTPane.indexOfComponent(chat.MChannelPanel));
        assertNull(getField(chat.MChannelPanel));
    }

    @Test
    void newMessageMarksTheTabInTheTopRow() {
        activeSettings.addAll(Set.of("MAIN_CHANNEL_IN_TOP_ROW", "RULES_IN_TOP_ROW"));
        CMainPanel panel = createConnectedPanel();
        panel.getCommPanel().setChat("Hello", CCommPanel.CHANNEL_MAIN);
        assertEquals("Rules;*Rules;", getTitles(panel.MainTPane));
        assertFalse(panel.getChatButton().getParent().isVisible(), "The channel is visible without the chat area");

        panel.MainTPane.setSelectedIndex(1);
        assertEquals("Rules;Rules;", getTitles(panel.MainTPane));
    }

    @Test
    void modMailFollowsTheMainChannel() {
        activeSettings.addAll(Set.of("MAIN_CHANNEL_IN_TOP_ROW", "RULES_IN_TOP_ROW"));
        CMainPanel panel = createConnectedPanel();
        panel.getCommPanel().setChat("Hello", CCommPanel.CHANNEL_MOD);
        assertEquals("Rules;Rules;*Mod Mail;", getTitles(panel.MainTPane));
        assertFalse(panel.getCommPanel().isVisible());
    }

    @Test
    void mailOfOnePlayerShowsTheEmptyChatArea() {
        activeSettings.addAll(Set.of("MAIN_CHANNEL_IN_TOP_ROW", "RULES_IN_TOP_ROW", "USE_MULTIPLE_PM", "PRIVATE_MAIL_VISIBLE"));
        when(client.getConfig().getIntParam("MAX_PM_TABS")).thenReturn(5);
        CMainPanel panel = createConnectedPanel();
        CCommPanel chat = panel.getCommPanel();
        chat.createMailTab("Hanse");
        assertTrue(chat.isVisible());
        assertEquals("1. Hanse;", getTitles(chat.CommTPane));
        chat.sendChat("Hello");
        verify(client).processGUIInput(IClient.GUI_PREFIX + "mail Hanse,Hello");

        chat.closeTab(chat.chatField);
        assertFalse(chat.isVisible());
    }

    @Test
    void mainTabsKeepTheirShareOfTheHeight() throws Exception {
        // like the events for a new size, which come at any time
        SwingUtilities.invokeAndWait(() -> {
            CMainPanel panel = createConnectedPanel();
            // after the login, the bar of the player takes room for a moment
            for (int height : new int[] { 780, 517, 713, 1000 }) {
                resize(panel, 1000, height);
                assertEquals(0.6, (double) panel.getTabSPane().getDividerLocation() / panel.getTabSPane().getHeight(), 0.01);
            }
            panel.getTabSPane().setDividerLocation((int) Math.round(0.8 * panel.getTabSPane().getHeight()));
            resize(panel, 1000, 500);
            assertEquals(0.8, (double) panel.getTabSPane().getDividerLocation() / panel.getTabSPane().getHeight(), 0.01);
        });
    }
}
