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
import java.io.Serial;
import java.util.Objects;
import java.util.ResourceBundle;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;

import megamek.client.ui.dialogs.UnitLoadingDialog;
import mekwars.admin.dialog.CampaignMonthsDialog;
import mekwars.common.UnitFactory;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.CampaignParts;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.gui.dialogs.PlanetNameDialog;
import mekwars.common.gui.dialogs.PlayerNameDialog;

/**
 * The menu of the client's main window with the commands for moderators. It offers only commands that the user level of
 * the player allows.
 */
public class ModeratorMenu extends JMenu {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.admin.ModeratorMenu");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 1L;

    // moderator menu components
    JMenuItem jMenuModCheck = new JMenuItem();
    JMenuItem jMenuModGames = new JMenuItem();
    JMenuItem jMenuModGetModLog = new JMenuItem();
    JMenuItem jMenuModGrantEXP = new JMenuItem();
    JMenuItem jMenuModGrantInfluence = new JMenuItem();
    JMenuItem jMenuModGrantMoney = new JMenuItem();
    JMenuItem jMenuModGrantReward = new JMenuItem();
    JMenuItem jMenuModGrantSupportPoints = new JMenuItem();
    JMenuItem jMenuModGrantWarchestPoints = new JMenuItem();
    JMenuItem jMenuModListCommands = new JMenuItem();
    JMenuItem jMenuModListMultiPlayerGroups = new JMenuItem();
    JMenuItem jMenuModTerminate = new JMenuItem();
    JMenuItem jMenuModDeactivate = new JMenuItem();
    JMenuItem jMenuModLog = new JMenuItem();
    JMenuItem jMenuModNoPlay = new JMenuItem();
    JMenuItem jMenuModSetElo = new JMenuItem();
    JMenuItem jMenuModSetPricemod = new JMenuItem();
    JMenuItem jMenuModTerminateContract = new JMenuItem();
    JMenuItem jMenuModTouch = new JMenuItem();
    JMenuItem jMenuModUnlockLances = new JMenuItem();
    JMenuItem jMenuModCreateUnit = new JMenuItem();
    JMenuItem jMenuModRefreshFactory = new JMenuItem();
    JMenuItem jMenuModUpdateServerUnitsCache = new JMenuItem();

    IClient mwclient;

    // constructor
    public ModeratorMenu() {
        super(MESSAGES.getString("moderation"));
    }

