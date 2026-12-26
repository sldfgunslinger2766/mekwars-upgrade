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
package mekwars.client;

import mekwars.common.gui.panels.PersonnelPanel;

class CRefreshGUI implements Runnable {
    private final MWClient mwClient;
    protected int mode = -1;

    public CRefreshGUI(MWClient mwClient, int tmode) {
        this.mwClient = mwClient;
        mode = tmode;
    }

    @Override
    public void run() {
        if (mwClient.MainFrame == null) {
            return;
        }// return if main frame not yet drawn (still fetching data)
        try {
            switch (mode) {
                case MWClient.REFRESH_USERLIST:
                    mwClient.MainFrame.getMainPanel().getUserListPanel().refresh();
                    break;
                case MWClient.REFRESH_PLAYER_PANEL:
                    mwClient.MainFrame.getMainPanel().getPlayerPanel().refresh();
                    break;
                case MWClient.REFRESH_BATTLE_TABLE:
                    mwClient.MainFrame.refreshBattleTable();
                    break;
                case MWClient.REFRESH_HQ_PANEL:
                    // first, because the player may have hidden the headquarters
                    PersonnelPanel personnelPanel = mwClient.MainFrame.getMainPanel().getPersonnelPanel();
                    if (personnelPanel != null) {
                        personnelPanel.refresh();
                    }
                    mwClient.MainFrame.getMainPanel().getHQPanel().refresh();
                    break;
                case MWClient.REFRESH_STATUS:
                    mwClient.MainFrame.changeStatus(mwClient.Status, mwClient.LastStatus);
                    break;
                case MWClient.REFRESH_BM_PANEL:
                    mwClient.MainFrame.getMainPanel().getBMPanel().refresh();
                    break;
            }
        } catch (Exception ex) {
            // do nothing
        }
    }
}
