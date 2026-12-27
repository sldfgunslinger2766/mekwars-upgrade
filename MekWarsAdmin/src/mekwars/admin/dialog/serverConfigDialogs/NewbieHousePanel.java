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
import java.util.HashMap;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import mekwars.common.Unit;
import mekwars.common.VerticalLayout;


/**
 * @author Spork
 * @author Salient - Added sol free build options
 */
public class NewbieHousePanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.NewbieHousePanel");

    @Serial
    private static final long serialVersionUID = -4626004177197981829L;

    public NewbieHousePanel() {
        super();
        init();
    }

    private void init() {

        setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        HashMap<Integer, String> abbreviations = new HashMap<>();
        abbreviations.put(Unit.MEK, "Meks");
        abbreviations.put(Unit.VEHICLE, "Vehs");
        abbreviations.put(Unit.INFANTRY, "Inf");
        abbreviations.put(Unit.BATTLEARMOR, "BattleArmor");
        abbreviations.put(Unit.PROTOMEK, "ProtoMek");
        abbreviations.put(Unit.AERO, "Aero");

        JPanel topPanel = new JPanel();
        JPanel middlePanel = new JPanel();

        topPanel.setLayout(new GridLayout(0, 5));
        topPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("startingUnits.title")));
        topPanel.add(new JLabel(" "));
        topPanel.add(new JLabel(MESSAGES.getString("light")));
        topPanel.add(new JLabel(MESSAGES.getString("medium")));
        topPanel.add(new JLabel(MESSAGES.getString("heavy")));
        topPanel.add(new JLabel(MESSAGES.getString("assault")));

        JTextField baseTextField;
        for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
            topPanel.add(new JLabel(Unit.getTypeClassDesc(type)));
            for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
                baseTextField = new JTextField(5);
                baseTextField.setToolTipText("Number of " +
                                                   Unit.getWeightClassDesc(weight).toLowerCase() +
                                                   " " +
                                                   Unit.getTypeClassDesc(type).toLowerCase() +
                                                   (type == Unit.INFANTRY ? "" : "s") +
                                                   " given to SOL players");
                baseTextField.setName("SOL" + Unit.getWeightClassDesc(weight) + abbreviations.get(type));
                topPanel.add(baseTextField);
            }
        }

        middlePanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("hangarReset.title")));

        baseTextField = new JTextField(5);
        middlePanel.add(new JLabel(MESSAGES.getString("unitsToReset"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("solPlayerNeedsToHaveThis.toolTip"));
        baseTextField.setName("NumUnitsToQualifyForNew");
        middlePanel.add(baseTextField);

        baseTextField = new JTextField(5);
        middlePanel.add(new JLabel(MESSAGES.getString("resetsWhileImmune"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfResetsASolPlayer.toolTip"));
        baseTextField.setName("NumResetsWhileImmune");
        middlePanel.add(baseTextField);


        add(topPanel);
        add(middlePanel);

    }
}
