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

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

import io.sentry.Hint;
import io.sentry.Sentry;
import io.sentry.SentryEvent;
import io.sentry.SentryOptions;
import io.sentry.SpanContext;
import io.sentry.protocol.SentryException;
import io.sentry.protocol.SentrySpan;
import io.sentry.protocol.SentryTransaction;
import megamek.codeUtilities.MathUtility;
import megamek.logging.MMLogger;

/**
 * Sends the errors of a program to Sentry (<a href="https://sentry.io">sentry.io</a>), if its operator has switched this
 * on in the file {@value #SETTINGS_FILE} in the folder of the program. MegaMek's {@link MMLogger} passes every logged
 * exception on to Sentry, which ignores it until {@link #start(String, String)} was called.
 * <p>
 * Sentry is an outside company. Only the exceptions are sent, with the version of the program and of its system, and
 * without the names of threads, computers and users. {@link #removePrivateData(String)} cleans their texts, but cannot
 * recognize the names of players.
 * <p>
 * If the settings have a {@value #TRACES_SETTING}, {@link PerformanceTrace} also reports how long parts of the program
 * take.
 */
public final class ErrorReporting {
    /** The file with the settings {@code enabled} and {@code dsn}, relative to the folder of the program. */
    public static final String SETTINGS_FILE = "sentry.properties";
    /** The setting for the share of measurements that is sent, from 0 (none) to 1 (all). */
    static final String TRACES_SETTING = "traces-sample-rate";

    private static final MMLogger LOGGER = MMLogger.create(ErrorReporting.class);

