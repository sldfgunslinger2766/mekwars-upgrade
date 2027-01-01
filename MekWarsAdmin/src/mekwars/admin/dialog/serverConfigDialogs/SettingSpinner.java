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

package mekwars.admin.dialog.serverConfigDialogs;

import java.awt.Dimension;
import java.math.BigDecimal;
import java.math.RoundingMode;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.ChaosValue;
import mekwars.common.chaos.ChaosValue.Kind;

/**
 * A number with arrows and its unit, which changes the text field of a setting. It is a {@link Box}, so that the dialog
 * only finds the text field and not this control.
 */
class SettingSpinner extends Box {
    private static final int WIDTH = 90;

    private final JSpinner spinner;
    private final transient SettingText text;
    private final boolean isDecimal;
    private final int factor;

    /**
     * @param setting the setting, which must be a number
     * @param field   the text field with its value
     * @param unit    the unit behind the number; a decimal share is shown in percent if this is the percent sign
     */
    SettingSpinner(ChaosSetting setting, JTextField field, String unit) {
        this(setting.getValue(), setting.getDefaultValue(), field, unit);
    }

    /**
     * @param value        the possible values of the setting, which must be a number
     * @param defaultValue the number that is shown until the field has one
     * @param field        the text field with its value
     * @param unit         the unit behind the number; a decimal share is shown in percent if this is the percent sign
     */
    SettingSpinner(ChaosValue value, String defaultValue, JTextField field, String unit) {
        super(BoxLayout.LINE_AXIS);
        isDecimal = value.kind() == Kind.DECIMAL;
        factor = (isDecimal && "%".equals(unit)) ? 100 : 1;
        double start = Double.parseDouble(defaultValue) * factor;
        double least = value.least() * factor;
        double most = value.most() * factor;
        if (isDecimal) {
            spinner = new JSpinner(new SpinnerNumberModel(start, least, most, (factor == 1) ? 0.5 : 1));
            spinner.setEditor(new JSpinner.NumberEditor(spinner, "0.####"));
        } else {
            spinner = new JSpinner(new SpinnerNumberModel((int) start, (int) least, (int) most, getStep((int) start)));
            spinner.setEditor(new JSpinner.NumberEditor(spinner, "0"));
        }
        Dimension size = new Dimension(WIDTH, spinner.getPreferredSize().height);
        spinner.setPreferredSize(size);
        spinner.setMaximumSize(size);
        text = new SettingText(field, this::show);
        spinner.addChangeListener(event -> text.write(getText()));
        add(spinner);
        add(createHorizontalStrut(4));
        add(new JLabel(unit));
        add(createHorizontalGlue());
    }

    /** One click changes large numbers by more than one. */
    private static int getStep(int value) {
        if (value >= 1000) {
            return 100;
        }
        return (value >= 100) ? 10 : 1;
    }

    private String getText() {
        if (!isDecimal) {
            return spinner.getValue().toString();
        }
        return BigDecimal.valueOf(((Number) spinner.getValue()).doubleValue())
                     .divide(BigDecimal.valueOf(factor), 6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private void show(String value) {
        try {
            if (isDecimal) {
                spinner.setValue(new BigDecimal(value).multiply(BigDecimal.valueOf(factor)).doubleValue());
            } else {
                spinner.setValue(Integer.valueOf(value));
            }
        } catch (NumberFormatException ignored) {
            // the field is empty while it is filled
        }
    }

    @Override
    public void setToolTipText(String toolTip) {
        super.setToolTipText(toolTip);
        spinner.setToolTipText(toolTip);
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setToolTipText(toolTip);
    }
}
