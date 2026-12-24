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

package mekwars.server.campaign.commands;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

/**
 * @author urgru
 *       <p>
 *       private thread. simple minactivetime wait which runs a checkattack for the activating player.
 */
class CheckAttackThread extends Thread {
    private static final MMLogger LOGGER = MMLogger.create(CheckAttackThread.class);

    // vars
    mekwars.server.campaign.SPlayer p;
    long duration;

    public CheckAttackThread(mekwars.server.campaign.SPlayer p, int duration) {
        super("ActivationThread-" + p.getName());
        this.duration = duration; // set length when thread is spun
        this.p = p;
    }

    @Override
    public synchronized void run() {
        try {
            wait(duration + 250);// buffer by a quarter second

            // make sure the player is still active (hasnt logged out,
            // been forcedeactivated, attacked or joined a game).
            if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
                CheckAttackCommand ca = new CheckAttackCommand();
                CampaignMain.campaignMain.toUser("<br>You have arrived on the front lines!", p.getName(), true);
                ca.process(new java.util.StringTokenizer(""), p.getName());
            }
            p.leechCount = 0;
            // ran once. kill the thread by returning.
            return;
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }
    }// end run()
}// end CheckAttackThread
