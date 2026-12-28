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
import javax.swing.*;

import jakarta.annotation.Nonnull;
import mekwars.common.Unit;
import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;


/**
 * @author jtighe
 * @author Spork
 */
public class BlackMarketPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.BlackMarketPanel");

    @Serial
    private static final long serialVersionUID = 9055477134344550739L;

    public BlackMarketPanel(IClient client) {
        super();
        /*
         * BLACK MARKET setup
         */
        JPanel bmBox = new JPanel();

        bmBox.setLayout(new VerticalLayout());

        JPanel bmCBoxSpring = new JPanel(new SpringLayout());
        JPanel bmTextSpring = new JPanel(new SpringLayout());

        bmCBoxSpring.setBorder(BorderFactory.createEtchedBorder());
        bmTextSpring.setBorder(BorderFactory.createEtchedBorder());

        // small text spring
        JTextField baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("minBmSaleLength"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumSaleTimeInTicks.toolTip"));
        baseTextField.setName("MinBMSalesTicks");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("minBmSalePrice"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumAskingPrice.toolTip"));
        baseTextField.setName("MinBMSalesPrice");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("maxBmSaleLength"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maximumSaleTimeInTicks.toolTip"));
        baseTextField.setName("MaxBMSalesTicks");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("maxBmSalePrice"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maximumAskingPriceBidsCanBe.toolTip"));
        baseTextField.setName("MaxBMSalesPrice");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("minXpToBuy"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyUnitsFrom.toolTip"));
        baseTextField.setName("MinEXPforBMBuying");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("minXpToSell"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToSellUnitsOn.toolTip"));
        baseTextField.setName("MinEXPforBMSelling");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel("BM Bid %s Cost:".formatted(client.moneyOrFluMessage(false, true, -1)),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("%s charge for bidding on the BM.".formatted(client.moneyOrFluMessage(false,
              false,
              -1)));
        baseTextField.setName("BMBidFlu");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel("BM Sale %s Cost:".formatted(client.moneyOrFluMessage(false, true, -1)),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base %s cost for a BM sale. Modified by weight.".formatted(client.moneyOrFluMessage(
              false,
              true,
              -1)));
        baseTextField.setName("BMSellFlu");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel("BM Size %s Cost:".formatted(client.moneyOrFluMessage(false, true, -1)),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("[SizeCost] * [Unit WeightClass] added to %s cost of a BM sale.".formatted(client.moneyOrFluMessage(
              false,
              true,
              -1)));
        baseTextField.setName("BMFluSizeCost");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("auctionFee"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("auctionFeeChargedToTheSeller.toolTip"));
        baseTextField.setName("AuctionFee");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("rareChance"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("percentChanceOfProducingARare.toolTip"));
        baseTextField.setName("RareChance");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("rareSaleTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsTheMinimumAmountOf.toolTip"));
        baseTextField.setName("RareMinSaleTime");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField(10);
        bmTextSpring.add(new JLabel(MESSAGES.getString("chanceUnitGoesToBm"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsTheChanceThatOver.toolTip"));
        baseTextField.setName("ChanceToSendUnitToBM");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField();
        bmTextSpring.add(new JLabel(MESSAGES.getString("noSales"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("listOfFactionsThatCannotSell.toolTip"));
        baseTextField.setName("BMNoSell");
        bmTextSpring.add(baseTextField);

        baseTextField = new JTextField();
        bmTextSpring.add(new JLabel(MESSAGES.getString("noBids"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("listOfFactionsThatCannotBuy.toolTip"));
        baseTextField.setName("BMNoBuy");
        bmTextSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(bmTextSpring, 8);

        // cbox spring - 5 elements in a 3*2 arrangement
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("infantryAllowed"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayerHousesTo.toolTip"));
        baseCheckBox.setName("InfantryMayBeSoldOnBM");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("baAllowed"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayerHousesTo.toolTip2"));
        baseCheckBox.setName("BAMayBeSoldOnBM");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("protosAllowed"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayerHousesTo.toolTip3"));
        baseCheckBox.setName("ProtosMayBeSoldOnBM");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("vehsAllowed"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayerHousesTo.toolTip4"));
        baseCheckBox.setName("VehsMayBeSoldOnBM");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("meksAllowed"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayerHousesTo.toolTip5"));
        baseCheckBox.setName("MeksMayBeSoldOnBM");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("aerosAllowed"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayerHousesTo.toolTip6"));
        baseCheckBox.setName("AerosMayBeSoldOnBM");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("clanUnitBan"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToStopPlayersFromSelling.toolTip"));
        baseCheckBox.setName("BMNoClan");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("usePartsMarket"));
        baseCheckBox.setToolTipText(MESSAGES.getString("useThePartsBlackMarketThis.toolTip"));
        baseCheckBox.setName("UsePartsBlackMarket");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowTechCrossOver"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedIsPlayerAreAllowed.toolTip"));
        baseCheckBox.setName("AllowCrossOverTech");
        bmCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("hideBmUnits"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedUnitModelsAndBvs.toolTip"));
        baseCheckBox.setName("HiddenBMUnits");
        bmCBoxSpring.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(bmCBoxSpring, 5);

        JPanel bmButtonSpring = getBmButtonSpring();

        SpringLayoutHelper.setupSpringGrid(bmButtonSpring, 2);

        JPanel BMWeightPanel = new JPanel();
        BMWeightPanel.setLayout(new BoxLayout(BMWeightPanel, BoxLayout.Y_AXIS));
        BMWeightPanel.setBorder(BorderFactory.createEtchedBorder());

        baseCheckBox = new JCheckBox(MESSAGES.getString("useBmWeightingTables"));
        baseCheckBox.setName("UseBMWeightingTables");
        BMWeightPanel.add(baseCheckBox);

        JPanel MekWeightPanel = new JPanel();

        baseTextField = new JTextField(5);
        baseTextField.setName("BMLightMekWeight");
        MekWeightPanel.add(new JLabel(MESSAGES.getString("lightMek"), SwingConstants.TRAILING));
        MekWeightPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setName("BMMediumMekWeight");
        MekWeightPanel.add(new JLabel(MESSAGES.getString("mediumMek"), SwingConstants.TRAILING));
        MekWeightPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setName("BMHeavyMekWeight");
        MekWeightPanel.add(new JLabel(MESSAGES.getString("heavyMek"), SwingConstants.TRAILING));
        MekWeightPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setName("BMAssaultMekWeight");
        MekWeightPanel.add(new JLabel(MESSAGES.getString("assaultMek"), SwingConstants.TRAILING));
        MekWeightPanel.add(baseTextField);

        BMWeightPanel.add(MekWeightPanel);

        JPanel BMBayLimitPanel = new JPanel();
        BMBayLimitPanel.setBorder(BorderFactory.createEtchedBorder());
        baseTextField = new JTextField(5);
        baseTextField.setName("MaximumNegativeBaysFromBM");
        baseTextField.setToolTipText(MESSAGES.getString("1ToDisableCheckForNegative.toolTip"));
        BMBayLimitPanel.add(new JLabel(MESSAGES.getString("maximumNegativeBaysFromBm"), SwingConstants.TRAILING));
        BMBayLimitPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setName("PartsMarketRefillPercent");
        baseTextField.setToolTipText(MESSAGES.getString("partsMarketRefillPercent.toolTip"));
        BMBayLimitPanel.add(new JLabel(MESSAGES.getString("partsMarketRefillPercent"), SwingConstants.TRAILING));
        BMBayLimitPanel.add(baseTextField);

        JPanel BMPriceModPanel = new JPanel();
        JPanel BMPMPanel = new JPanel();
        BMPMPanel.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        BMPriceModPanel.setBorder(BorderFactory.createEtchedBorder());
        BMPMPanel.setLayout(new GridLayout(7, 5));
        BMPMPanel.add(new JLabel(" "));
        BMPMPanel.add(new JLabel(MESSAGES.getString("light")));
        BMPMPanel.add(new JLabel(MESSAGES.getString("medium")));
        BMPMPanel.add(new JLabel(MESSAGES.getString("heavy")));
        BMPMPanel.add(new JLabel(MESSAGES.getString("assault")));

        for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
            BMPMPanel.add(new JLabel(Unit.getTypeClassDesc(type)));
            for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
                baseTextField = new JTextField(5);
                baseTextField.setName("BMPriceMultiplier_%s%s".formatted(Unit.getWeightClassDesc(weight),
                      Unit.getTypeClassDesc(type)));
                baseTextField.setToolTipText("Multiplier for faction bay %s %s units sent to the BM.  (float value)".formatted(
                      Unit.getWeightClassDesc(weight),
                      Unit.getTypeClassDesc(type)));
                BMPMPanel.add(baseTextField);
            }
        }
        BMPriceModPanel.add(BMPMPanel);

        bmBox.add(bmTextSpring);
        bmBox.add(bmCBoxSpring);
        bmBox.add(bmButtonSpring);
        bmBox.add(BMWeightPanel);
        bmBox.add(BMBayLimitPanel);
        bmBox.add(BMPriceModPanel);

        add(bmBox);
    }

    private static @Nonnull JPanel getBmButtonSpring() {
        JPanel bmButtonSpring = new JPanel(new SpringLayout());
        bmButtonSpring.setBorder(BorderFactory.createEtchedBorder());

        ButtonGroup auctionTypes = new ButtonGroup();

        JRadioButton baseRadioButton = new JRadioButton(MESSAGES.getString("vickery"));

        baseRadioButton.setName("UseVickeryAuctionType");
        baseRadioButton.setToolTipText(MESSAGES.getString("victoryAuctionIsAModifiedHighest.toolTip"));

        auctionTypes.add(baseRadioButton);
        bmButtonSpring.add(baseRadioButton);

        baseRadioButton = new JRadioButton(MESSAGES.getString("highestSealedBid"));

        baseRadioButton.setName("UseHighestSealedBidAuctionType");
        baseRadioButton.setToolTipText(MESSAGES.getString("winnerIsSimplyTheHighestOffering.toolTip"));

        auctionTypes.add(baseRadioButton);
        bmButtonSpring.add(baseRadioButton);
        return bmButtonSpring;
    }
}
