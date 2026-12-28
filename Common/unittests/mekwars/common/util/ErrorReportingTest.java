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

package mekwars.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringWriter;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import io.sentry.Hint;
import io.sentry.Sentry;
import io.sentry.SentryEnvelope;
import io.sentry.SentryEnvelopeItem;
import io.sentry.SentryOptions;
import io.sentry.transport.ITransport;
import io.sentry.transport.RateLimiter;
import megamek.logging.MMLogger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what leaves the computer when errors are reported. Nothing is really sent. */
class ErrorReportingTest {
    private static final MMLogger LOGGER = MMLogger.create(ErrorReportingTest.class);
    private static final String DSN = "https://0123456789abcdef0123456789abcdef@sentry.invalid/1";

    @TempDir
    private Path folder;

    @AfterEach
    void stopReports() {
        Sentry.close();
    }

    @Test
    void reportsAreOffWithoutSettings() throws IOException {
        assertFalse(ErrorReporting.start(folder.resolve("missing"), "mekwars-server", "1.0"));
        assertEquals("", readDsn(write("dsn=" + DSN)));
        assertEquals("", readDsn(write("enabled=false\ndsn=" + DSN)));
        assertEquals("", readDsn(write("enabled=true\ndsn=")));
        assertEquals(DSN, readDsn(write("enabled = true \ndsn = " + DSN + " ")));
        assertFalse(Sentry.isEnabled());
    }

    @Test
    void measurementsNeedAValidSetting() throws IOException {
        String on = "enabled=true\ndsn=" + DSN + "\n";
        assertNull(ErrorReporting.readSettings(write(on)).tracesSampleRate());
        assertNull(ErrorReporting.readSettings(write(on + "traces-sample-rate=0")).tracesSampleRate());
        assertNull(ErrorReporting.readSettings(write(on + "traces-sample-rate=2")).tracesSampleRate());
        assertNull(ErrorReporting.readSettings(write(on + "traces-sample-rate=many")).tracesSampleRate());
        assertEquals(0.1, ErrorReporting.readSettings(write(on + "traces-sample-rate=0.1")).tracesSampleRate());
    }

    @Test
    void measurementHasTheStepsButNoPrivateData() throws Exception {
        List<String> sent = startWithoutNetwork();

        Thread thread = new Thread(() -> {
            PerformanceTrace trace = PerformanceTrace.start("Start the client");
            trace.nextStep("Read the units");
            trace.nextStep("Connect to the server");
            trace.end();
        }, "ReaderThread Theodore");
        thread.start();
        thread.join();

        assertEquals(1, sent.size());
        String report = sent.getFirst();
        for (String expected : List.of("Start the client", "Read the units", "Connect to the server")) {
            assertTrue(report.contains(expected), expected);
        }
        for (String secret : List.of("Theodore", InetAddress.getLocalHost().getHostName(), "\"user\":")) {
            assertFalse(report.contains(secret), secret);
        }
    }

    @Test
    void measuringDoesNothingWhileReportsAreOff() {
        PerformanceTrace trace = PerformanceTrace.start("Start the client");
        trace.nextStep("Read the units");
        trace.end();

        assertFalse(Sentry.isEnabled());
    }

    @ParameterizedTest
    @ValueSource(strings = { "server-dist", "client-dist" })
    void suppliedSettingsAreOffAndHaveNoAddress(String template) throws IOException {
        Path supplied = Path.of(System.getProperty("mekwars.templates"), template, ErrorReporting.SETTINGS_FILE);

        String text = Files.readString(supplied);

        assertEquals("", readDsn(supplied));
        assertTrue(text.lines().anyMatch("enabled=false"::equals));
        assertTrue(text.lines().anyMatch("dsn="::equals), "the address of an account must not be published");
    }

    @Test
    void wrongAddressDoesNotStopTheProgram() throws IOException {
        assertFalse(ErrorReporting.start(write("enabled=true\ndsn=nonsense"), "mekwars-server", "1.0"));
    }

    @Test
    void loggedErrorIsReportedOnceAndWithoutPrivateData() throws Exception {
        List<String> sent = startWithoutNetwork();

        Thread thread = new Thread(() -> LOGGER.error(new IllegalStateException(
              "10.1.2.3 hanse@davion.example C:\\Users\\Hanse Davion\\mekwars\\data"), "Text of Melissa"),
              "ReaderThread Theodore");
        thread.start();
        thread.join();

        assertEquals(1, sent.size());
        String report = sent.getFirst();
        assertTrue(report.contains("IllegalStateException"));
        assertTrue(report.contains("mekwars-server@1.0"));
        assertTrue(report.contains("loggedErrorIsReportedOnceAndWithoutPrivateData"), "the place in the code");
        for (String secret : List.of("10.1.2.3", "davion.example", "Hanse", "Melissa", "Theodore",
              InetAddress.getLocalHost().getHostName(), "\"user\":", "\"breadcrumbs\":")) {
            assertFalse(report.contains(secret), secret);
        }
    }

