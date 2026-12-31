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
import javax.swing.BoxLayout;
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
 * The part of the server settings for factions, including what new players in the training faction get.
 */
public class FactionPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.FactionPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 6005564512507419589L;

    public FactionPanel(IClient client) {
        super();

        /*
         * FACTION TAB CONSTRUCTION
         */
        JPanel factionSpring1 = new JPanel(new SpringLayout());
        JPanel factionSpring2 = new JPanel(new SpringLayout());

        // faction spring #1 -- mostly SOL things
        JTextField baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel("Starting %s:".formatted(client.moneyOrFluMessage(true, true, -1)),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("Number of %s given to a new SOL player".formatted(client.moneyOrFluMessage(true,
              true,
              -1)));
        baseTextField.setName("PlayerBaseMoney");
        factionSpring1.add(baseTextField);

        //@Salient adding option to give new player starting RP
        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel("Starting %s:".formatted(client.getServerConfigs("RPShortName")),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("Number of %s given to a new SOL player.".formatted(client.getServerConfigs(
              "RPLongName")));
        baseTextField.setName("PlayerBaseRP");
        factionSpring1.add(baseTextField);

        //@Salient adding option to give new player starting Flu
        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel("Starting %s:".formatted(client.getServerConfigs("FluShortName")),
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("Number of %s given to a new SOL player.".formatted(client.getServerConfigs(
              "FluLongName")));
        baseTextField.setName("PlayerBaseFlu");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("maxSolXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxAmountOfXpAPlayer.toolTip"));
        baseTextField.setName("MaxSOLExp");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("maxSolCbills"), SwingConstants.TRAILING));
        baseTextField.setName("MaxSOLCBills");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("minXpToDefect"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minXpNeededToLeaveSol.toolTip"));
        baseTextField.setName("MinEXPforDefecting");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("xpPerHouseRank"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("multiplierUsedToDetermineHowMuch.toolTip"));
        baseTextField.setName("EXPNeededPerHouseRank");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("minHouseTechs"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfFactionTechsAssigned.toolTip"));
        baseTextField.setName("MinimumHouseBays");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("newbieTechs"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfFactionTechsGivenTo.toolTip"));
        baseTextField.setName("NewbieHouseBays");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("mercTechs"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfFactionTechsGivenTo.toolTip2"));
        baseTextField.setName("MercHouseBays");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("expForBay"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfExperienceAPlayerNeeds.toolTip"));
        baseTextField.setName("ExperienceForBay");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("maxBaysFromExp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfBaysAPlayer.toolTip"));
        baseTextField.setName("MaxBaysFromEXP");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("donationsAllowed"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfDonationsPlayersAreAllowed.toolTip"));
        baseTextField.setName("DonationsAllowed");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("scrapsAllowed"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfScrapsPlayersAreAllowed.toolTip"));
        baseTextField.setName("ScrapsAllowed");
        factionSpring1.add(baseTextField);


        SpringLayoutHelper.setupSpringGrid(factionSpring1, 2);

        // faction spring #2
        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("lightXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyLightUnits.toolTip"));
        baseTextField.setName("MinEXPforLight");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("mediumXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyMediumUnits.toolTip"));
        baseTextField.setName("MinEXPforMedium");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("heavyXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyHeavyUnits.toolTip"));
        baseTextField.setName("MinEXPforHeavy");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("assaultXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyAssaultUnits.toolTip"));
        baseTextField.setName("MinEXPforAssault");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("welfareCeiling"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxOfCbillsAPlayerCan.toolTip"));
        baseTextField.setName("WelfareCeiling");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("totalHangarBvForWelfare"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("theMaxBvAPlayerCan.toolTip"));
        baseTextField.setName("WelfareTotalUnitBVCeiling");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("costMultiDonate"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToDonateAUnitIs.toolTip"));
        baseTextField.setName("DonationCostMultiplier");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("costMultiToBuyUsed"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToPurchaseAUsedUnit.toolTip"));
        baseTextField.setName("UsedPurchaseCostMulti");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("costMultiScrap"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToScrapAUnitIs.toolTip"));
        baseTextField.setName("ScrapCostMultiplier");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("armorScrapCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("floatFieldArOnlyPercentOf.toolTip"));
        baseTextField.setName("CostToScrapOnlArmorDamage");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("criticalScrapCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("floatFieldArOnlyPercentOf.toolTip2"));
        baseTextField.setName("CostToScrapCriticallyDamaged");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("engined"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("floatFieldArOnlyPercentOf.toolTip3"));
        baseTextField.setName("CostToScrapEngined");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("leaderLevel"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("integerFieldAccessLevelGivenTo.toolTip"));
        baseTextField.setName("factionLeaderLevel");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("maxMotdLength"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfCharactersAllowedIn.toolTip"));
        baseTextField.setName("MaxMOTDLength");
        factionSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(factionSpring2, 2);

        // setup CBoxes
        JPanel factionCBoxSpring = new JPanel(new SpringLayout());

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("donateUnenroll"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedPlayersThatUnenrollWill.toolTip"));
        baseCheckBox.setName("DonateUnitsUponUnenrollment");
        factionCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("factionNamesOnGames"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedFactionNamesWillReplace.toolTip"));
        baseCheckBox.setName("ShowCompleteGameInfoOnTick");
        factionCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("playerNamesInNews"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedPlayerNamesWillReplace.toolTip"));
        baseCheckBox.setName("ShowCompleteGameInfoInNews");
        factionCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowPlanetsInMotd"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPlayersCanUseThe.toolTip"));
        baseCheckBox.setName("AllowPlanetsInMOTD");
        factionCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowLinksInMotd"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPlayersCanAddExternal.toolTip"));
        baseCheckBox.setName("AllowLinksInMOTD");
        factionCBoxSpring.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(factionCBoxSpring, 3);

        //SubFaction Options
        JPanel subFactionMain = new JPanel(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));
        JPanel subFactionSpring0 = new JPanel();
        JPanel subFactionSpring = new JPanel(new SpringLayout());

        subFactionMain.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("subfactionOptions.title")));

        baseTextField = new JTextField(5);
        subFactionSpring0.add(new JLabel(MESSAGES.getString("daysBetweenPromotions"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("integerFieldHowManyDaysA.toolTip"));
        baseTextField.setName("daysbetweenpromotions");
        subFactionSpring0.add(baseTextField);

        baseCheckBox = new JCheckBox(MESSAGES.getString("autoPromoteSubFactions"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAPlayerWillBe.toolTip"));
        baseCheckBox.setName("autoPromoteSubFaction");
        subFactionSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("disablePlayerDemotionNotifications"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedHouseLeadersWillNot.toolTip"));
        baseCheckBox.setName("disableDemotionNotification");
        subFactionSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowSubfactionSelfPromotion"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAUserWillBe.toolTip"));
        baseCheckBox.setName("Self_Promote_Subfaction");
        subFactionSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("disableSubfactionStdPromotion"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("meantToBeEnabledWithSelf.toolTip"));
        baseCheckBox.setName("Disable_Promote_Subfaction");
        subFactionSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("disableSubfactionStdDemotion"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("disablesTheNormalMethodsOfPlayer.toolTip"));
        baseCheckBox.setName("Disable_Demote_Subfaction");
        subFactionSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("enforceSubfactionFactoryAccess"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedSubfactionLevelMustBe.toolTip"));
        baseCheckBox.setName("Enforce_Subfaction_Factory_Access");
        subFactionSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("onlySubfactionsCanActivate"));
        baseCheckBox.setToolTipText(MESSAGES.getString("onlyPlayersInSubfactionsCanActivate.toolTip"));
        baseCheckBox.setName("Activate_Subfaction_Only");
        subFactionSpring.add(baseCheckBox);


        SpringLayoutHelper.setupSpringGrid(subFactionSpring, 3);

        subFactionMain.add(subFactionSpring0);
        subFactionMain.add(subFactionSpring);

        // finalize the layout
        JPanel factionBox = new JPanel();
        factionBox.setLayout(new BoxLayout(factionBox, BoxLayout.Y_AXIS));
        JPanel factionSpringFlow = new JPanel();
        factionSpringFlow.add(factionSpring1);
        factionSpringFlow.add(factionSpring2);
        factionBox.add(factionSpringFlow);
        factionBox.add(factionCBoxSpring);
        factionBox.add(subFactionMain);

        add(factionBox);
    }
}
