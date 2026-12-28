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

import java.awt.GridLayout;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EtchedBorder;

import mekwars.common.Unit;
import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;

/**
 * @author Spork
 * @author jtighe
 */
public class AutoProdPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.AutoProdPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -2593134010133363970L;

    public AutoProdPanel(IClient client) {
        super();
        /*
         * AutoProduction Panel
         */

        setLayout(new VerticalLayout());

        // Choose Classic or New
        ButtonGroup autoProdType = new ButtonGroup();
        JRadioButton apTypeClassic = new JRadioButton(MESSAGES.getString("useClassicAutoproduction"));
        apTypeClassic.setToolTipText(MESSAGES.getString("autoproductionIsControlledOnlyByWeight.toolTip"));
        apTypeClassic.setName("UseAutoProdClassic");
        autoProdType.add(apTypeClassic);

        JRadioButton apTypeNew = new JRadioButton(MESSAGES.getString("useNewAutoproduction"));
        apTypeNew.setToolTipText(MESSAGES.getString("autoproductionDoneByTypeAndWeight.toolTip"));
        apTypeNew.setName("UseAutoProdNew");
        autoProdType.add(apTypeNew);

        JPanel selectionPanel = new JPanel();
        selectionPanel.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
        selectionPanel.add(apTypeClassic);
        selectionPanel.add(apTypeNew);

        if (Boolean.parseBoolean(client.getServerConfigs("UseAutoProdNew"))) {
            apTypeClassic.setSelected(false);
            apTypeNew.setSelected(true);
        } else {
            apTypeNew.setSelected(false);
            apTypeClassic.setSelected(true);
        }

        JPanel apTopPanel = new JPanel();
        apTopPanel.add(selectionPanel);

        // Classic Menu
        JPanel apClassicPanel = new JPanel();
        apClassicPanel.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
        apClassicPanel.setLayout(new BoxLayout(apClassicPanel, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(MESSAGES.getString("classicAp"));
        apClassicPanel.add(l);
        JPanel apClassicBoxPanel = new JPanel();

        JTextField baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("lightsToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip"));
        baseTextField.setName("APAtMaxLightUnits");
        apClassicBoxPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("mediumsToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip2"));
        baseTextField.setName("APAtMaxMediumUnits");
        apClassicBoxPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("heaviesToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip3"));
        baseTextField.setName("APAtMaxHeavyUnits");
        apClassicBoxPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("assaultsToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip4"));
        baseTextField.setName("APAtMaxAssaultUnits");
        apClassicBoxPanel.add(baseTextField);

        apClassicPanel.add(apClassicBoxPanel);

        JPanel failureRatePanel = new JPanel();

        baseTextField = new JTextField(5);
        failureRatePanel.add(new JLabel(MESSAGES.getString("apFailureRate"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("ofAutoproductionAttemptsWhichFailAnd.toolTip"));
        baseTextField.setName("AutoProductionFailureRate");
        failureRatePanel.add(baseTextField);
        apClassicPanel.add(failureRatePanel);

        JPanel apMiddlePanel = new JPanel();
        apMiddlePanel.add(apClassicPanel);

        // New AP
        JPanel apNewPanel = new JPanel();
        apNewPanel.setLayout(new VerticalLayout());
        apNewPanel.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
        apNewPanel.add(new JLabel(MESSAGES.getString("newAutoproductionModel")));

        JPanel apNewBoxPanel = new JPanel();
        apNewBoxPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        apNewBoxPanel.setLayout(new GridLayout(0, 9));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("light")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("medium")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("heavy")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("assault")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));

        for (int i = 0; i < Unit.MAX_BUILD; i++) {
            for (int j = 0; j <= Unit.ASSAULT; j++) {
                if (j == 0) {
                    apNewBoxPanel.add(new JLabel(Unit.getTypeClassDesc(i)));
                }

                baseTextField = new JTextField();
                baseTextField.setName("APAtMax%s%s".formatted(Unit.getWeightClassDesc(j), Unit.getTypeClassDesc(i)));
                baseTextField.setToolTipText(
                      "Number of units worth of stored components to trigger an AP attempt for %s %s".formatted(Unit.getWeightClassDesc(
                            j), Unit.getTypeClassDesc(i)));
                apNewBoxPanel.add(baseTextField);

                baseTextField = new JTextField();
                baseTextField.setName("APFailureRate%s%s".formatted(Unit.getWeightClassDesc(j),
                      Unit.getTypeClassDesc(i)));
                baseTextField.setToolTipText("Percent failure rate for %s %s".formatted(Unit.getWeightClassDesc(j),
                      Unit.getTypeClassDesc(i)));
                apNewBoxPanel.add(baseTextField);
            }
        }

        apNewPanel.add(apNewBoxPanel);

        JPanel apBottomPanel = new JPanel();
        apBottomPanel.add(apNewPanel);

        JPanel checkBoxPanel = new JPanel();
        checkBoxPanel.setBorder(BorderFactory.createEtchedBorder());
        checkBoxPanel.add(new JLabel(MESSAGES.getString("scrapOldestUnitsFirst"), SwingConstants.TRAILING));
        JCheckBox baseCheckBox = new JCheckBox();
        baseCheckBox.setName("ScrapOldestUnitsFirst");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedBayUnitsWillBe.toolTip"));
        checkBoxPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("OnlyUseOriginalFactoriesForAutoprod");
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedAutoproductionWillOnlyHappen.toolTip"));
        checkBoxPanel.add(new JLabel(MESSAGES.getString("restrictAutoproductionToFactionOriginalFactories")));
        checkBoxPanel.add(baseCheckBox);

        add(apTopPanel);
        add(apMiddlePanel);
        add(apBottomPanel);
        add(checkBoxPanel);
    }
}
