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
 * MekWars - Copyright (C) 2016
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
import java.util.Properties;
import java.util.ResourceBundle;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SpringLayout;

import mekwars.common.VerticalLayout;
import mekwars.common.util.SpringLayoutHelper;
import org.jdatepicker.JDatePicker;

/**
 * Configuration panel containing settings for the Christmas season.
 *
 * @author Spork
 * @version 2016.10.10
 */
public class ChristmasPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.ChristmasPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -4014592405096904081L;

    public ChristmasPanel() {
        super();
        JPanel panel = new JPanel(new VerticalLayout());

        JPanel checkboxSpring = new JPanel(new SpringLayout());
        JPanel unitPanel = new ChristmasUnitPanel();

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("celebrateChristmas"));
        baseCheckBox.setToolTipText(MESSAGES.getString("giveFreeUnitsToPlayersDuring.toolTip"));
        baseCheckBox.setName("Celebrate_Christmas");
        checkboxSpring.add(baseCheckBox);
        checkboxSpring.add(new JLabel(""));

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowScrapping"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowChristmasUnitsToBeScrapped.toolTip"));
        baseCheckBox.setName("Christmas_AllowScrap");
        checkboxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowBmSales"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowChristmasUnitsToBeSold.toolTip"));
        baseCheckBox.setName("Christmas_AllowBM");
        checkboxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowDirectSales"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowChristmasUnitsToBeSold.toolTip2"));
        baseCheckBox.setName("Christmas_AllowDirectSell");
        checkboxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowTransfer"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowChristmasUnitsToBeTransferred.toolTip"));
        baseCheckBox.setName("Christmas_AllowTransfer");
        checkboxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowDonate"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowChristmasUnitsToBeDonated.toolTip"));
        baseCheckBox.setName("Christmas_AllowDonate");
        checkboxSpring.add(baseCheckBox);

        Properties props = new Properties();
        props.put("text.today", "Today");
        props.put("text.month", "Month");
        props.put("text.year", "Year");
        JDatePicker startDatePicker = new JDatePicker();
        startDatePicker.setName("Christmas_StartDate");

        JDatePicker endDatePicker = new JDatePicker();
        endDatePicker.setName("Christmas_EndDate");

        checkboxSpring.add(new JLabel(""));
        checkboxSpring.add(new JLabel(MESSAGES.getString("startDate")));
        checkboxSpring.add(new JLabel(MESSAGES.getString("endDate")));
        checkboxSpring.add(startDatePicker);
        checkboxSpring.add(endDatePicker);

        SpringLayoutHelper.setupSpringGrid(checkboxSpring, 2);


        panel.add(checkboxSpring);
        panel.add(unitPanel);
        this.add(panel);
    }

}
