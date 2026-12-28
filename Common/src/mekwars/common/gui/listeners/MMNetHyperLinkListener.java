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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 * Original author Helge Richter (McWizard)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.common.gui.listeners;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ResourceBundle;
import java.util.StringTokenizer;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLFrameHyperlinkEvent;

import megamek.codeUtilities.MathUtility;
import megamek.logging.MMLogger;
import mekwars.common.Planet;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.InnerStellarMap;
import mekwars.common.gui.panels.CHSPanel;

/**
 * Shared {@link HyperlinkListener} attached to HTML-rendering panes throughout the MekWars client (chat
 * tabs, the hangar/shop panel's info pane, etc.). Beyond showing tooltips for hovered links, its main
 * job is interpreting a set of MekWars-specific pseudo-protocol commands embedded as {@code href}
 * values (e.g. {@code MEKWARS...}, {@code MEKMAIL...}, {@code JUMPTOPLANET...}) so that clicking
 * specially-crafted links in generated HTML can trigger client actions (sending chat commands, opening
 * dialogs, jumping the star map, etc.) rather than navigating like an ordinary hyperlink. Links that
 * don't match any recognized pseudo-command fall back to being opened in the system's default browser.
 */
public class MMNetHyperLinkListener implements HyperlinkListener {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.listeners.MMNetHyperLinkListener");
    private static final MMLogger LOGGER = MMLogger.create(MMNetHyperLinkListener.class);
    private final IClient client;
    /** True while the mouse is currently hovering over a hyperlink; toggled by {@link #hyperlinkUpdate}. */
    protected boolean isHovering = false;
    /** Text of the last hovered link's HTML {@code alt} attribute, or {@code null} when not hovering. */
    protected String tooltip = null;
    /** When set (via the two-arg constructor), hover text is also pushed into this panel's info line. */
    protected CHSPanel hsPanel = null;

    /*
     * Construct, which takes only IClient,
     * is used for chat tabs.
     *
     * Construct which takes CHSPanel is
     * used exclusively within that panel.
     */
    public MMNetHyperLinkListener(IClient client) {
        this.client = client;
    }

    /**
     * @param client used to send chat/command strings triggered by clicked pseudo-links
     * @param panel a {@link CHSPanel} whose info/status line should be updated with hover tooltip text
     */
    public MMNetHyperLinkListener(IClient client, CHSPanel panel) {
        this.client = client;
        hsPanel = panel;
    }

    /**
     * @return true if the mouse is currently positioned over a hyperlink in the observed pane
     */
    public boolean isHoveringOverHyperlink() {
        return isHovering;
    }

    /**
     * Gets the URL being hovered over.
     *
     * @return The URL value if mouse is currently hovering over a URL, or
     *       <code>null</code> if not currently hovering over a URL
     */
    public String getTooltip() {
        return tooltip;
    }

