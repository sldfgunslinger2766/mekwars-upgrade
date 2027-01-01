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
package mekwars.server.campaign.fronts;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.stream.Stream;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.campaign.fronts.Front;
import mekwars.common.campaign.fronts.FrontCampaign;
import mekwars.common.campaign.fronts.FrontChoice;
import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.campaign.fronts.FrontSave;
import mekwars.common.campaign.fronts.FrontSaveXml;
import mekwars.common.campaign.fronts.FrontTrack;
import mekwars.common.campaign.fronts.FrontXml;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.campaign.saves.DamagedSaveException;
import mekwars.server.campaign.saves.SaveGroup;
import mekwars.server.campaign.saves.SavedFile;

/**
 * All fronts of the server and the campaigns on them, which are in {@code campaign/fronts}. There is one campaign on each
 * front; one that has ended stays until the next one begins.
 * <p>
 * If a campaign cannot be read, its front stands still until the operator has corrected the files: it never begins again
 * by itself, because the players would lose what they have won.
 */
public final class Fronts {
    private static final MMLogger LOGGER = MMLogger.create(Fronts.class);
    private static final Path DESCRIPTIONS = Path.of("data", "fronts");
    private static final Path SAVES = Path.of("campaign", "fronts");
    private static final String TRACKS = "tracks.xml";
    private static final String ENDING = ".xml";
    private static final String BACKUP_ENDING = ENDING + ".bak";

    private final Path folder;
    /** The descriptions of the operator. Capital letters make no difference, because keys are also names of files. */
    private final Map<String, Front> descriptions = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, SFront> campaigns = new ConcurrentSkipListMap<>(String.CASE_INSENSITIVE_ORDER);
    /** The fronts that stand still. */
    private final Set<String> locked = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final List<String> problems = new ArrayList<>();

    private final FrontBattles battles = new FrontBattles(this, new FrontLauncher());

    private final FrontRegions regions = new FrontRegions(this);

    private Fronts(Path folder) {
        this.folder = folder;
    }

    /** @return the fronts of this server with their campaigns */
    public static Fronts load() {
        return load(DESCRIPTIONS, SAVES);
    }

    static Fronts load(Path descriptions, Path saves) {
        Fronts fronts = new Fronts(saves);
        fronts.loadDescriptions(descriptions);
        fronts.loadCampaigns();
        LOGGER.info("Read {} fronts and {} campaigns on them; {} files have problems", fronts.descriptions.size(),
              fronts.campaigns.size(), fronts.problems.size());
        return fronts;
    }

    private void loadDescriptions(Path source) {
        Path trackFile = source.resolve(TRACKS);
        if (Files.notExists(trackFile)) {
            return;
        }
        Map<String, FrontTrack> tracks;
        try {
            tracks = FrontXml.readTracks(Files.readAllBytes(trackFile));
        } catch (IOException ex) {
            addProblem("badTracks", ex, trackFile);
            return;
        }
        for (String name : findFiles(source, ENDING)) {
            Path file = source.resolve(name + ENDING);
            if (TRACKS.equalsIgnoreCase(file.getFileName().toString())) {
                continue;
            }
            try {
                Front front = FrontXml.readFront(Files.readAllBytes(file), tracks);
                if (descriptions.putIfAbsent(front.key(), front) != null) {
                    throw new IOException("Another file has the same key " + front.key());
                }
            } catch (IOException ex) {
                addProblem("badDescription", ex, file);
            }
        }
    }

    private void loadCampaigns() {
        try {
            // without the folder, the first campaign could not be saved
            Files.createDirectories(folder);
        } catch (IOException ex) {
            addProblem("badFolder", ex, folder);
        }
        Set<String> keys = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        keys.addAll(findFiles(folder, ENDING));
        // only a backup means that the file was lost, not that there was no campaign
        keys.addAll(findFiles(folder, BACKUP_ENDING));
        for (String key : keys) {
            try {
                campaigns.put(key, loadCampaign(key));
            } catch (IOException ex) {
                locked.add(key);
                addProblem("locked", ex, key, getFile(key));
            }
        }
    }

