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
 * @author jtighe
 * @author Spork
 */
public class ArtilleryPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.ArtilleryPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -2029107013395017158L;

    public ArtilleryPanel() {
        super();
        /*
         * ARTILLERY TAB CONSTRUCTION Enable auto-assigned artillery and set up loadout options.
         */
        JPanel artyBox = new JPanel();
        artyBox.setLayout(new BoxLayout(artyBox, BoxLayout.Y_AXIS));
        JPanel artyCBoxGrid = new JPanel(new GridLayout(1, 2));
        JPanel artySpring = new JPanel(new SpringLayout());
        JPanel gunEmplacementCBoxGrid = new JPanel(new GridLayout(1, 2));
        JPanel gunEmplacementSpring = new JPanel(new SpringLayout());

        // set up check boxes
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("heavyFirst"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedServerTriesToAssign.toolTip"));
        baseCheckBox.setName("HeaviestArtilleryFirst");
        artyCBoxGrid.add(baseCheckBox);

        // set up the spring
        JTextField baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("assaultFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip"));
        baseTextField.setName("AssaultArtilleryFile");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("heavyFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip2"));
        baseTextField.setName("HeavyArtilleryFile");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("mediumFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip3"));
        baseTextField.setName("MediumArtilleryFile");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("lightFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip4"));
        baseTextField.setName("LightArtilleryFile");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("maxAssault"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfAssaultPiecesThe.toolTip"));
        baseTextField.setName("MaxAssaultArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("maxHeavy"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfHeavyPiecesThe.toolTip"));
        baseTextField.setName("MaxHeavyArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("maxMedium"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMediumPiecesThe.toolTip"));
        baseTextField.setName("MaxMediumArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("maxLight"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfLightPiecesThe.toolTip"));
        baseTextField.setName("MaxLightArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("bvForAssault"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip"));
        baseTextField.setName("BVForAssaultArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("bvForHeavy"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip2"));
        baseTextField.setName("BVForHeavyArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("bvForMedium"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip3"));
        baseTextField.setName("BVForMediumArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("bvForLight"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip4"));
        baseTextField.setName("BVForLightArtillery");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("distance"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("distanceInMapsheetsThatArtyIs.toolTip"));
        baseTextField.setName("DistanceFromMap");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("artilleryOverRun"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theChanceOfAnOffboardUnit.toolTip"));
        baseTextField.setName("ArtilleryOffBoardOverRun");
        artySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        artySpring.add(new JLabel(MESSAGES.getString("offBoardCapture"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("theChanceOfAOffBoard.toolTip"));
        baseTextField.setName("OffBoardChanceOfCapture");
        artySpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(artySpring, 8, 4);

        // set up check boxes
        baseCheckBox = new JCheckBox(MESSAGES.getString("heavyFirst"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedServerTriesToAssign.toolTip"));
        baseCheckBox.setName("HeaviestGunEmplacementFirst");
        gunEmplacementCBoxGrid.add(baseCheckBox);

        // set up the spring
        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("assaultFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip5"));
        baseTextField.setName("AssaultGunEmplacementFile");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("heavyFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip6"));
        baseTextField.setName("HeavyGunEmplacementFile");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("mediumFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip7"));
        baseTextField.setName("MediumGunEmplacementFile");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("lightFile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("filenameOfTheUnitsToLoad.toolTip8"));
        baseTextField.setName("LightGunEmplacementFile");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("maxAssault"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfAssaultPiecesThe.toolTip"));
        baseTextField.setName("MaxAssaultGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("maxHeavy"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfHeavyPiecesThe.toolTip"));
        baseTextField.setName("MaxHeavyGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("maxMedium"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMediumPiecesThe.toolTip"));
        baseTextField.setName("MaxMediumGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("maxLight"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfLightPiecesThe.toolTip"));
        baseTextField.setName("MaxLightGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("bvForAssault"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip"));
        baseTextField.setName("BVForAssaultGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("bvForHeavy"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip2"));
        baseTextField.setName("BVForHeavyGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("bvForMedium"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip3"));
        baseTextField.setName("BVForMediumGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        gunEmplacementSpring.add(new JLabel(MESSAGES.getString("bvForLight"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvRemovedFromTaskTotalAll.toolTip4"));
        baseTextField.setName("BVForLightGunEmplacement");
        gunEmplacementSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(gunEmplacementSpring, 4);

        // finalize layout
        artyBox.add(artyCBoxGrid);
        artyBox.add(artySpring);

        artyBox.add(gunEmplacementCBoxGrid);
        artyBox.add(gunEmplacementSpring);

        add(artyBox);
    }

}
