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

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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
public class PilotSkillsCardPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.PilotSkillsCardPanel");

    @Serial
    private static final long serialVersionUID = -841047215777559815L;

    public PilotSkillsCardPanel(IClient client) {
        super();

        JPanel topPanel = new JPanel();
        final JPanel bottomPanel = new JPanel();
        final CardLayout cl = new CardLayout();
        JPanel firstCard = new JPanel();
        JPanel secondCard = new JPanel();
        /*
         * PILOT SKILLS Panel
         */
        JPanel mekPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel vehiclePilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel infantryPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel protoMekPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel battlearmorPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel aeroPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel bannedWSWeaponsSpring = new JPanel(new SpringLayout());
        Dimension fieldSize = SpringLayoutHelper.getTextFieldSize(4);

        PilotSkillsModPanel psModPanel = new PilotSkillsModPanel(client);

        /*
         * Meks
         */

        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mek"), SwingConstants.TRAILING));
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pilotSkills"), SwingConstants.LEADING));

        PilotSkillTextField baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("dm"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip"));
        }
        baseTextField.setName("chanceforDMforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ms"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip2"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip2"));
        }
        baseTextField.setName("chanceforMSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pr"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip3"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip3"));
        }
        baseTextField.setName("chanceforPRforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("sv"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip4"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforSVforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("im"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip5"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip5"));
        }
        baseTextField.setName("chanceforIMforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip6"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforMAforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip7"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforNAPforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip8"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforNAGforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip9"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip9"));
        }
        baseTextField.setName("chanceforATforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforTGforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip11"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforWSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip12"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip12"));
        }
        baseTextField.setName("chanceforGBforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforGLforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforGMforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforTNforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforEIforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforGTforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip18"));
        }
        baseTextField.setName("chanceforQSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip19"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip19"));
        }
        baseTextField.setName("chanceforMTforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("edge"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip20"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip20"));
        }
        baseTextField.setName("chanceforEDforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip21"));
        }
        baseTextField.setName("chanceforVDNIforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip22"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip22"));
        }
        baseTextField.setName("chanceforBVDNIforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip23"));
        }
        baseTextField.setName("chanceforPSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        /*
         * Vehicles
         */
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("vee"), SwingConstants.TRAILING));
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("crewSkills"), SwingConstants.LEADING));

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip24"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforMAforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip25"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforNAPforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip26"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforNAGforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip27"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforATforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip28"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforTGforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip29"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforWSforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip30"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip24"));
        }
        baseTextField.setName("chanceforGBforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip31"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforGLforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip27"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforGMforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(MESSAGES.getString("setCostForAPilotTo.toolTip32"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip25"));
        }
        baseTextField.setName("chanceforTNforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforEIforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip33"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforGTforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip34"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip18"));
        }
        baseTextField.setName("chanceforQSforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip21"));
        }
        baseTextField.setName("chanceforVDNIforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip22"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip22"));
        }
        baseTextField.setName("chanceforBVDNIforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip23"));
        }
        baseTextField.setName("chanceforPSforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("inf"), SwingConstants.TRAILING));
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("squadSkills"), SwingConstants.LEADING));

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip6"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforMAforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip7"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforNAPforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip8"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforNAGforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip35"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip26"));
        }
        baseTextField.setName("chanceforATforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforTGforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip11"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforWSforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip36"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip24"));
        }
        baseTextField.setName("chanceforGBforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforGLforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforGMforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforTNforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforEIforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforGTforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip18"));
        }
        baseTextField.setName("chanceforQSforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip23"));
        }
        baseTextField.setName("chanceforPSforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("proto"), SwingConstants.TRAILING));
        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pilotSkills"), SwingConstants.LEADING));

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip6"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforMAforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip7"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforNAPforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip8"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforNAGforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip35"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip26"));
        }
        baseTextField.setName("chanceforATforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforTGforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip11"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforWSforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip36"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip24"));
        }
        baseTextField.setName("chanceforGBforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforGLforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforGMforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(MESSAGES.getString("setCostForAPilotTo.toolTip37"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip27"));
        }
        baseTextField.setName("chanceforTNforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforEIforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforGTforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip18"));
        }
        baseTextField.setName("chanceforQSforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        protoMekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip38"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip28"));
        }
        baseTextField.setName("chanceforMTforProtoMek");
        protoMekPilotSkillsSpring.add(baseTextField);

        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ba"), SwingConstants.TRAILING));
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("squadSkills"), SwingConstants.LEADING));

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip6"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforMAforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip7"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforNAPforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip8"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforNAGforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip35"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip26"));
        }
        baseTextField.setName("chanceforATforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforTGforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip11"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforWSforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip36"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip24"));
        }
        baseTextField.setName("chanceforGBforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforGLforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforGMforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforTNforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforEIforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforGTforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip18"));
        }
        baseTextField.setName("chanceforQSforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip23"));
        }
        baseTextField.setName("chanceforPSforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("aero"), SwingConstants.TRAILING));
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pilotSkills"), SwingConstants.LEADING));

        baseTextField = new PilotSkillTextField(3);


        baseTextField.setMinimumSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip6"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforMAforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip7"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforNAPforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip8"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforNAGforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforATforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforTGforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip11"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforWSforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip36"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip24"));
        }
        baseTextField.setName("chanceforGBforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforGLforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforGMforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(MESSAGES.getString("setCostForAPilotTo.toolTip32"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip25"));
        }
        baseTextField.setName("chanceforTNforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforEIforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforGTforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip18"));
        }
        baseTextField.setName("chanceforQSforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip21"));
        }
        baseTextField.setName("chanceforVDNIforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip22"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip22"));
        }
        baseTextField.setName("chanceforBVDNIforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);


        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip23"));
        }
        baseTextField.setName("chanceforPSforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new PilotSkillTextField(3);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip19"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip19"));
        }
        baseTextField.setName("chanceforMTforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(vehiclePilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(infantryPilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(protoMekPilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(battlearmorPilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(aeroPilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(mekPilotSkillsSpring, 2);

        baseTextField = new PilotSkillTextField(50, SpringLayoutHelper.getTextFieldSize(30));
        bannedWSWeaponsSpring.add(new JLabel(MESSAGES.getString("bannedWsWeapons"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("addWhatWeaponsYouDoNot.toolTip"));
        baseTextField.setName("BannedWSWeapons");
        bannedWSWeaponsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(bannedWSWeaponsSpring, 2);

        // 1x5 grid
        JPanel skillGrid = new JPanel(new GridLayout(1, 6));

        skillGrid.add(mekPilotSkillsSpring);
        skillGrid.add(vehiclePilotSkillsSpring);
        skillGrid.add(infantryPilotSkillsSpring);
        skillGrid.add(protoMekPilotSkillsSpring);
        skillGrid.add(battlearmorPilotSkillsSpring);
        skillGrid.add(aeroPilotSkillsSpring);

        firstCard.add(skillGrid);
        secondCard.add(bannedWSWeaponsSpring);
        secondCard.add(psModPanel);

        secondCard.setLayout(new VerticalLayout());

        bottomPanel.setLayout(cl);
        bottomPanel.add(firstCard, "1");
        bottomPanel.add(secondCard, "2");

        setLayout(new VerticalLayout());

        JButton skillsButton = new JButton(MESSAGES.getString("skillChances"));
        skillsButton.addActionListener(e -> cl.first(bottomPanel));

        JButton otherButton = new JButton(MESSAGES.getString("other"));
        otherButton.addActionListener(e -> cl.last(bottomPanel));

        topPanel.add(skillsButton);
        topPanel.add(otherButton);
        topPanel.setBorder(BorderFactory.createEtchedBorder());

        add(topPanel);
        add(bottomPanel);
    }

}