    private static final int LONGEST_TEXT = 500;
    private static final String REMOVED_TEXT = "[text removed]";
    /** Texts with one of these words can hold a password. */
    private static final Pattern SECRET = Pattern.compile("passw|sign_?-?on|login|register|enroll",
          Pattern.CASE_INSENSITIVE);
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern IP_4 = Pattern.compile("(?<!\\d)\\d{1,3}(?:\\.\\d{1,3}){3}(?!\\d)");
    private static final Pattern IP_6 = Pattern.compile(
          "(?<![\\w:])(?:[0-9a-f]{0,4}:){2,7}[0-9a-f]{0,4}(?![\\w:])", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOME_FOLDER = Pattern.compile("([\\\\/](?:Users|home)[\\\\/])[^\\\\/\\r\\n:\"']+",
          Pattern.CASE_INSENSITIVE);

    /**
     * What the settings file says.
     *
     * @param dsn              the address to which reports are sent, or an empty text if nothing is reported
     * @param tracesSampleRate the share of measurements that is sent, or {@code null} if nothing is measured
     */
    record Settings(String dsn, Double tracesSampleRate) {
        private static final Settings OFF = new Settings("", null);
    }

    private ErrorReporting() {}

    /**
     * Switches the reports on if the settings file in the current folder says so. Problems with the settings or with
     * Sentry are logged and never keep the program from starting.
     *
     * @param program the name of the program, for example {@code mekwars-server}
     * @param version the version of the program
     *
     * @return {@code true} if errors are reported from now on
     */
    public static boolean start(String program, String version) {
        return start(Path.of(SETTINGS_FILE), program, version);
    }

    static boolean start(Path settingsFile, String program, String version) {
        Settings settings = readSettings(settingsFile);
        if (settings.dsn().isEmpty()) {
            return false;
        }

        try {
            Sentry.init(options -> configure(options, settings, program, version));
        } catch (Exception ex) {
            // the message can contain the address, which does not belong into a log
            LOGGER.warn("Errors are not reported to Sentry. Check the dsn in {}: {}",
                  SETTINGS_FILE,
                  ex.getClass().getSimpleName());
            return false;
        }
        LOGGER.info("Errors of this program are reported to Sentry. To stop this, set enabled=false in {}.",
              SETTINGS_FILE);
        return true;
    }

    static Settings readSettings(Path settingsFile) {
        if (!Files.exists(settingsFile)) {
            return Settings.OFF;
        }

        Properties settings = new Properties();
        try (Reader reader = Files.newBufferedReader(settingsFile, StandardCharsets.UTF_8)) {
            settings.load(reader);
        } catch (IOException | IllegalArgumentException ex) {
            LOGGER.warn("{} cannot be read. Errors are not reported to Sentry.", settingsFile);
            return Settings.OFF;
        }

        if (!Boolean.parseBoolean(settings.getProperty("enabled", "false").trim())) {
            return Settings.OFF;
        }
        String dsn = settings.getProperty("dsn", "").trim();
        if (dsn.isEmpty()) {
            LOGGER.warn("{} has no dsn. Errors are not reported to Sentry.", settingsFile);
        }
        return new Settings(dsn, readTracesSampleRate(settings.getProperty(TRACES_SETTING, "")));
    }

    private static Double readTracesSampleRate(String text) {
        double rate = MathUtility.parseDouble(text.trim(), 0.0);
        boolean isUsable = (rate > 0) && (rate <= 1);
        return isUsable ? rate : null;
    }

    /** Sets what Sentry may send: errors and measurements only, and nothing about persons and computers. */
    static void configure(SentryOptions options, Settings settings, String program, String version) {
        ErrorReportLimit limit = new ErrorReportLimit(System::currentTimeMillis);
        options.setDsn(settings.dsn());
        options.setRelease(program + "@" + version);
        options.setEnvironment("production");
        options.addInAppInclude("mekwars");
        options.addInAppInclude("megamek");

        // only the settings file of MekWars counts, not the environment
        options.setEnableExternalConfiguration(false);
        options.setSendDefaultPii(false);
        options.setAttachServerName(false);
        options.setServerName(program);
        options.setAttachThreads(false);
        options.setMaxBreadcrumbs(0);
        options.setTracesSampleRate(settings.tracesSampleRate());
        options.setEnableAutoSessionTracking(false);
        options.setSendClientReports(false);
        options.setBeforeSend((event, hint) -> filter(event, hint, limit));
        options.setBeforeSendTransaction((transaction, hint) -> filter(transaction));
    }

    /** Sentry adds the names of threads to measurements, and they contain those of players. */
    private static SentryTransaction filter(SentryTransaction transaction) {
        transaction.setUser(null);
        transaction.setBreadcrumbs(null);
        transaction.setExtras(null);
        SpanContext trace = transaction.getContexts().getTrace();
        if (trace != null) {
            trace.getData().clear();
        }
        for (SentrySpan span : transaction.getSpans()) {
            span.setData(null);
        }
        return transaction;
    }

    /**
     * @return the event without private data, or {@code null} if it must not be sent
     */
    private static SentryEvent filter(SentryEvent event, Hint hint, ErrorReportLimit limit) {
        List<SentryException> exceptions = event.getExceptions();
        boolean hasException = (exceptions != null) && !exceptions.isEmpty();
        if (!hasException || !limit.allows(event.getThrowable())) {
            return null;
        }

        for (SentryException exception : exceptions) {
            exception.setValue(removePrivateData(exception.getValue()));
        }
        hint.clearAttachments();
        event.setMessage(null);
        event.setUser(null);
        event.setRequest(null);
        // the names of threads contain those of players
        event.setThreads(null);
        event.getContexts().remove(SpanContext.TYPE);
        event.setBreadcrumbs(null);
        event.setExtras(null);
        return event;
    }

    /**
     * Removes addresses, user names in folder names, and every text that can hold a password.
     *
     * @param text the text of an exception, or {@code null}
     *
     * @return the text that may be sent, or {@code null} if there was none
     */
    public static String removePrivateData(String text) {
        if (text == null) {
            return null;
        }
        if (SECRET.matcher(text).find()) {
            return REMOVED_TEXT;
        }

        String result = EMAIL.matcher(text).replaceAll("[email]");
        result = IP_4.matcher(result).replaceAll("[address]");
        result = IP_6.matcher(result).replaceAll("[address]");
        result = HOME_FOLDER.matcher(result).replaceAll("$1[user]");
        return (result.length() > LONGEST_TEXT) ? result.substring(0, LONGEST_TEXT) + "..." : result;
    }
}
