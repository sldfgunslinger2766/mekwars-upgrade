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
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.util.SpringLayoutHelper;


/**
 * @author jtighe
 * @author Spork
 */
public class DefectionPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.DefectionPanel");

    @Serial
    private static final long serialVersionUID = 4431690943581192710L;

    public DefectionPanel() {
        super();
        /*
         * DEFECTION PANEL CONSTRUCTION Panel which controls most defection-related matter. Some SOL-specific things are handled in a Newbie panel.
         */
        JPanel defectionTextPanel1 = new JPanel(new SpringLayout());
        JPanel defectionTextPanel2 = new JPanel(new SpringLayout());
        JPanel defectionBoxPanel = new JPanel(new SpringLayout());

        // set up the defection percent loss text boxes
        JTextField baseTextField = new JTextField(5);
        defectionTextPanel1.add(new JLabel(MESSAGES.getString("unitLossPercent"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfAPlayerSUnits.toolTip"));
        baseTextField.setName("DefectionUnitLossPercent");
        defectionTextPanel1.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel1.add(new JLabel(MESSAGES.getString("fluLossPercent"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfAPlayerSInfluence.toolTip"));
        baseTextField.setName("DefectionInfluenceLossPercent");
        defectionTextPanel1.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel1.add(new JLabel(MESSAGES.getString("rpLossPercent"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfAPlayerSRp.toolTip"));
        baseTextField.setName("DefectionRewardLossPercent");
        defectionTextPanel1.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel1.add(new JLabel(MESSAGES.getString("moneyLossPercent"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfAPlayerSMoney.toolTip"));
        baseTextField.setName("DefectionCBillLossPercent");
        defectionTextPanel1.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel1.add(new JLabel(MESSAGES.getString("xpLossPercent"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfAPlayerSXp.toolTip"));
        baseTextField.setName("DefectionEXPLossPercent");
        defectionTextPanel1.add(baseTextField);

        // set up defection flat loss boxes
        baseTextField = new JTextField(5);
        defectionTextPanel2.add(new JLabel(MESSAGES.getString("unitLossFlat"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfPlayerSUnitsLost.toolTip"));
        baseTextField.setName("DefectionUnitLossFlat");
        defectionTextPanel2.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel2.add(new JLabel(MESSAGES.getString("fluLossFlat"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfPlayerSInfluenceLost.toolTip"));
        baseTextField.setName("DefectionInfluenceLossFlat");
        defectionTextPanel2.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel2.add(new JLabel(MESSAGES.getString("rpLossFlat"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfPlayerSRpLost.toolTip"));
        baseTextField.setName("DefectionRewardLossFlat");
        defectionTextPanel2.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel2.add(new JLabel(MESSAGES.getString("moneyLossFlat"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfPlayerSMoneyLost.toolTip"));
        baseTextField.setName("DefectionCBillLossFlat");
        defectionTextPanel2.add(baseTextField);

        baseTextField = new JTextField(5);
        defectionTextPanel2.add(new JLabel(MESSAGES.getString("xpLossFlat"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfPlayerSXpLost.toolTip"));
        baseTextField.setName("DefectionEXPLossFlat");
        defectionTextPanel2.add(baseTextField);

        // set up the springs for the text fields
        SpringLayoutHelper.setupSpringGrid(defectionTextPanel1, 5, 2);
        SpringLayoutHelper.setupSpringGrid(defectionTextPanel2, 5, 2);

        // set up checkboxes
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("mercPenalty"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToPenalizePlayersJoiningMercenary.toolTip"));
        baseCheckBox.setName("PenalizeDefectToMerc");
        defectionBoxPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("nonConqPenalty"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToPenalizePlayersJoiningNon.toolTip"));
        baseCheckBox.setName("PenalizeDefectToNonConq");
        defectionBoxPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("resetSol"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToResetPlayerSUnits.toolTip"));
        baseCheckBox.setName("ReplaceUnitsLeavingSOL");
        defectionBoxPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("solFactionUnits"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifBothThisBoxAndReset.toolTip"));
        baseCheckBox.setName("FactionUnitsLeavingSOL");
        defectionBoxPanel.add(baseCheckBox);

        // set up the springs for the checkboxes
        SpringLayoutHelper.setupSpringGrid(defectionBoxPanel, 4);

        // finalize layout
        JPanel defectTemp = new JPanel();
        defectTemp.setLayout(new BoxLayout(defectTemp, BoxLayout.Y_AXIS));

        JPanel defectTextFlow = new JPanel();
        defectTextFlow.add(defectionTextPanel1);
        defectTextFlow.add(defectionTextPanel2);

        defectTemp.add(defectTextFlow);
        defectTemp.add(defectionBoxPanel);

        add(defectTemp);
    }

}
