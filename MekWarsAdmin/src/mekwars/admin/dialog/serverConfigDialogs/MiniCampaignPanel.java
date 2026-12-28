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
 * MekWars - Copyright (C) 2011
 *
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

package mekwars.admin.dialog.serverConfigDialogs;

import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;


/**
 *
 * @author Salient - contains link area options options
 */
public class MiniCampaignPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.MiniCampaignPanel");

    @Serial
    private static final long serialVersionUID = -4626004179999981829L;

    public MiniCampaignPanel(IClient client) {
        super();

        setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        String description =
              "<HTML>Mini Campaign allows for a different form of play. Every player has a cycle that limits<br>"
                    +
                    " their ability to purchase, or even use, their units. Each personal cycle has a trigger that initiates<br>"
                    +
                    " a currency injection. This signals the end of the players personal campaign cycle. They can then<br>"
                    +
                    " purchase new forces, once they go active all 'injected' currency is striped until next cycle.<br>"
                    +
                    " NOTE: Locking Units !Not! compatible with Christmas unit code/features<br>";

        JPanel panel0 = new JPanel();
        JPanel panel1 = new JPanel();
        JPanel panel4 = new JPanel();
        JPanel panel4a = new JPanel();
        JPanel panel4b = new JPanel();
        JPanel panel4c = new JPanel();
        JPanel panel4d = new JPanel();
        JPanel panel4e = new JPanel();
        JPanel panel4f = new JPanel();
        JPanel panel4g = new JPanel();
        JPanel panel5 = new JPanel();
        JPanel panel5a = new JPanel();
        JPanel panel5b = new JPanel();
        //JPanel panel5c = new JPanel();

        String fluName = client.getServerConfigs("FluShortName").toUpperCase();
        String rpName = client.getServerConfigs("RPShortName").toUpperCase();
        String cbName = client.getServerConfigs("MoneyShortName").toUpperCase();

        panel0.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("miniCampaign.title")));

        panel0.add(new JLabel(description));

        panel4.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("options.title")));
        panel4.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("enableMiniCampaigns"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("doNotRewardSelectedCurrenciesAny.toolTip"));
        baseCheckBox.setName("Enable_MiniCampaign");
        panel4a.add(baseCheckBox);

        panel4b.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("restockTriggersWhatCausesTheMini.title")));

        JTextField baseTextField = new JTextField(5);
        panel4b.add(new JLabel(MESSAGES.getString("hangarBv"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ToDisableInitiateRestockOf.toolTip"));
        baseTextField.setName("Percent_HangarRestock");
        panel4b.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4b.add(new JLabel(MESSAGES.getString("flatHangarBv"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ToDisableInitiateRestockOf.toolTip2"));
        baseTextField.setName("MinBV_HangarRestock");
        panel4b.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4b.add(new JLabel(MESSAGES.getString("unitCount"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ToDisableInitiateRestockOf.toolTip3"));
        baseTextField.setName("Unit_HangarRestock");
        panel4b.add(baseTextField);

        panel4c.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("currencyInjectionProvidedDuringRestock.title")));

        baseTextField = new JTextField(5);
        panel4c.add(new JLabel(cbName, SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>(-1 to disable) when restock is triggered, inject this amount of " +
                                           cbName +
                                           ". Note resets amount to zero before injection.</HTML>");
        baseTextField.setName("RestockCB_Injection");
        panel4c.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4c.add(new JLabel(rpName, SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>(-1 to disable) when restock is triggered, inject this amount of " +
                                           rpName +
                                           ". Note resets amount to zero before injection.</HTML>");
        baseTextField.setName("RestockRP_Injection");
        panel4c.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4c.add(new JLabel(fluName, SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>(-1 to disable) when restock is triggered, inject this amount of " +
                                           fluName +
                                           ". Note resets amount to zero before injection.</HTML>");
        baseTextField.setName("RestockFLU_Injection");
        panel4c.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4c.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("mtMektokensUsedWithFreebuildLimits.toolTip"));
        baseTextField.setName("RestockMT_Injection");
        panel4c.add(baseTextField);

        panel4d.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("requiredCurrencyUsageToStartNext.title")));

        baseTextField = new JTextField(5);
        panel4d.add(new JLabel(cbName, SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ToDisableOfCurrencyPlayer.toolTip"));
        baseTextField.setName("RestockCB_LeewayPercentage");
        panel4d.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4d.add(new JLabel(rpName, SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ToDisableOfCurrencyPlayer.toolTip"));
        baseTextField.setName("RestockRP_LeewayPercentage");
        panel4d.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4d.add(new JLabel(fluName, SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ToDisableOfCurrencyPlayer.toolTip"));
        baseTextField.setName("RestockFLU_LeewayPercentage");
        panel4d.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4d.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("mtMektokensUsedWithFreebuildLimits.toolTip2"));
        baseTextField.setName("RestockMT_LeewayPercentage");
        panel4d.add(baseTextField);

        panel4e.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("rewardsAddedAtStartOfRestock.title")));
        panel4e.setLayout(new SpringLayout());

        String rewardsTooltip = "<HTML>(0 to disable) Can be set to a negative number to penalize.<br>"
                                      +
                                      "Note that you usually do not want to 'reward' the same currency you 'inject'.<br>"
                                      +
                                      "This is for currencies that are not used for restocking the hangar.<br>"
                                      +
                                      "<br>This will be awarded to the player at the start of their restock phase</HTML>";

        baseTextField = new JTextField(5);
        panel4e.add(new JLabel(cbName, SwingConstants.TRAILING));
        baseTextField.setToolTipText(rewardsTooltip);
        baseTextField.setName("MC_Reward_CB");
        panel4e.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4e.add(new JLabel(rpName, SwingConstants.TRAILING));
        baseTextField.setToolTipText(rewardsTooltip);
        baseTextField.setName("MC_Reward_RP");
        panel4e.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4e.add(new JLabel(fluName, SwingConstants.TRAILING));
        baseTextField.setToolTipText(rewardsTooltip);
        baseTextField.setName("MC_Reward_FLU");
        panel4e.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4e.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(rewardsTooltip);
        baseTextField.setName("MC_Reward_MT");
        panel4e.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4e.add(new JLabel(MESSAGES.getString("xp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(rewardsTooltip);
        baseTextField.setName("MC_Reward_XP");
        panel4e.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4e.add(new JLabel(MESSAGES.getString("bays"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(rewardsTooltip);
        baseTextField.setName("MC_Reward_BAYS");
        panel4e.add(baseTextField);

        baseTextField = new JTextField(5);
        panel4e.add(new JLabel(MESSAGES.getString("techs"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(rewardsTooltip);
        baseTextField.setName("MC_Reward_TECHS");
        panel4e.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(panel4e, 8);

        panel4f.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("miscellaneous.title")));
        panel4f.setLayout(new SpringLayout());

        baseCheckBox = new JCheckBox(MESSAGES.getString("enforceUnitLimit"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("forAVeryControledMcCycle.toolTip"));
        baseCheckBox.setName("AtUnitLimitsMC");
        panel4f.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("enforceLimitsAllowOverlimit"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("forAVeryControledMcCycle.toolTip2"));
        baseCheckBox.setName("AtOrOverUnitLimitsMC");
        panel4f.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("ignoreAeroUnitLimits"));
        baseCheckBox.setToolTipText(MESSAGES.getString("thisIsInRegardsToHangar.toolTip"));
        baseCheckBox.setName("IgnoreAeroUnitLimit");
        panel4f.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("ignoreAeroBv"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ignoreAerosInHangarBvCalculation.toolTip"));
        baseCheckBox.setName("IgnoreAeroBV");
        panel4f.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(panel4f, 3);

        panel5.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("unitLocking.title")));
        panel5.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        baseCheckBox = new JCheckBox(MESSAGES.getString("enableUnitLocking"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("thisFeatureCanBeUsedWithout.toolTip"));
        baseCheckBox.setName("LockUnits");
        panel5a.add(baseCheckBox);

        baseTextField = new JTextField(5);
        panel5a.add(new JLabel(MESSAGES.getString("reset"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ToDisableLikelyToBe.toolTip"));
        baseTextField.setName("UnlockUnits_Percentage");
        panel5a.add(baseTextField);

        panel5b.setLayout(new SpringLayout());
        baseCheckBox = new JCheckBox(MESSAGES.getString("lockSalvage"));
        baseCheckBox.setToolTipText(MESSAGES.getString("unitsAwardedBySalvageAfterA.toolTip"));
        baseCheckBox.setName("LockSalvagedUnits");
        panel5b.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("removeBv"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("withThisSetLockedUnitsDo.toolTip"));
        baseCheckBox.setName("LockedUnits_RemoveBV");
        panel5b.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("decrementCount"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("withThisSetLockedUnitsDo.toolTip2"));
        baseCheckBox.setName("LockedUnits_DecrementUnitCount");
        panel5b.add(baseCheckBox);


        baseCheckBox = new JCheckBox(MESSAGES.getString("1MatchOnly"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("likelyToBeUsedWithoutMini.toolTip"));
        baseCheckBox.setName("LockUnits_ForOneFightOnly");
        panel5b.add(baseCheckBox);


        SpringLayoutHelper.setupSpringGrid(panel5b, 3);


        panel4.add(panel4a);
        panel4.add(panel4b);
        panel4.add(panel4c);
        panel4.add(panel4d);
        panel4.add(panel4e);
        panel4.add(panel4f);
        panel4.add(panel4g);
        panel5.add(panel5a);
        panel5.add(panel5b);
        //panel5.add(panel5c);
        panel1.add(panel4);
        panel1.add(panel5);

        add(panel0);
        add(panel1);
        //add(panel4);
        //add(panel5);

    }
}
