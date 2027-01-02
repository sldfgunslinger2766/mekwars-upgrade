/*
 * Copyright (C) 2004 Helge Richter (McWizard)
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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.io.Serial;
import java.net.URI;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import megamek.logging.MMLogger;
import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.StatusColors;
import mekwars.common.gui.WindowParts;
import mekwars.common.gui.listeners.UserListPopupListener;
import mekwars.common.gui.models.CUserListModel;

/**
 * Backs the connected-users list shown in the lower half of {@link CMainPanel}'s side column (below
 * {@link CPlayerPanel}). Displays every player currently connected to the server — sourced from
 * {@link CUserListModel}, rendered in a single {@link JList} — sorted/ordered according to whichever mode the
 * player last chose (persisted via {@code SORT_MODE} / {@code SORT_ORDER} config params and restored in the
 * constructor). Right-clicking an entry opens {@link UserListPopupListener}'s context menu (e.g. to challenge,
 * message, or view info about that player).
 * <p>
 * Above the list is the number of players, and below it an "activity" toggle button that lets the player switch between
 * Active/Reserve/Login states (delegating to {@link #actionPerformed} which sends the appropriate {@code /c}
 * chat command). If the server enables a configurable "link area" ({@code Enable_Link_Area}), up to three
 * clickable link buttons (opening URLs in the system browser) are shown at the very bottom instead of the count
 * panel alone.
 */

