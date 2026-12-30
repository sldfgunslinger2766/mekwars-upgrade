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
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.admin;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Serial;
import java.util.ResourceBundle;
import java.util.TreeSet;
import java.util.stream.IntStream;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;

import megamek.client.ui.dialogs.UnitLoadingDialog;
import megamek.common.TechConstants;
import megamek.logging.MMLogger;
import mekwars.admin.dialog.BannedAmmoDialog;
import mekwars.admin.dialog.BannedTargetingDialog;
import mekwars.admin.dialog.CommandNameDialog;
import mekwars.admin.dialog.ComponentDisplayDialog;
import mekwars.admin.dialog.FactionConfigurationDialog;
import mekwars.admin.dialog.FactionToFactionRewardPointMultiplierDialog;
import mekwars.admin.dialog.PlanetEditorDialog;
import mekwars.admin.dialog.ServerConfigurationDialog;
import mekwars.admin.dialog.SubFactionConfigurationDialog;
import mekwars.admin.dialog.playerFlags.DefaultPlayerFlagListDialog;
import mekwars.common.CampaignData;
import mekwars.common.Planet;
import mekwars.common.Terrain;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.dialogs.HouseNameDialog;
import mekwars.common.gui.dialogs.PlanetNameDialog;
import mekwars.common.gui.dialogs.TraitDialog;

/**
 * The menu "Server Configs" of the client's main window, with the commands and settings for administrators. It offers
 * only commands that the user level of the player allows.
 */
public class AdminMenu extends JMenu {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.admin.AdminMenu");
    private static final MMLogger LOGGER = MMLogger.create(AdminMenu.class);
    @Serial
    private static final long serialVersionUID = -4734543796361026030L;
    /**
     *
     */
    // admin menu components
    JMenu jMenuAdminSubSave = new JMenu();// sub menus
    JMenu jMenuAdminSubSet = new JMenu();
    JMenu jMenuAdminSubCreate = new JMenu();
    JMenu jMenuAdminSubDestroy = new JMenu();
    JMenu jMenuAdminBlackMarketSettings = new JMenu(MESSAGES.getString("blackMarketSettings"));
    JMenu jMenuAdminOperations = new JMenu(MESSAGES.getString("operations"));
    JMenu jMenuAdminBuildTables = new JMenu(MESSAGES.getString("buildTables"));
    JMenu jMenuAdminMuls = new JMenu(MESSAGES.getString("muls"));

    JMenuItem jMenuAdminServerConfig = new JMenuItem();
    JMenuItem jMenuAdminFactionConfig = new JMenuItem();
    JMenuItem jMenuAdminTerminateAll = new JMenuItem();
    JMenuItem jMenuAdminCreatePlanet = new JMenuItem();
    JMenuItem jMenuAdminDestroyPlanet = new JMenuItem();
    JMenuItem jMenuAdminCreateFactory = new JMenuItem();
    JMenuItem jMenuAdminDestroyFactory = new JMenuItem();
    JMenuItem jMenuAdminCreateTerrain = new JMenuItem();
    JMenuItem jMenuAdminDestroyTerrain = new JMenuItem();
    JMenuItem jMenuAdminChangePlanetOwner = new JMenuItem();
    JMenuItem jMenuAdminHouseAmmoBan = new JMenuItem();
    JMenuItem jMenuAdminSetHouseFluFile = new JMenuItem();
    JMenuItem jMenuAdminSetHouseTechLevel = new JMenuItem();
    JMenuItem jMenuAdminSetFactionTraits = new JMenuItem();
    JMenuItem jMenuAdminSetSubFactionConfigs = new JMenuItem();
    JMenuItem jMenuAdminSetFactionToFactionRewardPointMultiplier = new JMenuItem();
    JMenuItem jMenuAdminSetFactionTechPoints = new JMenuItem();
    JMenuItem jMenuAdminSaveTheUniverse = new JMenuItem();
    JMenuItem jMenuAdminSaveBlackMaketSettings = new JMenuItem();
    JMenuItem jMenuAdminSavePlanetsToXML = new JMenuItem();
    JMenuItem jMenuAdminSaveServerConfigs = new JMenuItem();
    JMenuItem jMenuAdminSaveCommandLevels = new JMenuItem();
    JMenuItem jMenuAdminGrantComponents = new JMenuItem();
    JMenuItem jMenuAdminExchangePlanetOwnership = new JMenuItem();
    JMenuItem jMenuAdminLockFactory = new JMenuItem();
    JMenuItem jMenuAdminSetPlanetMapSize = new JMenuItem();
    JMenuItem jMenuAdminSetPlanetBoardSize = new JMenuItem();
    JMenuItem jMenuAdminSetPlanetTemperature = new JMenuItem();
    JMenuItem jMenuAdminSetPlanetGravity = new JMenuItem();
    JMenuItem jMenuAdminSetPlanetVacuum = new JMenuItem();
    JMenuItem jMenuAdminSetPlanetHomeWorld = new JMenuItem();
    JMenuItem jMenuAdminSetPlanetOriginalOwner = new JMenuItem();
    JMenuItem jMenuAdminSetServerAmmoBan = new JMenuItem();
    JMenuItem jMenuAdminSetServerTargetBan = new JMenuItem();
    JMenuItem jMenuAdminSetCommandLevel = new JMenuItem();
    JMenuItem jMenuAdminSetMegaMekGameOptions = new JMenuItem();
    JMenuItem jMenuAdminSetAmmoCost = new JMenuItem();
    JMenuItem jMenuAdminRemoveOMG = new JMenuItem();
    JMenuItem jMenuAdminOmniVariantMod = new JMenuItem();
    JMenuItem jMenuAdminCommandLists = new JMenuItem();
    JMenuItem jMenuAdminComponentMiscList = new JMenuItem();
    JMenuItem jMenuAdminComponentWeaponList = new JMenuItem();
    JMenuItem jMenuAdminComponentAmmoList = new JMenuItem();
    JMenuItem jMenuAdminSetHouseBasePilotSkill = new JMenuItem();
    JMenuItem jMenuAdminUploadBuildTable = new JMenuItem();
    JMenuItem jMenuAdminSynchBuildTables = new JMenuItem();
    JMenuItem jMenuAdminPruneBuildTables = new JMenuItem();
    JMenuItem jMenuAdminUploadMul = new JMenuItem();
    JMenuItem jMenuAdminListMuls = new JMenuItem();
    JMenuItem jMenuAdminRetrieveMul = new JMenuItem();
    JMenuItem jMenuAdminRetrieveAllMuls = new JMenuItem();
    JMenuItem jMenuAdminCreateMulArmy = new JMenuItem();
    JMenuItem jMenuAdminReloadSupportUnits = new JMenuItem();
    JMenuItem jMenuAdminReloadSanitizerConfigs = new JMenuItem();
    JMenuItem jMenuAdminPlayerFlags = new JMenuItem();

    IClient client;

    // constructor
    public AdminMenu() {
        super("Server Configs");
    }

