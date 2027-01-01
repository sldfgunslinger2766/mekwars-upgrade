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
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.Unit;
import mekwars.common.VerticalLayout;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class SinglePlayerFactionPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.SinglePlayerFactionPanel");

    @Serial
    private static final long serialVersionUID = -6458150681823841221L;

    public SinglePlayerFactionPanel() {
        super();
        /*
         * Single Player Faction Configuration Panel Construction
         */
        JPanel checkBoxPanel = new JPanel(new SpringLayout());
        JPanel playerFactionPanel = new JPanel(new SpringLayout());
        JPanel playerFactionPanel2 = new JPanel(new SpringLayout());

        JPanel masterPanel = new JPanel();
        masterPanel.setLayout(new BoxLayout(masterPanel, BoxLayout.Y_AXIS));

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("singlePlayerFactions"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifThisIsCheckedThenEach.toolTip"));
        baseCheckBox.setName("AllowSinglePlayerFactions");
        checkBoxPanel.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(checkBoxPanel, 1);

        JTextField baseTextField = new JTextField(5);
        playerFactionPanel.add(new JLabel(MESSAGES.getString("maxFactionName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxLengthForAFactionName.toolTip"));
        baseTextField.setName("MaxFactionName");
        playerFactionPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        playerFactionPanel.add(new JLabel(MESSAGES.getString("maxShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxLengthForAFactionsShort.toolTip"));
        baseTextField.setName("MaxFactionShortName");
        playerFactionPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        playerFactionPanel.add(new JLabel(MESSAGES.getString("baseFactoryRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseRefreshRateForNewFactories.toolTip"));
        baseTextField.setName("BaseFactoryRefreshRate");
        playerFactionPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        playerFactionPanel.add(new JLabel(MESSAGES.getString("baseComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("howManyComponentsTheNewFaction.toolTip"));
        baseTextField.setName("BaseFactoryComponents");
        playerFactionPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        playerFactionPanel.add(new JLabel(MESSAGES.getString("baseCommonTableChances"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseNumberOfSharesForThe.toolTip"));
        baseTextField.setName("BaseCommonBuildTableShares");
        playerFactionPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        playerFactionPanel.add(new JLabel(MESSAGES.getString("startingBays"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfBaysThePlayersStarting.toolTip"));
        baseTextField.setName("StartingPlanetBays");
        playerFactionPanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(playerFactionPanel, 4);

        for (int type = 0; type < Unit.MAX_BUILD; type++) {
            for (int weight = 0; weight <= Unit.ASSAULT; weight++) {
                baseTextField = new JTextField(5);
                playerFactionPanel2.add(new JLabel("Starting " +
                                                         Unit.getWeightClassDesc(weight) +
                                                         " " +
                                                         Unit.getTypeClassDesc(type) +
                                                         " Factory:", SwingConstants.TRAILING));
                baseTextField.setToolTipText("Number of " +
                                                   Unit.getWeightClassDesc(weight) +
                                                   " " +
                                                   Unit.getTypeClassDesc(type) +
                                                   " factories a new faction starts with.");
                baseTextField.setName("Starting" +
                                            Unit.getWeightClassDesc(weight) +
                                            Unit.getTypeClassDesc(type) +
                                            "Factory");
                playerFactionPanel2.add(baseTextField);
            }
        }

        SpringLayoutHelper.setupSpringGrid(playerFactionPanel2, 4);

        masterPanel.add(checkBoxPanel);
        masterPanel.add(playerFactionPanel);
        masterPanel.add(createGroup("planets", List.of("ReplacementPlanetDelay", "ReplacementPlanetSize"),
              "NewFactionsGetNewPlanets"));
        masterPanel.add(createGroup("protection", List.of("NewFactionProtection", "ReplacementPlanetProtection"),
              "ProtectionEndsWithAttack"));
        masterPanel.add(playerFactionPanel2);
        add(masterPanel);
    }

    /** Makes a group with a title, fields for numbers and one check box. The dialog fills them in by their names. */
    private static JPanel createGroup(String title, List<String> numbers, String choice) {
        JPanel fields = new JPanel(new SpringLayout());
        for (String key : numbers) {
            JTextField field = new JTextField(5);
            field.setName(key);
            field.setToolTipText(MESSAGES.getString(key + ".toolTip"));
            JLabel label = new JLabel(MESSAGES.getString(key + ".label"), SwingConstants.TRAILING);
            label.setLabelFor(field);
            fields.add(label);
            fields.add(field);
        }
        SpringLayoutHelper.setupSpringGrid(fields, 2);

        JCheckBox checkBox = new JCheckBox(MESSAGES.getString(choice + ".label"));
        checkBox.setName(choice);
        checkBox.setToolTipText(MESSAGES.getString(choice + ".toolTip"));

        JPanel group = new JPanel(new VerticalLayout());
        group.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString(title + ".title")));
        group.add(fields);
        group.add(checkBox);
        return group;
    }

}
