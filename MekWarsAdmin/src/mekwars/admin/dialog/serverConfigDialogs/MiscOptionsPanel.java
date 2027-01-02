/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
public class MiscOptionsPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.MiscOptionsPanel");

    @Serial
    private static final long serialVersionUID = -5493634146928452778L;

    public MiscOptionsPanel() {
        super();
        /*
         * MISC PANEL CONSTRUCTION options that are difficult to categorize ...
         */
        JPanel miscBoxPanel = new JPanel();
        miscBoxPanel.setLayout(new BoxLayout(miscBoxPanel, BoxLayout.Y_AXIS));
        JPanel miscSpring1 = new JPanel(new SpringLayout());
        JPanel miscSpring2 = new JPanel(new SpringLayout());
        JPanel miscSpringGrid = new JPanel(new GridLayout(1, 2));
        JPanel miscCBoxSpring = new JPanel(new SpringLayout());

        // set up spring 1
        JTextField baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("campaignYear"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("yearOfCampaignThisWillModify.toolTip"));
        baseTextField.setName("CampaignYear");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("tickTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lengthOfTicksInMs.toolTip"));
        baseTextField.setName("TickTime");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("sliceTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lengthOfSlicesInMs.toolTip"));
        baseTextField.setName("SliceTime");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("minCountBv"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumBvForAnArmyTo.toolTip"));
        baseTextField.setName("MinCountForTick");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("maxCountBv"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maximumBvForAnArmyTo.toolTip"));
        baseTextField.setName("MaxCountForTick");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("minActiveTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfTimeInSecondsA.toolTip"));
        baseTextField.setName("MinActiveTime");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("maxArmies"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumOfArmiesAPlayer.toolTip"));
        baseTextField.setName("MaxLancesPerPlayer");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("baseArmyWeight"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("howMuchEachArmyCountsFor.toolTip"));
        baseTextField.setName("BaseCountForProduction");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("startupMiniticks"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfMiniticksPerformed1stTime.toolTip"));
        baseTextField.setName("FreeMinticksOnStartup");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("allowedMmVersion"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("mmVersionClientsShouldHaveIn.toolTip"));
        baseTextField.setName("AllowedMegaMekVersion");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("moneyShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("shortNameYouWantDisplayedFor.toolTip"));
        baseTextField.setName("MoneyShortName");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("fluShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("shortNameYouWantDisplayedFor.toolTip2"));
        baseTextField.setName("FluShortName");
        miscSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring1.add(new JLabel(MESSAGES.getString("rpShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("shortNameYouWantDisplayedFor.toolTip3"));
        baseTextField.setName("RPShortName");
        miscSpring1.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(miscSpring1, 2);

        // set up spring 2
        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("maxIdleTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maxAmountOfTimeBeforeAn.toolTip"));
        baseTextField.setName("MaxIdleTime");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("saveEveryX"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("savePlayerDataEveryXSlices.toolTip"));
        baseTextField.setName("SaveEverySlice");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("minMercXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumXpForAPlayerTo.toolTip"));
        baseTextField.setName("MinEXPforMercenaries");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("minContractDuration"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumMercContractDurationNoteUnit.toolTip"));
        baseTextField.setName("MinContractEXP");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("newbieHouseName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("nameOfTrainingFactionChangingFrom.toolTip"));
        baseTextField.setName("NewbieHouseName");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("moneyLongName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("nameForYourServersMoney.toolTip"));
        baseTextField.setName("MoneyLongName");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("fluLongName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("nameOfYourServersInfluence.toolTip"));
        baseTextField.setName("FluLongName");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("rpLongName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("nameOfYourServerSRp.toolTip"));
        baseTextField.setName("RPLongName");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("lastBackupRan"), SwingConstants.TRAILING));
        baseTextField.enableInputMethods(false);
        baseTextField.setName("LastAutomatedBackup");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("hoursBetweenBackups"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfHoursBetweenEachBackup.toolTip"));
        baseTextField.setName("AutomaticBackupHours");
        miscSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("purgePlayerFiles"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfDaysAPlayerIs.toolTip"));
        baseTextField.setName("PurgePlayerFilesDays");
        miscSpring2.add(baseTextField);

        miscSpring2.add(baseTextField);
        baseTextField = new JTextField(5);
        miscSpring2.add(new JLabel(MESSAGES.getString("minMotdExp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minAmountOfExpToSet.toolTip"));
        baseTextField.setName("MinMOTDExp");
        miscSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(miscSpring2, 2);

        // set up CBoxen
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("ipCheck"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPlayersWhoShareAn.toolTip"));
        baseCheckBox.setName("IPCheck");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("hideActive"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedAllPlayersAreShown.toolTip"));
        baseCheckBox.setName("HideActiveStatus");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("reserveAndActive"));
        baseCheckBox.setToolTipText(MESSAGES.getString("reserveAndActive.toolTip"));
        baseCheckBox.setName("UseReserveAndActive");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("hideElo"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedRatingEloWillNot.toolTip"));
        baseCheckBox.setName("HideELO");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("ranksOnTick"));
        baseCheckBox.setToolTipText(MESSAGES.getString("disableToStopShowingFactionRanks.toolTip"));
        baseCheckBox.setName("ShowFactionRanks");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("vehWeightclassInChallenges"));
        baseCheckBox.setToolTipText(MESSAGES.getString("enableToShowVehWeightclassIn.toolTip"));
        baseCheckBox.setName("ShowVehWeightclassInChallenges");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowStaffToSeeAllMessages"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAllStaffMemebersDespite.toolTip"));
        baseCheckBox.setName("AllowLowerLevelUsersToSeeUpperLevelUsersDoings");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("houseTicksDoneAtSlice"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedHouseTicksAreDone.toolTip"));
        baseCheckBox.setName("ProcessHouseTicksAtSlice");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("sendSingleCommandsAtATime"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedTheFirstMessageIn.toolTip"));
        baseCheckBox.setName("SendSingleCommandAtATime");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowRpTransfer"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowPlayersToTransferRewardPoints.toolTip"));
        baseCheckBox.setName("AllowRPTransfer");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowFluTransfer"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowPlayersToTransferInfluenceIn.toolTip"));
        baseCheckBox.setName("AllowFluTransfer");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("disconnectIdleUsers"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("disconnectUsersAfterMaxidletimeUncheckedLogs.toolTip"));
        baseCheckBox.setName("DisconnectIdleUsers");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("showFullCapacityInUnitPopups"));
        baseCheckBox.setToolTipText(MESSAGES.getString("showTheCompleteCapacityDescriptionFor.toolTip"));
        baseCheckBox.setName("UseFullCapacityDescription");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("showFullCapacityInDetailDisplay"));
        baseCheckBox.setToolTipText(MESSAGES.getString("showTheCompleteCapacityDescriptionFor.toolTip2"));
        baseCheckBox.setName("UseFullCapacityInDetailDisplay");
        miscCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("enableEmojis"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowsUseOfTheEmojiCommands.toolTip"));
        baseCheckBox.setName("AllowEmoji");
        miscCBoxSpring.add(baseCheckBox);


        SpringLayoutHelper.setupSpringGrid(miscCBoxSpring, 3);

        // finalize layout
        miscSpringGrid.add(miscSpring1);
        miscSpringGrid.add(miscSpring2);
        miscBoxPanel.add(miscSpringGrid);
        miscBoxPanel.add(miscCBoxSpring);
        add(miscBoxPanel);
    }

}