    /**
     * Central handler for all hyperlink events from the observed pane(s):
     * <ul>
     *     <li>{@code ENTERED} — marks {@link #isHovering} true, reads the hovered element's HTML
     *         {@code alt} attribute into {@link #tooltip} (any failure, e.g. a missing attribute, is
     *         caught and merely logged), and mirrors it into {@link #hsPanel}'s info line if set.</li>
     *     <li>{@code EXITED} — clears {@link #isHovering}, {@link #tooltip}, and {@link #hsPanel}'s info line.</li>
     *     <li>{@code ACTIVATED} (click) — for links inside an HTML {@code <frame>}, delegates to
     *         {@link HTMLDocument#processHTMLFrameHyperlinkEvent} per normal Swing multi-frame handling.
     *         Otherwise the link's description (its {@code href} value) is matched by prefix against a
     *         fixed set of MekWars pseudo-commands (see below); anything not matching is treated as an
     *         ordinary URL and opened in the system's default browser via {@link Desktop#browse}.</li>
     * </ul>
     *
     * <p><b>Recognized {@code ACTIVATED} prefixes</b> (in match order): {@code MEKWARS} sends the
     * remainder of the description directly as a chat/command string; {@code MEKMAIL} builds and sends
     * a {@code /mail <recipient>, <message>} command; {@code MEKINFO} opens a unit info window with a
     * BV/gunnery/piloting/(optional) battle-damage breakdown; {@code MWUSERP} opens the reward-points
     * dialog; {@code MWREG} opens the registration menu action; {@code JUMPTOPLANET} re-centers and
     * selects a named planet on the star map (and optionally switches to the map tab); {@code
     * MWDEFECTDLG} shows a yes/cancel confirmation dialog and, if confirmed, sends the embedded
     * command; {@code MWSOLDEFECT} triggers the commander-defect menu action; {@code
     * REMOVEQUEUEDWORKORDER}/{@code REMOVESALVAGEQUEUEDWORKORDER} remove a queued repair/salvage
     * work order for a given tech and position.
     *
     * <p>These names are part of the protocol: the server and other classes write them into the links. They must
     * stay as they are when code is renamed.
     */
    @Override
    public void hyperlinkUpdate(HyperlinkEvent event) {
        if (event.getEventType() == HyperlinkEvent.EventType.ENTERED) {
            isHovering = true;

            try {
                tooltip = (String) event.getSourceElement()
                                         .getAttributes()
                                         .getAttribute(HTML.getAttributeKey("alt"));
                LOGGER.info(tooltip);
                if (hsPanel != null) {
                    hsPanel.setInfoText(tooltip);
                }
            } catch (Exception ex) {
                LOGGER.error(ex, "Hyperlink Error: {}", ex.getLocalizedMessage());
            }
        } else if (event.getEventType() == HyperlinkEvent.EventType.EXITED) {
            isHovering = false;

            if (hsPanel != null) {
                hsPanel.setInfoText("");
            }

            tooltip = null;
        }


        if (event.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
            JEditorPane pane = (JEditorPane) event.getSource();
            if (event instanceof HTMLFrameHyperlinkEvent htmlFrameHyperlinkEvent) {
                HTMLDocument doc = (HTMLDocument) pane.getDocument();
                doc.processHTMLFrameHyperlinkEvent(htmlFrameHyperlinkEvent);
            } else {
                if (event.getDescription().startsWith("MEKWARS")) {
                    String command = event.getDescription();
                    command = command.substring(7);
                    client.sendChat(command);
                } else if (event.getDescription().startsWith("MEKMAIL")) {
                    String command = event.getDescription();
                    command = command.substring(7);
                    StringTokenizer commandStr = new StringTokenizer(command, "*");
                    command = String.format("%s, %s", commandStr.nextToken(), commandStr.nextToken());
                    LOGGER.debug(String.format("Command %s", command));
                    client.sendChat(String.format("/mail %s", command));
                } else if (event.getDescription().startsWith("MEKINFO")) {
                    String command = event.getDescription();
                    command = command.substring(7);
                    StringTokenizer stringTokenizer = new StringTokenizer(command, "#");
                    String filename = stringTokenizer.nextToken().replace("%22", "\"");

                    int BV = MathUtility.parseInt(stringTokenizer.nextToken(), 0);
                    int gunnery = MathUtility.parseInt(stringTokenizer.nextToken(), 0);
                    int piloting = MathUtility.parseInt(stringTokenizer.nextToken(), 0);

                    String battleDamage = "";
                    if (stringTokenizer.hasMoreTokens()) {
                        battleDamage = stringTokenizer.nextToken();
                    }

                    client.getMainFrame()
                          .getMainPanel()
                          .getHSPanel()
                          .showInfoWindow(filename, BV, gunnery, piloting, battleDamage);
                } else if (event.getDescription().startsWith("MWUSERP")) {
                    client.rewardPointsDialog();
                } else if (event.getDescription().startsWith("MWREG")) {
                    client.getMainFrame().jMenuFileRegister_actionPerformed();
                } else if (event.getDescription().startsWith("JUMPTOPLANET")) {
                    String command = event.getDescription();
                    command = command.substring(12);
                    StringTokenizer stringTokenizer = new StringTokenizer(command, "#");
                    String planetName = stringTokenizer.nextToken();

                    //fetch the map
                    InnerStellarMap map = client.getMainFrame().getMainPanel().getMapPanel().getMap();

                    //get the planet
                    Planet currPlanet = client.getData().getPlanetByName(planetName);

                    // Selecting/activating/jumping only happens if the name
                    // resolves to a known planet; if it doesn't, the click silently does nothing.
                    if (currPlanet != null) {
                        map.setSelectedPlanet(currPlanet);
                        map.activate(currPlanet, true);
                        map.saveMapSelection(currPlanet);

                        /*
                         * If the map is visible and we're supposed to jump to it, get the
                         * main panel and call .selectMapTab(). selectMap will check where
                         * the map is (top or bottom) and send the correct tab to the front.
                         */
                        if (client.getConfig().isParam("MAP_TAB_ON_CLICK") &&
                                  client.getConfig().isParam("MAP_TAB_VISIBLE")) {
                            client.getMainFrame().getMainPanel().selectMapTab();
                        }
                    }
                } else if (event.getDescription().startsWith("MWDEFECTDLG")) {
                    String command = event.getDescription();
                    command = command.substring(11);//strip command code

                    //open a warning dialog
                    Object[] options = { " Defect ", " Cancel " };
                    int confirmed = JOptionPane.showOptionDialog(client.getMainFrame(),
                          MESSAGES.getString("areYouSureYouWantTo"),
                          MESSAGES.getString("defectionConfirmation"),
                          JOptionPane.DEFAULT_OPTION,
                          JOptionPane.WARNING_MESSAGE,
                          null,
                          options,
                          options[1]);

                    //if confirmed, send CONFIRM command
                    if (confirmed == JOptionPane.OK_OPTION) {
                        client.sendChat(command);
                    }

                } else if (event.getDescription().startsWith("MWSOLDEFECT")) {
                    client.getMainFrame().jMenuCommanderDefect_actionPerformed();
                } else if (event.getDescription().startsWith("REMOVEQUEUEDWORKORDER")) {
                    String command = event.getDescription();
                    StringTokenizer stringTokenizer = new StringTokenizer(command, "|");
                    stringTokenizer.nextToken();//strip command code
                    int tech = MathUtility.parseInt(stringTokenizer.nextToken(), 0);
                    String position = stringTokenizer.nextToken();

                    client.getRMT().removeWorkOrder(tech, position);
                } else if (event.getDescription().startsWith("REMOVESALVAGEQUEUEDWORKORDER")) {
                    String command = event.getDescription();
                    StringTokenizer stringTokenizer = new StringTokenizer(command, "|");
                    stringTokenizer.nextToken();//strip command code
                    int tech = MathUtility.parseInt(stringTokenizer.nextToken(), 0);
                    String position = stringTokenizer.nextToken();

                    client.getSMT().removeWorkOrder(tech, position);
                } else {
                    // Fallback: anything not matching a recognized MekWars pseudo-command is treated as
                    // an ordinary external URL and opened in the OS default browser, if supported.
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        try {
                            Desktop.getDesktop().browse(event.getURL().toURI());
                        } catch (IOException | URISyntaxException e) {
                            // Logged here AND rethrown as an unchecked exception, so the failure is
                            // reported twice: once via the logger, and again wherever this propagates to
                            // (there is no surrounding catch, so it will surface via the AWT event
                            // dispatch thread's default uncaught-exception handling).
                            LOGGER.error(e, "Unable to browse to URL: {}", event.getURL().toExternalForm());
                            throw new RuntimeException(e);
                        }
                    }
                }
            }
        }
    }
}
