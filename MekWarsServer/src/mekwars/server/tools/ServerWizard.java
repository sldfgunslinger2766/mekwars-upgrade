/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.server.tools;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import jakarta.annotation.Nullable;
import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.chaos.CampaignSystem;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.ChaosSetting;
import mekwars.common.util.RouterPorts;
import mekwars.common.util.UnitFileNames;
import mekwars.server.util.FirstAdministrator;
import mekwars.server.util.HomeNetwork;

/**
 * Sets up a new server: the work behind the window of the server creation wizard. It uses the generators and converters
 * of this package.
 * <p>
 * All files are made in a folder of their own. They replace those of the server only when everything is done, and the
 * replaced ones are kept, so that a failure changes nothing.
 */
final class ServerWizard {
    private static final MMLogger LOGGER = MMLogger.create(ServerWizard.class);

    /** The first and last game year for which MegaMek can make build tables. */
    static final int FIRST_YEAR = 2398;
    static final int LAST_YEAR = 3300;
    static final int DEFAULT_YEAR = 3025;
    static final String REPORT = "server-wizard-report.txt";

    /** All types of units. The generator makes no tables for types that nobody has in the game year. */
    static final List<Integer> ALL_TYPES =
          List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY, Unit.BATTLEARMOR, Unit.PROTOMEK, Unit.AERO);

    private static final int DEFAULT_SERVER_PORT = 2347;
    private static final int DEFAULT_DATA_PORT = 4867;
    private static final int LAST_PORT = 65535;
    private static final String DEFAULT_NAME = "ExampleTech";
    private static final int LONGEST_NAME = 60;
    /** These separate values in messages to the clients and the tracker, or are HTML. */
    private static final String UNSAFE_NAME = ".*[|#$%~<>&\"\\p{Cntrl}].*";

    private static final String DATA = "data";
    private static final String CAMPAIGN = "campaign";
    private static final String FACTIONS = "factions.xml";
    private static final String UNITS = "mekfiles";
    private static final String BUILD_TABLES = "buildtables";
    private static final String CAMPAIGN_CONFIG = "campaignconfig.txt";
    private static final String SERVER_CONFIG = "serverconfig.txt";
    private static final String CONQUEST = "operations/short/Conquest.txt";
    /**
     * Wins land from players in a battle, and from nobody without one. A free planet has 100 points, and the first planet
     * of a faction has 1000.
     */
    private static final String CONQUEST_OPERATION = """
          MinAttackerBV=0
          MaxAttackerBV=20000
          AttackerBaseConquestAmount=50
          AttackerAllowAgainstUnclaimedLand=true
          AttackerCostMoney=50
          """;
    private static final String WORK_FOLDER = "wizard-work";
    /** Holds the unpacked files of an old server for the time of the work. */
    private static final String OLD_FILES = "old-server";
    private static final String BACKUP_FOLDER = "wizard-backup";
    /** Shows that the wizard was used. It is in the campaign folder, so the wizard returns when that is deleted. */
    private static final String MARKER = "created-by-wizard.txt";

    /**
     * The settings that every server needs.
     *
     * @param name       the name that players see
     * @param serverPort the port for the connections of the players
     * @param dataPort   the port from which the clients get the map and other data
     * @param year       the game year
     * @param economy    the rules and money of the campaign, or {@code null} to keep those that the server has
     * @param opensPorts {@code true} to open the ports in the router of a home network with UPnP
     */
    record Settings(String name, int serverPort, int dataPort, int year, @Nullable Economy economy,
          boolean opensPorts) {

        /** Settings of a server that leaves the router alone. */
        Settings(String name, int serverPort, int dataPort, int year, @Nullable Economy economy) {
            this(name, serverPort, dataPort, year, economy, false);
        }

        /** The same without a choice of the economy. */
        Settings(String name, int serverPort, int dataPort, int year) {
            this(name, serverPort, dataPort, year, null);
        }

        /** @return what is wrong with these settings, or {@code null} if they can be used */
        @Nullable String findProblem() {
            if (name.isBlank() || (name.length() > LONGEST_NAME) || name.matches(UNSAFE_NAME)) {
                return FactionGeneratorMessages.get("wizard.error.name", LONGEST_NAME);
            }
            if (!isPort(serverPort) || !isPort(dataPort)) {
                return FactionGeneratorMessages.get("wizard.error.port", String.valueOf(LAST_PORT));
            }
            if (serverPort == dataPort) {
                return FactionGeneratorMessages.get("wizard.error.samePort");
            }
            if ((year < FIRST_YEAR) || (year > LAST_YEAR)) {
                return FactionGeneratorMessages.get("wizard.error.year", String.valueOf(FIRST_YEAR),
                      String.valueOf(LAST_YEAR));
            }
            return null;
        }

        /** @return the key of the text about the router in the summary and the report */
        String getRouterTextKey() {
            return opensPorts ? "wizard.report.router.open" : "wizard.report.router.manual";
        }

        private static boolean isPort(int number) {
            return (number > 0) && (number <= LAST_PORT);
        }
    }

    /**
     * The rules and money of a campaign.
     *
     * @param system         the system
     * @param warchestPoints the warchest points of a new player, which only the Chaos Campaign has
     * @param supportPoints  the support points of a new player, which Classic does not have
     */
    record Economy(CampaignSystem system, int warchestPoints, int supportPoints) {
        /** @return the settings of the server for this, with their values */
        Map<String, String> getSettings() {
            Map<String, String> settings = new LinkedHashMap<>();
            settings.put(ChaosSetting.CAMPAIGN_SYSTEM.getKey(), system.getKey());
            if (system == CampaignSystem.CHAOS_CAMPAIGN) {
                settings.put(ChaosSetting.CHAOS_START_WARCHEST_POINTS.getKey(), String.valueOf(warchestPoints));
                settings.put(ChaosSetting.CHAOS_START_SUPPORT_POINTS.getKey(), String.valueOf(supportPoints));
            } else if (system == CampaignSystem.MERCENARIES) {
                settings.put(ChaosSetting.MERCENARY_START_SUPPORT_POINTS.getKey(), String.valueOf(supportPoints));
            }
            return settings;
        }
    }

    /** What the new campaign starts with. */
    sealed interface Start permits Generated, OldServer, BlankSlate, Sandbox {}

    /**
     * A campaign with generated data. What is {@code null} is not generated; the server keeps the file that it has.
     *
     * @param factions  the factions
     * @param tables    the build tables
     * @param planets   the map
     * @param factories the factories on the map
     */
    record Generated(@Nullable FactionSelection factions, @Nullable Tables tables, @Nullable Planets planets,
          @Nullable Factories factories) implements Start {}

    /**
     * How to make the build tables.
     *
     * @param types         the types of units
     * @param hasVtols      {@code true} to have VTOLs among the vehicles
     * @param quality       the quality of units from factories
     * @param rewardQuality the quality of reward units
     */
    record Tables(List<Integer> types, boolean hasVtols, int quality, int rewardQuality) {}

    /**
     * How to make the map.
     *
     * @param maxDistance the greatest distance from Terra in light years
     * @param minWorlds   factions with fewer worlds are merged; this only counts if factions are generated too
     * @param keepHidden  {@code true} to keep worlds without a faction of the campaign as systems that players do not see
     */
    record Planets(int maxDistance, int minWorlds, boolean keepHidden) {}

    /**
     * How to make the factories.
     *
     * @param allYears     {@code true} to use units that are introduced after the game year too
     * @param infantry     where to put factories for infantry
     * @param removeOthers {@code true} to remove the factories that are on the map already
     */
    record Factories(boolean allYears, InfantryWorlds.Choice infantry, boolean removeOthers) {}

    /**
     * The campaign of an older server.
     *
     * @param folder       the folder of that server
     * @param keepSettings {@code true} to use its name, ports and year where it has them and to keep its
     *                     campaign system and first points, {@code false} for those of
     *                     the wizard
     */
    record OldServer(Path folder, boolean keepSettings) implements Start {}

    /** A campaign with the training faction and its planet, and nothing else. */
    record BlankSlate() implements Start {}

    /**
     * A campaign in which every player founds a faction and gets a planet for it. It has nothing of the known universe.
     *
     * @param replacementDelay the hours until a player without planets gets a new one, or -1 for never
     * @param protection       the hours for which nobody can attack a new faction, or 0
     * @param planets          the number of free planets that players can conquer
     * @param mostResources    the most that such a planet has, in percent of the first planet of a new faction
     * @param warehouses       the warehouses of the first planet of a new faction
     * @param factories        the numbers of factories on this planet by their settings, see {@link #getFactorySetting};
     *                         settings that are missing keep their values
     */
    record Sandbox(int replacementDelay, int protection, int planets, int mostResources, int warehouses,
          Map<String, Integer> factories) implements Start {}

    /**
     * @param weight the weight class
     * @param type   the type of unit
     *
     * @return the setting with the number of factories of this kind that a new faction gets
     */
    static String getFactorySetting(int weight, int type) {
        return "Starting" + Unit.getWeightClassDesc(weight) + Unit.getTypeClassDesc(type) + "Factory";
    }

    /**
     * Unit files that MegaMek does not have.
     *
     * @param folder       the folder of a server, or any other folder with unit files
     * @param isConverting {@code true} to save them in the current format of MegaMek, {@code false} to copy them
     */
    record CustomUnits(Path folder, boolean isConverting) {}

    /** Is told what the wizard does, and can stop it. */
    interface Progress {
        /**
         * @param text what the wizard does now
         */
        void start(String text);

        /** @return {@code true} to stop before the next step */
        boolean isCancelled();
    }

    /** Makes the build tables, see {@link BuildTableGeneratorMain#generate}. */
    interface TableMaker {
        String generate(BuildTableGeneratorMain.Options options) throws IOException;
    }

    private final Path server;
    private final Path serverData;
    private final Path work;
    private final Path data;
    private final Path units;
    private final TableMaker tableMaker;
    private final UnaryOperator<String> unitFinder;
    /** The names of the imported unit files. */
    private Set<String> newUnits = Set.of();
    private final StringBuilder report = new StringBuilder();
    private @Nullable FirstAdministrator administrator;
    /** The files and folders in {@code data} that are ready to replace those of the server. */
    private final Set<String> results = new HashSet<>();
    /** The files of old units with the files in which MegaMek has them now. */
    private Map<String, String> otherNames = Map.of();

    /**
     * @param server the folder of the server; MegaMek's data is always read from the current folder
     */
    ServerWizard(Path server) {
        this(server, FactoryCreatorMain.DEFAULT_UNITS, BuildTableGeneratorMain::generate,
              ServerWizard::findUnitFile);
    }

    /**
     * @param server     the folder of the server
     * @param units      the folder with the unit files
     * @param tableMaker makes the build tables
     * @param unitFinder finds the file of a unit of MegaMek by the name of the unit or by its file name, or {@code null}
     */
    ServerWizard(Path server, Path units, TableMaker tableMaker, UnaryOperator<String> unitFinder) {
        this.server = server.toAbsolutePath().normalize();
        this.serverData = this.server.resolve(DATA);
        this.work = this.server.resolve(WORK_FOLDER);
        this.data = work.resolve(DATA);
        this.units = units;
        this.tableMaker = tableMaker;
        this.unitFinder = unitFinder;
    }

    private static @Nullable String findUnitFile(String name) {
        MekSummary unit = MekSummaryCache.getInstance().getMek(name);
        return (unit == null) ? null : UnitFileNames.toFileName(unit);
    }

    /**
     * Saves the picture on the splash screen of the clients. The server is complete without it, so a problem only
     * appears in the report.
     *
     * @param picture the picture that the operator has chosen
     *
     * @return the line for the report
     */
    String saveSplashPicture(BufferedImage picture) {
        try {
            SplashPicture.save(picture, server);
            return FactionGeneratorMessages.get("wizard.splash.saved");
        } catch (IOException exception) {
            LOGGER.error(exception, "Could not save the picture of the splash screen");
            return FactionGeneratorMessages.get("wizard.splash.failed", SplashPicture.FILE);
        }
    }

    /**
     * @param server the folder of a server
     *
     * @return {@code true} if the server has not been set up yet: it has no saved campaign, and the wizard was not used
     */
    static boolean isFreshStart(Path server) {
        return !hasSavedCampaign(server) && Files.notExists(server.resolve(CAMPAIGN).resolve(MARKER));
    }

    /**
     * @param server the folder of a server
     *
     * @return {@code true} if there are saved factions or planets; the server then does not read the files for a new
     *       campaign
     */
    static boolean hasSavedCampaign(Path server) {
        return Stream.of("factions", "planets").anyMatch(
              name -> hasSavedFiles(server.resolve(CAMPAIGN).resolve(name)));
    }

    private static boolean hasSavedFiles(Path folder) {
        if (!Files.isDirectory(folder)) {
            return false;
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.anyMatch(file -> file.getFileName().toString().endsWith(".dat"));
        } catch (IOException exception) {
            // better no wizard than one that replaces a campaign
            return true;
        }
    }

    /**
     * Reads the settings that the server has now.
     *
     * @return the settings, with defaults for what is missing
     *
     * @throws IOException if a file cannot be read
     */
    Settings readSettings() throws IOException {
        return readSettings(SettingsFile.read(serverData.resolve(SERVER_CONFIG)),
              SettingsFile.read(serverData.resolve(CAMPAIGN_CONFIG)),
              new Settings(DEFAULT_NAME, DEFAULT_SERVER_PORT, DEFAULT_DATA_PORT, DEFAULT_YEAR));
    }

    /**
     * Reads the settings of an old server.
     *
     * @param old      the old server
     * @param defaults what to use for missing or invalid values
     *
     * @return the settings
     *
     * @throws IOException if a file cannot be read
     */
    static Settings readSettings(OldServerImport old, Settings defaults) throws IOException {
        return readSettings(old.readServerConfig(), old.readCampaignConfig(), defaults);
    }

    private static Settings readSettings(SettingsFile serverConfig, SettingsFile campaignConfig, Settings defaults) {
        // the players see the name in the settings of the campaign
        String name = campaignConfig.get("ServerName");
        if (name == null) {
            name = serverConfig.get("SERVERNAME");
        }
        if ((name == null) || (name.length() > LONGEST_NAME) || name.matches(UNSAFE_NAME)) {
            name = defaults.name();
        }
        String router = serverConfig.get(HomeNetwork.SETTING);
        return new Settings(name,
              orElse(serverConfig.getNumber("SERVERPORT", 1, LAST_PORT), defaults.serverPort()),
              orElse(serverConfig.getNumber("DATAPORT", 1, LAST_PORT), defaults.dataPort()),
              orElse(campaignConfig.getNumber("CampaignYear", FIRST_YEAR, LAST_YEAR), defaults.year()), null,
              (router == null) ? defaults.opensPorts() : RouterPorts.isOn(router));
    }

    /**
     * Names the player who becomes the administrator when they register. Call this before {@link #run}.
     *
     * @param administrator the administrator, or {@code null} if an old server brings its own
     */
    void setAdministrator(@Nullable FirstAdministrator administrator) {
        this.administrator = administrator;
    }

    /**
     * Reads the rules for money that the server has now.
     *
     * @return the rules, with defaults for what is missing
     *
     * @throws IOException if the file cannot be read
     */
    ChaosRules readChaosRules() throws IOException {
        SettingsFile campaignConfig = SettingsFile.read(serverData.resolve(CAMPAIGN_CONFIG));
        Map<String, String> defaults = new HashMap<>();
        for (ChaosSetting setting : ChaosSetting.values()) {
            defaults.put(setting.getKey(), setting.getDefaultValue());
        }
        return new ChaosRules(key -> {
            String value = campaignConfig.get(key);
            return (value == null) ? defaults.get(key) : value;
        });
    }

    private static int orElse(@Nullable Integer number, int other) {
        return (number == null) ? other : number;
    }

    /**
     * Finds what the operator should know before the work starts.
     *
     * @param settings the settings
     * @param start    what the campaign starts with
     * @param units    the unit files to import, or {@code null}
     *
     * @return the warnings; empty if there are none
     *
     * @throws IOException if a file cannot be read
     */
    List<String> findWarnings(Settings settings, Start start, @Nullable CustomUnits units) throws IOException {
        List<String> warnings = new ArrayList<>();
        if (start instanceof Generated generated) {
            List<String> kept = new ArrayList<>();
            addIfMissing(kept, generated.factions(), "wizard.step.factions");
            addIfMissing(kept, generated.tables(), "wizard.step.tables");
            addIfMissing(kept, generated.planets(), "wizard.step.planets");
            addIfMissing(kept, generated.factories(), "wizard.step.factories");
            int currentYear = readSettings().year();
            if (!kept.isEmpty() && (currentYear != settings.year())) {
                warnings.add(FactionGeneratorMessages.get("wizard.warning.year", String.join(", ", kept),
                      String.valueOf(currentYear)));
            }
            if ((generated.factions() != null) && (generated.planets() == null)) {
                warnings.add(FactionGeneratorMessages.get("wizard.warning.planets"));
            }
            if ((generated.factions() != null) && (generated.tables() == null)) {
                warnings.add(FactionGeneratorMessages.get("wizard.warning.tables"));
            }
        } else if (start instanceof OldServer old) {
            OldServerFiles files = OldServerFiles.find(old.folder());
            if (!files.hasCampaign()) {
                warnings.add(FactionGeneratorMessages.get("wizard.warning.noCampaign"));
            } else if (!files.findMissingParts().isEmpty()) {
                warnings.add(FactionGeneratorMessages.get("wizard.warning.incomplete",
                      String.join(", ", files.findMissingParts())));
            }
            if (units == null) {
                warnings.add(FactionGeneratorMessages.get("wizard.warning.units"));
            }
        }
        return warnings;
    }

    private static void addIfMissing(List<String> names, @Nullable Object step, String key) {
        if (step == null) {
            names.add(FactionGeneratorMessages.get(key));
        }
    }

    /**
     * Sets up the server.
     *
     * @param settings the settings
     * @param start    what the campaign starts with
     * @param units    the unit files to import, or {@code null}
     * @param progress is told about each step
     *
     * @return a report for the operator
     *
     * @throws IOException           if something failed; the server is then as it was before
     * @throws CancellationException if the operator stopped the wizard; the server is then as it was before
     */
    String run(Settings settings, Start start, @Nullable CustomUnits units, Progress progress) throws IOException {
        if (!isFreshStart(server)) {
            throw new IOException(FactionGeneratorMessages.get("wizard.error.notFresh"));
        }
        // from a run that was killed
        deleteTree(work);
        Files.createDirectories(data);
        try {
            Settings finalSettings = settings;
            if (units != null) {
                // before the build tables of an old server, which can have these units
                importUnits(units, progress);
            }
            switch (start) {
                case Generated generated -> generate(generated, settings.year(), progress);
                case OldServer old -> finalSettings = importServer(old, settings, progress);
                case BlankSlate blankSlate -> makeBlankSlate(settings.year(), progress);
                case Sandbox sandbox -> makeSandbox(sandbox, settings.year(), progress);
            }
            startStep(progress, "wizard.progress.install");
            writeSettings(finalSettings);
            if (administrator != null) {
                administrator.write(data);
                results.add(FirstAdministrator.FILE);
                addLine("wizard.report.administrator", administrator.name());
            }
            Files.writeString(data.resolve(REPORT), getReport(), StandardCharsets.UTF_8);
            results.add(REPORT);
            Path backup = install();
            if (!newUnits.isEmpty()) {
                // the server uses the same list of units when it starts now
                MekSummaryCache.refreshUnitData(false);
            }
            if (backup != null) {
                addLine("wizard.report.backup", backup);
                addToSavedReport(backup);
            }
            return getReport();
        } catch (IllegalArgumentException exception) {
            // the generators throw this for files without the expected content
            throw new IOException(exception.getMessage(), exception);
        } finally {
            deleteTree(work);
        }
    }

    /** The server is set up at this point, so a problem with the report is no reason to fail. */
    private void addToSavedReport(Path backup) {
        try {
            Files.writeString(serverData.resolve(REPORT), getReport(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            LOGGER.warn(exception, "The report does not name the folder with the replaced files, {}", backup);
        }
    }

    private void generate(Generated options, int year, Progress progress) throws IOException {
        stage(CAMPAIGN_CONFIG);
        SettingsFile config = SettingsFile.read(data.resolve(CAMPAIGN_CONFIG));
        config.set("AllowSinglePlayerFactions", "false");
        config.write(data.resolve(CAMPAIGN_CONFIG));
        if (options.factions() != null) {
            startStep(progress, (options.planets() == null) ? "wizard.progress.factions" : "wizard.progress.map");
            if (options.planets() == null) {
                // the generator compares the owners in it with the factions
                stage(MapGenerator.PLANETS);
            }
            FactionGeneratorMain.MapSettings map = null;
            if (options.planets() != null) {
                Planets planets = options.planets();
                map = new FactionGeneratorMain.MapSettings(planets.maxDistance(), planets.minWorlds(), serverData,
                      planets.keepHidden() && options.factions().hasOnlyOwnWorlds());
                addMapResults();
            }
            addReport(FactionGeneratorMain.generate(new FactionGeneratorMain.Options(year, options.factions(),
                  FactionGeneratorMain.DEFAULT_DATA, data.resolve(FACTIONS), true, map)), year);
            results.add(FACTIONS);
        } else {
            stage(FACTIONS);
            if (options.planets() != null) {
                startStep(progress, "wizard.progress.planets");
                generatePlanets(options.planets(), year);
            }
        }
        if (options.tables() != null) {
            startStep(progress, "wizard.progress.tables");
            generateTables(options.tables(), year);
        }
        if (options.factories() != null) {
            startStep(progress, "wizard.progress.factories");
            createFactories(options.factories(), year);
        }
    }

    private void addMapResults() {
        results.addAll(List.of(MapGenerator.PLANETS, MapGenerator.TERRAINS, MapGenerator.CLIMATES,
              MapGenerator.REPORT));
    }

    /** Makes a map for the factions that the server has. Their file does not change. */
    private void generatePlanets(Planets options, int year) throws IOException {
        List<GeneratedFaction> factions = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (BuildTableGenerator.CampaignFaction faction :
              BuildTableGeneratorMain.readFactions(data.resolve(FACTIONS))) {
            String key = MapGenerator.COLLECTIVE_ABBREVIATION.equals(faction.key())
                  ? MapGenerator.COLLECTIVE_FACTION : faction.key();
            if (!key.isEmpty() && keys.add(key)) {
                factions.add(new GeneratedFaction(key, faction.name(), "", false));
            }
        }
        MapGenerator.OtherWorlds otherWorlds = MapGenerator.OtherWorlds.LEAVE_OUT;
        if (keys.contains(MapGenerator.COLLECTIVE_FACTION)) {
            otherWorlds = MapGenerator.OtherWorlds.MERGE;
        } else if (options.keepHidden()) {
            otherWorlds = MapGenerator.OtherWorlds.HIDE;
        }
        MapGenerator.GeneratedMap map = MapGenerator.generate(CanonSystemReader.loadSystems(), factions,
              new MapGenerator.MapOptions(year, options.maxDistance(), 1, otherWorlds), serverData,
              readTrainingFaction());
        if (map.report().getWorldCount() == 0) {
            throw new IOException(FactionGeneratorMessages.get("wizard.error.noWorlds", String.valueOf(year)));
        }
        write(MapGenerator.PLANETS, map.planets());
        write(MapGenerator.TERRAINS, map.terrains());
        write(MapGenerator.CLIMATES, map.climates());
        write(MapGenerator.REPORT, map.report().write(year));
        addMapResults();
        addLine("report.map", map.report().getWorldCount(), serverData);
        addLine("report.details", serverData.resolve(MapGenerator.REPORT));
    }

    private void generateTables(Tables options, int year) throws IOException {
        Path tables = data.resolve(BUILD_TABLES);
        addReport(tableMaker.generate(new BuildTableGeneratorMain.Options(
              new BuildTableGenerator.Settings(year, options.types(), options.quality(), options.rewardQuality(),
                    BuildTableGeneratorMain.DEFAULT_TOTAL_WEIGHT), options.hasVtols(), data.resolve(FACTIONS), tables,
              true)), year);
        copyOtherTables(serverData.resolve(BUILD_TABLES), tables);
        List<String> brokenEntries = BuildTableGeneratorMain.findBrokenWelfareEntries(tables);
        if (!brokenEntries.isEmpty()) {
            addLine("unitTables.broken", String.join(", ", brokenEntries));
        }
        results.add(BUILD_TABLES);
    }

    /** Keeps the tables for welfare units, and the lists and folders that are not made by the generator. */
    private static void copyOtherTables(Path from, Path to) throws IOException {
        if (Files.notExists(from)) {
            return;
        }
        List<Path> files;
        try (Stream<Path> found = Files.walk(from)) {
            files = found.filter(Files::isRegularFile).toList();
        }
        for (Path file : files) {
            Path relative = from.relativize(file);
            boolean isGeneratedKind = (relative.getNameCount() == 2)
                  && BuildTableGeneratorMain.TABLE_FOLDERS.contains(relative.getName(0).toString())
                  && !file.getFileName().toString().endsWith(BuildTableGeneratorMain.WELFARE + ".txt");
            if (!isGeneratedKind) {
                Path copy = to.resolve(relative);
                Files.createDirectories(copy.getParent());
                Files.deleteIfExists(copy);
                Files.copy(file, copy);
            }
        }
    }

    private void createFactories(Factories options, int year) throws IOException {
        // the factories are only made where the founder has a build table
        if (Files.notExists(data.resolve(BUILD_TABLES)) && Files.exists(serverData.resolve(BUILD_TABLES))) {
            stage(BUILD_TABLES);
        }
        Path planets = data.resolve(MapGenerator.PLANETS);
        if (Files.notExists(planets)) {
            stage(MapGenerator.PLANETS);
        }
        // the creator keeps a copy of a file that it replaces, which is of no use here
        Path input = data.resolve("planets-without-factories.xml");
        Files.move(planets, input);
        addReport(FactoryCreatorMain.create(new FactoryCreatorMain.Options(year, units, data.resolve(FACTIONS), input,
              planets, options.allYears(), options.infantry(), options.removeOthers())), year);
        results.add(MapGenerator.PLANETS);
        results.add(FactoryCreatorMain.REPORT);
    }

    private void makeBlankSlate(int year, Progress progress) throws IOException {
        startStep(progress, "wizard.progress.blank");
        stage(CAMPAIGN_CONFIG);
        String trainingFaction = readTrainingFaction();
        writeEmptyCampaign(new PlanetWriter(Map.of(), new MapReport())
                                 .write(List.of(), List.of(), Map.of(), List.of(), trainingFaction));
        addLine("wizard.report.blank", trainingFaction, CanonSystemReader.TRAINING_WORLD);
        generateAllTables(year, progress);
    }

    private void makeSandbox(Sandbox options, int year, Progress progress) throws IOException {
        startStep(progress, "wizard.progress.sandbox");
        stage(CAMPAIGN_CONFIG);
        String trainingFaction = FactionGeneratorMessages.get("wizard.sandbox.trainingFaction");
        SettingsFile config = SettingsFile.read(data.resolve(CAMPAIGN_CONFIG));
        config.set("NewbieHouseName", trainingFaction);
        config.set("AllowSinglePlayerFactions", "true");
        // otherwise the first players would get the free planets
        config.set("NewFactionsGetNewPlanets", "true");
        config.set("ReplacementPlanetDelay", String.valueOf(options.replacementDelay()));
        config.set("NewFactionProtection", String.valueOf(options.protection()));
        config.set("StartingPlanetBays", String.valueOf(options.warehouses()));
        options.factories().forEach((setting, number) -> config.set(setting, String.valueOf(number)));
        config.write(data.resolve(CAMPAIGN_CONFIG));

        String trainingWorld = FactionGeneratorMessages.get("wizard.sandbox.trainingWorld");
        writeEmptyCampaign(PlanetWriter.writeSandbox(
              SandboxMap.create(options.planets(), options.mostResources(), options.warehouses(),
                    new Random()), trainingFaction,
              trainingWorld));
        addLine("wizard.report.sandbox", trainingFaction, trainingWorld, options.planets());

        // the supplied operations win no land
        if (Files.notExists(serverData.resolve(CONQUEST))) {
            Files.createDirectories(data.resolve(CONQUEST).getParent());
            write(CONQUEST, CONQUEST_OPERATION);
            results.add(CONQUEST);
            addLine("wizard.report.conquest", serverData.resolve(CONQUEST));
        }
        generateAllTables(year, progress);
    }

    /** Writes a campaign without factions, and with only the basic terrains and climates. */
    private void writeEmptyCampaign(String planets) throws IOException {
        // the server adds the training faction to every new campaign
        write(FACTIONS, FactionGenerator.toXml(List.of()));
        write(MapGenerator.PLANETS, planets);
        write(MapGenerator.TERRAINS, XmlText.replaceGenerated(read(MapGenerator.TERRAINS), "</MEGAMEKNETTERRAINDATA>",
              ""));
        write(MapGenerator.CLIMATES, XmlText.replaceGenerated(read(MapGenerator.CLIMATES), "</DOCUMENT>", ""));
        results.addAll(List.of(FACTIONS, MapGenerator.PLANETS, MapGenerator.TERRAINS, MapGenerator.CLIMATES));
    }

    private void generateAllTables(int year, Progress progress) throws IOException {
        // new players get their first units from the Common tables
        startStep(progress, "wizard.progress.tables");
        generateTables(new Tables(ALL_TYPES, false, UnitSource.ANY_QUALITY, UnitSource.BEST_QUALITY), year);
    }

    private void importUnits(CustomUnits options, Progress progress) throws IOException {
        startStep(progress, "wizard.progress.units");
        String problem = UnitImport.findProblem(options.folder(), server);
        if (problem != null) {
            throw new IOException(problem);
        }
        String folder = "custom";
        for (int number = 2; Files.exists(serverData.resolve(UNITS).resolve(folder)); number++) {
            folder = "custom" + number;
        }
        UnitImport.Result result = new UnitImport(units, unitFinder, options.isConverting(), progress::isCancelled)
                                         .run(options.folder(), data.resolve(UNITS).resolve(folder),
                                               serverData.resolve("mechfiles"), work.resolve(OLD_FILES));
        newUnits = result.files();
        otherNames = result.otherNames();
        addLine("wizard.report.units", newUnits.size(), options.folder().toAbsolutePath(), result.knownCount());
        if (!newUnits.isEmpty()) {
            results.add(UNITS + "/" + folder);
            addLine("wizard.report.unitFolder", serverData.resolve(UNITS).resolve(folder));
        }
        addList("wizard.report.units.unchanged", result.unchanged());
        addList("wizard.report.units.renamed", result.renamed());
        // the files of an archive are only unpacked for this run
        String scratch = work.resolve(OLD_FILES).toString();
        addList("wizard.report.units.unreadable", result.unreadable().stream()
                                                        .map(entry -> entry.replace(scratch,
                                                              options.folder().toString()))
                                                        .toList());
    }

    private void addList(String key, List<String> entries) {
        if (!entries.isEmpty()) {
            addLine(key, entries.size(), String.join("\n", entries));
        }
    }

    private Settings importServer(OldServer options, Settings settings, Progress progress) throws IOException {
        startStep(progress, "wizard.progress.copy");
        OldServerImport oldServer = new OldServerImport(options.folder());
        String problem = oldServer.findProblem(server);
        if (problem != null) {
            throw new IOException(problem);
        }
        OldServerImport.Copied copied = oldServer.copy(work, serverData, work.resolve(OLD_FILES));
        try (Stream<Path> files = Files.list(data)) {
            // the custom units are listed already, and the other units of the server must stay
            files.map(file -> file.getFileName().toString()).filter(name -> !name.equals(UNITS)).forEach(results::add);
        }
        OldServerFiles files = OldServerFiles.find(options.folder());
        addLine("wizard.report.copied", options.folder().toAbsolutePath(),
              String.join(", ", results.stream().sorted().toList()));
        if (!files.isServerFolder()) {
            files.getParts().values().forEach(part -> addLine("wizard.report.part", part.toAbsolutePath()));
        }
        if (files.hasCampaign()) {
            addLine("wizard.report.campaign", countFiles("factions"), countFiles("planets"), countFiles("players"));
            if (!files.findMissingParts().isEmpty()) {
                addLine("wizard.warning.incomplete", String.join(", ", files.findMissingParts()));
            }
        } else {
            addLine("wizard.warning.noCampaign");
        }
        if (!copied.skipped().isEmpty()) {
            addLine("wizard.report.skipped", String.join(", ", copied.skipped()));
        }
        if (!copied.partly().isEmpty()) {
            addLine("wizard.report.partly", String.join(", ", copied.partly()));
        }
        if (!copied.different().isEmpty()) {
            addLine("wizard.report.different", copied.different().size(),
                  serverData.resolve(OldServerImport.OTHER_FILES));
        }

        if (!otherNames.isEmpty()) {
            int count = OldServerImport.renameUnits(work.resolve(CAMPAIGN), otherNames);
            if (count > 0) {
                addLine("wizard.report.savedUnits", count);
            }
        }
        Path tables = data.resolve(BUILD_TABLES);
        if (Files.exists(tables)) {
            startStep(progress, "wizard.progress.convert");
            // the old server still has the tables, so the copies are not kept
            Path copies = work.resolve("old-tables");
            BuildTableConverter.Result result = new BuildTableConverter(tables, copies, newUnits, otherNames)
                                                       .convert(false);
            addLine("buildTables.done", result.converted(), result.alreadyConverted(), result.unchanged());
            if (!result.messages().isEmpty()) {
                addLine("wizard.report.tables", result.messages().size());
            }
            result.messages().forEach(message -> report.append(message).append(System.lineSeparator()));
            deleteTree(copies);
        }

        String address = oldServer.readServerConfig().get("SERVERIP");
        if ((address != null) && !address.equals("-1") && !address.equals("0.0.0.0")) {
            addLine("wizard.report.address", address);
        }
        return options.keepSettings() ? readSettings(oldServer, settings) : settings;
    }

    private int countFiles(String folder) throws IOException {
        Path path = work.resolve(CAMPAIGN).resolve(folder);
        if (Files.notExists(path)) {
            return 0;
        }
        try (Stream<Path> files = Files.list(path)) {
            return (int) files.filter(file -> file.getFileName().toString().endsWith(".dat")).count();
        }
    }

    private void writeSettings(Settings settings) throws IOException {
        for (String name : List.of(SERVER_CONFIG, CAMPAIGN_CONFIG)) {
            if (Files.notExists(data.resolve(name)) && Files.exists(serverData.resolve(name))) {
                stage(name);
            }
            results.add(name);
        }
        SettingsFile serverConfig = SettingsFile.read(data.resolve(SERVER_CONFIG));
        serverConfig.set("SERVERNAME", settings.name());
        serverConfig.set("SERVERPORT", String.valueOf(settings.serverPort()));
        serverConfig.set("DATAPORT", String.valueOf(settings.dataPort()));
        serverConfig.set(HomeNetwork.SETTING, String.valueOf(settings.opensPorts()));
        serverConfig.set("CAMPAIGNCONFIG", "./data/" + CAMPAIGN_CONFIG);
        serverConfig.write(data.resolve(SERVER_CONFIG));

        SettingsFile campaignConfig = SettingsFile.read(data.resolve(CAMPAIGN_CONFIG));
        campaignConfig.set("ServerName", settings.name());
        campaignConfig.set("CampaignYear", String.valueOf(settings.year()));
        if (settings.economy() != null) {
            settings.economy().getSettings().forEach(campaignConfig::set);
        }
        campaignConfig.write(data.resolve(CAMPAIGN_CONFIG));
        addLine("wizard.report.settings", settings.name(), String.valueOf(settings.serverPort()),
              String.valueOf(settings.dataPort()), String.valueOf(settings.year()));
        addLine(settings.getRouterTextKey());
    }

    private String readTrainingFaction() throws IOException {
        return FactionGeneratorMain.readTrainingFactionName(data.resolve(CAMPAIGN_CONFIG));
    }

    private String read(String name) throws IOException {
        Path file = serverData.resolve(name);
        if (Files.notExists(file)) {
            throw new IOException(FactionGeneratorMessages.get("error.noTemplate", file));
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private void write(String name, String text) throws IOException {
        Files.writeString(data.resolve(name), text, StandardCharsets.UTF_8);
    }

    /** Copies a file or folder of the server to the folder of the wizard, if the server has it. */
    private void stage(String name) throws IOException {
        if (Files.exists(serverData.resolve(name))) {
            OldServerImport.copyTree(serverData.resolve(name), data.resolve(name), null);
        }
    }

    private static void startStep(Progress progress, String key) {
        if (progress.isCancelled()) {
            throw new CancellationException();
        }
        progress.start(FactionGeneratorMessages.get(key));
    }

    private void addLine(String key, Object... arguments) {
        report.append(FactionGeneratorMessages.get(key, arguments))
              .append(System.lineSeparator()).append(System.lineSeparator());
    }

    /** Adds the report of a generator, without the advice on what to do next: the wizard does that. */
    private void addReport(String text, int year) {
        String shortText = text;
        for (String advice : List.of(FactionGeneratorMessages.get("report.buildTables"),
              FactionGeneratorMessages.get("report.newCampaign"),
              FactionGeneratorMessages.get("report.year", String.valueOf(year)))) {
            shortText = shortText.replace(advice, "");
        }
        report.append(shortText.strip()).append(System.lineSeparator()).append(System.lineSeparator());
    }

    /** @return the report, with the final places of the files; without lines that became empty */
    private String getReport() {
        return report.toString().replace(work.toString(), server.toString()).replaceAll("(\\R){3,}", "$1$1");
    }

    /**
     * Moves the results to their places. If that fails, everything is moved back.
     *
     * @return the folder with the files that were replaced, or {@code null} if there were none
     */
    private @Nullable Path install() throws IOException {
        List<Path> entries = new ArrayList<>();
        for (String name : results.stream().sorted().toList()) {
            entries.add(Path.of(DATA, name));
        }
        if (Files.exists(work.resolve("mmconf"))) {
            try (Stream<Path> files = Files.list(work.resolve("mmconf"))) {
                files.map(work::relativize).forEach(entries::add);
            }
        }
        // the last one, because it tells that the server is set up
        Files.createDirectories(work.resolve(CAMPAIGN));
        Files.writeString(work.resolve(CAMPAIGN).resolve(MARKER), FactionGeneratorMessages.get("wizard.marker"));
        entries.add(Path.of(CAMPAIGN));

        Path backup = server.resolve(BACKUP_FOLDER);
        for (int number = 2; Files.exists(backup); number++) {
            backup = server.resolve(BACKUP_FOLDER + number);
        }
        List<Path[]> moves = new ArrayList<>();
        try {
            for (Path entry : entries) {
                Path target = server.resolve(entry);
                if (Files.exists(target)) {
                    move(target, backup.resolve(entry), moves);
                }
                move(work.resolve(entry), target, moves);
            }
        } catch (IOException exception) {
            for (Path[] move : moves.reversed()) {
                try {
                    Files.move(move[1], move[0]);
                } catch (IOException undoException) {
                    exception.addSuppressed(undoException);
                }
            }
            if (exception.getSuppressed().length > 0) {
                throw new IOException(FactionGeneratorMessages.get("wizard.error.undo", backup, exception), exception);
            }
            deleteTree(backup);
            throw exception;
        }
        return Files.exists(backup) ? backup : null;
    }

    private static void move(Path from, Path to, List<Path[]> moves) throws IOException {
        Files.createDirectories(to.getParent());
        Files.move(from, to);
        moves.add(new Path[] { from, to });
    }

    private static void deleteTree(Path folder) throws IOException {
        if (Files.notExists(folder)) {
            return;
        }
        List<Path> paths;
        try (Stream<Path> found = Files.walk(folder)) {
            paths = found.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path path : paths) {
            Files.delete(path);
        }
    }
}
