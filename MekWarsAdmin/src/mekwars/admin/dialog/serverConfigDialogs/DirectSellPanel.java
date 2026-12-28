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
 * @author Spork
 * @author jtighe
 */
public class DirectSellPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.DirectSellPanel");

    @Serial
    private static final long serialVersionUID = 3795966693108854838L;

    public DirectSellPanel() {
        super();

        /*
         * CONSTRUCT MEZZO/PriceMod PANEL
         */
        JPanel MekSpring = new JPanel(new SpringLayout());
        JPanel VehicleSpring = new JPanel(new SpringLayout());
        JPanel InfantrySpring = new JPanel(new SpringLayout());
        JPanel BattleArmorSpring = new JPanel(new SpringLayout());
        JPanel ProtoMekSpring = new JPanel(new SpringLayout());
        JPanel AeroSpring = new JPanel(new SpringLayout());

        JPanel buySellSpring = new JPanel(new SpringLayout());

        JTextField baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("lightMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectLightMekPrice");
        MekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("mediumMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectMediumMekPrice");
        MekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("heavyMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectHeavyMekPrice");
        MekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("assaultMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectAssaultMekPrice");
        MekSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(MekSpring, 4, 2);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("lightVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectLightVehiclePrice");
        VehicleSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("mediumVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectMediumVehiclePrice");
        VehicleSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("heavyVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectHeavyVehiclePrice");
        VehicleSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("assaultVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectAssaultVehiclePrice");
        VehicleSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(VehicleSpring, 4, 2);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("lightInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectLightInfantryPrice");
        InfantrySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("mediumInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectMediumInfantryPrice");
        InfantrySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("heavyInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectHeavyInfantryPrice");
        InfantrySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("assaultInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectAssaultInfantryPrice");
        InfantrySpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(InfantrySpring, 4, 2);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("lightBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectLightBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("mediumBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectMediumBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("heavyBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectHeavyBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("assaultBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectAssaultBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(BattleArmorSpring, 4, 2);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("lightAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectLightAeroPrice");
        AeroSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("mediumAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectMediumAeroPrice");
        AeroSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("heavyAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectHeavyAeroPrice");
        AeroSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("assaultAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectAssaultAeroPrice");
        AeroSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(AeroSpring, 4, 2);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("lightProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectLightProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("mediumProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectMediumProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("heavyProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectHeavyProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("assaultProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectAssaultProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(ProtoMekSpring, 4, 2);

        buySellSpring.add(MekSpring);
        buySellSpring.add(VehicleSpring);
        buySellSpring.add(InfantrySpring);
        buySellSpring.add(BattleArmorSpring);
        buySellSpring.add(ProtoMekSpring);
        buySellSpring.add(AeroSpring);

        SpringLayoutHelper.setupSpringGrid(buySellSpring, 2, 3);

        JPanel buySellSpring2 = new JPanel();
        buySellSpring2.setLayout(new BoxLayout(buySellSpring2, BoxLayout.Y_AXIS));

        // finalize layout
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("useDirectSell"));
        baseCheckBox.setName("UseDirectSell");

        buySellSpring2.add(baseCheckBox);
        buySellSpring2.add(buySellSpring);

        // SpringLayoutHelper.setupSpringGrid(buySellSpring2 , 1, 3);
        add(buySellSpring2);
    }
}
