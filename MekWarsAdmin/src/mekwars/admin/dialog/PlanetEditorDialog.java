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

package mekwars.admin.dialog;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.ResourceBundle;
import java.util.TreeSet;
import javax.swing.*;

import jakarta.annotation.Nullable;
import megamek.codeUtilities.MathUtility;
import megamek.common.planetaryConditions.Atmosphere;
import megamek.logging.MMLogger;
import mekwars.common.AdvancedTerrain;
import mekwars.common.CampaignData;
import mekwars.common.Continent;
import mekwars.common.House;
import mekwars.common.Planet;
import mekwars.common.StaticMap;
import mekwars.common.Terrain;
import mekwars.common.UnitFactory;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.WindowParts;
import mekwars.common.gui.dialogs.BoardDialog;

/**
 * The System Editor, in which administrators edit planets: owners, factories, terrains and other properties.
 */
public final class PlanetEditorDialog implements ActionListener, KeyListener {
    private static final MMLogger LOGGER = MMLogger.create(PlanetEditorDialog.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.PlanetEditorDialog");

    private final static String okayCommand = "Save";
    private final static String cancelCommand = "Cancel";
    private final static String refreshCommand = "Refresh";
    private final static String addOwnerCommand = "AddOwner";
    private final static String removeOwnerCommand = "RemoveOwner";
    private final static String resetOwnersCommand = "ResetOwners";
    private final static String addFactoryCommand = "AddFactory";
    private final static String removeFactoryCommand = "RemoveFactory";
    private final static String removeAllFactoriesCommand = "RemoveAllFactories";
    private final static String addTerrainCommand = "AddTerrain";
    private final static String addStaticMapCommand = "AddStaticMap";
    private final static String RemoveTerrainCommand = "RemoveTerrain";
    private final static String removeAllTerrainsCommand = "RemoveAllTerrains";
    private final static String planetTerrainsCombo = "PlanetTerrainsCombo";
    private final static String planetAdvancedTerrainsCombo = "PlanetAdvancedTerrainsCombo";
    private final static String planetOwnersListCommand = "PlanetOwnersList";
    private static final int GAP = 10;
    // store the client backlink for other things to use
    private final IClient client;
    private final ArrayList<String> removedOwners = new ArrayList<>();
    private final HashMap<String, Integer> ownersMap = new HashMap<>();
    private final ArrayList<String> removedTerrain = new ArrayList<>();
    private final HashMap<String, Continent> continentMap = new HashMap<>();
    private final ArrayList<String> removedFactory = new ArrayList<>();
    private final HashMap<String, String> factoryMap = new HashMap<>();
    // BUTTONS
    private final JButton okayButton = new JButton(MESSAGES.getString("save"));
    private final JButton cancelButton = new JButton(MESSAGES.getString("close"));
    private final JButton refreshButton = new JButton(MESSAGES.getString("refresh"));
    private final JButton addOwnerButton = new JButton(MESSAGES.getString("addOwner"));
    private final JButton removeOwnerButton = new JButton(MESSAGES.getString("removeOwner"));
    private final JButton resetOwnersButton = new JButton(MESSAGES.getString("resetAllOwners"));
    private final JButton addFactory = new JButton(MESSAGES.getString("addFactory"));
    private final JButton removeFactory = new JButton(MESSAGES.getString("removeFactory"));
    private final JButton removeAllFactories = new JButton(MESSAGES.getString("removeAll"));
    private final JButton addTerrain = new JButton(MESSAGES.getString("addTerrain"));
    private final JButton addStaticMap = new JButton(MESSAGES.getString("addStaticMap.text"));
    private final JButton removeTerrain = new JButton(MESSAGES.getString("removeTerrain"));
    private final JButton removeAllTerrains = new JButton(MESSAGES.getString("removeAll"));
    // TEXT FIELDS
    // tab names
    private final JTextField DisplayNameText = new JTextField(5);
    private final JTextField StaticMapNameText = new JTextField(5);
    private final JTextField XSizeText = new JTextField(5);
    private final JTextField YSizeText = new JTextField(5);
    private final JTextField XBoardSizeText = new JTextField(5);
    private final JTextField YBoardSizeText = new JTextField(5);
    private final JTextField LowTempText = new JTextField(5);
    private final JTextField HighTempText = new JTextField(5);
    private final JTextField GravityText = new JTextField(5);
    private final JTextField DuskChanceText = new JTextField(5);
    private final JTextField NightChanceText = new JTextField(5);
    private final JTextField MoonLessNightChanceText = new JTextField(5);
    private final JTextField PitchBlackNightChanceText = new JTextField(5);
    private final JTextField NightTempModText = new JTextField(5);
    private final JTextField lightSnowfallChanceText = new JTextField(5);
    private final JTextField moderateSnowfallChanceText = new JTextField(5);
    private final JTextField heavySnowfallChanceText = new JTextField(5);
    private final JTextField lightRainfallChanceText = new JTextField(5);
    private final JTextField moderateRainfallChanceText = new JTextField(5);
    private final JTextField heavyRainfallChanceText = new JTextField(5);
    private final JTextField downPourChanceText = new JTextField(5);
    private final JTextField sleetChanceText = new JTextField(5);
    private final JTextField iceStormChanceText = new JTextField(5);
    private final JTextField lightHailChanceText = new JTextField(5);
    private final JTextField heavyHailChanceText = new JTextField(5);
    private final JTextField lightWindsChanceText = new JTextField(5);
    private final JTextField moderateWindsChanceText = new JTextField(5);
    private final JTextField strongWindsChanceText = new JTextField(5);
    private final JTextField stormWindsChanceText = new JTextField(5);
    private final JTextField tornadoF13WindsChanceText = new JTextField(5);
    private final JTextField tornadoF4ChanceText = new JTextField(5);
    private final JTextField lightFogChanceText = new JTextField(5);
    private final JTextField heavyFogChanceText = new JTextField(5);
    private final JTextField emiChanceText = new JTextField(5);
    private final JTextField planetBays = new JTextField(5);
    private final JTextField planetComps = new JTextField(5);
    private final JTextField planetXPosition = new JTextField(5);
    private final JTextField planetYPosition = new JTextField(5);
    private final JTextField newTerrainPercent = new JTextField(5);
    private final JTextField newFactoryName = new JTextField(10);
    private final JTextField newFactoryBuildTable = new JTextField(10);
    private final JTextField newFactoryAccessLevel = new JTextField(10);
    private final JTextField currentFactionOwnerShip = new JTextField(5);
    private final JTextField newFacitonOwnerShip = new JTextField(5);
    private final JTextField currentTerrainPercent = new JTextField(5);
    private final JTextField minPlanetOwnerShip = new JTextField(5);
    private final JTextField planetConquerPoints = new JTextField(5);
    private final JCheckBox isStaticMapCB = new JCheckBox();
    private final JCheckBox isHomeWorldCB = new JCheckBox();
    private final JCheckBox isConquerable = new JCheckBox();
    ArrayList<String> terrainList = new ArrayList<String>();
    ArrayList<String> advTerrainList = new ArrayList<String>();
    private String planetName;
    private int advanceTerrainId = -1;
    private Planet selectedPlanet;
    private ArrayList<String> removedAdvTerrain = new ArrayList<>();
    private HashMap<String, Integer> terrainMap = new HashMap<>();
    private HashMap<String, Integer> advTerrainMap = new HashMap<>();
    // STOCK DIALOUG AND PANE
    private JDialog dialog;
    private JOptionPane pane;
    private JPanel masterPanel;
    private JPanel planets;
    private JPanel planetInfo;
    private JPanel planetProduction;
    private JPanel planetTerrain;
    private JTabbedPane ConfigPane = new JTabbedPane(SwingConstants.TOP);
    private String[] factoryTypes = { "All", "Mek", "Vee", "Mek & Vee", "Inf", "Mek & Inf", "Vee & Inf",
                                      "Mek & Inf & Vee", "Proto", "Mek & Proto", "Vee & Proto", "Mek & Vee & Proto",
                                      "Inf & Proto", "Mek & Inf & Proto", "Vee & Inf & Proto",
                                      "Mek & Vee & Inf & Proto", "BA", "Mek & BA", "Vee & BA", "Mek & Vee & BA",
                                      "Inf & BA", "Mek & Inf & BA", "Vee & Inf & BA", "Mek & Vee & Inf & BA",
                                      "Proto & BA", "Mek & Proto & BA", "Vee & Proto & BA", "Mek & Vee & Proto & BA",
                                      "Inf & Proto & BA", "Mek & Inf & Proto & BA", "Vee & Inf & Proto & BA",
                                      "Mek & Vee & Inf & Proto & BA", "VTOL", "Aero" };
    private final JComboBox<String> factoryType = new JComboBox<>(factoryTypes);
    private String[] factorySizes = { "Light", "Medium", "Heavy", "Assault" };
    private final JComboBox<String> factorySize = new JComboBox<>(factorySizes);
    // Combo boxes
    private JComboBox planetNames;
    private JComboBox houseNames;
    private JComboBox planetOwnersList;
    private JComboBox planetFactories;
    private JComboBox planetTerrains;
    private JComboBox planetAdvancedTerrains;
    private JComboBox allTerrains;
    private JComboBox allAdvancedTerrains;
    private JComboBox factoryOwners;
    private JComboBox ownerNames;
    private JComboBox<Atmosphere> atmosphere = new JComboBox<>(Atmosphere.values());

    public PlanetEditorDialog(IClient client, String planetName, int planetID) {

        // save the client
        this.client = client;
        this.planetName = planetName;
        // Set the tooltips and actions for dialogue buttons
        okayButton.setActionCommand(okayCommand);
        cancelButton.setActionCommand(cancelCommand);
        refreshButton.setActionCommand(refreshCommand);

        okayButton.addActionListener(this);
        cancelButton.addActionListener(this);
        refreshButton.addActionListener(this);
        okayButton.setToolTipText(MESSAGES.getString("saveOptions.toolTip"));
        cancelButton.setToolTipText(MESSAGES.getString("exitWithoutSavingChanges.toolTip"));
        refreshButton.setToolTipText(MESSAGES.getString("reloadData.toolTip"));

        // CREATE THE PANELS
        masterPanel = new JPanel();
        masterPanel.setLayout(new BoxLayout(masterPanel, BoxLayout.Y_AXIS));

        loadAllPanels();
        masterPanel.add(planets);

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(GAP, 0, 0, 0));
        infoPanel.add(planetInfo);
        infoPanel.add(Box.createVerticalStrut(GAP));
        infoPanel.add(planetProduction);

        JPanel terrainPanel = new JPanel(new BorderLayout());
        terrainPanel.setBorder(BorderFactory.createEmptyBorder(GAP, 0, 0, 0));
        terrainPanel.add(planetTerrain, BorderLayout.NORTH);

        ConfigPane.addTab(MESSAGES.getString("info"), infoPanel);
        ConfigPane.addTab(MESSAGES.getString("terrain"), terrainPanel);
        masterPanel.add(ConfigPane);

        // Set the user's options
        Object[] options = { refreshButton, okayButton, cancelButton };

        // Create the pane containing the buttons
        pane = new JOptionPane(masterPanel, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION, null, options, null);

        // Create the main dialog and set the default button
        dialog = pane.createDialog(masterPanel, MESSAGES.getString("title"));
        dialog.getRootPane().setDefaultButton(cancelButton);

        // Show the dialog and get the user's input
        dialog.setModal(true);
        dialog.pack();
        dialog.setLocationRelativeTo(client.getMainFrame());
        dialog.setVisible(true);

    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String command = e.getActionCommand();

        if (command.equals(okayCommand)) {
            if (!saveAllData()) {
                JOptionPane.showMessageDialog(client.getMainFrame(), MESSAGES.getString("unableToSaveDataCheckError"));
            }
            try {
                client.refreshData();
                removedFactory.clear();
                removedTerrain.clear();
                removedOwners.clear();
            } catch (Exception ex) {
                LOGGER.error("PlanetEditorDialog Save Error!");
                LOGGER.error(ex, "");
            }
            refreshAllPanels();
        } else if (command.equals(cancelCommand)) {
            dialog.dispose();
        } else if (command.equals(refreshCommand)) {
            planetName = planetNames.getSelectedItem().toString();
            selectedPlanet = client.getData().getPlanetByName(planetName);
            removedOwners.clear();
            removedTerrain.clear();
            removedFactory.clear();
            refreshAllPanels();
        } else if (command.equals(planetTerrainsCombo)) {
            //int indexToComboBox = planetTerrains.getSelectedIndex();
            //Continent C = continentMap.get(indexToComboBox);
            //currentTerrainPercent.setText(Integer.toString(C.getSize()));
        } else if (command.equals(planetOwnersListCommand)) {
            try {
                currentFactionOwnerShip.setText(Integer.toString(ownersMap.get(planetOwnersList.getSelectedItem()
                                                                                     .toString())));
            } catch (Exception ex) {
                currentFactionOwnerShip.setText("");
            }
        } else if (command.equals(resetOwnersCommand)) {
            // Lets move all the current owners to the remove pile and then add
            // the original owner
            // as the one true owner.

            for (int pos = 0; pos < planetOwnersList.getItemCount(); pos++) {
                String name = planetOwnersList.getItemAt(pos).toString();
                if (name.equals(houseNames.getSelectedItem().toString())) {
                    ownersMap.put(houseNames.getSelectedItem().toString(), selectedPlanet.getConquestPoints());
                }
                removedOwners.add(name);
            }

            planetOwnersList.removeActionListener(this);
            planetOwnersList.removeAllItems();
            planetOwnersList.addItem(houseNames.getSelectedItem().toString());
            planetOwnersList.addActionListener(this);
            ownersMap.put(houseNames.getSelectedItem().toString(), 100);
            planetOwnersList.setActionCommand(planetOwnersListCommand);
            if (planetOwnersList.getItemCount() > 0) {
                planetOwnersList.setSelectedIndex(0);
            }
        } else if (command.equals(addOwnerCommand)) {
            try {
                int percent = Integer.parseInt(newFacitonOwnerShip.getText().trim().replaceAll("%", ""));
                String newOwner = ownerNames.getSelectedItem().toString();
                removedOwners.remove(newOwner);
                ownersMap.put(newOwner, percent);
                planetOwnersList.addItem(newOwner);
                ownerNames.removeItem(newOwner);
                if (ownerNames.getItemCount() > 0) {
                    ownerNames.setSelectedIndex(0);
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(dialog, MESSAGES.getString("invalidNumberFormatPleaseTryAgain"));
            }
        } else if (command.equals(removeOwnerCommand)) {
            try {
                String removedOwner = planetOwnersList.getSelectedItem().toString();
                removedOwners.add(removedOwner);
                ownersMap.remove(removedOwner);
                planetOwnersList.removeItem(removedOwner);
                ownerNames.addItem(removedOwner);
                currentFactionOwnerShip.setText("");
                if (planetOwnersList.getItemCount() > 0) {
                    planetOwnersList.setSelectedIndex(0);
                }
            } catch (Exception ex) {
                LOGGER.error(ex, "");
            }

        } else if (command.equals(addFactoryCommand)) {
            String factoryName = newFactoryName.getText().trim();
            String factoryDesc = factoryName +
                                       "#" +
                                       factorySize.getSelectedItem().toString() +
                                       "#" +
                                       factoryOwners.getSelectedItem().toString() +
                                       "#" +
                                       factoryType.getSelectedIndex() +
                                       "#";
            if (newFactoryBuildTable.getText().trim().length() > 1) {
                factoryDesc += newFactoryBuildTable.getText().trim();
            } else {
                factoryDesc += " ";
            }
            factoryDesc += "#" + newFactoryAccessLevel.getText();

            String fullFactoryName = factorySize.getSelectedItem().toString() +
                                           " " +
                                           factoryType.getSelectedItem().toString() +
                                           " " +
                                           newFactoryName.getText().trim() +
                                           " " +
                                           factoryOwners.getSelectedItem().toString() +
                                           " " +
                                           newFactoryBuildTable.getText() +
                                           " " +
                                           newFactoryAccessLevel.getText();
            factoryMap.put(factoryName, factoryDesc);
            planetFactories.addItem(fullFactoryName);
            newFactoryName.setText("");
            newFactoryBuildTable.setText("");
            newFactoryAccessLevel.setText("0");
            factorySize.setSelectedIndex(0);
            factoryOwners.setSelectedIndex(0);
            factoryType.setSelectedIndex(0);
        } else if (command.equals(removeFactoryCommand)) {
            if (planetFactories.getItemCount() < 1) {
                return;
            }
            String factoryName = "";
            for (UnitFactory factory : selectedPlanet.getUnitFactories()) {
                factoryName = factory.getSize() +
                                    " " +
                                    factory.getFullTypeString().trim() +
                                    " " +
                                    factory.getName() +
                                    " " +
                                    factory.getFounder() +
                                    " " +
                                    factory.getBuildTableFolder() +
                                    " " +
                                    factory.getAccessLevel();
                if (planetFactories.getSelectedItem().toString().trim().equals(factoryName)) {
                    removedFactory.add(factory.getName());
                    factoryMap.remove(factory.getName());
                    planetFactories.removeItemAt(planetFactories.getSelectedIndex());
                    break;
                }
            }
            // loadPlanetProductionData();
        } else if (command.equals(removeAllFactoriesCommand)) {
            removedFactory.addAll(factoryMap.keySet());
            factoryMap.clear();
            planetFactories.removeAllItems();
        } else if (command.equals(addTerrainCommand)) {
            try {
                int percent = Integer.parseInt(newTerrainPercent.getText().trim().replaceAll("%", ""));
                String Tname = allTerrains.getSelectedItem().toString().trim();
                String ATname = allAdvancedTerrains.getSelectedItem().toString().trim();
                Terrain T = client.getData().getTerrainByName(Tname);
                AdvancedTerrain A = client.getData().getAdvancedTerrainByName(ATname);
                Continent C = new Continent(percent, T, A);
                String displayName = C.getDropBoxName();
                planetTerrains.addItem(displayName);
                continentMap.put(displayName, C);
            } catch (Exception ex) {
                LOGGER.error(ex, "");
            }
        } else if (command.equals(addStaticMapCommand)) {
            addStaticMap();
        } else if (command.equals(RemoveTerrainCommand)) {
            if (planetTerrains.getItemCount() > 0) {
                continentMap.remove(planetTerrains.getSelectedItem());
                planetTerrains.removeItemAt(planetTerrains.getSelectedIndex());
                saveTerrain();
            }
        } else if (command.equals(removeAllTerrainsCommand)) {
            continentMap.clear();
            planetTerrains.removeAllItems();
        }
    }

    /**
     * Lets the user choose a board, and adds a continent with it to the planet. The climate is the one that is selected
     * for new terrains, as is the chance. The server gets the continent when the user saves.
     */
    private void addStaticMap() {
        int chance = MathUtility.parseInt(newTerrainPercent.getText().trim().replace("%", ""), 0);
        if (chance < 1) {
            JOptionPane.showMessageDialog(dialog, MESSAGES.getString("chance.missing"));
            return;
        }
        String boardName = BoardDialog.chooseBoard(masterPanel, client, "");
        Object climateName = allAdvancedTerrains.getSelectedItem();
        if ((boardName == null) || (climateName == null)) {
            return;
        }
        Continent continent = new Continent(chance,
              StaticMap.createTerrain(boardName),
              client.getData().getAdvancedTerrainByName(climateName.toString()));
        String displayName = continent.getDropBoxName();
        if (continentMap.put(displayName, continent) == null) {
            planetTerrains.addItem(displayName);
        }
        planetTerrains.setSelectedItem(displayName);
    }

    /*    private void updateAdvancedTerrain() {
            AdvancedTerrain aTerrain = advancedTerrainMap.get(planetTerrains.getSelectedItem().toString());
            if (aTerrain == null) {
                aTerrain = new AdvancedTerrain();
                advancedTerrainMap.put(planetTerrains.getSelectedItem().toString(), aTerrain);
            }

            aTerrain.setDisplayName(DisplayNameText.getText());
            aTerrain.setStaticMapName(StaticMapNameText.getText());
            aTerrain.setXSize(Integer.parseInt(XSizeText.getText()));
            aTerrain.setYSize(Integer.parseInt(YSizeText.getText()));
            aTerrain.setXBoardSize(Integer.parseInt(XBoardSizeText.getText()));
            aTerrain.setYBoardSize(Integer.parseInt(YBoardSizeText.getText()));
            aTerrain.setLowTemp(Integer.parseInt(LowTempText.getText()));
            aTerrain.setHighTemp(Integer.parseInt(HighTempText.getText()));
            aTerrain.setGravity(Double.parseDouble(GravityText.getText()));
            aTerrain.setNightChance(Integer.parseInt(NightChanceText.getText()));
            aTerrain.setNightTempMod(Integer.parseInt(NightTempModText.getText()));
            aTerrain.setHeavySnowfallChance(Integer.parseInt(heavySnowfallChanceText.getText()));
            aTerrain.setLightRainfallChance(Integer.parseInt(lightRainfallChanceText.getText()));
            aTerrain.setHeavyRainfallChance(Integer.parseInt(heavyRainfallChanceText.getText()));
            aTerrain.setModerateWindsChance(Integer.parseInt(moderateWindsChanceText.getText()));
            aTerrain.setStaticMap(isStaticMapCB.isSelected());
            aTerrain.setDuskChance(Integer.parseInt(DuskChanceText.getText()));
            aTerrain.setMoonLessNightChance(Integer.parseInt(MoonLessNightChanceText.getText()));
            aTerrain.setPitchBlackNightChance(Integer.parseInt(PitchBlackNightChanceText.getText()));
            aTerrain.setModerateRainFallChance(Integer.parseInt(moderateRainfallChanceText.getText()));
            aTerrain.setDownPourChance(Integer.parseInt(downPourChanceText.getText()));
            aTerrain.setLightSnowfallChance(Integer.parseInt(lightSnowfallChanceText.getText()));
            aTerrain.setModerateSnowFallChance(Integer.parseInt(moderateSnowfallChanceText.getText()));
            aTerrain.setSleetChance(Integer.parseInt(sleetChanceText.getText()));
            aTerrain.setIceStormChance(Integer.parseInt(iceStormChanceText.getText()));
            aTerrain.setLightHailChance(Integer.parseInt(lightHailChanceText.getText()));
            aTerrain.setHeavyHailChance(Integer.parseInt(heavyHailChanceText.getText()));
            aTerrain.setLightFogChance(Integer.parseInt(lightFogChanceText.getText()));
            aTerrain.setHeavyfogChance(Integer.parseInt(heavyFogChanceText.getText()));
            aTerrain.setEMIChance(Integer.parseInt(emiChanceText.getText()));
            aTerrain.setLightWindChance(Integer.parseInt(lightWindsChanceText.getText()));
            aTerrain.setStrongWindsChance(Integer.parseInt(strongWindsChanceText.getText()));
            aTerrain.setStormWindsChance(Integer.parseInt(stormWindsChanceText.getText()));
            aTerrain.setTornadoF13WindChance(Integer.parseInt(tornadoF13WindsChanceText.getText()));
            aTerrain.setTornadoF4WindsChance(Integer.parseInt(tornadoF4ChanceText.getText()));

            aTerrain.setAtmosphere(atmosphere.getSelectedIndex());

        }
    */
    private boolean saveAllData() {

        try {
            removeOwners();
            removeFactories();
            removeTerrain();

            saveOwners();
            saveFactories();
            saveTerrain();
            saveAdvancedTerrain();
            saveMisc();

        } catch (Exception ex) {
            LOGGER.error(ex, "");
            return false;
        }

        return true;
    }

    private void refreshAllPanels() {

        loadPlanetNamesData();
        loadPlanetInfoData();
        loadPlanetProductionData();
        loadPlanetTerrainData();

        advanceTerrainId = getTerrainId();

        //loadAdvancedTerrainsData();
    }

    private void saveTerrain() {
        for (String terrainIndex : continentMap.keySet()) {
            Continent terrain = continentMap.get(terrainIndex);
            //TODO fix this to send the advancedterrain as well
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c AdminCreateTerrain#" +
                                  planetName +
                                  "#" +
                                  terrain.getEnvironment().getName() +
                                  "#" +
                                  terrain.getAdvancedTerrain().getName() +
                                  "#" +
                                  terrain.getSize());
        }

    }