    public void createMenu(IClient client) {

        mwclient = client;

        int userLevel = mwclient.getUser(mwclient.getUsername()).getUserLevel();
        /*
         * This is code extracted from CMainFrame. It could be dramatically
         * improved. There isn't much need for the separate methods for each
         * action, for example.
         */
        jMenuModCheck.setText(MESSAGES.getString("checkPlayer"));
        jMenuModCheck.addActionListener(this::jMenuModCheck_actionPerformed);

        jMenuModGames.setText(MESSAGES.getString("viewGames"));
        jMenuModGames.addActionListener(this::jMenuModGames_actionPerformed);

        jMenuModGetModLog.setText(MESSAGES.getString("getModLog"));
        jMenuModGetModLog.addActionListener(this::jMenuModGetModLog_actionPerformed);

        jMenuModGrantEXP.setText(MESSAGES.getString("grantExp"));
        jMenuModGrantEXP.addActionListener(e -> jMenuModGrantEXP_actionPerformed(e, null));

        jMenuModGrantInfluence.setText(String.format("Grant %s", client.moneyOrFluMessage(false, true, -1)));
        jMenuModGrantInfluence.addActionListener(e -> jMenuModGrantInfluence_actionPerformed(e, null));

        jMenuModGrantMoney.setText(String.format("Grant %s", client.moneyOrFluMessage(true, true, -1)));
        jMenuModGrantMoney.addActionListener(e -> jMenuModGrantMoney_actionPerformed(e, null));

        jMenuModGrantSupportPoints.setText(MESSAGES.getString("grantSupportPoints"));
        jMenuModGrantSupportPoints.addActionListener(event -> grantPoints("grantsupportpoints", "supportPointsAmount"));

        jMenuModGrantWarchestPoints.setText(MESSAGES.getString("grantWarchestPoints"));
        jMenuModGrantWarchestPoints.addActionListener(
              event -> grantPoints("grantwarchestpoints", "warchestPointsAmount"));

        jMenuModGrantReward.setText(MESSAGES.getString("grantReward"));
        jMenuModGrantReward.addActionListener(e -> jMenuModGrantReward_actionPerformed(e, null));

        jMenuModListCommands.setText(MESSAGES.getString("listCommands"));
        jMenuModListCommands.addActionListener(this::jMenuModListCommands_actionPerformed);

        jMenuModListMultiPlayerGroups.setText(MESSAGES.getString("listMultiPlayerGroups"));
        jMenuModListMultiPlayerGroups.addActionListener(this::jMenuModListMultiPlayerGroups_actionPerformed);

        jMenuModTerminate.setText(MESSAGES.getString("cancelGame"));
        jMenuModTerminate.addActionListener(this::jMenuModTerminate_actionPerformed);

        jMenuModDeactivate.setText(MESSAGES.getString("deactivatePlayer"));
        jMenuModDeactivate.addActionListener(this::jMenuModDeactivate_actionPerformed);

        jMenuModLog.setText(MESSAGES.getString("modLog"));
        jMenuModLog.addActionListener(this::jMenuModLog_actionPerformed);

        jMenuModNoPlay.setText(MESSAGES.getString("noPlay"));
        jMenuModNoPlay.addActionListener(this::jMenuModNoPlay_actionPerformed);

        jMenuModSetElo.setText(MESSAGES.getString("setElo"));
        jMenuModSetElo.addActionListener(this::jMenuModSetElo_actionPerformed);

        jMenuModSetPricemod.setText(MESSAGES.getString("setPriceMod"));
        jMenuModSetPricemod.addActionListener(this::jMenuModSetPriceMod_actionPerformed);

        jMenuModTerminateContract.setText(MESSAGES.getString("terminateContract"));
        jMenuModTerminateContract.addActionListener(this::jMenuModTerminateContract_actionPerformed);

        jMenuModTouch.setText(MESSAGES.getString("touchPlayer"));
        jMenuModTouch.addActionListener(this::jMenuModTouch_actionPerformed);

        jMenuModUnlockLances.setText(MESSAGES.getString("unlockArmies"));
        jMenuModUnlockLances.addActionListener(this::jMenuModUnlockLances_actionPerformed);

        jMenuModCreateUnit.setText(MESSAGES.getString("createUnit"));
        jMenuModCreateUnit.addActionListener(this::jMenuModCreateUnit_actionPerformed);

        jMenuModRefreshFactory.setText(MESSAGES.getString("refreshFactory"));
        jMenuModRefreshFactory.addActionListener(this::jMenuModRefreshFactory_actionPerformed);

        jMenuModUpdateServerUnitsCache.setText(MESSAGES.getString("updateServerUnitsCache"));
        jMenuModUpdateServerUnitsCache.addActionListener(event -> mwclient.sendChat(IClient.CAMPAIGN_PREFIX +
                                                                                      "c UpdateServerUnitsCache"));

        // clear the menu, in case this is a reconstruction
        removeAll();

        // then name, add components, etc.
        JMenu subMenu;

        if (userLevel >= mwclient.getData().getAccessLevel("Check")) {
            this.add(jMenuModCheck);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("ModGames")) {
            this.add(jMenuModGames);
        }
        if (CampaignMonthsDialog.isAvailable(mwclient)) {
            JMenuItem campaignMonths = new JMenuItem(MESSAGES.getString("campaignMonths"));
            campaignMonths.addActionListener(event -> new CampaignMonthsDialog(mwclient, null).setVisible(true));
            this.add(campaignMonths);
        }
        addSeparator();

        subMenu = new JMenu();
        subMenu.setText(MESSAGES.getString("grant"));
        if (userLevel >= mwclient.getData().getAccessLevel("GrantEXP")) {
            subMenu.add(jMenuModGrantEXP);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("GrantInfluence")) {
            subMenu.add(jMenuModGrantInfluence);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("GrantMoney")) {
            subMenu.add(jMenuModGrantMoney);
        }
        CampaignParts parts = new ChaosRules(mwclient::getServerConfigs).getParts();
        if (parts.usesSupportPoints() && (userLevel >= mwclient.getData().getAccessLevel("GrantSupportPoints"))) {
            subMenu.add(jMenuModGrantSupportPoints);
        }
        if (parts.usesWarchestPoints()
                  && (userLevel >= mwclient.getData().getAccessLevel("GrantWarchestPoints"))) {
            subMenu.add(jMenuModGrantWarchestPoints);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("GrantReward")) {
            subMenu.add(jMenuModGrantReward);
        }
        if (subMenu.getItemCount() > 0) {
            this.add(subMenu);
        }

        subMenu = new JMenu();
        subMenu.setText(MESSAGES.getString("list"));
        if (userLevel >= mwclient.getData().getAccessLevel("ListCommands")) {
            subMenu.add(jMenuModListCommands);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("ListMultiPlayerGroups")) {
            subMenu.add(jMenuModListMultiPlayerGroups);
        }
        if (subMenu.getItemCount() > 0) {
            this.add(subMenu);
        }

        subMenu = new JMenu();
        subMenu.setText(MESSAGES.getString("games"));
        if (userLevel >= mwclient.getData().getAccessLevel("UnlockLances")) {
            subMenu.add(jMenuModUnlockLances);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("ModTerminate")) {
            subMenu.add(jMenuModTerminate);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("ModDeactivate")) {
            subMenu.add(jMenuModDeactivate);
        }
        if (subMenu.getItemCount() > 0) {
            this.add(subMenu);
        }

        subMenu = new JMenu();
        subMenu.setText(MESSAGES.getString("logs"));
        if (userLevel >= mwclient.getData().getAccessLevel("GetModLog")) {
            subMenu.add(jMenuModGetModLog);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("ModLog")) {
            subMenu.add(jMenuModLog);
        }
        if (subMenu.getItemCount() > 0) {
            this.add(subMenu);
        }

        subMenu = new JMenu();
        subMenu.setText(MESSAGES.getString("set"));
        if (userLevel >= mwclient.getData().getAccessLevel("SetElo")) {
            subMenu.add(jMenuModSetElo);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("SetPriceMod")) {
            subMenu.add(jMenuModSetPricemod);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("ModNoPlay")) {
            subMenu.add(jMenuModNoPlay);
        }
        if (subMenu.getItemCount() > 0) {
            this.add(subMenu);
        }

        subMenu = new JMenu();
        subMenu.setText(MESSAGES.getString("misc"));
        if (userLevel >= mwclient.getData().getAccessLevel("TerminateContract")) {
            subMenu.add(jMenuModTerminateContract);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("Touch")) {
            subMenu.add(jMenuModTouch);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("CreateUnit")) {
            subMenu.add(jMenuModCreateUnit);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("ModRefreshFactory")) {
            subMenu.add(jMenuModRefreshFactory);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("UpdateServerUnitsCache")) {
            subMenu.add(jMenuModUpdateServerUnitsCache);
        }
        if (subMenu.getItemCount() > 0) {
            this.add(subMenu);
        }

    }// end CreateMenu()

