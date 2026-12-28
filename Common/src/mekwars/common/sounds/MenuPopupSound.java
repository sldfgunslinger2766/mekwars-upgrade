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
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 * Original author Helge Richter (McWizard)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */
package mekwars.common.sounds;

import mekwars.common.campaign.clientutils.protocol.IClient;

/**
 * Swing {@link javax.swing.event.MenuListener} that plays a UI sound effect whenever the popup menu it's attached
 * to is opened, if the user has sound enabled in their client configuration.
 * <p>
 * This is the popup-menu counterpart to {@link MenuSound}; the two are kept as separate classes because popup
 * menus and regular menus are toggled and configured independently ({@code ENABLEMENUPOPUPSOUND} /
 * {@code SOUNDONMENUPOPUP} here vs. {@code ENABLEMENUSOUND} / {@code SOUNDONMENU} there).
 */
public class MenuPopupSound implements javax.swing.event.MenuListener {

    IClient client;

    /**
     * @param client the client whose configuration (sound enabled flag, sound file choice) and audio playback are
     *               used
     */
    public MenuPopupSound(IClient client) {
        this.client = client;
    }

    /** Plays the configured "popup menu opened" sound if {@code ENABLEMENUPOPUPSOUND} is set in the client config. */
    @Override
    public void menuSelected(javax.swing.event.MenuEvent arg0) {
        if (client.getConfig().isParam("ENABLEMENUPOPUPSOUND")) {
            client.doPlaySound(client.getConfigParam("SOUNDONMENUPOPUP"));
        }
    }

    /** No sound is played on menu close. */
    @Override
    public void menuDeselected(javax.swing.event.MenuEvent arg0) {
    }

    /** No sound is played when menu selection is cancelled. */
    @Override
    public void menuCanceled(javax.swing.event.MenuEvent arg0) {
    }

}
