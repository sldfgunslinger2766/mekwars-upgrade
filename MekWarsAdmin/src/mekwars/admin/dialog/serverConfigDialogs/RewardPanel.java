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
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

package mekwars.admin.dialog.serverConfigDialogs;

import java.awt.Component;
import java.awt.GridLayout;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 *       <p>
 *       Server Configuration Page. All new Server Options need to be added to this page or subPanels as well.
 */
public class RewardPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.RewardPanel");


    @Serial
    private static final long serialVersionUID = 3402880281077089882L;

    public RewardPanel(IClient client) {
        super();
        /*
         * REWARD MENU CONSTRUCTION
         */
        JPanel rewardBox = new JPanel();
        rewardBox.setLayout(new BoxLayout(rewardBox, BoxLayout.Y_AXIS));
        JPanel rewardCBoxGrid = new JPanel(new SpringLayout());
        JPanel rewardGrid = new JPanel(new GridLayout(1, 2));
        JPanel rewardSpring1 = new JPanel(new SpringLayout());
        JPanel rewardSpring2 = new JPanel(new SpringLayout());

        JLabel rewardAllowHeader = new JLabel(MESSAGES.getString("allowRewardsToBeUsedFor"));
        rewardAllowHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("display"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedRewardLevelsAreShown.toolTip"));
        baseCheckBox.setName("ShowReward");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(client.moneyOrFluMessage(false, true, -1));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip"));
        baseCheckBox.setName("AllowInfluenceForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        // @Author Salient (mwosux@gmail.com) , Add RP for CBills
        baseCheckBox = new JCheckBox(client.moneyOrFluMessage(true, true, -1));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip2"));
        baseCheckBox.setName("AllowCBillsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("techs"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip3"));
        baseCheckBox.setName("AllowTechsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("units"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip4"));
        baseCheckBox.setName("AllowUnitsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("rares"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToGet.toolTip"));
        baseCheckBox.setName("AllowRareUnitsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("repods"));

        baseCheckBox.setToolTipText(
              MESSAGES.getString("checkToAllowPlayersToRepod.toolTip"));
        baseCheckBox.setName("GlobalRepodAllowed");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("refresh"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToRefresh.toolTip"));
        baseCheckBox.setName("AllowFactoryRefreshForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("repairs"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToRepair.toolTip"));
        baseCheckBox.setName("AllowRepairsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("critRepairs"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToIndividual.toolTip"));
        baseCheckBox.setName("AllowCritRepairsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(rewardCBoxGrid, 4);

        // set up spring1
        JTextField baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("maxRewardPoints"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("rpCap.toolTip"));
        baseTextField.setName("XPRewardCap");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("xpRollover"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfXpThatWillTrigger.toolTip"));
        baseTextField.setName("XPRollOverCap");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel("Techs per " + client.getServerConfigs("RPShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsHiredWith1.toolTip"));
        baseTextField.setName("TechsForARewardPoint");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(client.moneyOrFluMessage(false, true, -1) +
                                           " per " +
                                           client.getServerConfigs("RPShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfFluGivenInExchange.toolTip"));
        baseTextField.setName("InfluenceForARewardPoint");
        rewardSpring1.add(baseTextField);

        // @Author Salient (mwosux@gmail.com) , Add RP for CBills
        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(client.moneyOrFluMessage(true, true, -1) +
                                           " per " +
                                           client.getServerConfigs("RPShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfCbillsGivenInExchange.toolTip"));
        baseTextField.setName("CBillsForARewardPoint");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("rareMultiplier"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("raresUnitsCostNormalRpRare.toolTip"));
        baseTextField.setName("RewardPointMultiplierForRare");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("nonhouseMultiplier"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("howMuchShouldTheUnitCost.toolTip"));
        baseTextField.setName("RewardPointNonHouseMultiplier");
        rewardSpring1.add(baseTextField);

        if (Boolean.parseBoolean(client.getServerConfigs("UseAdvanceRepair"))) {
            baseTextField = new JTextField(5);
            rewardSpring1.add(new JLabel(MESSAGES.getString("rpToBuyGreenTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1GreenTech.toolTip"));
            baseTextField.setName("RewardPointsForGreen");
            rewardSpring1.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring1.add(new JLabel(MESSAGES.getString("rpToBuyVetTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1VetTech.toolTip"));
            baseTextField.setName("RewardPointsForVet");
            rewardSpring1.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring1.add(new JLabel(MESSAGES.getString("rpToRepairACrit"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToRepair1CritNote.toolTip"));
            baseTextField.setName("RewardPointsForCritRepair");
            rewardSpring1.add(baseTextField);

        }

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("repodCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("howMuchShouldTheRepodCost.toolTip"));
        baseTextField.setName("GlobalRepodWithRPCost");
        rewardSpring1.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(rewardSpring1, 2);

        // set up spring2
        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(MESSAGES.getString("rpToRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("rpToRefreshAFactionsFactory.toolTip"));
        baseTextField.setName("RewardPointToRefreshFactory");
        rewardSpring2.add(baseTextField);

        if (Boolean.parseBoolean(client.getServerConfigs("UseAdvanceRepair"))) {
            baseTextField = new JTextField(5);
            rewardSpring2.add(new JLabel(MESSAGES.getString("rpToBuyRegTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1RegTech.toolTip"));
            baseTextField.setName("RewardPointsForReg");
            rewardSpring2.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring2.add(new JLabel(MESSAGES.getString("rpToBuyEliteTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1EliteTech.toolTip"));
            baseTextField.setName("RewardPointsForElite");
            rewardSpring2.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring2.add(new JLabel(MESSAGES.getString("rpToRepairAUnit"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToRepair1Unit.toolTip"));
            baseTextField.setName("RewardPointsForRepair");
            rewardSpring2.add(baseTextField);

        }

        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(MESSAGES.getString("rewardsRepodFolder"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("folderToPullRepodDataFrom.toolTip"));
        baseTextField.setName("RewardsRepodFolder");
        rewardSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(MESSAGES.getString("rewardsRareBuildTable"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("buildTableThatWillBeUsed.toolTip"));
        baseTextField.setName("RewardsRareBuildTable");
        rewardSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(rewardSpring2, 2);

        // finalize the layout
        rewardGrid.add(rewardSpring1);
        rewardGrid.add(rewardSpring2);
        rewardBox.add(rewardAllowHeader);
        rewardBox.add(rewardCBoxGrid);
        rewardBox.add(rewardGrid);
        add(rewardBox);
    }
}