    /*
     * Various mod methods. These really don't need to be stand alone, and could
     * (should?) be worked back into a unified ActionPerformed command, or back
     * into the overloaded actionPerformed commands is createMenu();
     *
     * For now, these methods remain as they were in CMainFrame.
     *
     * @urgru, 6.26.05
     */

    public void jMenuModCheck_actionPerformed(ActionEvent e) {

        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc check#%s", IClient.CAMPAIGN_PREFIX, name));
    }

    public void jMenuModGames_actionPerformed(ActionEvent e) {
        mwclient.sendChat(String.format("%sc modgames", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuModGetModLog_actionPerformed(ActionEvent e) {
        mwclient.sendChat(String.format("%sc getmodlog", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuModGrantEXP_actionPerformed(ActionEvent e, String player) {

        String name;
        if (player == null) {
            PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient,
                  "Choose a Player",
                  PlayerNameDialog.ANY_PLAYER);
            playerDialog.setVisible(true);
            name = playerDialog.getPlayerName();
            playerDialog.dispose();
        } else {
            name = player;
        }

        if ((name == null) || (name.isEmpty())) {
            return;
        }
        String exp = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("expAmountToRemove"));
        if ((exp == null) || (exp.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc grantexp#%s#%s", IClient.CAMPAIGN_PREFIX, name, exp));
    }

    public void jMenuModGrantInfluence_actionPerformed(ActionEvent e, String player) {
        String name;
        if (player == null) {
            PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient,
                  "Choose a Player",
                  PlayerNameDialog.ANY_PLAYER);
            playerDialog.setVisible(true);
            name = playerDialog.getPlayerName();
            playerDialog.dispose();
        } else {
            name = player;
        }

        if ((name == null) || (name.isEmpty())) {
            return;
        }
        String exp = JOptionPane.showInputDialog(mwclient.getMainFrame(),
              String.format("%s Amount,- to remove", mwclient.moneyOrFluMessage(false, true, -1)));
        if ((exp == null) || (exp.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc grantinfluence#%s#%s", IClient.CAMPAIGN_PREFIX, name, exp));
    }

    private void grantPoints(String command, String questionKey) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, MESSAGES.getString("choosePlayer"),
              PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();
        if ((name == null) || name.isEmpty()) {
            return;
        }
        String amount = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString(questionKey));
        if ((amount != null) && !amount.isBlank()) {
            mwclient.sendChat(String.format("%sc %s#%s#%s", IClient.CAMPAIGN_PREFIX, command, name, amount.trim()));
        }
    }

    public void jMenuModGrantMoney_actionPerformed(ActionEvent e, String player) {

        String name;
        if (player == null) {
            PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient,
                  "Choose a Player",
                  PlayerNameDialog.ANY_PLAYER);
            playerDialog.setVisible(true);
            name = playerDialog.getPlayerName();
            playerDialog.dispose();
        } else {
            name = player;
        }

        if ((name == null) || (name.isEmpty())) {
            return;
        }
        String exp = JOptionPane.showInputDialog(mwclient.getMainFrame(),
              String.format("%s Amount,- to remove", mwclient.moneyOrFluMessage(true, true, -1)));
        if ((exp == null) || (exp.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc grantmoney#%s#%s", IClient.CAMPAIGN_PREFIX, name, exp));
    }

    public void jMenuModGrantReward_actionPerformed(ActionEvent e, String player) {
        String name;
        if (player == null) {
            PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient,
                  "Choose a Player",
                  PlayerNameDialog.ANY_PLAYER);
            playerDialog.setVisible(true);
            name = playerDialog.getPlayerName();
            playerDialog.dispose();
        } else {
            name = player;
        }

        String exp = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("rewardAmountToRemove"));
        if ((exp == null) || (exp.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc grantreward#%s#%s", IClient.CAMPAIGN_PREFIX, name, exp));
    }

    public void jMenuModListCommands_actionPerformed(ActionEvent e) {
        String name = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("partialCommand"));
        if (name == null) {
            return;
        }
        mwclient.sendChat(String.format("%sc listcommands#%s", IClient.CAMPAIGN_PREFIX, name));
    }

    public void jMenuModListMultiPlayerGroups_actionPerformed(ActionEvent e) {
        mwclient.sendChat(String.format("%sc listmultiplayergroups", IClient.CAMPAIGN_PREFIX));
    }

    public void jMenuModTerminate_actionPerformed(ActionEvent e) {
        String id = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("gameId"));
        if ((id == null) || (id.isEmpty())) {
            return;
        }
        mwclient.sendChat(String.format("%sc modterminate#%s", IClient.CAMPAIGN_PREFIX, id));
    }

    public void jMenuModDeactivate_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient,
              "Choose Player to Deactivate",
              PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }
        mwclient.sendChat(String.format("%sc moddeactivate#%s", IClient.CAMPAIGN_PREFIX, name));
    }

    public void jMenuModLog_actionPerformed(ActionEvent e) {
        String name = JOptionPane.showInputDialog(mwclient.getMainFrame(),
              MESSAGES.getString("enterCommentsYouWouldLikeTo"));
        if ((name == null) || (name.isEmpty())) {
            return;
        }
        mwclient.sendChat(String.format("%sc modlog#%s", IClient.CAMPAIGN_PREFIX, name));
    }

    public void jMenuModNoPlay_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }

        String mode = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("modeAddRemove"));
        if ((mode == null) || (mode.isEmpty())) {
            return;
        }

