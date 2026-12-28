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

package mekwars.hpgnet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ConcurrentModificationException;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the reports of servers that the tracker receives, and the removal of silent servers. */
class HPGThreadTest {
    @TempDir
    private Path folder;

    private HPGNet tracker;

    @BeforeEach
    void setUp() {
        tracker = TestTracker.in(folder);
        doNothing().when(tracker).generateHTML();
    }

    /** Handles one report, as if it came over the network. */
    private void receive(String line) throws IOException {
        Socket socket = mock(Socket.class);
        when(socket.getInputStream()).thenReturn(new ByteArrayInputStream((line + "\n").getBytes()));
        new HPGProcessingThread(socket, tracker).run();
    }

    @Test
    void aServerSignsOn() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");

        HPGSubscriber subscriber = tracker.getSubscriber("Alpha");
        assertEquals("http://a", subscriber.getUrl());
        assertEquals("1.0", subscriber.getMWVersion());
        assertEquals("Fun", subscriber.getDescription());
        assertTrue(Files.exists(folder.resolve("Alpha.dat")));
        assertTrue(tracker.getProcessingThreads().isEmpty());
        verify(tracker).generateHTML();
    }

    @Test
    void reportsOfPlayersAndGamesAreCounted() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");
        receive("PH%Alpha%8%2%1");
        receive("PH%alpha%3%1%2");

        HPGSubscriber subscriber = tracker.getSubscriber("Alpha");
        assertEquals(3, subscriber.getCurrentPlayers());
        assertEquals(8, subscriber.getMaxPlayers());
        assertEquals(3, subscriber.getTotalGames());
        assertEquals(1, tracker.getSubscribers().size());
    }

    @Test
    void emptyAndUnknownReportsAddNothing() throws IOException {
        receive("");
        receive("XX%Alpha");

        assertTrue(tracker.getSubscribers().isEmpty());
        assertTrue(tracker.getProcessingThreads().isEmpty());
    }

    @Test
    void updatedInformationReachesThePage() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");

        receive("UI%Alpha%http://b%1.1%New");

        String row = tracker.getSubscriber("Alpha").getTrackerEntry();
        assertTrue(row.contains("http://b") && row.contains("New"), row);
    }

    @Test
    void anIncompleteReportDoesNotStayInProgress() {
        assertDoesNotThrow(() -> receive("PH%Alpha%1"));

        assertFalse(tracker.isProcessing());
    }

    private HPGSubscriber silentSince(String name, int days) {
        HPGSubscriber subscriber = TestTracker.subscriber(tracker, name);
        subscriber.setLastUpdated(Date.from(Instant.now().minus(Duration.ofDays(days))));
        tracker.registerNewSubscriber(subscriber);
        return subscriber;
    }

    private static void waitFor(java.util.function.BooleanSupplier condition) throws InterruptedException {
        long end = System.currentTimeMillis() + 5_000;
        while (!condition.getAsBoolean() && (System.currentTimeMillis() < end)) {
            Thread.sleep(10);
        }
    }

    @Test
    void silentServersArePurged() throws InterruptedException {
        silentSince("Old", 40);
        silentSince("New", 1);
        HPGPurgeThread purge = new HPGPurgeThread(tracker);
        purge.setDaemon(true);
        purge.start();

        // an interrupt ends the wait of ten minutes before the purge
        purge.interrupt();
        waitFor(() -> !Files.exists(folder.resolve("Old.dat")));

        assertNull(tracker.getSubscriber("Old"));
        assertNotNull(tracker.getSubscriber("New"));
        assertFalse(Files.exists(folder.resolve("Old.dat")));
    }

    @Test
    void purgingIsRepeated() throws InterruptedException {
        silentSince("Old", 40);
        HPGPurgeThread purge = new HPGPurgeThread(tracker);
        purge.setDaemon(true);
        purge.start();
        purge.interrupt();
        waitFor(() -> !Files.exists(folder.resolve("Old.dat")));

        // end the wait between two purges
        purge.interrupt();
        purge.join(1_000);

        assertTrue(purge.isAlive());
    }

    @Test
    void theFirstReportOfAnUnknownServerCounts() throws IOException {
        receive("PH%Beta%7%2%1");

        HPGSubscriber subscriber = tracker.getSubscriber("Beta");
        assertEquals(7, subscriber.getMaxPlayers());
        assertEquals(2, subscriber.getMaxGames());
        assertEquals(1, subscriber.getTotalGames());
    }

    @Test
    void theSecondPurgeRemovesServersToo() throws InterruptedException {
        silentSince("Old", 40);
        HPGPurgeThread purge = startPurge();
        waitFor(() -> !Files.exists(folder.resolve("Old.dat")));
        silentSince("Older", 50);

        // end the wait between two purges
        purge.interrupt();
        waitFor(() -> !Files.exists(folder.resolve("Older.dat")));

        assertNull(tracker.getSubscriber("Older"));
    }

    @Test
    void aPurgeRenewsTheWarningsOnThePage() throws InterruptedException {
        HPGSubscriber quiet = silentSince("Quiet", 20);

        startPurge();

        verify(tracker, timeout(5_000)).generateHTML();
        assertTrue(quiet.getTrackerEntry().startsWith("<tr class='yellow'>"), quiet.getTrackerEntry());
        assertTrue(Files.exists(folder.resolve("Quiet.dat")));
    }

    @Test
    void aFailedPurgeDoesNotBlockReportsOrLaterPurges() throws InterruptedException {
        doThrow(new ConcurrentModificationException()).when(tracker).generateHTML();

        HPGPurgeThread purge = startPurge();
        verify(tracker, timeout(5_000)).generateHTML();
        waitFor(() -> !tracker.isPurging());

        assertFalse(tracker.isPurging());
        purge.interrupt();
        verify(tracker, timeout(5_000).times(2)).generateHTML();
    }

    /** Starts the purge thread and ends its wait of ten minutes before the first purge. */
    private HPGPurgeThread startPurge() {
        HPGPurgeThread purge = new HPGPurgeThread(tracker);
        purge.setDaemon(true);
        purge.start();
        purge.interrupt();
        return purge;
    }

    @Test
    void aServerCanChangeTheCapitalLettersOfItsName() throws IOException {
        receive("SS%Beta%http://b%1.0%Fun");
        receive("SS%Alpha%http://a%1.0%Fun");

        receive("PH%alpha%3%1%2");

        HPGSubscriber subscriber = tracker.getSubscriber("Alpha");
        assertEquals("alpha", subscriber.getName());
        assertEquals("alpha", tracker.getSubscribers().last().getName(), "the list is sorted by the new name");
        try (var files = Files.list(folder)) {
            assertEquals(java.util.List.of("Beta.dat", "alpha.dat"),
                  files.map(file -> file.getFileName().toString()).sorted().toList());
        }
        tracker.delete(subscriber);
        assertEquals(1, tracker.getSubscribers().size());
    }
}
