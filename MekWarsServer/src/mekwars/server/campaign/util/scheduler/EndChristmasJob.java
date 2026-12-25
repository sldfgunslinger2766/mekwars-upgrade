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

package mekwars.server.campaign.util.scheduler;

import static org.quartz.JobBuilder.newJob;
import static org.quartz.TriggerBuilder.newTrigger;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import org.quartz.Job;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Trigger;
import org.quartz.TriggerKey;

/**
 * Ends the Christmas season
 *
 * @author Spork
 * @version 2016.10.26
 */
public class EndChristmasJob implements Job {
    private static final MMLogger LOGGER = MMLogger.create(EndChristmasJob.class);
    public EndChristmasJob() {

    }

    /**
     * Get the StartChristmasJob into the scheduler
     */
    public static void submit() {
        JobDetail job = newJob(mekwars.server.campaign.util.scheduler.EndChristmasJob.class)
                              .withIdentity("EndChristmas", "ChristmasGroup")
                              .build();

        String endDateString = CampaignMain.campaignMain.getConfig("Christmas_EndDate") + " 23:59:59";
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd hh:mm:ss");

        java.util.Date date = new java.util.Date();
        try {
            date = sdf.parse(endDateString);
        } catch (java.text.ParseException e) {
            LOGGER.error(e, "");
        }

        Trigger trigger = newTrigger()
                                .withIdentity("endChristmasTrigger", "ChristmasGroup")
                                .startAt(date)
                                .build();

        MWScheduler.getInstance().scheduleJob(job, trigger);
    }

    /**
     * A method to stop execution of this job and remove it from the scheduler.  Called when rescheduling Christmas.
     *
     * @param userName
     */
    public static void stop() {
        TriggerKey key = new TriggerKey("endChristmasTrigger", "ChristmasGroup");
        MWScheduler.getInstance().unscheduleJob(key);
    }

    @Override
    public void execute(JobExecutionContext context)
          throws JobExecutionException {
        mekwars.server.campaign.util.ChristmasHandler.getInstance().endChristmas();
    }
}