public class CUserListPanel extends JPanel implements ActionListener {
    private static final MMLogger LOGGER = MMLogger.create(CUserListPanel.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.panels.CUserListPanel");

    @Serial
    private static final long serialVersionUID = 6676029823454849117L;
    /** Sort key: alphabetical by player name. */
    public static int SORT_MODE_NAME = 0;
    /** Sort key: grouped by house/faction. */
    public static int SORT_MODE_HOUSE = 1;
    /** Sort key: by experience level. */
    public static int SORT_MODE_EXP = 2;
    /** Sort key: by player rating/ELO (only used when the server hasn't hidden ratings via {@code HideELO}). */
    public static int SORT_MODE_RATING = 3;
    /** Sort key: by online status (active/reserve/etc.). */
    public static int SORT_MODE_STATUS = 4;
    /** Sort key: by user permission level. */
    public static int SORT_MODE_USER_LEVEL = 5;
    /** Sort key: by player's country. */
    public static int SORT_MODE_COUNTRY = 6;

    /** Sort order: ascending. */
    public static int SORT_ORDER_ASCENDING = 1;
    /** Sort order: descending. */
    public static int SORT_ORDER_DESCENDING = 2;
    /** Container for {@link #activityButton}. */
    private final JPanel countPanel = new JPanel();
    /** The heading with the number of connected players (visible only when {@code USER_LIST_COUNT} is set). */
    private JLabel countLabel;
    /** The logo of the player, and {@link #countLabel} below it */
    private final JPanel header = new JPanel(new BorderLayout());
    /** Label for the optional server-configured link area (its text comes from {@code Link_Area_Label}). */
    private final JLabel linksLabel = new JLabel();
    /** Toggle button used to switch the player's active/reserve/login status; see {@link #actionPerformed}. */
    private final DutySlider activityButton;
    /** First of up to three optional server-configured external link buttons (see {@link #createLinkArea()}). */
    private final JButton linkButton1 = new JButton();
    /** Second optional server-configured external link button. */
    private final JButton linkButton2 = new JButton();
    /** Third optional server-configured external link button. */
    private final JButton linkButton3 = new JButton();
    /** Holds the (up to three) link buttons plus {@link #linksLabel}, shown only when {@code Enable_Link_Area} is true. */
    private final JPanel linksPanel = new JPanel();
    /** Bottom strip combining {@link #countPanel} and {@link #linksPanel}; only built/used when the link area is enabled. */
    private final JPanel bottomPanel = new JPanel();
    /** Client session, used for config lookups and to send activity/status chat commands. */
    private final IClient client;
    /** The visible list widget rendering {@link #cUserListModel}'s entries. */
    private final JList<CUser> cUserListModelJList;
    /** Backing model listing every connected player and providing the cell renderer/sort state. */
    private final CUserListModel cUserListModel;
    /** Whether the local player is currently logged in; toggles visibility of player-related UI elsewhere. */
    private boolean isLoggedIn = false;
    /** Whether this client is running as a dedicated (headless/server-hosting) instance. */
    private boolean isDedicated = false;

    /**
     * Builds the user list widget and its surrounding chrome: loads the activity-button icon set from disk (if
     * present under {@code ./data/images/}), sets up the count label and activity toggle button, optionally builds
     * the server-configured link area (see {@link #createLinkArea()}), and restores the previously-used sort mode
     * and order from client config ({@code SORT_MODE} / {@code SORT_ORDER}).
     *
     * @param client the active client session
     */
    public CUserListPanel(IClient client) {
        this.client = client;
        activityButton = new DutySlider(() -> StatusColors.parse(client.getConfigParam(StatusColors.SETTING)),
              () -> Boolean.parseBoolean(client.getServerConfigs(IClient.CLASSIC_STATES_SETTING)));
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(180, 480));
        setMinimumSize(new Dimension(120, 100));
        setMaximumSize(new Dimension(180, 2000));

        cUserListModel = new CUserListModel(this.client);
        cUserListModelJList = new JList<>(cUserListModel) {
            /** Long names are shortened, instead of a list that is wider than the window. */
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
        };
        cUserListModelJList.setOpaque(false);
        cUserListModelJList.setAlignmentX(0.0F);

        UserListPopupListener userListPopup = new UserListPopupListener(this);
        cUserListModelJList.addMouseListener(userListPopup);
        cUserListModelJList.setCellRenderer(cUserListModel.getRenderer());

        JScrollPane userListSP = new JScrollPane(cUserListModelJList);
        userListSP.setPreferredSize(new Dimension(180, 380));
        userListSP.setMinimumSize(new Dimension(180, 100));
        userListSP.setMaximumSize(new Dimension(180, 2000));
        userListSP.setBorder(BorderFactory.createEmptyBorder());
        userListSP.setOpaque(false);
        userListSP.getViewport().setOpaque(false);
        add(userListSP, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        createHeading(client.getConfig().isParam("USER_LIST_COUNT"));

        //set up activity button
        activityButton.setEnabled(false);
        activityButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        activityButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        activityButton.addActionListener(this);

        activityButton.setVisible(this.client.getConfig().isParam("USER_LIST_ACTIVITY_BUTTON"));

        //add the button to CountPanel
        countPanel.setLayout(new BoxLayout(countPanel, BoxLayout.Y_AXIS));
        countPanel.add(activityButton);

        //@ Salient - toggle for link area
        if (this.client.getServerConfigs("Enable_Link_Area").equalsIgnoreCase("false")) {
            countPanel.setBorder(BorderFactory.createEmptyBorder(4, 2, 3, 2));
            add(countPanel, BorderLayout.SOUTH);
        } else {
            createLinkArea();
        }

        //restore the previous sort mode
        String mode = this.client.getConfig().getParam("SORT_MODE");
        switch (mode) {
            case "HOUSE" -> getcUserListModel().setSortMode(SORT_MODE_HOUSE);
            case "EXP" -> getcUserListModel().setSortMode(SORT_MODE_EXP);
            case "RATING" -> {
                if (!Boolean.parseBoolean(this.client.getServerConfigs("HideELO"))) {
                    getcUserListModel().setSortMode(SORT_MODE_RATING);
                } else {
                    getcUserListModel().setSortMode(SORT_MODE_NAME);
                }
            }
            case "STATUS" -> getcUserListModel().setSortMode(SORT_MODE_STATUS);
            case "USER_LEVEL" -> getcUserListModel().setSortMode(SORT_MODE_USER_LEVEL);
            case "COUNTRY" -> getcUserListModel().setSortMode(SORT_MODE_COUNTRY);
            default -> getcUserListModel().setSortMode(SORT_MODE_NAME);
        }

        //restore the previous sort order
        String order = this.client.getConfig().getParam("SORT_ORDER");
        if (order.equals("DESCENDING")) {
            getcUserListModel().setSortOrder(SORT_ORDER_DESCENDING);
        } else {
            getcUserListModel().setSortOrder(SORT_ORDER_ASCENDING);
        }

    }

    /** Shows the user list in the current theme and with the colors from the configuration. */
    public void refreshTheme() {
        boolean isCountVisible = countLabel.isVisible();
        header.remove(countLabel);
        createHeading(isCountVisible);
        revalidate();
        repaint();
    }

    private void createHeading(boolean isVisible) {
        countLabel = WindowParts.createHeading(getCountText());
        countLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 2));
        countLabel.setVisible(isVisible);
        header.add(countLabel, BorderLayout.CENTER);
    }

    private String getCountText() {
        String text = MessageFormat.format(MESSAGES.getString("players"), cUserListModelJList.getModel().getSize());
        return WindowParts.isConsole() ? text.toUpperCase(Locale.getDefault()) : text;
    }

    /**
     * Did prepare the activity button for its pictures. It is a normal button now, which follows the theme by itself.
     *
     * @deprecated there is nothing to do any more; {@link #refreshTheme()} updates this panel
     */
    @Deprecated(since = "0.8.0", forRemoval = true)
    public void resetActivityButton() {}

    /** @param logo the logo of the player, which is above the list as long as the list is visible */
    void addLogo(LogoView logo) {
        if (logo.getParent() != header) {
            logo.setLogoSize(LogoView.LARGE);
            header.add(logo, BorderLayout.NORTH);
            header.revalidate();
        }
    }

    /** Takes the activity button back from the bar at the top of the window. */
    void addActivateButton() {
        if (activityButton.getParent() != countPanel) {
            countPanel.add(activityButton, 0);
            countPanel.revalidate();
        }
    }

    /**
     * Builds the optional server-configured "link area": up to three small icon buttons (each independently shown
     * via its own {@code Enable_LinkN_Button} flag) that open a server-configured URL ({@code LinkN_URL}) in the
     * system's default browser via {@link Desktop#browse}, plus a label ({@code Link_Area_Label}). Assembles
     * {@link #linksPanel} and {@link #bottomPanel} (count panel above, links below) and adds {@link #bottomPanel}
     * to this panel. Only called when the server enables {@code Enable_Link_Area}; otherwise {@link #countPanel}
     * is added directly instead. Browse failures (e.g. malformed URL, unsupported platform) are caught and logged
     * rather than shown to the user.
     */
    private void createLinkArea() {
        linksLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        linksLabel.setAlignmentY(Component.CENTER_ALIGNMENT);
        linksLabel.setText(client.getServerConfigs("Link_Area_Label").trim());

        Icon link1Icon = new ImageIcon(client.getServerConfigs("Link1_Icon").trim());
        linkButton1.setEnabled(true);
        linkButton1.setIcon(link1Icon);
        linkButton1.setAlignmentX(Component.CENTER_ALIGNMENT);
        linkButton1.setAlignmentY(Component.CENTER_ALIGNMENT);
        linkButton1.setPreferredSize(new Dimension(30, 30));
        linkButton1.setMinimumSize(new Dimension(30, 30));
        linkButton1.setMaximumSize(new Dimension(30, 30));

        linkButton1.addActionListener(actionEvent -> {
            Desktop desktop = Desktop.isDesktopSupported() ? Desktop.getDesktop() : null;
            if (desktop != null && desktop.isSupported(Desktop.Action.BROWSE)) {
                String uri = client.getServerConfigs("Link1_URL");

                try {
                    desktop.browse(new URI(uri));
                } catch (Exception e) {
                    LOGGER.error(e, "Unable to browse to (Link1_URL) {} due to: {}", uri, e.getLocalizedMessage());
                }
            }
        });

        linkButton1.setVisible(client.getServerConfigs("Enable_Link1_Button").equalsIgnoreCase("true"));

        //button2
        Icon link2Icon = new ImageIcon(client.getServerConfigs("Link2_Icon").trim());
        linkButton2.setEnabled(true);
        linkButton2.setIcon(link2Icon);
        linkButton2.setAlignmentX(Component.CENTER_ALIGNMENT);
        linkButton2.setAlignmentY(Component.CENTER_ALIGNMENT);
        linkButton2.setPreferredSize(new Dimension(30, 30));
        linkButton2.setMinimumSize(new Dimension(30, 30));
        linkButton2.setMaximumSize(new Dimension(30, 30));

        linkButton2.addActionListener(actionEvent -> {
            Desktop desktop = Desktop.isDesktopSupported() ? Desktop.getDesktop() : null;
            if (desktop != null && desktop.isSupported(Desktop.Action.BROWSE)) {
                String uri = client.getServerConfigs("Link2_URL");
                try {
                    desktop.browse(new URI(client.getServerConfigs("Link2_URL")));
                } catch (Exception e) {
                    LOGGER.error(e, "Unable to browse to (Link2_URL) {} due to {}", uri, e.getLocalizedMessage());
                }
            }
        });

        linkButton2.setVisible(client.getServerConfigs("Enable_Link2_Button").equalsIgnoreCase("true"));

        //button3
        Icon link3Icon = new ImageIcon(client.getServerConfigs("Link3_Icon").trim());
        linkButton3.setEnabled(true);
        linkButton3.setIcon(link3Icon);
        linkButton3.setAlignmentX(Component.CENTER_ALIGNMENT);
        linkButton3.setAlignmentY(Component.CENTER_ALIGNMENT);
        linkButton3.setPreferredSize(new Dimension(30, 30));
        linkButton3.setMinimumSize(new Dimension(30, 30));
        linkButton3.setMaximumSize(new Dimension(30, 30));

        linkButton3.addActionListener(actionEvent -> {
            Desktop desktop = Desktop.isDesktopSupported() ? Desktop.getDesktop() : null;
            if (desktop != null && desktop.isSupported(Desktop.Action.BROWSE)) {
                String uri = client.getServerConfigs("Link3_URL");
                try {
                    desktop.browse(new URI(uri));
                } catch (Exception e) {
                    LOGGER.error(e, "Unable to go to (Link3_URL) {} due to {}", uri, e.getLocalizedMessage());
                }
            }
        });

        linkButton3.setVisible(client.getServerConfigs("Enable_Link3_Button").equalsIgnoreCase("true"));


        linksPanel.setLayout(new FlowLayout(FlowLayout.TRAILING));
        linksPanel.setPreferredSize(new Dimension(175, 34));
        linksPanel.setMinimumSize(new Dimension(175, 34));
        linksPanel.setMaximumSize(new Dimension(175, 34));
        linksPanel.add(linksLabel);
        linksPanel.add(linkButton1);
        linksPanel.add(linkButton2);
        linksPanel.add(linkButton3);

        bottomPanel.setLayout(new BorderLayout());
        bottomPanel.add(countPanel, BorderLayout.CENTER);
        bottomPanel.add(linksPanel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    /** @return the backing model listing connected players. */
    public CUserListModel getcUserListModel() {
        return cUserListModel;
    }

    /** @return the activity toggle button (Login/Activate/Deactivate). */
    public JButton getActivateButton() {
        return activityButton;
    }

    /** @return the label showing the current connected-player count. */
    public JLabel getCountLabel() {
        return countLabel;
    }

    /** @return whether this client instance is running as a dedicated server host. */
    public boolean isDedicated() {
        return isDedicated;
    }

    /** Marks whether this client instance is running as a dedicated server host. */
    public void setDedicated(boolean isDedicated) {
        this.isDedicated = isDedicated;
    }

    /** @return the client session this panel was built with. */
    public IClient getClient() {
        return client;
    }

    /** @return the {@link JList} widget rendering the user list. */
    public JList<CUser> getcUserListModelJList() {
        return cUserListModelJList;
    }

    /**
     * Reloads the underlying model (re-fetching/re-sorting the connected-player list) and updates the visible
     * player-count label to match. This can be called from any thread: the visible list may only change on the
     * Swing event thread, so a call from another thread (such as network-message handling) is queued there and
     * returns at once. Any exception during the model refresh is caught and logged rather than propagated, so the
     * count label update still runs afterward.
     */
    public synchronized void refresh() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refresh);
            return;
        }

        try {
            getcUserListModel().refreshModel();
        } catch (Exception ex) {
            LOGGER.error(ex, "Unable to refresh the model. {}", ex.getLocalizedMessage());
        }
        countLabel.setText(getCountText());
    }

    /** @return whether the local player is currently logged in. */
    public boolean isLoggedIn() {
        return isLoggedIn;
    }

    /**
     * Updates the logged-in flag and relabels the activity button accordingly: "Activate" once logged in (the
     * player starts in reserve/inactive status after logging in, so the button invites them to activate), or
     * "Login" once logged out. In both branches the button itself is (re-)enabled.
     */
    public void setLoggedIn(boolean loggedIn) {
        isLoggedIn = loggedIn;

        if (loggedIn) {
            activityButton.setEnabled(true);//update button for status
            activityButton.showSlider(false, "Activate");
        } else {//logged out
            activityButton.setEnabled(true);//update button for status
            setActivateButtonText("Login");
        }
    }

    /** @param text the text of the activity button while it is not a slider, such as for the login */
    public void setActivateButtonText(String text) {
        activityButton.showButton(text);
    }

    /**
     * Shows on the activity button what the player can do next, and plays the sound for the new status if the player
     * wants it.
     *
     * @param activate {@code true} if the player is inactive now and can become active, {@code false} if the player has
     *                 just become active
     */
    public void setActivityButton(Boolean activate) {
        if (activate) {
            activityButton.showSlider(false, "Activate");

            if (client.getConfig().isParam("ENABLE_DEACTIVATE_SOUND")) {
                client.doPlaySound(client.getConfigParam("SOUND_ON_DEACTIVATE"));
            }

        } else {
            activityButton.showSlider(true, "Deactivate");

            if (client.getConfig().isParam("ENABLE_ACTIVATE_SOUND")) {
                client.doPlaySound(client.getConfigParam("SOUND_ON_ACTIVATE"));
            }
        }
    }

    /** Enables or disables the activity toggle button without changing its label/icon. */
    public void setActivityButtonEnabled(boolean activityButtonEnabled) {
        activityButton.setEnabled(activityButtonEnabled);
    }

    /**
     * ActionPerformed method, to comply with ActionListener.
     * <p>
     * If activityButton is pressed, look at client's current login/activity status and act accordingly: sends a
     * {@code /c activate#<clientVersion>} chat command when reserve (moving the player to active status), a
     * {@code /c deactivate} when active, or a {@code /c login} when logged out. Ignores the event entirely if it
     * didn't come from {@link #activityButton} (this class only ever registers itself as a listener on that one
     * button, so in practice the source check always passes).
     */
    @Override
    public void actionPerformed(java.awt.event.ActionEvent e) {
        if (e.getSource() == activityButton) {
            if (client.getMyStatus() == IClient.STATUS_RESERVE)//is reserve
            {
                client.sendChat(String.format("%sc activate#%s", IClient.CAMPAIGN_PREFIX, IClient.CLIENT_VERSION));
            } else if (client.getMyStatus() == IClient.STATUS_ACTIVE) {
                client.sendChat("/c deactivate");
            } else if (client.getMyStatus() == IClient.STATUS_LOGGED_OUT) {
                client.sendChat("/c login");
            }
        }
    }
}
