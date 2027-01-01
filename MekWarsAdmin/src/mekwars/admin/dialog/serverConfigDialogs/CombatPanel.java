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
public class CombatPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1556861707519790557L;
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.CombatPanel");

    public CombatPanel() {
        super();
        /*
         * COMBAT Panel Setup
         */
        JPanel combatBox = new JPanel();
        combatBox.setLayout(new BoxLayout(combatBox, BoxLayout.Y_AXIS));
        JPanel combatCBoxGrid = new JPanel(new GridLayout(4, 3));

        JPanel combatSpring1 = new JPanel(new SpringLayout());
        JPanel combatSpring2 = new JPanel(new SpringLayout());
        JPanel combatSpring3 = new JPanel(new SpringLayout());
        JPanel combatSpring4 = new JPanel(new SpringLayout());
        JPanel combatMMOptionsSpring = new JPanel(new SpringLayout());

        JPanel combatSpringFlow = new JPanel();

        combatSpringFlow.add(combatSpring1);
        combatSpringFlow.add(combatSpring2);
        combatSpringFlow.add(combatSpring3);
        combatSpringFlow.add(combatSpring4);

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("probeInReserve"));

        baseCheckBox.setToolTipText(MESSAGES.getString("allowCCaInReserveMode.toolTip"));
        baseCheckBox.setName("ProbeInReserve");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useRealBlindDrops"));

        baseCheckBox.setToolTipText(
              MESSAGES.getString("checkInOrderToUseReal.toolTip"));
        baseCheckBox.setName("UseBlindDrops");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("showUnitTypeCounts"));
        baseCheckBox.setName("ShowUnitTypeCounts");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedUnitTypeTotalsWill.toolTip"));
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("selectableSalvage"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifSetToTrueThenPlayers.toolTip"));

        baseCheckBox.setName("SelectableSalvage");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useForceSalvage"));

        baseCheckBox.setToolTipText(MESSAGES.getString("countMeksWithoutALegOr.toolTip"));
        baseCheckBox.setName("ForceSalvage");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useStaticMaps"));

        baseCheckBox.setToolTipText(MESSAGES.getString("useStaticMaps.toolTipText"));
        baseCheckBox.setName("UseStaticMaps");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowSpaceBattles"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowSpaceBattles.toolTip"));
        baseCheckBox.setName("AllowSpaceBattles");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("disableWeather"));
        baseCheckBox.setToolTipText(MESSAGES.getString("disableAllWeatherConditions.toolTip"));
        baseCheckBox.setName("DisableWeather");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("showInfInCCa"));

        baseCheckBox.setName("ShowInfInCheckAttack");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowLimiters"));

        baseCheckBox.setName("AllowLimiters");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("countInfForLimits"));

        baseCheckBox.setName("CountInfForLimiters");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowUnitRatios"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedRatiosWillBeFollowed.toolTip"));
        baseCheckBox.setName("AllowRatios");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("usePrelimOpReport"));

        baseCheckBox.setToolTipText(
              MESSAGES.getString("checkThisToAllowThePlayers.toolTip"));
        baseCheckBox.setName("AllowPreliminaryOperationsReports");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("displayOpName"));

        baseCheckBox.setToolTipText(MESSAGES.getString("displayTheOpNameToThe.toolTip"));
        baseCheckBox.setName("DisplayOperationName");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("forceDeactivatePlayers"));

        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifThisIsCheckedThenAfter.toolTip"));
        baseCheckBox.setName("ForcedDeactivation");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowObservers"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowObservers.toolTip"));
        baseCheckBox.setName("AllowObservers");
        combatCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowGameMasterTools"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowGameMasterTools.toolTip"));
        baseCheckBox.setName("AllowGameMasterTools");
        combatCBoxGrid.add(baseCheckBox);

        // spring1. 6 elements.
        JTextField baseTextField = new JTextField(5);
        combatSpring1.add(new JLabel(MESSAGES.getString("upperLimitBuffer")));
        baseTextField.setToolTipText(MESSAGES.getString("minBufferOnUpperLimiterFor.toolTip"));
        baseTextField.setName("UpperLimitBuffer");
        combatSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring1.add(new JLabel(MESSAGES.getString("lowerLimitBuffer")));
        baseTextField.setToolTipText(MESSAGES.getString("minBufferOnLowerLimiterFor.toolTip"));
        baseTextField.setName("LowerLimitBuffer");
        combatSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring1.add(new JLabel(MESSAGES.getString("defaultUpperLimit")));
        baseTextField.setName("DefaultUpperLimit");
        combatSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring1.add(new JLabel(MESSAGES.getString("defaultLowerLimit")));
        baseTextField.setName("DefaultLowerLimit");
        combatSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring1.add(new JLabel(MESSAGES.getString("mekToInfRatio"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("onlyUsedIfAllowratiosIsChecked.toolTip"));
        baseTextField.setName("MekToInfantryRatio");
        combatSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring1.add(new JLabel(MESSAGES.getString("chanceForOpReport"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theMinChanceAPlayerWill.toolTip"));
        baseTextField.setName("MinChanceForAccurateOperationsReports");
        combatSpring1.add(baseTextField);

        // spring2. 6 elements.
        baseTextField = new JTextField(5);
        combatSpring2.add(new JLabel(MESSAGES.getString("immunityTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("howLongShallAPlayerBe.toolTip"));
        baseTextField.setName("ImmunityTime");
        combatSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring2.add(new JLabel(MESSAGES.getString("mekMapFactor"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("mapSizeFactorsThoseDetermineHow.toolTip"));
        baseTextField.setName("MekMapSizeFactor");
        combatSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setToolTipText(MESSAGES.getString("mapSizeFactorsThoseDetermineHow.toolTip"));
        combatSpring2.add(new JLabel(MESSAGES.getString("vehMapFactor"), SwingConstants.TRAILING));
        baseTextField.setName("VehicleMapSizeFactor");
        combatSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setToolTipText(MESSAGES.getString("mapSizeFactorsThoseDetermineHow.toolTip"));
        combatSpring2.add(new JLabel(MESSAGES.getString("infMapFactor"), SwingConstants.TRAILING));
        baseTextField.setName("InfantryMapSizeFactor");
        combatSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setToolTipText(MESSAGES.getString("mapSizeFactorsThoseDetermineHow.toolTip"));
        combatSpring2.add(new JLabel(MESSAGES.getString("aeroMapFactor"), SwingConstants.TRAILING));
        baseTextField.setName("AeroMapSizeFactor");
        combatSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring2.add(new JLabel(MESSAGES.getString("gameLogName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("nameOfTheGameLogTo.toolTip"));
        baseTextField.setName("MMGameLogName");
        combatSpring2.add(baseTextField);

        // spring3. 6 elements.
        baseTextField = new JTextField(5);
        baseTextField.setToolTipText(MESSAGES.getString("mapSizeFactorsThoseDetermineHow.toolTip"));
        combatSpring3.add(new JLabel(MESSAGES.getString("protoMapFactor"), SwingConstants.TRAILING));
        baseTextField.setName("ProtoMekMapSizeFactor");
        combatSpring3.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setToolTipText(MESSAGES.getString("mapSizeFactorsThoseDetermineHow.toolTip"));
        combatSpring3.add(new JLabel(MESSAGES.getString("baMapFactor"), SwingConstants.TRAILING));
        baseTextField.setName("BattleArmorMapSizeFactor");
        combatSpring3.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring3.add(new JLabel(MESSAGES.getString("fastHoverMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("addXBvToAllHovers.toolTip"));
        baseTextField.setName("FastHoverBVMod");
        combatSpring3.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring3.add(new JLabel(MESSAGES.getString("salvageScrapTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("timeInSecondsThatPlayersHave.toolTip"));
        baseTextField.setName("TimeToSelectSalvage");
        combatSpring3.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring3.add(new JLabel(MESSAGES.getString("mekToVehicleRatio"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("onlyUsedIfAllowratiosIsChecked.toolTip2"));
        baseTextField.setName("MekToVehicleRatio");
        combatSpring3.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring3.add(new JLabel(MESSAGES.getString("gameMasterMinLevel"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("gameMasterMinLevel.toolTip"));
        baseTextField.setName("GameMasterMinLevel");
        combatSpring3.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring3.add(new JLabel(MESSAGES.getString("mapRegenerationsPerPlayer"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("mapRegenerationsPerPlayer.toolTip"));
        baseTextField.setName("MapRegenerationsPerPlayer");
        combatSpring3.add(baseTextField);

        // pack the springs.
        SpringLayoutHelper.setupSpringGrid(combatSpring1, 2);
        SpringLayoutHelper.setupSpringGrid(combatSpring2, 2);
        SpringLayoutHelper.setupSpringGrid(combatSpring3, 2);

        baseCheckBox = new JCheckBox(MESSAGES.getString("showUnitId"));

        baseCheckBox.setToolTipText(MESSAGES.getString("unitIdAreDisplayedToHelp.toolTip"));
        baseCheckBox.setName("MMShowUnitId");
        combatMMOptionsSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("timeStampSaveGames"));

        baseCheckBox.setToolTipText(MESSAGES.getString("allSaveGamesWillHaveA.toolTip"));
        baseCheckBox.setName("MMTimeStampLogFile");
        combatMMOptionsSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("keepGameLog"));

        baseCheckBox.setToolTipText(MESSAGES.getString("saveGameLogToUsersSystem.toolTip"));
        baseCheckBox.setName("MMKeepGameLog");
        combatMMOptionsSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowPartialBins"));

        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowUnitsInAnyArmyTo.toolTip"));
        baseCheckBox.setName("AllowUnitsToActivateWithPartialBins");
        combatMMOptionsSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowDamagedUnitsToActivate"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowUnitsInAnArmyTo.toolTip"));
        baseCheckBox.setName("AllowActivationWithDamagedUnits");
        combatMMOptionsSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("requireAttackCapableArmies"));
        baseCheckBox.setName("RequireAttackCapableArmiesForActivation");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("requireAllArmiesToBeAttack.toolTip"));
        combatMMOptionsSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("ignorePilotsForBvCalcs"));
        baseCheckBox.setName("UseBaseBVForMatching");
        baseCheckBox.setToolTipText(MESSAGES.getString("checkingThisWillAlwaysUseA.toolTip"));
        combatMMOptionsSpring.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(combatMMOptionsSpring, 3);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowAttacksFromReserve"));

        baseCheckBox.setToolTipText(MESSAGES.getString("allowsPlayersToArrangeGamesAnd.toolTip"));
        baseCheckBox.setName("AllowAttackFromReserve");
        combatSpring4.add(baseCheckBox);

        baseTextField = new JTextField(5);
        combatSpring4.add(new JLabel(MESSAGES.getString("responseTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theAmountOfTimeInMinutes.toolTip"));
        baseTextField.setName("AttackFromReserveResponseTime");
        combatSpring4.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring4.add(new JLabel(MESSAGES.getString("waitTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("howLongInMinutesTheAttacking.toolTip"));
        baseTextField.setName("AttackFromReserveSleepTime");
        combatSpring4.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring4.add(new JLabel(MESSAGES.getString("maxNegativeBays"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("howManyNegativeBaysAPlayer.toolTip"));
        baseTextField.setName("MaxNegativeBaysForAFR");
        combatSpring4.add(baseTextField);

        baseTextField = new JTextField(5);
        combatSpring4.add(new JLabel(MESSAGES.getString("maxNegativeBaysForActivation"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("howManyNegativeBaysAPlayer.toolTip2"));
        baseTextField.setName("MaxNegativeBaysForActivation");
        combatSpring4.add(baseTextField);


        //SpringLayoutHelper.setupSpringGrid(combatSpring4, 5);

        SpringLayoutHelper.setupSpringGrid(combatSpring4, 7);

        // finalize layout
        combatBox.add(combatCBoxGrid);
        combatBox.add(combatSpringFlow);
        combatBox.add(combatMMOptionsSpring);
        combatBox.add(combatSpring4);
        add(combatBox);
    }
}
