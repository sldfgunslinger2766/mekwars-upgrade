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

package mekwars.OperationsEditor.dialog;

import java.util.ResourceBundle;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JTextField;

import jakarta.annotation.Nullable;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.dialogs.BoardDialog;

/**
 * Lets the user pick the operation map from the boards of the server instead of typing its name. It can only be used
 * while the operation has a map of its own.
 */
class OperationMapButton extends JButton {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.OperationsEditor.dialog.OperationsDialog");

    /**
     * @param client          the client that is connected to the server, or {@code null} if the editor runs alone
     * @param useOperationMap the check box that says whether the operation has its own map
     * @param mapName         the field that gets the name of the board
     */
    OperationMapButton(@Nullable IClient client, JCheckBox useOperationMap, JTextField mapName) {
        super(MESSAGES.getString("browse.text"));
        setToolTipText(MESSAGES.getString("browse.toolTipText"));
        setEnabled(useOperationMap.isSelected());
        useOperationMap.addItemListener(event -> setEnabled(useOperationMap.isSelected()));
        addActionListener(event -> {
            String board = BoardDialog.chooseBoard(this, client, mapName.getText().trim());
            if (board != null) {
                mapName.setText(board);
            }
        });
    }
}
