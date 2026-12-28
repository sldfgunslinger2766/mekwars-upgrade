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

package mekwars.server.campaign.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.Random;

import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.util.scheduler.EndChristmasJob;
import mekwars.server.campaign.util.scheduler.MWScheduler;
import mekwars.server.campaign.util.scheduler.StartChristmasJob;
import mekwars.server.campaign.util.scheduler.UserActivityComponentsJob;
import mekwars.server.campaign.util.scheduler.UserActivityInfluenceJob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.TriggerKey;
import org.quartz.impl.StdSchedulerFactory;

/** Tests the presents at Christmas, and what active players get from time to time. */
class ChristmasAndSchedulerTest {
    private static final Path RECIPIENTS = Path.of("campaign", "giftRecipients.txt");

    private final SHouse house = mock(SHouse.class);
    private final Properties saved = new Properties();
    private TestCampaign campaign;
    private SPlayer hanse;

    @BeforeEach
    void createPlayer() throws IOException {
        Files.createDirectories(RECIPIENTS.getParent());
        Files.deleteIfExists(RECIPIENTS);
        campaign = new TestCampaign().set("Celebrate_Christmas", true).set("Christmas_ManuallyStarted", false)
                         .set("Christmas_List", "Atlas.mtf$Locust.mtf").set("Christmas_Units_X", 3)
                         .set("Christmas_Units_Method_OneOfEach", false).set("Christmas_Units_Method_XOfEach", false)
                         .set("Christmas_Units_Method_XTotal", false);
        setSeason(-1, 1);
        doReturn(saved).when(campaign.main()).getConfig();
        doReturn(new Random(1)).when(campaign.main()).getRandom();
        when(house.getConfig(anyString())).thenReturn("0");
        hanse = campaign.mockPlayer("Hanse", house);
    }

    @AfterEach
    void restoreCampaign() throws IOException {
        campaign.close();
        Files.deleteIfExists(RECIPIENTS);
    }

    @Test
    void seasonDependsOnTheDate() {
        assertTrue(new ChristmasHandler().isItChristmas());
        setSeason(1, 2);
        assertFalse(new ChristmasHandler().isItChristmas());
        campaign.set("Christmas_ManuallyStarted", true);
        assertTrue(new ChristmasHandler().isItChristmas());
        campaign.set("Celebrate_Christmas", false);
        assertFalse(new ChristmasHandler().isItChristmas());
    }

    @Test
    void presentsAreGivenOnce() throws IOException {
        campaign.set("Christmas_Units_Method_OneOfEach", true);
        ChristmasHandler handler = new ChristmasHandler();
        assertFalse(handler.userHasReceivedGifts("Hanse"));

        assertEquals(2, countPresents(handler));

        assertTrue(handler.userHasReceivedGifts("HANSE"));
        assertEquals(List.of("hanse"), Files.readAllLines(RECIPIENTS));
        assertTrue(new ChristmasHandler().userHasReceivedGifts("Hanse"), "after a restart");

        handler.endChristmas();
        assertFalse(handler.isItChristmas());
        assertFalse(Files.exists(RECIPIENTS));
        assertEquals("false", saved.getProperty("Christmas_ManuallyStarted"));
    }

    @Test
    void numberOfPresentsDependsOnTheMethod() {
        campaign.set("Christmas_Units_Method_XOfEach", true);
        assertEquals(6, countPresents(new ChristmasHandler()));
        campaign.set("Christmas_Units_Method_XOfEach", false).set("Christmas_Units_Method_XTotal", true);
        assertEquals(3, countPresents(new ChristmasHandler()));
    }

    @Test
    void newPlayersGetNoPresents() {
        when(house.isNewbieHouse()).thenReturn(true);

        assertTrue(new ChristmasHandler().userHasReceivedGifts("Hanse"));
    }

    @Test
    void activePlayersCountForProduction() throws Exception {
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        new UserActivityComponentsJob().execute(context());
        verify(house, never()).addActivityPP(anyDouble());

        when(hanse.getWeightedArmyNumber()).thenReturn(1.5);
        new UserActivityComponentsJob().execute(context());
        verify(house).addActivityPP(1.5);

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        new UserActivityComponentsJob().execute(context());
        verify(house, times(1)).addActivityPP(anyDouble());
    }

