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
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.Unit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class FactoryPurchasePanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1471237707053913762L;

    public FactoryPurchasePanel(IClient client) {
        super();
        /*
         * Unit Research Configuration Panel Construction
         */
        JPanel mainPurchasePanel = new JPanel(new SpringLayout());
        JPanel purchasePanel1 = new JPanel(new SpringLayout());
        JPanel purchasePanel2 = new JPanel(new SpringLayout());
        JPanel masterPanel = new JPanel();
        masterPanel.setLayout(new BoxLayout(masterPanel, BoxLayout.Y_AXIS));

        JTextField baseTextField = new JTextField(5);
        mainPurchasePanel.add(new JLabel("New Factory %s:".formatted(client.moneyOrFluMessage(true, false, -1, false)),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>%s to buy 1 factory</html>".formatted(client.moneyOrFluMessage(true,
              false,
              -1,
              false)));
        baseTextField.setName("NewFactoryBaseCost");
        mainPurchasePanel.add(baseTextField);

        baseTextField = new JTextField(5);
        mainPurchasePanel.add(new JLabel("New Factory %s:".formatted(client.moneyOrFluMessage(false, false, -1, false)),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>%s to buy 1 factory</html>".formatted(client.moneyOrFluMessage(true,
              false,
              -1,
              false)));
        baseTextField.setName("NewFactoryBaseFlu");
        mainPurchasePanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(mainPurchasePanel, 4);

        for (int type = 0; type < Unit.MAX_BUILD; type++) {
            baseTextField = new JTextField(5);
            purchasePanel1.add(new JLabel("%s unit %s:".formatted(Unit.getTypeClassDesc(type),
                  client.moneyOrFluMessage(true, false, -1, false)), SwingConstants.TRAILING));
            baseTextField.setToolTipText("<HTML>%s modifier for %s unit factory</html>".formatted(client.moneyOrFluMessage(
                  true,
                  false,
                  -1,
                  false), Unit.getTypeClassDesc(type)));
            baseTextField.setName("NewFactoryCostModifier%s".formatted(Unit.getTypeClassDesc(type)));
            purchasePanel1.add(baseTextField);
        }

        for (int size = 0; size <= Unit.ASSAULT; size++) {
            baseTextField = new JTextField(5);
            purchasePanel1.add(new JLabel("%s unit %s:".formatted(Unit.getWeightClassDesc(size),
                  client.moneyOrFluMessage(true, false, -1, false)), SwingConstants.TRAILING));
            baseTextField.setToolTipText("<HTML>%s modifier for %s unit factory</html>".formatted(client.moneyOrFluMessage(
                  true,
                  false,
                  -1,
                  false), Unit.getWeightClassDesc(size)));
            baseTextField.setName("NewFactoryCostModifier%s".formatted(Unit.getWeightClassDesc(size)));
            purchasePanel1.add(baseTextField);
        }
        SpringLayoutHelper.setupSpringGrid(purchasePanel1, 6);

        for (int type = 0; type < Unit.MAX_BUILD; type++) {
            baseTextField = new JTextField(5);
            purchasePanel2.add(new JLabel("%s unit %s:".formatted(Unit.getTypeClassDesc(type),
                  client.moneyOrFluMessage(false, false, -1, false)), SwingConstants.TRAILING));
            baseTextField.setToolTipText("<HTML>%s modifier for %s unit factory</html>".formatted(client.moneyOrFluMessage(
                  true,
                  false,
                  -1,
                  false), Unit.getTypeClassDesc(type)));
            baseTextField.setName("NewFactoryFluModifier%s".formatted(Unit.getTypeClassDesc(type)));
            purchasePanel2.add(baseTextField);
        }

        for (int size = 0; size <= Unit.ASSAULT; size++) {
            baseTextField = new JTextField(5);
            purchasePanel2.add(new JLabel("%s unit %s:".formatted(Unit.getWeightClassDesc(size),
                  client.moneyOrFluMessage(false, false, -1, false)), SwingConstants.TRAILING));
            baseTextField.setToolTipText("<HTML>%s modifier for %s unit factory</html>".formatted(client.moneyOrFluMessage(
                  false,
                  false,
                  -1,
                  false), Unit.getWeightClassDesc(size)));
            baseTextField.setName("NewFactoryFluModifier%s".formatted(Unit.getWeightClassDesc(size)));
            purchasePanel2.add(baseTextField);
        }

        SpringLayoutHelper.setupSpringGrid(purchasePanel2, 6);

        masterPanel.add(mainPurchasePanel);
        masterPanel.add(purchasePanel1);
        masterPanel.add(purchasePanel2);
        add(masterPanel);

    }

}
