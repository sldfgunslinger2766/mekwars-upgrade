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
 * MekWars - Copyright (C) 2013
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 *
 */
package mekwars.common.gui.dialogs.opviewer;


import java.io.Serial;
import javax.swing.JTextPane;

/**
 * A {@link JTextPane} that renders a single Operation's fully-substituted HTML content (as produced by
 * {@link OperationViewerDialog#getOpHTML(mekwars.common.campaign.operations.Operation)}) inside the
 * {@link OperationViewerDialog}. One instance is created per Operation the dialog knows about
 * (including the synthetic "Defaults" entry), and the dialog swaps which instance is visible when the
 * player changes the operation selector combo box.
 */
public class OpViewerOpPane extends JTextPane implements IOpViewerPane {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the pane and immediately loads the given HTML as its content.
     *
     * @param s complete HTML markup for this operation, ready to display
     */
    public OpViewerOpPane(String s) {
        super();
        setHTMLContents(s);
    }

    /**
     * Switches this pane's content type to {@code text/html} (so Swing's HTML renderer is used) and then
     * sets the text. The content type must be set before the text for the markup to be parsed as HTML
     * rather than shown as literal text.
     */
    @Override
    public void setHTMLContents(String s) {
        this.setContentType("text/html");
        this.setText(s);
    }

}