    private void removeOwners() {

        if (removedOwners.isEmpty()) {
            return;
        }

        for (String owner : removedOwners) {
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c AdminRemovePlanetOwnership#" + planetName + "#" + owner);
        }
    }

    private void removeFactories() {
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c AdminRemoveAllFactories#" + planetName);
    }

    private void removeTerrain() {
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c AdminRemoveAllTerrain#" + planetName);
    }

    private void saveOwners() {

        for (String owner : ownersMap.keySet()) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c AdminUpdatePlanetOwnership#" +
                                  planetName +
                                  "#" +
                                  owner +
                                  "#" +
                                  ownersMap.get(owner));
        }
    }

    private void saveFactories() {
        for (String factory : factoryMap.keySet()) {
            String FactoryData = factoryMap.get(factory);
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c AdminCreateFactory#" + planetName + "#" + FactoryData);
        }

    }

    private void saveAdvancedTerrain() {

    }

    private void saveMisc() {

        if (!planetXPosition.getText().equals(Double.toString(selectedPlanet.getPosition().getX())) ||
                  !planetYPosition.getText().equals(Double.toString(selectedPlanet.getPosition().getY()))) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c AdminMovePlanet#" +
                                  planetName +
                                  "#" +
                                  planetXPosition.getText() +
                                  "#" +
                                  planetYPosition.getText());
        }
        if (!houseNames.getSelectedItem().toString().equals(selectedPlanet.getOriginalOwner())) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c AdminSetPlanetOriginalOwner#" +
                                  planetName +
                                  "#" +
                                  houseNames.getSelectedItem().toString());
        }
        if (!minPlanetOwnerShip.getText().equals(Integer.toString(selectedPlanet.getMinPlanetOwnerShip()))) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c SetPlanetMinOwnerShip#" +
                                  planetName +
                                  "#" +
                                  minPlanetOwnerShip.getText());
        }
        if (!planetConquerPoints.getText().equals(Integer.toString(selectedPlanet.getConquestPoints()))) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c SetPlanetConquerPoints#" +
                                  planetName +
                                  "#" +
                                  planetConquerPoints.getText());
        }
        if (isHomeWorldCB.isSelected() != selectedPlanet.isHomeWorld()) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c Adminsethomeworld#" +
                                  planetName +
                                  "#" +
                                  isHomeWorldCB.isSelected());
        }

        if (isConquerable.isSelected() != selectedPlanet.isConquerable()) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c SetPlanetConquer#" +
                                  planetName +
                                  "#" +
                                  isConquerable.isSelected());
        }

        if (!planetBays.getText().equals(Integer.toString(selectedPlanet.getBaysProvided()))) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c Setplanetwarehouse#" +
                                  planetName +
                                  "#" +
                                  planetBays.getText());
        }
        if (!planetComps.getText().equals(Integer.toString(selectedPlanet.getCompProduction()))) {
            client.sendChat(IClient.CAMPAIGN_PREFIX +
                                  "c Setplanetcompproduction#" +
                                  planetName +
                                  "#" +
                                  planetComps.getText());
        }

    }

