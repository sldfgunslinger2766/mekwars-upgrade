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
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */
package mekwars.common.gui.dialogs.buildtableviewer;

import java.io.Serial;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import mekwars.common.I18N.I18NMessages;
import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.commands.BuildTableCommand;
import mekwars.common.gui.dialogs.TablePanel;

/**
 * A JDialog displaying a set of selectable build tables
 *
 * @author Spork
 *
 */
public class BuildTableViewer extends JDialog implements Runnable {
    private static final I18NMessages MESSAGES = new I18NMessages(BuildTableViewer.class);
    private static final long ANSWER_TIMEOUT_MILLISECONDS = 30_000;

    @Serial
    private static final long serialVersionUID = 4541668930226551934L;
    /** The client's main window, used only to center this dialog over it (see {@link #initComponents()}). */
    javax.swing.JFrame mainframe;
    /** The MekWars client, used to query permissions/data and to request build table listings from the server. */
    IClient client;

    /**
     * Constructor to create a new viewer
     *
     * @param mainframe the main display panel in the client
     * @param c         the client
     */
    public BuildTableViewer(javax.swing.JFrame mainframe, IClient c) {
        //JOptionPane.showMessageDialog(null, "Blah");
        this.setLayout(new VerticalLayout(5));
        this.mainframe = mainframe;
        this.client = c;
    }

    /**
     * Asks the server for the build tables and opens the window when they have arrived. Waits in the background, and
     * shows a message if the server does not answer. Does nothing if the player may not see the tables.
     */
    @Override
    public void run() {
        String command;
        if (client.getUserLevel() >= client.getData().getAccessLevel("AdminRequestBuildTable")) {
            command = "AdminRequestBuildTable";
        } else if (client.getUserLevel() >= client.getData().getAccessLevel("RequestBuildTable")) {
            command = "RequestBuildTable";
        } else {
            return;
        }
        client.setWaiting(true);
        client.sendChat(String.format("%sc %s#list#true", IClient.CAMPAIGN_PREFIX, command));
        new Thread(this::waitForTables, "Build Table Viewer").start();
    }

    /** Waits until {@link BuildTableCommand} reports that all tables are there. */
    private void waitForTables() {
        long end = System.currentTimeMillis() + ANSWER_TIMEOUT_MILLISECONDS;
        while (client.isWaiting() && (System.currentTimeMillis() < end)) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        if (client.isWaiting()) {
            client.setWaiting(false);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(mainframe, MESSAGES.getString("noAnswer"),
                  MESSAGES.getString("title"), JOptionPane.WARNING_MESSAGE));
        } else {
            SwingUtilities.invokeLater(this::initComponents);
        }
    }

    /**
     * Build the display
     */
    public void initComponents() {
        setTitle(MESSAGES.getString("title"));
        SelectorPanel selectorPanel = new SelectorPanel(client);
        TablePanel tablePanel = new TablePanel(this, selectorPanel, client);
        add(selectorPanel);
        add(tablePanel);

        this.setResizable(true);
        this.pack();
        this.setLocationRelativeTo(mainframe);
        this.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        this.setVisible(true);
    }

    /**
     * Redraw the window
     */
    public void refresh() {
        this.pack();
    }
}