    public void createMenu(IClient client) {
        this.client = client;

        int userLevel = this.client.getUser(this.client.getUsername()).getUserLevel();
        /*
         * Code to create the actual menu, add action listeners, etc. This is
         * extracted from CMainFrame and could be improved dramatically ...
         */
        jMenuAdminSubSave.setText(MESSAGES.getString("save"));
        jMenuAdminSubSet.setText(MESSAGES.getString("set"));
        jMenuAdminSubCreate.setText(MESSAGES.getString("create"));
        jMenuAdminSubDestroy.setText(MESSAGES.getString("destroy"));

        jMenuAdminCreatePlanet.setText(MESSAGES.getString("createPlanet"));
        jMenuAdminCreatePlanet.addActionListener(this::jMenuAdminCreatePlanet_actionPerformed);

        jMenuAdminDestroyPlanet.setText(MESSAGES.getString("destroyPlanet"));
        jMenuAdminDestroyPlanet.addActionListener(this::jMenuAdminDestroyPlanet_actionPerformed);
        jMenuAdminCreateFactory.setText(MESSAGES.getString("createFactory"));
        jMenuAdminCreateFactory.addActionListener(this::jMenuAdminCreateFactory_actionPerformed);
        jMenuAdminDestroyFactory.setText(MESSAGES.getString("destroyFactory"));
        jMenuAdminDestroyFactory.addActionListener(this::jMenuAdminDestroyFactory_actionPerformed);

        jMenuAdminCreateTerrain.setText(MESSAGES.getString("createTerrain"));
        jMenuAdminCreateTerrain.addActionListener(this::jMenuAdminCreateTerrain_actionPerformed);

        jMenuAdminDestroyTerrain.setText(MESSAGES.getString("destroyTerrain"));
        jMenuAdminDestroyTerrain.addActionListener(this::jMenuAdminDestroyTerrain_actionPerformed);

        jMenuAdminHouseAmmoBan.setText(MESSAGES.getString("setBannedAmmo"));
        jMenuAdminHouseAmmoBan.addActionListener(this::jMenuAdminHouseAmmoBan_actionPerformed);

        jMenuAdminChangePlanetOwner.setText(MESSAGES.getString("changePlanetOwner"));
        jMenuAdminChangePlanetOwner.addActionListener(this::jMenuAdminChangePlanetOwner_actionPerformed);

        jMenuAdminServerConfig.setText(MESSAGES.getString("serverConfiguration"));
        jMenuAdminServerConfig.addActionListener(e -> {
            this.client.getServerConfigData();
            new ServerConfigurationDialog(this.client);
        });

        jMenuAdminFactionConfig.setText(MESSAGES.getString("factionConfiguration"));
        jMenuAdminFactionConfig.addActionListener(e -> {
            HouseNameDialog factionDialog = new HouseNameDialog(
                  AdminMenu.this.client,
                  "Faction",
                  false,
                  false);
            factionDialog.setVisible(true);
            String faction = factionDialog.getHouseName();
            factionDialog.dispose();
            if ((faction == null) || (faction.isEmpty())) {
                return;
            }

            try {
                AdminMenu.this.client.getServerConfigData();
                // Give the server configs a head start.
                Thread.sleep(1000);
                AdminMenu.this.client.sendChat(String.format("%sc GetFactionConfigs#-1#%s", IClient.CAMPAIGN_PREFIX, faction));
                AdminMenu.this.client.setWaiting(true);

                while (AdminMenu.this.client.isWaiting()) {
                    Thread.sleep(120);
                }
            } catch (Exception ex) {
                LOGGER.error(ex, "");
                AdminMenu.this.client.setWaiting(false);
            }

            new FactionConfigurationDialog(AdminMenu.this.client, faction);
        });

        jMenuAdminTerminateAll.setText(MESSAGES.getString("terminateAllGames"));
        jMenuAdminTerminateAll.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                jMenuAdminTerminateAll_actionPerformed(e);
            }
        });

        jMenuAdminSetFactionToFactionRewardPointMultiplier.setText(MESSAGES.getString("interFactionRewardPoints"));
        jMenuAdminSetFactionToFactionRewardPointMultiplier.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new FactionToFactionRewardPointMultiplierDialog(AdminMenu.this.client);
            }
        });

        jMenuAdminSetSubFactionConfigs.setText(MESSAGES.getString("subFactionConfigs"));
        jMenuAdminSetSubFactionConfigs.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                HouseNameDialog factionDialog = new HouseNameDialog(
                      AdminMenu.this.client,
                      "Faction",
                      false,
                      false);
                factionDialog.setVisible(true);
                String faction = factionDialog.getHouseName();
                factionDialog.dispose();
                if ((faction == null) || (faction.isEmpty())) {
                    return;
                }

                try {
                    AdminMenu.this.client.refreshData();
                } catch (Exception ex) {
                    LOGGER.error(ex, "");
                }
                mekwars.common.gui.dialogs.SubFactionNameDialog subFactionDialog = new mekwars.common.gui.dialogs.SubFactionNameDialog(
                      AdminMenu.this.client,
                      "SubFaction",
                      faction);
                subFactionDialog.setVisible(true);
                String subFactionName = subFactionDialog.getSubFactionName();
                subFactionDialog.dispose();
                if ((subFactionName == null) || (subFactionName.isEmpty())) {
                    return;
                }

                new SubFactionConfigurationDialog(AdminMenu.this.client, faction, subFactionName);
            }
        });

        jMenuAdminSetFactionTraits.setText(MESSAGES.getString("factionTraits"));
        jMenuAdminSetFactionTraits.addActionListener(e -> new TraitDialog(AdminMenu.this.client, false));

        jMenuAdminSetFactionTechPoints.setText(MESSAGES.getString("grantFactionTechPoints"));
        jMenuAdminSetFactionTechPoints.addActionListener(this::jMenuAdminSetFactionTechPoints_actionPerformed);

        jMenuAdminSetHouseFluFile.setText(MESSAGES.getString("setHouseFluFile"));
        jMenuAdminSetHouseFluFile.addActionListener(this::jMenuAdminSetHouseFluFile_actionPerformed);

        jMenuAdminSetHouseTechLevel.setText(MESSAGES.getString("setHouseTechLevel"));
        jMenuAdminSetHouseTechLevel.addActionListener(this::jMenuAdminSetHouseTechLevel_actionPerformed);

        jMenuAdminSaveTheUniverse.setText(MESSAGES.getString("saveTheUniverse"));
        jMenuAdminSaveTheUniverse.addActionListener(this::jMenuAdminSaveTheUniverse_actionPerformed);

        jMenuAdminSaveBlackMaketSettings.setText(MESSAGES.getString("saveBlackMarketSettings"));
        jMenuAdminSaveBlackMaketSettings.addActionListener(this::jMenuAdminSaveBlackMarketSettings_actionPerformed);

        jMenuAdminSavePlanetsToXML.setText(MESSAGES.getString("savePlanetsToXml"));
        jMenuAdminSavePlanetsToXML.addActionListener(this::jMenuAdminSavePlanetsToXML_actionPerformed);

        jMenuAdminRemoveOMG.setText(MESSAGES.getString("listAndRemoveOmgUnits"));
        jMenuAdminRemoveOMG.addActionListener(e -> AdminMenu.this.client.sendChat(String.format("%sc adminlistandremoveomg", IClient.CAMPAIGN_PREFIX)));

        jMenuAdminGrantComponents.setText(MESSAGES.getString("grantComponents"));
        jMenuAdminGrantComponents.addActionListener(this::jMenuAdminGrantComponents_actionPerformed);

        jMenuAdminExchangePlanetOwnership.setText(MESSAGES.getString("exchangePlanetOwnership"));
        jMenuAdminExchangePlanetOwnership.addActionListener(this::jMenuAdminExchangePlanetOwnership_actionPerformed);

        jMenuAdminLockFactory.setText(MESSAGES.getString("lockFactory"));
        jMenuAdminLockFactory.addActionListener(this::jMenuAdminLockFactory_actionPerformed);

        jMenuAdminSaveServerConfigs.setText(MESSAGES.getString("saveServerConfiguration"));
        jMenuAdminSaveServerConfigs.addActionListener(e -> {
            AdminMenu.this.client.sendChat(String.format("%sc AdminSaveServerConfigs", IClient.CAMPAIGN_PREFIX));
            AdminMenu.this.client.reloadData();
        });

        jMenuAdminSaveCommandLevels.setText(MESSAGES.getString("saveCommandLevels"));
        jMenuAdminSaveCommandLevels.addActionListener(e -> AdminMenu.this.client.sendChat(String.format("%sc AdminSaveCommandLevels", IClient.CAMPAIGN_PREFIX)));

        jMenuAdminSetPlanetMapSize.setText(MESSAGES.getString("setPlanetMapSize"));
        jMenuAdminSetPlanetMapSize.addActionListener(this::jMenuAdminSetPlanetMapSize_actionPerformed);

        jMenuAdminSetPlanetBoardSize.setText(MESSAGES.getString("setPlanetBoardSize"));
        jMenuAdminSetPlanetBoardSize.addActionListener(this::jMenuAdminSetPlanetBoardSize_actionPerformed);

        jMenuAdminSetPlanetTemperature.setText(MESSAGES.getString("setPlanetTemperature"));
        jMenuAdminSetPlanetTemperature.addActionListener(this::jMenuAdminSetPlanetTemperature_actionPerformed);

        jMenuAdminSetPlanetGravity.setText(MESSAGES.getString("setPlanetGravity"));
        jMenuAdminSetPlanetGravity.addActionListener(this::jMenuAdminSetPlanetGravity_actionPerformed);

        jMenuAdminSetPlanetVacuum.setText(MESSAGES.getString("setPlanetVacuum"));
        jMenuAdminSetPlanetVacuum.addActionListener(e -> {
            AdminMenu.this.client.sendChat(String.format("%sc AdminSetPlanetVacuum", IClient.CAMPAIGN_PREFIX));
            AdminMenu.this.client.reloadData();
        });

        jMenuAdminSetPlanetHomeWorld.setText(MESSAGES.getString("setPlanetHomeWorld"));
        jMenuAdminSetPlanetHomeWorld.addActionListener(this::jMenuAdminSetPlanetHomeWorld_actionPerformed);

        jMenuAdminSetPlanetOriginalOwner.setText(MESSAGES.getString("setPlanetOriginalOwner"));
        jMenuAdminSetPlanetOriginalOwner.addActionListener(this::jMenuAdminSetPlanetOriginalOwner_actionPerformed);

        jMenuAdminSetServerAmmoBan.setText(MESSAGES.getString("setServerAmmoBan"));
        jMenuAdminSetServerAmmoBan.addActionListener(this::jMenuAdminServerAmmoBan_actionPerformed);

        jMenuAdminSetServerTargetBan.setText(MESSAGES.getString("setServerTargetSystemBan"));
        jMenuAdminSetServerTargetBan.addActionListener(this::jMenuAdminServerTargetBan_actionPerformed);

        jMenuAdminReloadSupportUnits.setText(MESSAGES.getString("reloadSupportunitsTxt"));
        jMenuAdminReloadSupportUnits.addActionListener(this::jMenuAdminReloadSupportUnits_actionPerformed);

        jMenuAdminReloadSanitizerConfigs.setText(MESSAGES.getString("reloadHtmlSanitizer"));
        jMenuAdminReloadSanitizerConfigs.addActionListener(this::jMenuAdminReloadSanitizer_actionPerformed);

        jMenuAdminUploadBuildTable.setText(MESSAGES.getString("uploadABuildTable"));
        jMenuAdminUploadBuildTable.addActionListener(this::jMenuAdminUploadBuildTable_actionPerformed);

        jMenuAdminSynchBuildTables.setText(MESSAGES.getString("syncLocalBuildTables"));
        jMenuAdminSynchBuildTables.addActionListener(this::jMenuAdminRequestBuildTable_actionPerformed);

        jMenuAdminPruneBuildTables.setText(MESSAGES.getString("pruneServerBackups"));
        jMenuAdminPruneBuildTables.addActionListener(this::jMenuAdminPruneBuildTable_actionPerformed);

        jMenuAdminUploadMul.setText(MESSAGES.getString("uploadAMulFile"));
        jMenuAdminUploadMul.addActionListener(this::jMenuAdminUploadMul_actionPerformed);

        jMenuAdminListMuls.setText(MESSAGES.getString("listMuls"));
        jMenuAdminListMuls.addActionListener(this::jMenuAdminListMuls_actionPerformed);

        jMenuAdminRetrieveMul.setText(MESSAGES.getString("retrieveMulFile"));
        jMenuAdminRetrieveMul.addActionListener(this::jMenuAdminRetrieveMul_actionPerformed);

        jMenuAdminRetrieveAllMuls.setText(MESSAGES.getString("retrieveAllMuls"));
        jMenuAdminRetrieveAllMuls.addActionListener(this::jMenuAdminRetrieveAllMuls_actionPerformed);

        jMenuAdminCreateMulArmy.setText(MESSAGES.getString("createMulArmy"));
        jMenuAdminCreateMulArmy.addActionListener(this::jMenuAdminCreateMulArmy_actionPerformed);

        jMenuAdminSetAmmoCost.setText(MESSAGES.getString("setAmmoCost"));
        jMenuAdminSetAmmoCost.addActionListener(event -> {
            event.setSource(ComponentDisplayDialog.AMMO_COSTS_TYPE);
            jMenuAdminComponentList_actionPerformed(event);
        });

        jMenuAdminOmniVariantMod.setText(MESSAGES.getString("setOmniVariantMod"));
        jMenuAdminOmniVariantMod.addActionListener(this::jMenuAdminOmniVariantMod_actionPerformed);

        jMenuAdminSetCommandLevel.setText(MESSAGES.getString("setCommandLevel"));
        jMenuAdminSetCommandLevel.addActionListener(this::jMenuAdminSetCommandLevel_actionPerformed);

        jMenuAdminSetHouseBasePilotSkill.setText(MESSAGES.getString("setHouseBasePilotSkills"));
        jMenuAdminSetHouseBasePilotSkill.addActionListener(this::jMenuAdminSetHouseBasePilotSkills_actionPerformed);

        jMenuAdminCommandLists.setText(MESSAGES.getString("listCommands"));
        jMenuAdminCommandLists.setMnemonic('L');
        jMenuAdminCommandLists.addActionListener(this::jMenuAdminCommandLists_actionPerformed);

        jMenuAdminComponentWeaponList.setText(MESSAGES.getString("listWeaponComponents"));
        jMenuAdminComponentWeaponList.setMnemonic('W');
        jMenuAdminComponentWeaponList.addActionListener(event -> {
            event.setSource(ComponentDisplayDialog.WEAPON_TYPE);
            jMenuAdminComponentList_actionPerformed(event);
        });

        jMenuAdminComponentAmmoList.setText(MESSAGES.getString("listAmmoComponents"));
        jMenuAdminComponentAmmoList.setMnemonic('A');
        jMenuAdminComponentAmmoList.addActionListener(event -> {
            event.setSource(ComponentDisplayDialog.AMMO_TYPE);
            jMenuAdminComponentList_actionPerformed(event);
        });

        jMenuAdminComponentMiscList.setText(MESSAGES.getString("listMiscComponents"));
        jMenuAdminComponentMiscList.setMnemonic('M');
        jMenuAdminComponentMiscList.addActionListener(e -> {
            e.setSource(ComponentDisplayDialog.MISC_TYPE);
            jMenuAdminComponentList_actionPerformed(e);
        });

        jMenuAdminSetMegaMekGameOptions.setText(MESSAGES.getString("setMegamekGameOptions"));
        jMenuAdminSetMegaMekGameOptions.addActionListener(e -> AdminMenu.this.client.loadMegaMekClient());

        jMenuAdminPlayerFlags.setText(MESSAGES.getString("playerFlags"));
        jMenuAdminPlayerFlags.addActionListener(e -> new DefaultPlayerFlagListDialog(AdminMenu.this.client));

        // clear the entire menu, in case this is a reconstruction call
        removeAll();

        // then, set the menu up
        if (userLevel >= this.client.getData().getAccessLevel("AdminChangeServerConfig")) {
            this.add(jMenuAdminServerConfig);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminChangeFactionConfig")) {
            this.add(jMenuAdminFactionConfig);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminTerminateAll")) {
            this.add(jMenuAdminTerminateAll);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminReloadSupportUnits")) {
            this.add(jMenuAdminReloadSupportUnits);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminReloadHTMLSanitizerConfig")) {
            this.add(jMenuAdminReloadSanitizerConfigs);
        }

        if (getItemCount() > 0) {
            addSeparator();
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminCreatePlanet")) {
            jMenuAdminSubCreate.add(jMenuAdminCreatePlanet);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminCreateFactory")) {
            jMenuAdminSubCreate.add(jMenuAdminCreateFactory);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminCreateTerrain")) {
            jMenuAdminSubCreate.add(jMenuAdminCreateTerrain);
        }
        if (jMenuAdminSubCreate.getItemCount() > 0) {
            this.add(jMenuAdminSubCreate);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminDestroyPlanet")) {
            jMenuAdminSubDestroy.add(jMenuAdminDestroyPlanet);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminDestroyFactory")) {
            jMenuAdminSubDestroy.add(jMenuAdminDestroyFactory);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminDestroyTerrain")) {
            jMenuAdminSubDestroy.add(jMenuAdminDestroyTerrain);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminListAndRemoveOMG")) {
            jMenuAdminSubDestroy.add(jMenuAdminRemoveOMG);
        }
        if (jMenuAdminSubDestroy.getItemCount() > 0) {
            this.add(jMenuAdminSubDestroy);
        }

        JMenu jMenuAdminSubSetHouse = new JMenu();
        JMenu jMenuAdminSubSetPlanet = new JMenu();

        if (userLevel >= this.client.getData().getAccessLevel("AdminChangePlanetOwner")) {
            jMenuAdminSubSetHouse.add(jMenuAdminChangePlanetOwner);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetHouseFluFile")) {
            jMenuAdminSubSetHouse.add(jMenuAdminSetHouseFluFile);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSsetHouseTechLevel")) {
            jMenuAdminSubSetHouse.add(jMenuAdminSetHouseTechLevel);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminGrantComponents")) {
            jMenuAdminSubSetHouse.add(jMenuAdminGrantComponents);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminExchangePlanetOwnership")) {
            jMenuAdminSubSetHouse.add(jMenuAdminExchangePlanetOwnership);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetHouseAmmoBan")) {
            jMenuAdminSubSetHouse.add(jMenuAdminHouseAmmoBan);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AddTrait")) {
            jMenuAdminSubSetHouse.add(jMenuAdminSetFactionTraits);
        }
        if ((userLevel >= this.client.getData().getAccessLevel("CreateSubFaction")) &&
                  (userLevel >= this.client.getData().getAccessLevel("SetSubFactionConfig"))) {
            jMenuAdminSubSetHouse.add(jMenuAdminSetSubFactionConfigs);
        }
        if (userLevel >= this.client.getData().getAccessLevel("SetFactionToFactionRewardPointMultiplier")) {
            jMenuAdminSubSetHouse.add(jMenuAdminSetFactionToFactionRewardPointMultiplier);
        }

        jMenuAdminSubSetHouse.setText(MESSAGES.getString("factions"));
        if (jMenuAdminSubSetHouse.getItemCount() > 0) {
            jMenuAdminSubSet.add(jMenuAdminSubSetHouse);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminLockFactory")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminLockFactory);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetMapSize")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminSetPlanetMapSize);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetBoardSize")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminSetPlanetBoardSize);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetTemperature")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminSetPlanetTemperature);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetGravity")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminSetPlanetGravity);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetVacuum")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminSetPlanetVacuum);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetHomeWorld")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminSetPlanetHomeWorld);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetPlanetOriginalOwner")) {
            jMenuAdminSubSetPlanet.add(jMenuAdminSetPlanetOriginalOwner);
        }

        jMenuAdminSubSetPlanet.setText(MESSAGES.getString("planets"));
        if (jMenuAdminSubSetPlanet.getItemCount() > 0) {
            jMenuAdminSubSet.add(jMenuAdminSubSetPlanet);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminSetServerAmmoBan")) {
            jMenuAdminSubSet.add(jMenuAdminSetServerAmmoBan);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetServerTargetBan")) {
            jMenuAdminSubSet.add(jMenuAdminSetServerTargetBan);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetCommandLevel")) {
            jMenuAdminSubSet.add(jMenuAdminSetCommandLevel);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AddOmniVariantMod")) {
            jMenuAdminSubSet.add(jMenuAdminOmniVariantMod);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSetAmmoCost")) {
            jMenuAdminSubSet.add(jMenuAdminSetAmmoCost);
        }
        if (userLevel >= this.client.getData().getAccessLevel("SetHouseBasePilotSkills")) {
            jMenuAdminSubSet.add(jMenuAdminSetHouseBasePilotSkill);
        }
        if (userLevel >= 200) {
            jMenuAdminSubSet.addSeparator();
            jMenuAdminSubSet.add(jMenuAdminSetMegaMekGameOptions);
        }

        if (jMenuAdminSubSet.getItemCount() > 0) {
            this.add(jMenuAdminSubSet);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminUploadBuildTable")) {
            jMenuAdminBuildTables.add(jMenuAdminUploadBuildTable);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminRequestBuildTable")) {
            jMenuAdminBuildTables.add(jMenuAdminSynchBuildTables);
            jMenuAdminBuildTables.add(jMenuAdminPruneBuildTables);
        }

        if (jMenuAdminBuildTables.getItemCount() > 0) {
            this.add(jMenuAdminBuildTables);
        }

        if (userLevel >= this.client.getData().getAccessLevel("ListMuls")) {
            jMenuAdminMuls.add(jMenuAdminListMuls);
        }
        if (userLevel >= this.client.getData().getAccessLevel("RetrieveMul")) {
            jMenuAdminMuls.add(jMenuAdminRetrieveMul);
            jMenuAdminMuls.add(jMenuAdminRetrieveAllMuls);
        }
        if (userLevel >= this.client.getData().getAccessLevel("UploadMul")) {
            jMenuAdminMuls.add(jMenuAdminUploadMul);
        }
        if (userLevel >= this.client.getData().getAccessLevel("CreateArmyFromMul")) {
            jMenuAdminMuls.add(jMenuAdminCreateMulArmy);
        }

        if (jMenuAdminMuls.getItemCount() > 0) {
            this.add(jMenuAdminMuls);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminSave")) {
            jMenuAdminSubSave.add(jMenuAdminSaveTheUniverse);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSavePlanetsToXML")) {
            jMenuAdminSubSave.add(jMenuAdminSavePlanetsToXML);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSaveServerConfigs")) {
            jMenuAdminSubSave.add(jMenuAdminSaveServerConfigs);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSaveCommandLevels")) {
            jMenuAdminSubSave.add(jMenuAdminSaveCommandLevels);
        }
        if (userLevel >= this.client.getData().getAccessLevel("AdminSaveBlackMarketConfigs")) {
            jMenuAdminSubSave.add(jMenuAdminSaveBlackMaketSettings);
        }
        if (jMenuAdminSubSave.getItemCount() > 0) {
            this.add(jMenuAdminSubSave);
            addSeparator();
        }

        if (userLevel >= 101) {
            this.add(jMenuAdminCommandLists);
        }

        if (userLevel >= this.client.getData().getAccessLevel("AdminSetBlackMarketSetting")) {
            jMenuAdminBlackMarketSettings.add(jMenuAdminComponentWeaponList);
            jMenuAdminBlackMarketSettings.add(jMenuAdminComponentAmmoList);
            jMenuAdminBlackMarketSettings.add(jMenuAdminComponentMiscList);
            this.add(jMenuAdminBlackMarketSettings);
        }

        if (userLevel >= 101) {
            this.add(jMenuAdminPlayerFlags);
        }
    }// end CreateMenu();

    /*
     * Various admin methods. These really don't need to be stand alone, and
     * could (should?) be worked back into a unified ActionPerformed command, or
     * back into the overloaded actionPerformed commands is createMenu();
     *
     * For now, these methods remain as they were in CMainFrame.
     *
     * @urgru, 6.26.05
     */

    public void jMenuAdminCreatePlanet_actionPerformed(ActionEvent e) {
        String planetName = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("planetName"));
        if ((planetName == null) || (planetName.isEmpty())) {
            return;
        }

        String xCord = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("planetXCoord"));
        if ((xCord == null) || (xCord.isEmpty())) {
            return;
        }

        String yCord = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("planetYCoord"));
        if ((yCord == null) || (yCord.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc admincreateplanet#%s#%s#%s#", IClient.CAMPAIGN_PREFIX, planetName, xCord, yCord));
        client.reloadData();
        int id = CampaignData.cd.getPlanetByName(planetName).getId();
        new PlanetEditorDialog(client, planetName, id);

    }

    public void jMenuAdminDestroyPlanet_actionPerformed(ActionEvent e) {

        PlanetNameDialog planetDialog = new PlanetNameDialog(client, "Select a Planet", null);
        planetDialog.setVisible(true);
        String planetName = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetName == null) || (planetName.isEmpty())) {
            return;
        }
        client.sendChat(String.format("%sc admindestroyplanet#%s", IClient.CAMPAIGN_PREFIX, planetName));
        client.reloadData();
    }

    public void jMenuAdminCreateFactory_actionPerformed(ActionEvent e) {
        Object[] factoryTypes = { "All", "Mek", "Vehicles", "Mek & Vehicles", "Infantry", "Mek & Infantry",
                                  "Vehicles & Infantry", "Mek & Infantry & Vehicles", "ProtoMeks", "Mek & ProtoMeks",
                                  "Vehicles & ProtoMek", "Mek & Vehicles & ProtoMek", "Infantry & ProtoMek",
                                  "Mek & Infantry & ProtoMek", "Vehicles & Infantry & ProtoMek",
                                  "Mek & Vehicles & Infantry & ProtoMek", "BattleArmor", "Mek & BattleArmor",
                                  "Vehicles & BattleArmor", "Mek & Vehicles & BattleArmor", "Infantry & BattleArmor",
                                  "Mek & Infantry & BattleArmor", "Vehicles & Infantry & BattleArmor",
                                  "Mek & Vehicles & Infantry & BattleArmor", "ProtoMeks & BattleArmor",
                                  "Mek & ProtoMeks & BattleArmor", "Vehicles & ProtoMek & BattleArmor",
                                  "Mek & Vehicles & ProtoMek & BattleArmor", "Infantry & ProtoMek & BattleArmor",
                                  "Mek & Infantry & ProtoMek & BattleArmor",
                                  "Vehicles & Infantry & ProtoMek & BattleArmor",
                                  "Mek & Vehicles & Infantry & ProtoMek & BattleArmor", "VTOL", "Aero" };

        Object[] factorySize = { "Light", "Medium", "Heavy", "Assault" };
        int i;

        PlanetNameDialog planetDialog = new PlanetNameDialog(client, "Select a Planet", null);
        planetDialog.setVisible(true);
        String planetName = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetName == null) || (planetName.isEmpty())) {
            return;
        }

        String factoryName = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("factoryName"));

        if ((factoryName == null) || (factoryName.isEmpty())) {
            return;
        }

        HouseNameDialog factionDialog = new HouseNameDialog(client, "Faction", false, false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        String factoryType = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectFactoryProduction"),
              MESSAGES.getString("factoryProduction"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              factoryTypes,
              factoryTypes[0]);

        if ((factoryType == null) || (factoryType.isEmpty())) {
            return;
        }

        for (i = 0; i < factoryTypes.length; i++) {
            if (factoryType.equals(factoryTypes[i])) {
                break;
            }
        }

        int factoryTypeId = i;

        String factorySizestr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectAFactorySize"),
              MESSAGES.getString("factorysize"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              factorySize,
              factorySize[0]);

        if ((factorySizestr == null) || (factorySizestr.isEmpty())) {
            return;
        }

        String factoryBuildTable = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("factoryBuildTable"));

        if (factoryBuildTable == null) {
            return;
        }

        String factoryAccessLevel = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("factoryAccessLevel"), 0);

        if ((factoryAccessLevel == null) || (factoryAccessLevel.isEmpty())) {
            return;
        }

        String sendCommand = String.format("%s#%s#%s#%s#%s#%s#%s", planetName.trim(), factoryName.trim(), factorySizestr.trim(), factionName.trim(), factoryTypeId, factoryBuildTable, factoryAccessLevel);

        client.sendChat(String.format("%sc admincreatefactory#%s", IClient.CAMPAIGN_PREFIX, sendCommand));
        client.reloadData();

    }

    public void jMenuAdminDestroyFactory_actionPerformed(ActionEvent e) {
        TreeSet<String> names = new TreeSet<>();

        PlanetNameDialog planetDialog = new PlanetNameDialog(client, "Select a Planet", null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        Planet planet = client.getData().getPlanetByName(planetNamestr);

        names.clear();

        for (UnitFactory UF : planet.getUnitFactories()) {
            names.add(UF.getName());
        }

        JComboBox<String> combo = new JComboBox<>(names.toArray(new String[names.size()]));
        combo.setEditable(true);
        JOptionPane jop = new JOptionPane(combo, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);

        JDialog dlg = jop.createDialog(client.getMainFrame(), "Select factory to destroy.");
        combo.grabFocus();
        combo.getEditor().selectAll();

        dlg.setVisible(true);

        String factoryName = (String) combo.getSelectedItem();

        if ((factoryName == null) || (factoryName.isEmpty())) {
            return;
        }

        int value = (Integer) jop.getValue();

        if (value == JOptionPane.CANCEL_OPTION) {
            return;
        }

        client.sendChat(String.format("%sc admindestroyfactory#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, factoryName));
        client.reloadData();

    }

    public void jMenuAdminCreateTerrain_actionPerformed(ActionEvent e) {
        TreeSet<String> names = new TreeSet<>();
        PlanetNameDialog planetDialog = new PlanetNameDialog(client, "Select a Planet", null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        for (Terrain pe : client.getData().getAllTerrains()) {
            names.add(pe.getName());
        }

        JComboBox<String> combo = new JComboBox<>(names.toArray(new String[names.size()]));
        combo.setEditable(false);
        JOptionPane jop = new JOptionPane(combo, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);

        JDialog dlg = jop.createDialog(client.getMainFrame(), "Select a Terrain Type.");
        combo.grabFocus();
        combo.getEditor().selectAll();

        dlg.setVisible(true);
        String terrainType = (String) combo.getSelectedItem();

        int value = (Integer) jop.getValue();

        if (value == JOptionPane.CANCEL_OPTION) {
            return;
        }

        if ((terrainType == null) || (terrainType.isEmpty())) {
            return;
        }

        String terrainChance = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("terrainChance"), 100);

        if ((terrainChance == null) || (terrainChance.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc admincreateterrain#%s#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, terrainType, terrainChance));
        client.reloadData();

    }

    public void jMenuAdminDestroyTerrain_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(client, "Select a Planet", null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        String terrainType = JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectTheTerrainPositionStartWith"));

        if ((terrainType == null) || (terrainType.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc admindestroyterrain#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, terrainType));
        client.reloadData();

    }

    public void jMenuAdminHouseAmmoBan_actionPerformed(ActionEvent e) {
        HouseNameDialog factionDialog = new HouseNameDialog(client,
              "Select Faction",
              false,
              false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        new BannedAmmoDialog(client, client.getData().getHouseByName(factionName));
    }

    public void jMenuAdminChangePlanetOwner_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(client, "Select a Planet", null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        HouseNameDialog factionDialog = new HouseNameDialog(client, "New Owner", false, false);
        factionDialog.setVisible(true);
        String newOwner = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((newOwner == null) || (newOwner.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminchangeplanetowner#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, newOwner));
        client.reloadData();

    }

    public void jMenuAdminTerminateAll_actionPerformed(ActionEvent e) {
        int confirm = JOptionPane.showConfirmDialog(client.getMainFrame(),
              MESSAGES.getString("areYouSureYouWantTo"));
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        client.sendChat(String.format("%sc adminterminateall", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminSetFactionTechPoints_actionPerformed(ActionEvent e) {
        HouseNameDialog factionDialog = new HouseNameDialog(client, "Faction", false, false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        String points = JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("numberOfPointsNegativeToRemove"),
              "0");

        if ((points == null) || (points.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc GrantTechPoints#%s#%s", IClient.CAMPAIGN_PREFIX, factionName, points));

    }

    public void jMenuAdminSetHouseFluFile_actionPerformed(ActionEvent e) {

        HouseNameDialog factionDialog = new HouseNameDialog(client, "Faction", false, false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        String fluFilePrefix = JOptionPane.showInputDialog(client.getMainFrame(),
              String.format("%s File Prefix:", client.moneyOrFluMessage(false, true, -1)));

        if ((fluFilePrefix == null) || (fluFilePrefix.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsethouseflufile#%s#%s", IClient.CAMPAIGN_PREFIX, factionName, fluFilePrefix));
    }

    public void jMenuAdminSetHouseTechLevel_actionPerformed(ActionEvent e) {

        HouseNameDialog factionDialog = new HouseNameDialog(client,
              "Faction",
              false,
              false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        String[] techLevelNames = IntStream.range(0, TechConstants.SIZE)
                                        .mapToObj(TechConstants::getLevelName)
                                        .toArray(String[]::new);
        JComboBox<String> techCombo = new JComboBox<>(techLevelNames);
        techCombo.setEditable(false);

        JOptionPane jop = new JOptionPane(techCombo, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        JDialog dlg = jop.createDialog(client.getMainFrame(), "Select Tech Level");
        techCombo.grabFocus();
        techCombo.getEditor().selectAll();

        dlg.setVisible(true);

        if ((Integer) jop.getValue() == JOptionPane.CANCEL_OPTION) {
            return;
        }

        client.sendChat(String.format("%sc adminsethousetechlevel#%s#%s", IClient.CAMPAIGN_PREFIX, factionName, techCombo.getSelectedIndex()));
    }

    public void jMenuAdminSaveTheUniverse_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%sc adminsave", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminSaveBlackMarketSettings_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%sc adminsaveblackmarketconfigs", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminSavePlanetsToXML_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%sc adminsaveplanetstoxml", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminGrantComponents_actionPerformed(ActionEvent e) {
        Object[] Types = { "Mek", "Vehicles", "Infantry", "ProtoMek", "BattleArmor", "Aero" };

        Object[] Size = { "Light", "Medium", "Heavy", "Assault" };

        HouseNameDialog factionDialog = new HouseNameDialog(client,
              "Faction",
              false,
              false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        String Typestr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectComponentType"),
              MESSAGES.getString("componentType"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              Types,
              Types[0]);

        if ((Typestr == null) || (Typestr.isEmpty())) {
            return;
        }

        String Sizestr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectAComponentSize"),
              MESSAGES.getString("componentSize"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              Size,
              Size[0]);
        if ((Sizestr == null) || (Sizestr.isEmpty())) {
            return;
        }

        String components = JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("amountOfComponentsToAddNegative"));
        if ((components == null) || (components.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc admingrantcomponents#%s#%s#%s#%s", IClient.CAMPAIGN_PREFIX, factionName, Typestr, Sizestr, components));
    }

    public void jMenuAdminExchangePlanetOwnership_actionPerformed(ActionEvent e) {

        PlanetNameDialog planetDialog = new PlanetNameDialog(client, "Planet", null);
        planetDialog.setVisible(true);
        String planetName = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetName == null) || (planetName.isEmpty())) {
            return;
        }

        HouseNameDialog factionDialog = new HouseNameDialog(client,
              "Gaining Faction",
              false,
              false);
        factionDialog.setVisible(true);
        String winningHouseName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((winningHouseName == null) || (winningHouseName.isEmpty())) {
            return;
        }

        factionDialog = new HouseNameDialog(client, "Losing Faction", false, false);
        factionDialog.setVisible(true);
        String losingHouseName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((losingHouseName == null) || (losingHouseName.isEmpty())) {
            return;
        }

        String amount = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("amount"));
        if ((amount == null) || (amount.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminexchangeplanetownership#%s#%s#%s#%s", IClient.CAMPAIGN_PREFIX, planetName, winningHouseName, losingHouseName, amount));
    }

    public void jMenuAdminLockFactory_actionPerformed(ActionEvent e) {
        TreeSet<String> names = new TreeSet<>();

        PlanetNameDialog planetDialog = new PlanetNameDialog(
              client,
              "Select a Planet",
              null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        Planet planet = client.getData().getPlanetByName(planetNamestr);

        for (UnitFactory UF : planet.getUnitFactories()) {
            names.add(UF.getName());
        }

        JComboBox<String> combo = new JComboBox<>(names.toArray(new String[names.size()]));
        combo.setEditable(true);
        JOptionPane jop = new JOptionPane(combo, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);

        JDialog dlg = jop.createDialog(client.getMainFrame(), "Select factory to toggle the lock on.");
        combo.grabFocus();
        combo.getEditor().selectAll();

        dlg.setVisible(true);

        String factoryName = (String) combo.getSelectedItem();

        if ((factoryName == null) || (factoryName.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminlockfactory#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, factoryName));
        client.reloadData();

    }

    public void jMenuAdminSetPlanetMapSize_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(
              client,
              "Select a Planet",
              null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        String xSize = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("xSize"));

        if ((xSize == null) || (xSize.isEmpty())) {
            return;
        }

        String ySize = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("ySize"));

        if ((ySize == null) || (ySize.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsetplanetmapsize#%s#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, xSize, ySize));
        client.reloadData();
    }

    public void jMenuAdminSetPlanetBoardSize_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(
              client,
              "Select a Planet",
              null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        String xSize = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("xSize"));

        if ((xSize == null) || (xSize.isEmpty())) {
            return;
        }

        String ySize = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("ySize"));

        if ((ySize == null) || (ySize.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsetplanetboardsize#%s#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, xSize, ySize));
        client.reloadData();
    }

    public void jMenuAdminSetPlanetTemperature_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(
              client,
              "Select a Planet",
              null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        String lowTemp = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("lowTemp"));

        if ((lowTemp == null) || (lowTemp.isEmpty())) {
            return;
        }

        String hiTemp = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("hiTemp"));

        if ((hiTemp == null) || (hiTemp.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsetplanettemperature#%s#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, lowTemp, hiTemp));
        client.reloadData();
    }

    public void jMenuAdminSetPlanetGravity_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(
              client,
              "Select a Planet",
              null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        String grav = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("gravity"));

        if ((grav == null) || (grav.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsetplanetgravity#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, grav));
        client.reloadData();
    }

    public void jMenuAdminSetPlanetHomeWorld_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(
              client,
              "Select a Planet",
              null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        int result = JOptionPane.showConfirmDialog(null,
              MESSAGES.getString("setAsHomeworld"),
              MESSAGES.getString("setHomeworld"),
              JOptionPane.YES_NO_CANCEL_OPTION);

        if (result == JOptionPane.CANCEL_OPTION) {
            return;
        }

        boolean homeworld = false;
        if (result == JOptionPane.YES_OPTION) {
            homeworld = true;
        }

        client.sendChat(String.format("%sc adminsethomeworld#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, homeworld));
        client.reloadData();

    }

    public void jMenuAdminSetPlanetOriginalOwner_actionPerformed(ActionEvent ex) {

        PlanetNameDialog planetDialog = new PlanetNameDialog(
              client,
              "Select a Planet",
              null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        HouseNameDialog hnd = new HouseNameDialog(client,
              "Select Original Owner",
              false,
              false);
        hnd.setVisible(true);
        String owner = hnd.getHouseName();
        hnd.dispose();

        if ((owner == null) || (owner.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsetplanetoriginalowner#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, owner));
        client.reloadData();
    }

    public void jMenuAdminServerAmmoBan_actionPerformed(ActionEvent e) {
        new BannedAmmoDialog(client, null);
    }

    public void jMenuAdminServerTargetBan_actionPerformed(ActionEvent e) {
        new BannedTargetingDialog(client);
    }

    private void jMenuAdminReloadSupportUnits_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%sadminReloadSupportUnits", IClient.CAMPAIGN_PREFIX));
    }

    private void jMenuAdminReloadSanitizer_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%sadminReloadHTMLSanitizerConfigs", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminUploadBuildTable_actionPerformed(ActionEvent e) {
        JFileChooser chooser = new JFileChooser();

        chooser.setCurrentDirectory(new File("./data/buildtables"));

        int returnVal = chooser.showOpenDialog(chooser);
        if (returnVal == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            StringBuilder line = new StringBuilder();
            line.append(String.format("%sAdminUploadBuildTable ", IClient.CAMPAIGN_PREFIX));
            String path = file.getPath();
            if (path.contains("rare")) {
                path = String.format("rare/%s", file.getName());
            } else if (path.contains("standard")) {
                path = String.format("standard/%s", file.getName());
            } else if (path.contains("reward")) {
                path = String.format("reward/%s", file.getName());
            }
            line.append(path);
            try {
                FileInputStream in = new FileInputStream(file);
                BufferedReader br = new BufferedReader(new InputStreamReader(in));
                try {
                    while (br.ready()) {
                        String tableLine = br.readLine();
                        // comments start with the character that separates the lines in the message
                        if (!tableLine.startsWith("#")) {
                            line.append("#").append(tableLine);
                        }
                    }
                    br.close();
                    in.close();
                } catch (IOException ioex) {
                    LOGGER.error(String.format("IOException: %s", line.toString()));
                }
            } catch (FileNotFoundException fnfex) {
                LOGGER.error(String.format("FileNotFoundException: %s", line.toString()));
            }
            line.append("#");
            client.sendChat(line.toString());

        }
    }

    public void jMenuAdminRequestBuildTable_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%sAdminRequestBuildTable list", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminPruneBuildTable_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%sAdminRequestBuildTable prune", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminUploadMul_actionPerformed(ActionEvent e) {

        JFileChooser chooser = new JFileChooser();

        File mulFolder = new File("./data/armies");
        if (!mulFolder.exists()) {
            mulFolder.mkdir();
        }

        chooser.setCurrentDirectory(mulFolder);

        int returnVal = chooser.showOpenDialog(chooser);
        if (returnVal == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            StringBuilder line = new StringBuilder();
            line.append(String.format("%sUploadMul ", IClient.CAMPAIGN_PREFIX));
            line.append(file.getName());
            try {
                FileInputStream in = new FileInputStream(file);
                BufferedReader br = new BufferedReader(new InputStreamReader(in));
                try {
                    while (br.ready()) {
                        line.append("#").append(br.readLine());
                    }
                    br.close();
                    in.close();
                } catch (IOException ioex) {
                    LOGGER.error(String.format("IOException: %s", line.toString()));
                }
            } catch (FileNotFoundException fnfex) {
                LOGGER.error(String.format("FileNotFoundException: %s", line.toString()));
            }
            line.append("#");
            client.sendChat(line.toString());

        }
    }

    public void jMenuAdminListMuls_actionPerformed(ActionEvent e) {
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c listMuls");
    }

    public void jMenuAdminRetrieveMul_actionPerformed(ActionEvent e) {
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c listMuls#SMFD");
    }

    public void jMenuAdminRetrieveAllMuls_actionPerformed(ActionEvent e) {
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c RetrieveAllMuls");
    }

    public void jMenuAdminCreateMulArmy_actionPerformed(ActionEvent e) {
        client.sendChat(String.format("%slistmuls CAFM", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuAdminComponentList_actionPerformed(ActionEvent e) {
        // ComponentDisplayDialog componentDialog =
        int type = (Integer) e.getSource();
        new ComponentDisplayDialog(client, type);
        // componentDialog.setVisible(true);
    }

    public void jMenuAdminOmniVariantMod_actionPerformed(ActionEvent e) {
        UnitLoadingDialog unitLoadingDialog = new UnitLoadingDialog(client.getMainFrame());
        mekwars.common.gui.dialogs.NewUnitViewerDialog unitSelector = new mekwars.common.gui.dialogs.NewUnitViewerDialog(
              client.getMainFrame(),
              unitLoadingDialog,
              client,
              mekwars.common.gui.dialogs.NewUnitViewerDialog.OMNI_VARIANT_SELECTOR);
        unitSelector.setName("Unit Selector");
        new Thread(unitSelector).start();
    }

    public void jMenuAdminSetCommandLevel_actionPerformed(ActionEvent e) {

        CommandNameDialog commandDialog = new CommandNameDialog(client, "Select a Command");
        commandDialog.setVisible(true);
        String commandNamestr = commandDialog.getCommandName();
        commandDialog.dispose();

        if ((commandNamestr == null) || commandNamestr.equalsIgnoreCase("null")) {
            return;
        }

        String level = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("level"));

        if ((level == null) || (level.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsetCommandLevel#%s#%s", IClient.CAMPAIGN_PREFIX, commandNamestr, level));
    }

    public void jMenuAdminSetHouseBasePilotSkills_actionPerformed(ActionEvent e) {
        HouseNameDialog factionDialog = new HouseNameDialog(client,
              "Select Faction",
              false,
              false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        Object[] unitTypes = { "Mek", "Vehicles", "Infantry", "ProtoMeks", "BattleArmor", "Aero" };

        String unitTypestr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectUnitType"),
              MESSAGES.getString("unitType"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              unitTypes,
              unitTypes[0]);

        if ((unitTypestr == null) || (unitTypestr.isEmpty())) {
            return;
        }

        int unitTypeint = Unit.getTypeIDForName(unitTypestr);

        String gunnery = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("baseGunnery"));

        if ((gunnery == null) || (gunnery.isEmpty())) {
            return;
        }

        String piloting = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("basePiloting"));

        if ((piloting == null) || (piloting.isEmpty())) {
            return;
        }

        String sendCommand = String.format("%s#%s#%s#%s", factionName, unitTypeint, gunnery, piloting);

        client.sendChat(String.format("%sc sethousebasepilotskills#%s", IClient.CAMPAIGN_PREFIX, sendCommand));
    }

    public void jMenuAdminCommandLists_actionPerformed(ActionEvent e) {
        CommandNameDialog commandDialog = new CommandNameDialog(client, "Select a Command");
        commandDialog.setVisible(true);
        String commandNamestr = commandDialog.getCommandName();
        commandDialog.dispose();

        if (commandNamestr != null) {
            String input = IClient.CAMPAIGN_PREFIX + commandNamestr;
            client.getMainFrame().getMainPanel().getCommPanel().setInput(input);
            client.getMainFrame().getMainPanel().getCommPanel().focusInputField();
        }
    }

    public void jMenuAdminSetHousePriceMod_actionPerformed(ActionEvent e) {
        Object[] unitTypes = { "Mek", "Vehicles", "Infantry", "ProtoMek", "BattleArmor", "Aero" };
        Object[] unitClass = { "Light", "Medium", "Heavy", "Assault" };

        HouseNameDialog factionDialog = new HouseNameDialog(client,
              "Faction",
              false,
              false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        String unitTypestr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectUnitType"),
              MESSAGES.getString("unitType"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              unitTypes,
              unitTypes[0]);

        if ((unitTypestr == null) || (unitTypestr.isEmpty())) {
            return;
        }

        String unitClassstr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectUnitClass"),
              MESSAGES.getString("unitClass"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              unitClass,
              unitClass[0]);

        if ((unitClassstr == null) || (unitClassstr.isEmpty())) {
            return;
        }

        String priceMod = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("priceModifier"));

        if ((priceMod == null) || (priceMod.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsethousepricemod#%s#%s#%s#%s", IClient.CAMPAIGN_PREFIX, factionName, unitTypestr, unitClassstr, priceMod));
    }

    public void jMenuAdminSetHouseFluMod_actionPerformed(ActionEvent e) {
        Object[] unitTypes = { "Mek", "Vehicles", "Infantry", "ProtoMek", "BattleArmor", "Aero" };
        Object[] unitClass = { "Light", "Medium", "Heavy", "Assault" };

        HouseNameDialog factionDialog = new HouseNameDialog(client,
              "Faction",
              false,
              false);
        factionDialog.setVisible(true);
        String factionName = factionDialog.getHouseName();
        factionDialog.dispose();

        if ((factionName == null) || (factionName.isEmpty())) {
            return;
        }

        String unitTypestr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectUnitType"),
              MESSAGES.getString("unitType"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              unitTypes,
              unitTypes[0]);

        if ((unitTypestr == null) || (unitTypestr.isEmpty())) {
            return;
        }

        String unitClassstr = (String) JOptionPane.showInputDialog(client.getMainFrame(),
              MESSAGES.getString("selectUnitClass"),
              MESSAGES.getString("unitClass"),
              JOptionPane.INFORMATION_MESSAGE,
              null,
              unitClass,
              unitClass[0]);

        if ((unitClassstr == null) || (unitClassstr.isEmpty())) {
            return;
        }

        String fluMod = JOptionPane.showInputDialog(client.getMainFrame(), MESSAGES.getString("priceModifier"));

        if ((fluMod == null) || (fluMod.isEmpty())) {
            return;
        }

        client.sendChat(String.format("%sc adminsethouseflumod#%s#%s#%s#%s", IClient.CAMPAIGN_PREFIX, factionName, unitTypestr, unitClassstr, fluMod));
    }

}// end AdminMenu class