    @Test
    void operationSaysWhatAFightIsWorth() throws Exception {
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        when(hanse.getWeightedArmyNumber()).thenReturn(1.5);
        Properties values = new Properties();
        values.setProperty("CountGameForProduction", "2.5");
        ShortOperation battle = mock(ShortOperation.class);
        when(battle.getName()).thenReturn("Raid");
        when(campaign.operations().getShortOpForPlayer(hanse)).thenReturn(battle);
        when(campaign.operations().getOperation("Raid"))
              .thenReturn(new Operation("Raid", new DefaultOperation(), values));

        new UserActivityComponentsJob().execute(context());

        verify(house).addActivityPP(2.5);
    }

    @Test
    void influenceHasALimit() throws Exception {
        when(house.getConfig("InfluenceCeiling")).thenReturn("100");
        when(house.getConfig("BaseInfluence")).thenReturn("10");
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        when(hanse.getWeightedArmyNumber()).thenReturn(2.0);
        when(hanse.getInfluence()).thenReturn(100);

        new UserActivityInfluenceJob().execute(context());

        verify(hanse, never()).addInfluence(anyInt());
    }

    @Test
    void jobsOfAPlayerStartAndEnd() throws Exception {
        campaign.set("Scheduler_PlayerActivity_comps", 600).set("Scheduler_PlayerActivity_flu", 600);
        MWScheduler jobs = MWScheduler.getInstance();
        jobs.start();
        try {
            Scheduler scheduler = StdSchedulerFactory.getDefaultScheduler();
            TriggerKey production = new UserActivityComponentsJob().getKey("Hanse");
            TriggerKey influence = new UserActivityInfluenceJob().getKey("Hanse");

            jobs.activateUser("Hanse", 1.0, "Davion");
            jobs.activateUser("Hanse", 2.0, "Davion");
            assertTrue(scheduler.checkExists(production));
            assertTrue(scheduler.checkExists(influence));

            jobs.deactivateUser("Hanse");
            assertFalse(scheduler.checkExists(production));
            assertFalse(scheduler.checkExists(influence));
        } finally {
            jobs.shutdown();
        }
    }

    @Test
    void lastDayBelongsToTheSeason() {
        setSeason(-3, 0);

        assertTrue(new ChristmasHandler().isItChristmas());
    }

    private void setSeason(int firstDay, int lastDay) {
        LocalDate today = LocalDate.now();
        campaign.set("Christmas_StartDate", today.plusDays(firstDay)).set("Christmas_EndDate", today.plusDays(lastDay));
    }

    private int countPresents(ChristmasHandler handler) {
        SPlayer player = campaign.mockPlayer("Hanse", house);
        SUnit present = mock(SUnit.class);
        try (MockedStatic<SUnit> units = mockStatic(SUnit.class)) {
            units.when(() -> SUnit.create(anyString(), anyString(), anyInt(), anyInt(), any(), anyString()))
                  .thenReturn(present);
            handler.sendChristmasGifts(player);
            units.verify(() -> SUnit.create(anyString(), anyString(), anyInt(), anyInt(), any(), anyString()),
                  atLeastOnce());
        }
        return (int) mockingDetails(player).getInvocations().stream()
                           .filter(call -> call.getMethod().getName().equals("addUnit")).count();
    }

    private static JobExecutionContext context() {
        JobDetail job = JobBuilder.newJob(UserActivityComponentsJob.class).withIdentity("test")
                              .usingJobData(UserActivityComponentsJob.PLAYER_NAME, "Hanse").build();
        JobExecutionContext context = mock(JobExecutionContext.class);
        when(context.getJobDetail()).thenReturn(job);
        return context;
    }

    @Test
    void aSeasonThatIsOverDoesNotStartAgain() {
        try (MockedStatic<StartChristmasJob> start = mockStatic(StartChristmasJob.class);
              MockedStatic<EndChristmasJob> end = mockStatic(EndChristmasJob.class)) {
            setSeason(-5, -1);
            new ChristmasHandler().schedule();
            start.verify(StartChristmasJob::submit, never());
            end.verify(EndChristmasJob::submit);

            setSeason(-5, 0);
            new ChristmasHandler().schedule();
            start.verify(StartChristmasJob::submit);
        }
    }
}
