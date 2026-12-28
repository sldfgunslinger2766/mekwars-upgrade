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

package mekwars.tracker;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the reports that the tracker stores, the page it writes and the removal of old records. */
class MWTrackerTest {
    /** Ends the endless loops of the page and purge threads. */
    private static final class Stop extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    @TempDir
    private Path folder;

    private Path info;
    private Path records;
    private final MWTracker tracker = mock(MWTracker.class, CALLS_REAL_METHODS);

    @BeforeEach
    void setUp() throws Exception {
        info = Files.createDirectory(folder.resolve("info"));
        records = Files.createDirectory(folder.resolve("records"));
        set("infoFilePath", info + File.separator);
        set("recordFilePath", records + File.separator);
        set("outputPath", folder + File.separator);
        set("processingThreads", new Vector<Thread>());
        set("purgingThreads", new Vector<Thread>());
        set("htmlThreads", new Vector<Thread>());
        set("oneWeek", 7 * 24 * 60 * 60 * 1000);
        doNothing().when(tracker).addToLog(anyString());
    }

    private void set(String name, Object value) throws ReflectiveOperationException {
        Field field = MWTracker.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(tracker, value);
    }

    /** Handles one report, as if it came over the network. */
    private void receive(String line) throws IOException {
        Socket socket = mock(Socket.class);
        when(socket.getInputStream()).thenReturn(new ByteArrayInputStream((line + "\n").getBytes()));
        new MWTracker.ProcessingThread(socket, tracker).run();
    }

    private String page() throws IOException {
        doThrow(new Stop()).when(tracker).addToLog("- removed blocking entry");
        MWTracker.HTMLGenerationThread thread = tracker.new HTMLGenerationThread(tracker);
        assertThrows(Stop.class, thread::run);
        return Files.readString(folder.resolve("mwtrackerindex.html"));
    }

    private static String record(Duration age, int players, int running, int finished) {
        return (System.currentTimeMillis() - age.toMillis()) + "%" + players + "%" + running + "%" + finished + "%";
    }

    private static String cell(String content) {
        return "<td STYLE=\"text-align: center;\">" + content + "</td>";
    }

    @Test
    void aServerStartWritesItsInformation() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");
        receive("SS%Alpha%http://b%1.1%More fun");

        assertEquals(List.of("Alpha", "http://b", "1.1", "More fun"),
              Files.readAllLines(info.resolve("Alpha_info.txt")));
        assertFalse(tracker.isProcessing());
    }

    @Test
    void reportsAreAppendedToTheRecords() throws IOException {
        receive("PH%Alpha%8%2%1");
        receive("PH%Alpha%3%1%0");

        List<String> lines = Files.readAllLines(records.resolve("Alpha_record.txt"));
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).endsWith("%8%2%1%"), lines.get(0));
        assertTrue(lines.get(1).endsWith("%3%1%0%"), lines.get(1));
    }

    @Test
    void updatesKeepTheNameAndVersion() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");

        receive("UI%Alpha%http://b%New");

        assertEquals(List.of("Alpha", "http://b", "1.0", "New"), Files.readAllLines(info.resolve("Alpha_info.txt")));
    }

    @Test
    void namesCannotLeadOutOfTheFolder() throws IOException {
        receive("SS%../outside%http://a%1.0%Fun");

        try (var files = Files.list(info)) {
            assertEquals(1, files.count());
        }
        assertFalse(Files.exists(folder.resolve("outside_info.txt")));
    }

    @Test
    void emptyReportsAreIgnored() throws IOException {
        receive("");

        assertFalse(tracker.isProcessing());
    }

    @Test
    void anIncompleteReportDoesNotStayInProgress() {
        assertDoesNotThrow(() -> receive("PH%Alpha%1"));

        assertFalse(tracker.isProcessing());
    }

    @Test
    void thePageSaysSoIfNoServerIsKnown() throws IOException {
        assertEquals("No Tracked Servers At This Time.", page().trim());
        assertFalse(tracker.isGeneratingHTML());
    }

    @Test
    void serversWithoutReportsShowOnlyTheirInformation() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");

        String page = page();

        assertTrue(page.contains("<a href=\"http://a\">Alpha</a>"));
        assertTrue(page.contains(cell("Fun") + cell("Info Only")));
    }

    @Test
    void thePageShowsTheNumbersOfTheLastWeek() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");
        Files.write(records.resolve("Alpha_record.txt"), List.of(
              record(Duration.ofDays(8), 99, 9, 50),
              record(Duration.ofDays(2), 12, 3, 4),
              record(Duration.ofMinutes(1), 5, 1, 2)));

        String page = page();

        // current players and games, most players, finished games, description, age of the last report
        assertTrue(page.contains(cell("5") + cell("1") + cell("12") + cell("6") + cell("Fun") + cell("1m ago")),
              page);
    }

    @Test
    void silentServersHaveNoCurrentNumbers() throws IOException {
        receive("SS%Alpha%http://a%1.0%Fun");
        Files.write(records.resolve("Alpha_record.txt"), List.of(record(Duration.ofHours(26), 5, 1, 2)));

        String page = page();

        assertTrue(page.contains(cell("N/A") + cell("N/A") + cell("5") + cell("2") + cell("Fun")
                                       + cell("1d 2h 0m ago")), page);
    }

    @Test
    void textOfServersIsEscaped() throws IOException {
        receive("SS%Alpha%http://a%<script>1</script>%<script>alert(1)</script>");
        assertFalse(page().contains("<script>"));

        // the page has other rows for servers with recent and with old reports
        receive("PH%Alpha%5%1%2");
        assertFalse(page().contains("<script>"));
        Files.write(records.resolve("Alpha_record.txt"), List.of(record(Duration.ofHours(26), 5, 1, 2)));
        assertFalse(page().contains("<script>"));
    }

    @Test
    void recordsOlderThanAWeekArePurged() throws IOException {
        String recent = record(Duration.ofDays(6), 1, 1, 1);
        Files.write(records.resolve("Alpha_record.txt"), List.of(record(Duration.ofDays(8), 2, 2, 2), recent));
        Files.write(records.resolve("Beta_record.txt"), List.of(record(Duration.ofDays(30), 2, 2, 2)));
        AtomicInteger rounds = new AtomicInteger();
        doAnswer(call -> {
            if (rounds.incrementAndGet() > 1) {
                throw new Stop();
            }
            // ends the wait after the purge
            Thread.currentThread().interrupt();
            return false;
        }).when(tracker).isProcessing();
        MWTracker.PurgeThread purge = new MWTracker.PurgeThread(tracker);

        // ends the wait before the first purge
        Thread.currentThread().interrupt();
        assertThrows(Stop.class, purge::run);

        assertEquals(List.of(recent), Files.readAllLines(records.resolve("Alpha_record.txt")));
        try (var files = Files.list(records)) {
            assertEquals(1, files.count());
        }
    }
}
