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

/**
 * @author Spork
 * @author jtighe
 */

package mekwars.admin.dialog.serverConfigDialogs;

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
 * The part of the server settings for repodding, which changes the configuration of omni units.
 */
public class RePodPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.RePodPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 8749341330457544463L;

    public RePodPanel(IClient client) {
        super();
        /*
         * REPOD PANEL CONSTRUCTION Repod contols. Costs, factory usage, table options, etc. Use nested layouts. A Box containing a Flow and 3 Springs.
         */
        JPanel repodBoxPanel = new JPanel();
        JPanel repodCBoxGridPanel = new JPanel(new GridLayout(2, 3));
        JPanel repodSpringGrid = new JPanel(new GridLayout(2, 2));
        JPanel refreshSpring = new JPanel(new SpringLayout());
        JPanel cbillSpring = new JPanel(new SpringLayout());
        JPanel componentSpring = new JPanel(new SpringLayout());
        JPanel fluSpring = new JPanel(new SpringLayout());
        repodBoxPanel.setLayout(new BoxLayout(repodBoxPanel, BoxLayout.Y_AXIS));
        repodSpringGrid.add(cbillSpring);
        repodSpringGrid.add(fluSpring);
        repodSpringGrid.add(componentSpring);
        repodSpringGrid.add(refreshSpring);
        repodBoxPanel.add(repodCBoxGridPanel);
        repodBoxPanel.add(repodSpringGrid);

        // set up the flow panel
        JCheckBox baseCheckBox = new JCheckBox("Cost " + client.moneyOrFluMessage(true, true, -1));

        baseCheckBox.setToolTipText("Check to enable " +
                                          client.moneyOrFluMessage(true, true, -1) +
                                          " charges for repods");
        baseCheckBox.setName("DoesRepodCost");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useFactory"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveRepoddingUseA.toolTip"));
        baseCheckBox.setName("RepodUsesFactory");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("usesComps"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveRepoddingConsumeComponents.toolTip"));
        baseCheckBox.setName("RepodUsesComp");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("commonTable"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowAllFactionsTo.toolTip"));
        baseCheckBox.setName("UseCommonTableForRepod");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowRandom"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowRandomRepods.toolTip"));
        baseCheckBox.setName("RandomRepodAllowed");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("randomOnly"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedOnlyRandomRepodsAre.toolTip"));
        baseCheckBox.setName("RandomRepodOnly");
        repodCBoxGridPanel.add(baseCheckBox);

        // and then the various springs. MU first.
        JTextField baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Light " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod a light unit");
        baseTextField.setName("RepodCostLight");
        cbillSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Medium " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod a medium unit");
        baseTextField.setName("RepodCostMedium");
        cbillSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Heavy " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod a heavy unit");
        baseTextField.setName("RepodCostHeavy");
        cbillSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Assault " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod an assault unit");
        baseTextField.setName("RepodCostAssault");
        cbillSpring.add(baseTextField);

        // now the flu spring
        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Light " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) + " required to repod a light unit");
        baseTextField.setName("RepodFluLight");
        fluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Medium " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) + " required to repod a medium unit");
        baseTextField.setName("RepodFluMedium");
        fluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Heavy " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) + " required to repod a heavy unit");
        baseTextField.setName("RepodFluHeavy");
        fluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Assault " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) +
                                           " required to repod an assault unit");
        baseTextField.setName("RepodFluAssault");
        fluSpring.add(baseTextField);

        // then the component spring ...
        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("lightComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodALight.toolTip"));
        baseTextField.setName("RepodCompLight");
        componentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("mediumComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodAMedium.toolTip"));
        baseTextField.setName("RepodCompMedium");
        componentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("heavyComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodAHeavy.toolTip"));
        baseTextField.setName("RepodCompHeavy");
        componentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("assaultComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodAnAssault.toolTip"));
        baseTextField.setName("RepodCompAssault");
        componentSpring.add(baseTextField);

        // then, the refresh times
        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("lightRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip"));
        baseTextField.setName("RepodRefreshTimeLight");
        refreshSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("mediumRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip2"));
        baseTextField.setName("RepodRefreshTimeMedium");
        refreshSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("heavyRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip3"));
        baseTextField.setName("RepodRefreshTimeHeavy");
        refreshSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("assaultRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip4"));
        baseTextField.setName("RepodRefreshTimeAssault");
        refreshSpring.add(baseTextField);

        // and last, the random modifier
        JPanel repodRandomFlowTemp = new JPanel(new SpringLayout());
        baseTextField = new JTextField(5);
        repodRandomFlowTemp.add(new JLabel(MESSAGES.getString("percentOfCostForRandom"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountToReduceRepodCostsWhen.toolTip"));
        baseTextField.setName("RepodRandomMod");
        repodRandomFlowTemp.add(baseTextField);

        baseTextField = new JTextField(5);
        repodRandomFlowTemp.add(new JLabel(MESSAGES.getString("noFactoryRepodFolder"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("ifRepodingDoesNotUseFactories.toolTip"));
        baseTextField.setName("NoFactoryRepodFolder");
        repodRandomFlowTemp.add(baseTextField);

        // finalize the layout.
        SpringLayoutHelper.setupSpringGrid(cbillSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(fluSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(refreshSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(componentSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(repodRandomFlowTemp, 1, 4);
        repodBoxPanel.add(repodRandomFlowTemp);// add the temp panel for the
        // mod. this needs to be
        // rewritten.
        add(repodBoxPanel);
    }
}