    @Test
    void textsWithoutAnExceptionAreNotReported() {
        List<String> sent = startWithoutNetwork();

        Sentry.captureMessage("Hanse says hello");

        assertTrue(sent.isEmpty());
    }

    @Test
    void repeatedErrorIsReportedAFewTimes() {
        List<String> sent = startWithoutNetwork();

        for (int i = 0; i < 20; i++) {
            LOGGER.error(new IllegalStateException("again"), "");
        }

        assertEquals(ErrorReportLimit.SAME_ERROR_PER_HOUR, sent.size());
    }

    @Test
    void privateDataIsRemoved() {
        assertNull(ErrorReporting.removePrivateData(null));
        assertEquals("[text removed]", ErrorReporting.removePrivateData("/signon\tHanse\tsecret"));
        assertEquals("[text removed]", ErrorReporting.removePrivateData("Wrong Password: secret"));
        assertEquals("no route to /[address]:2350", ErrorReporting.removePrivateData("no route to /10.0.0.7:2350"));
        assertEquals("from [address]", ErrorReporting.removePrivateData("from fe80::1c2:3d4:5e6f"));
        assertEquals("/home/[user]/server", ErrorReporting.removePrivateData("/home/hanse/server"));
        assertEquals("Cannot invoke \"mekwars.server.SPlayer.getName()\" because \"p\" is null",
              ErrorReporting.removePrivateData(
                    "Cannot invoke \"mekwars.server.SPlayer.getName()\" because \"p\" is null"));
        assertEquals(503, ErrorReporting.removePrivateData("x".repeat(9000)).length());
    }

    @Test
    void limitsEndAfterAnHourAndADay() {
        AtomicLong time = new AtomicLong();
        ErrorReportLimit limit = new ErrorReportLimit(time::get);
        Exception repeated = new Exception();
        for (int i = 0; i < ErrorReportLimit.SAME_ERROR_PER_HOUR; i++) {
            assertTrue(limit.allows(repeated));
        }
        assertFalse(limit.allows(repeated));
        assertTrue(limit.allows(new Exception()), "another line of code");

        time.addAndGet(60 * 60 * 1000L);
        assertTrue(limit.allows(repeated));

        int allowed = 0;
        for (int hour = 0; hour < 22; hour++) {
            time.addAndGet(60 * 60 * 1000L);
            for (int i = 0; i < 5; i++) {
                allowed += limit.allows(repeated) ? 1 : 0;
            }
        }
        assertEquals(ErrorReportLimit.ERRORS_PER_DAY - 5, allowed);

        time.addAndGet(60 * 60 * 1000L);
        assertTrue(limit.allows(repeated), "a new day");
    }

    /** Starts the reports as a program does, and collects what would be sent. */
    private static List<String> startWithoutNetwork() {
        List<String> sent = new ArrayList<>();
        Sentry.init(options -> {
            ErrorReporting.configure(options, new ErrorReporting.Settings(DSN, 1.0), "mekwars-server", "1.0");
            options.setTransportFactory((transportOptions, details) -> new CollectingTransport(options, sent));
        });
        return sent;
    }

    private static String readDsn(Path settingsFile) {
        return ErrorReporting.readSettings(settingsFile).dsn();
    }

    private Path write(String text) throws IOException {
        return Files.writeString(folder.resolve(ErrorReporting.SETTINGS_FILE), text);
    }

    private record CollectingTransport(SentryOptions options, List<String> sent) implements ITransport {
        @Override
        public void send(SentryEnvelope envelope, Hint hint) {
            StringWriter text = new StringWriter();
            try {
                options.getSerializer().serialize(envelope.getHeader(), text);
                for (SentryEnvelopeItem item : envelope.getItems()) {
                    text.write(new String(item.getData(), StandardCharsets.UTF_8));
                }
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
            sent.add(text.toString());
        }

        @Override
        public void flush(long timeoutMillis) {}

        @Override
        public RateLimiter getRateLimiter() {
            return null;
        }

        @Override
        public void close(boolean isRestarting) {}

        @Override
        public void close() {}
    }
}