/*    private void loadAdvancedTerrainsData() {

        if (planetTerrains.getItemCount() < 1) {
            aTerrain = null;
        } else {
            aTerrain = advancedTerrainMap.get(planetTerrains.getSelectedItem().toString());
        }

        if (aTerrain != null) {
            DisplayNameText.setText(aTerrain.getDisplayName());
            StaticMapNameText.setText(aTerrain.getStaticMapName());
            XSizeText.setText(Integer.toString(aTerrain.getXSize()));
            YSizeText.setText(Integer.toString(aTerrain.getYSize()));
            XBoardSizeText.setText(Integer.toString(aTerrain.getXBoardSize()));
            YBoardSizeText.setText(Integer.toString(aTerrain.getYBoardSize()));
            LowTempText.setText(Integer.toString(aTerrain.getLowTemp()));
            HighTempText.setText(Integer.toString(aTerrain.getHighTemp()));
            GravityText.setText(Double.toString(aTerrain.getGravity()));
            NightChanceText.setText(Integer.toString(aTerrain.getNightChance()));
            NightTempModText.setText(Integer.toString(aTerrain.getNightTempMod()));
            heavyRainfallChanceText.setText(Integer.toString(aTerrain.getHeavyRainfallChance()));
            heavySnowfallChanceText.setText(Integer.toString(aTerrain.getHeavySnowfallChance()));
            lightRainfallChanceText.setText(Integer.toString(aTerrain.getLightRainfallChance()));
            moderateWindsChanceText.setText(Integer.toString(aTerrain.getModerateWindsChance()));
            DuskChanceText.setText(Integer.toString(aTerrain.getDuskChance()));
            MoonLessNightChanceText.setText(Integer.toString(aTerrain.getMoonLessNightChance()));
            PitchBlackNightChanceText.setText(Integer.toString(aTerrain.getPitchBlackNightChance()));
            moderateRainfallChanceText.setText(Integer.toString(aTerrain.getModerateRainFallChance()));
            downPourChanceText.setText(Integer.toString(aTerrain.getDownPourChance()));
            lightSnowfallChanceText.setText(Integer.toString(aTerrain.getLightSnowfallChance()));
            moderateSnowfallChanceText.setText(Integer.toString(aTerrain.getModerateSnowFallChance()));
            sleetChanceText.setText(Integer.toString(aTerrain.getSleetChance()));
            iceStormChanceText.setText(Integer.toString(aTerrain.getIceStormChance()));
            lightHailChanceText.setText(Integer.toString(aTerrain.getLightHailChance()));
            heavyHailChanceText.setText(Integer.toString(aTerrain.getHeavyHailChance()));
            lightFogChanceText.setText(Integer.toString(aTerrain.getLightFogChance()));
            heavyFogChanceText.setText(Integer.toString(aTerrain.getHeavyFogChance()));
            emiChanceText.setText(Integer.toString(aTerrain.getEMIChance()));
            lightWindsChanceText.setText(Integer.toString(aTerrain.getLightWindsChance()));
            strongWindsChanceText.setText(Integer.toString(aTerrain.getStrongWindsChance()));
            stormWindsChanceText.setText(Integer.toString(aTerrain.getStormWindsChance()));
            tornadoF13WindsChanceText.setText(Integer.toString(aTerrain.getTornadoF13WindsChance()));
            tornadoF4ChanceText.setText(Integer.toString(aTerrain.getTornadoF4WindsChance()));

            atmosphere.removeActionListener(this);
            atmosphere.setSelectedIndex(aTerrain.getAtmosphere());
            atmosphere.addActionListener(this);

            isStaticMapCB.removeActionListener(this);
            isStaticMapCB.setSelected(aTerrain.isStaticMap());
            isStaticMapCB.addActionListener(this);
        } else {
            DisplayNameText.setText("");
            StaticMapNameText.setText("");
            XSizeText.setText("");
            YSizeText.setText("");
            XBoardSizeText.setText("");
            YBoardSizeText.setText("");

            LowTempText.setText(Integer.toString(selectedPlanet.getTemp().width));
            HighTempText.setText(Double.toString(selectedPlanet.getTemp().height));
            GravityText.setText(Double.toString(selectedPlanet.getGravity()));
            NightChanceText.setText(Integer.toString(selectedPlanet.getNightChance()));
            NightTempModText.setText(Integer.toString(selectedPlanet.getNightTempMod()));
            heavyRainfallChanceText.setText("");
            heavySnowfallChanceText.setText("");
            lightRainfallChanceText.setText("");
            moderateWindsChanceText.setText("");
            heavyRainfallChanceText.setText("");
            heavySnowfallChanceText.setText("");
            lightRainfallChanceText.setText("");
            moderateWindsChanceText.setText("");
            DuskChanceText.setText("");
            MoonLessNightChanceText.setText("");
            PitchBlackNightChanceText.setText("");
            moderateRainfallChanceText.setText("");
            downPourChanceText.setText("");
            lightSnowfallChanceText.setText("");
            moderateSnowfallChanceText.setText("");
            sleetChanceText.setText("");
            iceStormChanceText.setText("");
            lightHailChanceText.setText("");
            heavyHailChanceText.setText("");
            lightFogChanceText.setText("");
            heavyFogChanceText.setText("");
            emiChanceText.setText("");
            lightWindsChanceText.setText("");
            strongWindsChanceText.setText("");
            stormWindsChanceText.setText("");
            tornadoF13WindsChanceText.setText("");
            tornadoF4ChanceText.setText("");

            // isStaticMapCB.setSelected(false);
        }
    }
*/

    private void loadPlanetNamesData() {

        // setup the a list of names to feed into a list
        planetNames.removeActionListener(this);
        planetNames.removeAllItems();
        ArrayList<String> pNames = new ArrayList<String>();// tree to alpha sort
        for (Planet planet : client.getData().getAllPlanets()) {
            pNames.add(planet.getName());
        }

        planetNames.removeAllItems();
        addAllItems(planetNames, pNames);

        planetNames.setSelectedItem(planetName);
        planetNames.addActionListener(this);
        planetNames.setActionCommand(refreshCommand);

    }

    private void loadPlanetInfoData() {

        planetXPosition.setText(Double.toString(selectedPlanet.getPosition().getX()));
        planetXPosition.setToolTipText(MESSAGES.getString("planetsXCoord.toolTip"));

        planetYPosition.setText(Double.toString(selectedPlanet.getPosition().getY()));
        planetYPosition.setToolTipText(MESSAGES.getString("planetsYCoord.toolTip"));

        isHomeWorldCB.setText("HomeWorld");
        isHomeWorldCB.setSelected(selectedPlanet.isHomeWorld());

        isConquerable.setText("Conquerable");
        isConquerable.setSelected(selectedPlanet.isConquerable());

        ownersMap.clear();

        houseNames.removeAllItems();
        populateHouseNames(houseNames);
        houseNames.setSelectedItem(selectedPlanet.getOriginalOwner());

        ArrayList<String> houseList = new ArrayList<String>();

        for (House house : selectedPlanet.getInfluence().getHouses()) {
            if (removedOwners.contains(house.getName())) {
                continue;
            }
            houseList.add(house.getName());
            ownersMap.put(house.getName(), selectedPlanet.getInfluence().getInfluence(house.getId()));
        }

        planetOwnersList.removeActionListener(this);
        planetOwnersList.removeAllItems();
        addAllItems(planetOwnersList, houseList);
        planetOwnersList.addActionListener(this);
        planetOwnersList.setActionCommand(planetOwnersListCommand);
        planetOwnersList.setSelectedIndex(0);

        minPlanetOwnerShip.setText(Integer.toString(selectedPlanet.getMinPlanetOwnerShip()));
        planetConquerPoints.setText(Integer.toString(selectedPlanet.getConquestPoints()));

        ownerNames.removeAllItems();
        populateHouseNames(ownerNames);

    }

    private void loadPlanetProductionData() {

        planetBays.setText(Integer.toString(selectedPlanet.getBaysProvided()));
        planetBays.setName("BaysProvided");
        planetBays.addActionListener(this);

        planetComps.setText(Integer.toString(selectedPlanet.getCompProduction()));
        planetComps.setName("CompProduction");
        planetComps.addActionListener(this);

        factoryMap.clear();
        ArrayList<String> factoryList = new ArrayList<String>();
        for (UnitFactory factory : selectedPlanet.getUnitFactories()) {
            if (removedFactory.contains(factory.getName())) {
                continue;
            }
            factoryList.add(factory.getSize() +
                                  " " +
                                  factory.getFullTypeString().trim() +
                                  " " +
                                  factory.getName() +
                                  " " +
                                  factory.getFounder() +
                                  " " +
                                  factory.getBuildTableFolder() +
                                  " " +
                                  factory.getAccessLevel());
            factoryMap.put(factory.getName(),
                  factory.getName() +
                        "#" +
                        factory.getSize() +
                        "#" +
                        factory.getFounder() +
                        "#" +
                        factory.getType() +
                        "#" +
                        factory.getBuildTableFolder() +
                        "#" +
                        factory.getAccessLevel());
        }

        planetFactories.removeAllItems();
        addAllItems(planetFactories, factoryList);
    }

    private void loadPlanetTerrainData() {


        continentMap.clear();
        ArrayList<String> terrainList = new ArrayList<String>();
        Iterator<Continent> terrains = selectedPlanet.getEnvironments().iterator();

        planetTerrains.removeActionListener(this);
        planetTerrains.removeAllItems();
        while (terrains.hasNext()) {
            Continent terrain = terrains.next();
            String displayName = terrain.getDropBoxName();
            planetTerrains.addItem(displayName);
            continentMap.put(displayName, terrain);
        }


        allTerrains.removeAllItems();
        terrainList = new ArrayList<String>();
        for (Terrain terrain : client.getData().getAllTerrains()) {
            terrainList.add(terrain.getName());
        }

        addAllItems(allTerrains, terrainList);

        planetAdvancedTerrains.removeActionListener(this);
        planetAdvancedTerrains.removeAllItems();
        addAllItems(planetAdvancedTerrains, advTerrainList);
        planetAdvancedTerrains.addActionListener(this);
        planetAdvancedTerrains.setActionCommand(planetAdvancedTerrainsCombo);
        if (planetAdvancedTerrains.getItemCount() > 0) {
            planetAdvancedTerrains.setSelectedIndex(0);
        }

        allAdvancedTerrains.removeAllItems();
        advTerrainList = new ArrayList<String>();
        Collection<AdvancedTerrain> AdvTerrainCollection = client.getData().getAllAdvancedTerrains();
        Object[] at = AdvTerrainCollection.toArray();
        for (int x = 0; x < at.length; x++) {
            if ((AdvancedTerrain) at[x] != null) {
                AdvancedTerrain AdvTer = (AdvancedTerrain) at[x];
                advTerrainList.add(AdvTer.getName());
            }
        }
    }

    private int getTerrainId() {
        try {
            int indexToComboBox = planetTerrains.getSelectedIndex();
            String terrainToLookup = terrainList.get(indexToComboBox);

            return client.getData().getTerrainByName(terrainToLookup).getId();
        } catch (Exception ex) {
            return -1;
        }
    }

    private void addAllItems(JComboBox combo, ArrayList<String> list) {

        // combo.addItem("None");
        for (String name : list) {
            combo.addItem(name);
        }
    }

    private void populateHouseNames(JComboBox combo) {

        ArrayList<String> factionNames = new ArrayList<String>();// tree to alpha
        // sort
        for (House house : client.getData().getAllHouses()) {
            factionNames.add(house.getName());
        }

        addAllItems(combo, factionNames);
    }

    private void loadAllPanels() {

        selectedPlanet = client.getData().getPlanetByName(planetName);

        loadPlanetNames();
        loadPlanetInfo();
        loadPlanetProduction();
        loadPlanetTerrain();

        advanceTerrainId = getTerrainId();

        masterPanel.repaint();
    }

    private void loadPlanetInfo() {
        planetInfo = createSection("section.system");
        planetXPosition.setText(Double.toString(selectedPlanet.getPosition().getX()));
        planetXPosition.setToolTipText(MESSAGES.getString("planetsXCoord.toolTip"));

        planetYPosition.setText(Double.toString(selectedPlanet.getPosition().getY()));
        planetYPosition.setToolTipText(MESSAGES.getString("planetsYCoord.toolTip"));
        addLine(planetInfo, "coords", planetXPosition, planetYPosition);

        isHomeWorldCB.setText(MESSAGES.getString("homeWorld"));
        isHomeWorldCB.setSelected(selectedPlanet.isHomeWorld());

        isConquerable.setText(MESSAGES.getString("conquerable"));
        isConquerable.setSelected(selectedPlanet.isConquerable());
        isConquerable.setToolTipText(MESSAGES.getString("ifCheckedThenConquerPointsCan.toolTip"));

        minPlanetOwnerShip.setText(Integer.toString(selectedPlanet.getMinPlanetOwnerShip()));

        planetConquerPoints.setText(Integer.toString(selectedPlanet.getConquestPoints()));

        houseNames = new JComboBox();
        populateHouseNames(houseNames);

        houseNames.setSelectedItem(selectedPlanet.getOriginalOwner());

        TreeSet<String> houseList = new TreeSet<String>();
        for (House house : selectedPlanet.getInfluence().getHouses()) {
            houseList.add(house.getName());
            ownersMap.put(house.getName(), selectedPlanet.getInfluence().getInfluence(house.getId()));
        }

        planetOwnersList = new JComboBox(houseList.toArray());
        planetOwnersList.addActionListener(this);
        planetOwnersList.setActionCommand(planetOwnersListCommand);
        planetOwnersList.setSelectedIndex(0);

        currentFactionOwnerShip.addKeyListener(this);

        ownerNames = new JComboBox();
        populateHouseNames(ownerNames);

        addOwnerButton.addActionListener(this);
        addOwnerButton.setActionCommand(addOwnerCommand);
        removeOwnerButton.addActionListener(this);
        removeOwnerButton.setActionCommand(removeOwnerCommand);
        resetOwnersButton.addActionListener(this);
        resetOwnersButton.setActionCommand(resetOwnersCommand);

        addLine(planetInfo, null, isHomeWorldCB, isConquerable);
        addLine(planetInfo, "minownership", minPlanetOwnerShip);
        addLine(planetInfo, "conquerPoints", planetConquerPoints);
        addLine(planetInfo, "originalOwner", houseNames);
        addLine(planetInfo, "owners", planetOwnersList, currentFactionOwnerShip);
        addLine(planetInfo, "newOwner", ownerNames, newFacitonOwnerShip);
        addLine(planetInfo, null, addOwnerButton, removeOwnerButton, resetOwnersButton);
        planetInfo.repaint();
    }

    private void loadPlanetProduction() {
        planetProduction = createSection("section.production");
        planetBays.setText(Integer.toString(selectedPlanet.getBaysProvided()));
        planetBays.setName("BaysProvided");
        planetBays.addActionListener(this);

        planetComps.setText(Integer.toString(selectedPlanet.getCompProduction()));
        planetComps.setName("CompProduction");
        planetComps.addActionListener(this);

        TreeSet<String> factoryList = new TreeSet<String>();
        for (UnitFactory factory : selectedPlanet.getUnitFactories()) {
            factoryList.add(factory.getSize() +
                                  " " +
                                  factory.getFullTypeString().trim() +
                                  " " +
                                  factory.getName() +
                                  " " +
                                  factory.getFounder() +
                                  " " +
                                  factory.getBuildTableFolder() +
                                  " " +
                                  factory.getAccessLevel());
            factoryMap.put(factory.getName(),
                  factory.getName() +
                        "#" +
                        factory.getSize() +
                        "#" +
                        factory.getFounder() +
                        "#" +
                        factory.getType() +
                        "#" +
                        factory.getBuildTableFolder() +
                        "#" +
                        factory.getAccessLevel());
        }

        planetFactories = new JComboBox(factoryList.toArray());
        planetFactories.setOpaque(false);

        newFactoryName.setToolTipText(MESSAGES.getString("nameOfYourNewFactory.toolTip"));
        factoryOwners = new JComboBox();
        populateHouseNames(factoryOwners);
        newFactoryBuildTable.setToolTipText(MESSAGES.getString("factoryCanUseASubFolder.toolTip"));
        newFactoryAccessLevel.setToolTipText(MESSAGES.getString("subfactionLevelNeededToAccessThis.toolTip"));

        addFactory.addActionListener(this);
        addFactory.setActionCommand(addFactoryCommand);

        removeFactory.addActionListener(this);
        removeFactory.setActionCommand(removeFactoryCommand);

        removeAllFactories.addActionListener(this);
        removeAllFactories.setActionCommand(removeAllFactoriesCommand);

        addLine(planetProduction, "warehouses", planetBays);
        addLine(planetProduction, "production", planetComps);
        addLine(planetProduction, "factories", planetFactories);
        addLine(planetProduction, null, removeFactory, removeAllFactories);
        addLine(planetProduction, "newFactory", factorySize, factoryType, factoryOwners);
        addLine(planetProduction, "factoryName", newFactoryName);
        addLine(planetProduction, "buildTable", newFactoryBuildTable);
        addLine(planetProduction, "accessLevel", newFactoryAccessLevel);
        addLine(planetProduction, null, addFactory);
        planetProduction.repaint();
    }

    private void loadPlanetTerrain() {
        planetTerrain = createSection("section.terrain");
        Iterator<Continent> terrains = selectedPlanet.getEnvironments().iterator();
        planetTerrains = new JComboBox();
        while (terrains.hasNext()) {
            Continent terrain = terrains.next();
            String displayName = terrain.getDropBoxName();
            planetTerrains.addItem(displayName);
            continentMap.put(displayName, terrain);
        }

        allTerrains = new JComboBox();
        allAdvancedTerrains = new JComboBox();

        ArrayList<String> allTerrainList = new ArrayList<String>();
        allTerrainList = new ArrayList<String>();
        for (Terrain terrain : client.getData().getAllTerrains()) {
            if (allTerrainList.contains(terrain.getName())) {
                continue;
            }
            allTerrainList.add(terrain.getName());
        }

        addAllItems(allTerrains, allTerrainList);

        ArrayList<String> allAdvTerrainList = new ArrayList<String>();
        Collection<AdvancedTerrain> AdvTerrainCollection = client.getData().getAllAdvancedTerrains();
        Object[] at = AdvTerrainCollection.toArray();
        for (int x = 0; x < at.length; x++) {
            if ((AdvancedTerrain) at[x] != null) {
                AdvancedTerrain AdvTer = (AdvancedTerrain) at[x];
                allAdvTerrainList.add(AdvTer.getName());
            }
        }

        addAllItems(allAdvancedTerrains, allAdvTerrainList);

        newTerrainPercent.setToolTipText(MESSAGES.getString("enterTheChanceForThisNew.toolTip"));

        addTerrain.addActionListener(this);
        addTerrain.setActionCommand(addTerrainCommand);

        addStaticMap.addActionListener(this);
        addStaticMap.setActionCommand(addStaticMapCommand);
        addStaticMap.setToolTipText(MESSAGES.getString("addStaticMap.toolTipText"));

        removeTerrain.addActionListener(this);
        removeTerrain.setActionCommand(RemoveTerrainCommand);

        removeAllTerrains.addActionListener(this);
        removeAllTerrains.setActionCommand(removeAllTerrainsCommand);

        addLine(planetTerrain, "terrains", planetTerrains);
        addLine(planetTerrain, null, removeTerrain, removeAllTerrains);
        addLine(planetTerrain, "newTerrain", allTerrains);
        addLine(planetTerrain, "newClimate", allAdvancedTerrains);
        addLine(planetTerrain, "newTerrainChance", newTerrainPercent);
        addLine(planetTerrain, null, addTerrain, addStaticMap);
        planetTerrain.repaint();
    }

    private void loadPlanetNames() {

        planets = new JPanel();
        Collection<Planet> planets = client.getData().getAllPlanets();
        // setup the a list of names to feed into a list
        TreeSet<String> pNames = new TreeSet<String>();// tree to alpha sort
        for (Planet planet : planets) {
            pNames.add(planet.getName() + " [ID: " + planet.getId() + "]");
        }
        String selectedItem = planetName + " [ID: " + CampaignData.cd.getPlanetByName(planetName).getId() + "]";
        planetNames = new JComboBox(pNames.toArray());
        //planetNames.setSelectedItem(planetName);
        planetNames.setSelectedItem(selectedItem);
        planetNames.addActionListener(this);
        planetNames.setActionCommand(refreshCommand);

        JLabel label = new JLabel(MESSAGES.getString("planet"));
        label.setForeground(WindowParts.getMutedColor());
        this.planets.setLayout(new BorderLayout(GAP, 0));
        this.planets.setBorder(BorderFactory.createEmptyBorder(0, 0, GAP, 0));
        this.planets.add(label, BorderLayout.WEST);
        this.planets.add(planetNames, BorderLayout.CENTER);
    }

    /**
     * @param titleKey the key of the title in the texts
     *
     * @return a framed part of the window with a title; see {@link #addLine(JPanel, String, JComponent...)}
     */
    private static JPanel createSection(String titleKey) {
        JPanel section = new JPanel(new GridBagLayout());
        section.setBorder(WindowParts.createFrame(GAP));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridwidth = GridBagConstraints.REMAINDER;
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.insets = new Insets(0, 0, GAP, 0);
        section.add(WindowParts.createHeading(MESSAGES.getString(titleKey)), constraints);
        return section;
    }

    /**
     * Adds a line to a part of the window.
     *
     * @param section  the part
     * @param labelKey the key of the label in the texts; {@code null} for no label
     * @param parts    the fields and buttons behind the label
     */
    private static void addLine(JPanel section, @Nullable String labelKey, JComponent... parts) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.insets = new Insets(0, 0, GAP / 2, GAP);
        JLabel label = new JLabel((labelKey == null) ? "" : MESSAGES.getString(labelKey));
        label.setForeground(WindowParts.getMutedColor());
        section.add(label, constraints);
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEADING, GAP / 2, 0));
        for (JComponent part : parts) {
            line.add(part);
        }
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.insets = new Insets(0, 0, GAP / 2, 0);
        section.add(line, constraints);
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent arg0) {
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (e.getComponent() == null) {
            return;
        }

        if (e.getComponent().equals(currentFactionOwnerShip)) {
            try {
                int percent = Integer.parseInt(currentFactionOwnerShip.getText().trim().replaceAll("%", ""));
                ownersMap.put(planetOwnersList.getSelectedItem().toString(), percent);
            } catch (Exception ex) {
                LOGGER.error(ex, "");
            }
        }
    }

    public int getAdvanceTerrainId() {
        return advanceTerrainId;
    }

    public void setAdvanceTerrainId(int advanceTerrainId) {
        this.advanceTerrainId = advanceTerrainId;
    }

    public ArrayList<String> getRemovedAdvTerrain() {
        return removedAdvTerrain;
    }

    public void setRemovedAdvTerrain(ArrayList<String> removedAdvTerrain) {
        this.removedAdvTerrain = removedAdvTerrain;
    }

    public HashMap<String, Integer> getTerrainMap() {
        return terrainMap;
    }

    public void setTerrainMap(HashMap<String, Integer> terrainMap) {
        this.terrainMap = terrainMap;
    }

    public HashMap<String, Integer> getAdvTerrainMap() {
        return advTerrainMap;
    }

    public void setAdvTerrainMap(HashMap<String, Integer> advTerrainMap) {
        this.advTerrainMap = advTerrainMap;
    }

    public JComboBox getAtmosphere() {
        return atmosphere;
    }

    public void setAtmosphere(JComboBox atmosphere) {
        this.atmosphere = atmosphere;
    }
}// end PlanetEditorDialog.java
