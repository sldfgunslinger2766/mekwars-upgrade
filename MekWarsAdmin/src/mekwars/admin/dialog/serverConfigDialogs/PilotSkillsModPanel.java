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
import mekwars.common.campaign.clientutils.protocol.IClient;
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

    public PilotSkillsModPanel(IClient client) {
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

        baseTextField = new PilotSkillTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("giftedMod"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("noteDoubleFieldTheAmountOff.toolTip"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("pilotsReceiveAnExtraXChance.toolTip"));
        }
        baseTextField.setName("GiftedPercent");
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

        JPanel GunneryModPanel = new JPanel();

        GunneryModPanel.setLayout(new SpringLayout());

        baseCheckBox = new JCheckBox(MESSAGES.getString("flatGBMod"));
        baseCheckBox.setName("USEFLATGUNNERYBALLISTICMODIFIER");
        GunneryModPanel.add(baseCheckBox);

        baseTextField = new PilotSkillTextField(5);
        baseTextField.setName("GunneryBallisticBaseBVMod");
        baseTextField.setToolTipText(MESSAGES.getString("bvModPerBallisticWeapon.toolTip"));
        GunneryModPanel.add(baseTextField);

        baseCheckBox = new JCheckBox(MESSAGES.getString("flatGLMod"));
        baseCheckBox.setName("USEFLATGUNNERYLASERMODIFIER");
        GunneryModPanel.add(baseCheckBox);

        baseTextField = new PilotSkillTextField(5);
        baseTextField.setName("GunneryLaserBaseBVMod");
        baseTextField.setToolTipText(MESSAGES.getString("bvModPerLaserWeapon.toolTip"));
        GunneryModPanel.add(baseTextField);

        baseCheckBox = new JCheckBox(MESSAGES.getString("flatGMMod"));
        baseCheckBox.setName("USEFLATGUNNERYMISSILEMODIFIER");
        GunneryModPanel.add(baseCheckBox);

        baseTextField = new PilotSkillTextField(5);
        baseTextField.setName("GunneryMissileBaseBVMod");
        baseTextField.setToolTipText(MESSAGES.getString("bvModPerMissileWeapon.toolTip"));
        GunneryModPanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(GunneryModPanel, 9);

        SpringLayoutHelper.setupSpringGrid(SkillModSpring, 10);

        setLayout(new VerticalLayout(10));

        add(SkillModSpring);
        add(GunneryModPanel);

        setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("bvMods.title")));
    }

}