    private SFront loadCampaign(String key) throws IOException {
        Front front = descriptions.get(key);
        if (front == null) {
            throw new IOException("The description of this front is missing or has an error");
        }
        FrontSave save = SavedFile.readOrRestore(getFile(key), text -> parse(key, text));
        Set<String> missing = save.findMissing(front);
        if (!missing.isEmpty()) {
            throw new IOException("The description of this front no longer has what the campaign needs: " + missing);
        }
        return new SFront(front, save.afterRestart(System.currentTimeMillis()));
    }

    private static FrontSave parse(String key, String text) throws DamagedSaveException {
        FrontSave save;
        try {
            save = FrontSaveXml.read(text);
        } catch (IOException ex) {
            throw new DamagedSaveException("The content makes no sense: " + ex.getMessage(), ex);
        }
        if (!key.equalsIgnoreCase(save.front())) {
            throw new DamagedSaveException("It belongs to the front " + save.front());
        }
        return save;
    }

    private List<String> findFiles(Path source, String ending) {
        if (Files.notExists(source)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(source)) {
            return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(ending))
                         .map(name -> name.substring(0, name.length() - ending.length())).sorted().toList();
        } catch (IOException ex) {
            addProblem("badFolder", ex, source);
            return List.of();
        }
    }

    private void addProblem(String key, IOException problem, Object... place) {
        LOGGER.error(problem, "Unable to use the fronts in {}", List.of(place));
        List<Object> arguments = new ArrayList<>(List.of(place));
        arguments.add(String.valueOf(problem.getMessage()));
        problems.add(FrontOrders.getText(key, arguments.toArray()));
    }

    /** @return all fronts that the operator has described, also those without a campaign */
    public Collection<Front> getDescriptions() {
        return List.copyOf(descriptions.values());
    }

    /** @return the campaigns on all fronts, also those that have ended */
    public Collection<SFront> getCampaigns() {
        return List.copyOf(campaigns.values());
    }

    /**
     * @param key the key of a front
     *
     * @return the campaign on it, or {@code null} if there is none
     */
    public @Nullable SFront getCampaign(String key) {
        return campaigns.get(key);
    }

    /**
     * @param key the key of a front
     *
     * @return the front, or {@code null} if the operator has not described it
     */
    public @Nullable Front getDescription(String key) {
        return descriptions.get(key);
    }

    /**
     * @param key the key of a front
     *
     * @return {@code true} if its campaign could not be read, so that the front stands still
     */
    public boolean isLocked(String key) {
        return locked.contains(key);
    }

    /** @return what leads players to their battles */
    public FrontBattles getBattles() {
        return battles;
    }

    /** @return what lets the invaders choose the next regions */
    public FrontRegions getRegions() {
        return regions;
    }

    /** @return what is wrong with the files, for the staff */
    public List<String> getProblems() {
        return List.copyOf(problems);
    }

    /**
     * @param key the key of a front
     *
     * @return the file of its campaign
     */
    public Path getFile(String key) {
        return folder.resolve(key + ENDING);
    }

    /**
     * Begins a campaign with the present rules of the operator.
     *
     * @param front    the front
     * @param invader  who fights as the invader
     * @param defender who fights as the defender
     * @param rules    the settings of the server
     *
     * @return the campaign, or nothing if the front stands still or the last campaign on it has not ended
     */
    public Optional<SFront> start(Front front, FrontParty invader, FrontParty defender, ChaosRules rules) {
        SFront created;
        synchronized (this) {
            SFront previous = campaigns.get(front.key());
            if (isLocked(front.key()) || ((previous != null) && previous.isRunning())) {
                return Optional.empty();
            }
            FrontCampaign course = new FrontCampaign(front, rules.getFrontRules());
            created = new SFront(front, new FrontSave(front.key(), invader, defender, course.rules(),
                  rules.getForceSizeName(), rules.getForceRules(), course.begin(), List.of(), 0,
                  new FrontChoice(0, System.currentTimeMillis(), Map.of())));
            campaigns.put(front.key(), created);
        }
        try (SaveGroup group = SaveGroup.begin()) {
            SaveGroup.addFront(created);
        }
        return Optional.of(created);
    }

    /**
     * Gives a player or a faction its new name on all fronts.
     *
     * @param party the side with its new name
     */
    public void rename(FrontParty party) {
        campaigns.values().forEach(campaign -> campaign.rename(party));
    }
}