        String offender = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("playerToAdd"));

        if ((offender == null) || (offender.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc modnoplay#%s#%s#%s", IClient.CAMPAIGN_PREFIX, mode, name, offender));
    }

    public void jMenuModSetElo_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }

        String elo = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("elo"));
        if ((elo == null) || (elo.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc setelo#%s#%s", IClient.CAMPAIGN_PREFIX, name, elo));
    }

    public void jMenuModSetPriceMod_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }

        String elo = JOptionPane.showInputDialog(mwclient.getMainFrame(), MESSAGES.getString("priceModAmountToRemove"));
        if ((elo == null) || (elo.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc setpricemod#%s#%s", IClient.CAMPAIGN_PREFIX, name, elo));
    }

    public void jMenuModTerminateContract_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc terminatecontract#%s", IClient.CAMPAIGN_PREFIX, name));
    }

    public void jMenuModTouch_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc touch#%s", IClient.CAMPAIGN_PREFIX, name));
    }

    public void jMenuModUnlockLances_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();

        if ((name == null) || (name.isEmpty())) {
            return;
        }

        mwclient.sendChat(String.format("%sc unlocklances#%s", IClient.CAMPAIGN_PREFIX, name));
    }

    public void jMenuModCreateUnit_actionPerformed(ActionEvent e) {
        UnitLoadingDialog unitLoadingDialog = new UnitLoadingDialog(mwclient.getMainFrame());
        mekwars.common.gui.dialogs.NewUnitViewerDialog unitSelector = new mekwars.common.gui.dialogs.NewUnitViewerDialog(
              mwclient.getMainFrame(),
              unitLoadingDialog,
              mwclient,
              mekwars.common.gui.dialogs.NewUnitViewerDialog.UNIT_SELECTOR);
        unitSelector.setName("Unit Selector");
        new Thread(unitSelector).start();
    }

    public void jMenuModRefreshFactory_actionPerformed(ActionEvent e) {
        PlanetNameDialog planetDialog = new PlanetNameDialog(mwclient, "Select a Planet", null);
        planetDialog.setVisible(true);
        String planetNamestr = planetDialog.getPlanetName();
        planetDialog.dispose();

        if ((planetNamestr == null) || (planetNamestr.isEmpty())) {
            return;
        }

        JComboBox<String> combo = new JComboBox<>();

        for (UnitFactory factory : mwclient.getData().getPlanetByName(planetNamestr).getUnitFactories()) {
            combo.addItem(factory.getName());
        }

        combo.setEditable(false);
        JOptionPane jop = new JOptionPane(combo, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);

        JDialog dlg = jop.createDialog(mwclient.getMainFrame(), "Select a factory.");
        combo.grabFocus();
        combo.getEditor().selectAll();

        dlg.setVisible(true);

        int value = (Integer) jop.getValue();

        if (value == JOptionPane.CANCEL_OPTION) {
            return;
        }

        mwclient.sendChat(String.format("%sc modrefreshFactory#%s#%s", IClient.CAMPAIGN_PREFIX, planetNamestr, Objects.requireNonNull(
              combo.getSelectedItem()).toString()));
    }

    public void jMenuModCheckVersion_actionPerformed(ActionEvent e) {
        PlayerNameDialog playerDialog = new PlayerNameDialog(mwclient, "Choose a Player", PlayerNameDialog.ANY_PLAYER);
        playerDialog.setVisible(true);
        String name = playerDialog.getPlayerName();
        playerDialog.dispose();
        if ((name == null) || (name.isEmpty())) {
            return;
        }
        mwclient.sendChat(String.format("%sc checkversion#%s", IClient.CAMPAIGN_PREFIX, name));
    }

}// end AdminMenu class
