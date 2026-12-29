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
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.VerticalLayout;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class PilotSkillsModPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.PilotSkillsModPanel");

    @Serial
    private static final long serialVersionUID = 677126097682711286L;

    public PilotSkillsModPanel() {
        super();


        /*
         * Pilot Skills Panel BV mods
         */

        JPanel SkillModSpring = new JPanel(new SpringLayout());

        PilotSkillTextField baseTextField = new PilotSkillTextField(
              5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("dmMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("flatBvModForDodgeManeuver.toolTip"));
        baseTextField.setName("DodgeManeuverBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("msMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseBvModForMeleeSpecialist.toolTip"));
        baseTextField.setName("MeleeSpecialistBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("hatchetMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseBvModPerHatchetSword.toolTip"));
        baseTextField.setName("HatchetRating");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("prBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseBvMultiplierForPainResistance.toolTip"));
        baseTextField.setName("PainResistanceBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("imBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseBvMultiplierForIronMan.toolTip"));
        baseTextField.setName("IronManBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("maBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maneuveringAceBaseBvModBase.toolTip"));
        baseTextField.setName("ManeuveringAceBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("maSpeedRating"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maneuveringAceBaseBvModBase.toolTip"));
        baseTextField.setName("ManeuveringAceSpeedRating");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("tgBv"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("flatBvAmountAddedForTactical.toolTip"));
        baseTextField.setName("TacticalGeniusBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("eiBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip"));
        baseTextField.setName("EnhancedInterfaceBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("edgeBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip2"));
        baseTextField.setName("EdgeBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("maxEdge"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfEdgesAPilot.toolTip"));
        baseTextField.setName("MaxEdgeChanges");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip3"));
        baseTextField.setName("VDNIBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip4"));
        baseTextField.setName("BufferedVDNIBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip5"));
        baseTextField.setName("PainShuntBaseBVMod");
        SkillModSpring.add(baseTextField);

        /**
         * New checkbox for TigerShark's contributed SpeedFactor
         */
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("msSpeedrating"));
        baseCheckBox.setName("MeleeSpecialistUseSpeedFactor");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedTheMsBvMod.toolTip"));
        SkillModSpring.add(new JLabel(" "));
        SkillModSpring.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(SkillModSpring, 10);

        setLayout(new VerticalLayout(10));

        add(SkillModSpring);

        setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("bvMods.title")));
    }

}
