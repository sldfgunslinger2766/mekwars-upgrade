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
 * MekWars - Copyright (C) 2005
 *
 * Original author - nmorris (urgru@users.sourceforge.net)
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
package mekwars.admin;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;

import mekwars.admin.dialog.OpFlagSelectionDialog;
import mekwars.admin.dialog.PlanetEditorDialog;
import mekwars.common.CampaignData;
import mekwars.common.Planet;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.InnerStellarMap;
import mekwars.common.gui.dialogs.PlanetNameDialog;
import mekwars.common.gui.panels.CMapPanel;

/**
 * The menu with the commands of administrators for a planet, which opens on the map. It offers only commands that the
 * user level of the player allows.
 */
public class AdminMapPopupMenu extends JMenu {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.admin.AdminMapPopupMenu");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 1L;
    //variables
    private IClient client;
    private InnerStellarMap isMap;
    private int xCord;
    private int yCord;
    private CMapPanel mp;
    private String pname;
    private Planet pplanet;
    private int userLevel = 0;

    public AdminMapPopupMenu() {
        super("Administration");
    }

    public void createMenu(IClient client, InnerStellarMap ISMap, Integer xCord, Integer yCord, Planet PPlanet) {

        //save params
        this.client = client;
        this.isMap = ISMap;
        this.xCord = xCord;
        this.yCord = yCord;
        this.pname = PPlanet.getName();
        pplanet = PPlanet;
        userLevel = this.client.getUser(this.client.getUsername()).getUserLevel();

        //save the underlying CMapPanel
        mp = isMap.getMapPanel();

        //start formatting
        JMenuItem item;//holder

        item = new JMenuItem(MESSAGES.getString("renamePlanet"));
        item.addActionListener(ex -> {
            Planet cPlanet = pplanet;
            String newName = JOptionPane.showInputDialog(String.format("Rename %s to:", cPlanet.getName()));
            if (newName != null && !newName.trim().isEmpty()) {
                AdminMapPopupMenu.this.client.sendChat(String.format("%sadminrenameplanet %s#%s#%s",
                      IClient.CAMPAIGN_PREFIX,
                      cPlanet.getId(),
                      cPlanet.getName(),
                      newName));
                AdminMapPopupMenu.this.client.refreshData();
                mp.repaint();
            }
        });
        if (userLevel >= this.client.getData().getAccessLevel("AdminRenamePlanet")) {
            this.add(item);
        }

        item = new JMenuItem(MESSAGES.getString("vertigosEditPlanet"));
        item.addActionListener(ex -> {
            Planet cPlanet = pplanet;
            new PlanetEditorDialog(AdminMapPopupMenu.this.client, cPlanet.getName(), cPlanet.getId());
        });
        if (userLevel >= this.client.getData().getAccessLevel("SetAdvancedPlanetTerrain")
                  && userLevel >= this.client.getData().getAccessLevel("AdminRemovePlanetOwnership")
                  && userLevel >= this.client.getData().getAccessLevel("AdminDestroyFactory")
                  && userLevel >= this.client.getData().getAccessLevel("AdminDestroyTerrain")
                  && userLevel >= this.client.getData().getAccessLevel("AdminUpdatePlanetOwnership")
                  && userLevel >= this.client.getData().getAccessLevel("AdminCreateFactory")
                  && userLevel >= this.client.getData().getAccessLevel("AdminCreateTerrain")
                  && userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetBoardSize")
                  && userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetGravity")
                  && userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetMapSize")
                  && userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetTemperature")
                  && userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetVacuum")
                  && userLevel >= this.client.getData().getAccessLevel("AdminMovePlanet")
                  && userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetOriginalOwner")
                  && userLevel >= this.client.getData().getAccessLevel("AdminSave")) {this.add(item);}

        item = new JMenuItem(MESSAGES.getString("movePlanetHere"));
        item.addActionListener(ex -> {
            PlanetNameDialog pnd = new PlanetNameDialog(AdminMapPopupMenu.this.client, "Select a Planet", null);

            pnd.setVisible(true);

            String planet = pnd.getPlanetName();

            if (planet != null) {
                AdminMapPopupMenu.this.client.sendChat(String.format("%sc adminmoveplanet#%s#%s#%s",
                      IClient.CAMPAIGN_PREFIX,
                      planet,
                      AdminMapPopupMenu.this.xCord,
                      AdminMapPopupMenu.this.yCord));
                AdminMapPopupMenu.this.client.refreshData();
                mp.repaint();
            }
        });

        if (userLevel >= this.client.getData().getAccessLevel("adminmoveplanet")) {this.add(item);}

        item = new JMenuItem(MESSAGES.getString("createPlanet"));
        item.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent ex) {
                String planetName = JOptionPane.showInputDialog(AdminMapPopupMenu.this.client.getMainFrame(),
                      MESSAGES.getString("planetName"));
                if (planetName == null || planetName.isEmpty()) {return;}

                AdminMapPopupMenu.this.client.sendChat(String.format("%sc admincreateplanet#%s#%s#%s",
                      IClient.CAMPAIGN_PREFIX,
                      planetName,
                      AdminMapPopupMenu.this.xCord,
                      AdminMapPopupMenu.this.yCord));
                AdminMapPopupMenu.this.client.refreshData();
                mp.repaint();
                int id = CampaignData.cd.getPlanetByName(planetName).getId();
                new PlanetEditorDialog(AdminMapPopupMenu.this.client, planetName, id);
            }
        });
        if (userLevel >= this.client.getData().getAccessLevel("AdminCreatePlanet")) {this.add(item);}

        item = new JMenuItem(MESSAGES.getString("destroyPlanet"));
        item.addActionListener(ex -> {
            int result = JOptionPane.showConfirmDialog(new JFrame(),
                  MESSAGES.getString("areYouSureYouWantTo"));
            if (result == JOptionPane.YES_OPTION) {
                AdminMapPopupMenu.this.client.sendChat(String.format("%sc admindestroyplanet#%s",
                      IClient.CAMPAIGN_PREFIX,
                      pname));
                AdminMapPopupMenu.this.client.refreshData();
                mp.repaint();
            }
        });
        if (userLevel >= this.client.getData().getAccessLevel("AdminDestroyPlanet")) {this.add(item);}

        item = new JMenuItem(MESSAGES.getString("setPlanetOpFlags"));
        item.addActionListener(ex -> {
            OpFlagSelectionDialog OFSD = new OpFlagSelectionDialog(AdminMapPopupMenu.this.client,
                  "Select Flags(s)!");
            OFSD.setVisible(true);

            Object[] flags = OFSD.getCommandName();
            OFSD.setVisible(false);

            if (flags == null || flags.length == 0) {return;}

            StringBuilder results = new StringBuilder();

            for (Object flag : flags) {
                String value = (String) flag;

                for (String key : AdminMapPopupMenu.this.client.getData().getPlanetOpFlags().keySet()) {
                    if (value.equals(AdminMapPopupMenu.this.client.getData().getPlanetOpFlags().get(key))) {
                        results.append(key);
                        results.append("#");
                        break;
                    }
                }
            }
            AdminMapPopupMenu.this.client.sendChat(String.format("%sc AdminSetPlanetOpFlags#%s#%s",
                  IClient.CAMPAIGN_PREFIX,
                  pname,
                  results.toString()));
            AdminMapPopupMenu.this.client.refreshData();
            mp.repaint();
        });
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetOpFlags")) {this.add(item);}

    }//end constructor

}//end AdminMapPopup
