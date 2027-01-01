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
package mekwars.server.campaign.saves;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.fronts.Fronts;
import mekwars.server.campaign.fronts.SFront;

/**
 * Collects what one action changes, such as a command or the result of a battle, and saves all of it together at the end.
 * After a crash either the whole action is saved or nothing of it, so that no unit is lost or doubled.
 * <pre>
 * try (SaveGroup group = SaveGroup.begin()) {
 *     // change players, factions, planets and fronts
 * }
 * </pre>
 * The group belongs to the thread that began it. A group within another one is part of it. When {@link PlayerFiles#save} is
 * called in a group, the player is only noted. An exception does not undo anything: what has been changed until then is
 * saved, because the campaign goes on with it.
 * <p>
 * If two threads change the same player, faction, planet or front at the same time, the first one to end leaves its part to the
 * other, which saves both.
 */
public final class SaveGroup implements AutoCloseable {
    private static final MMLogger LOGGER = MMLogger.create(SaveGroup.class);
    private static final ThreadLocal<SaveGroup> CURRENT = new ThreadLocal<>();
    /** All groups that have not been written yet. It is also the lock for the content of every group. */
    private static final Set<SaveGroup> OPEN = new LinkedHashSet<>();

    /** The changed players by their name in lower case. {@link Optional#empty()} stands for a deleted player. */
    private final Map<String, Optional<SPlayer>> players = new LinkedHashMap<>();
    private final Set<SHouse> factions = new LinkedHashSet<>();
    private final Set<SPlanet> planets = new LinkedHashSet<>();
    private final Set<SFront> fronts = new LinkedHashSet<>();
    private int depth = 1;
    private boolean isWriting = false;

    private SaveGroup() {}

    /**
     * Begins an action. Close the group in the same thread.
     *
     * @return the group of this thread
     */
    public static SaveGroup begin() {
        SaveGroup group = CURRENT.get();
        if (group != null) {
            group.depth++;
            return group;
        }
        group = new SaveGroup();
        CURRENT.set(group);
        synchronized (OPEN) {
            OPEN.add(group);
        }
        return group;
    }

    /** Ends the action, and saves all of it unless it is part of another one. */
    @Override
    public void close() {
        depth--;
        if (depth > 0) {
            return;
        }
        CURRENT.remove();
        synchronized (OPEN) {
            for (SaveGroup other : OPEN) {
                if ((other != this) && !other.isWriting && other.sharesWith(this)) {
                    other.takeOver(this);
                    OPEN.remove(this);
                    return;
                }
            }
            isWriting = true;
        }
        writeAndForget();
    }

    /** Saves at once what this thread has changed so far, because the server is about to stop. */
    public static void saveNow() {
        SaveGroup group = CURRENT.get();
        if (group != null) {
            group.write();
        }
    }

    /**
     * Notes that a faction has changed. Without an action nothing happens, because factions are saved regularly.
     *
     * @param faction the faction
     */
    public static void addFaction(SHouse faction) {
        SaveGroup group = CURRENT.get();
        if (group != null) {
            synchronized (OPEN) {
                group.factions.add(faction);
            }
        }
    }

    /**
     * Notes that a planet has changed. Without an action nothing happens, because planets are saved regularly.
     *
     * @param planet the planet
     */
    public static void addPlanet(SPlanet planet) {
        SaveGroup group = CURRENT.get();
        if (group != null) {
            synchronized (OPEN) {
                group.planets.add(planet);
            }
        }
    }

    /**
     * Notes that the campaign on a front has changed. Call it only in an action, because fronts are not saved regularly.
     *
     * @param front the campaign
     */
    public static void addFront(SFront front) {
        SaveGroup group = CURRENT.get();
        if (group == null) {
            throw new IllegalStateException("The change of a front needs an action");
        }
        synchronized (OPEN) {
            group.fronts.add(front);
        }
    }

    void addPlayer(SPlayer player) {
        synchronized (OPEN) {
            players.put(toKey(player.getName()), Optional.of(player));
        }
    }

    void deletePlayer(String name) {
        synchronized (OPEN) {
            // what another thread has noted before must not bring the player back
            OPEN.stream().filter(group -> !group.isWriting).forEach(group -> group.players.remove(toKey(name)));
            players.put(toKey(name), Optional.empty());
        }
    }

    /**
     * Looks for a player whose file is out of date.
     *
     * @param name the name of the player
     *
     * @return the player as an action has noted them, empty if the player was deleted, or {@code null} if the file is up
     *       to date
     */
    static @Nullable Optional<SPlayer> findPlayer(String name) {
        synchronized (OPEN) {
            Optional<SPlayer> found = null;
            for (SaveGroup group : OPEN) {
                Optional<SPlayer> player = group.players.get(toKey(name));
                if ((player != null) && ((found == null) || !group.isWriting)) {
                    found = player;
                }
            }
            return found;
        }
    }

    private boolean sharesWith(SaveGroup other) {
        return players.keySet().stream().anyMatch(other.players::containsKey)
                     || factions.stream().anyMatch(other.factions::contains)
                     || planets.stream().anyMatch(other.planets::contains)
                     || fronts.stream().anyMatch(other.fronts::contains);
    }

    private void takeOver(SaveGroup other) {
        players.putAll(other.players);
        factions.addAll(other.factions);
        planets.addAll(other.planets);
        fronts.addAll(other.fronts);
    }

    private void writeAndForget() {
        try {
            write();
        } finally {
            synchronized (OPEN) {
                OPEN.remove(this);
            }
        }
    }

    private void write() {
        Map<String, Optional<SPlayer>> savedPlayers;
        List<SHouse> savedFactions;
        List<SPlanet> savedPlanets;
        List<SFront> savedFronts;
        synchronized (OPEN) {
            savedPlayers = new LinkedHashMap<>(players);
            savedFactions = List.copyOf(factions);
            savedPlanets = List.copyOf(planets);
            savedFronts = List.copyOf(fronts);
        }
        boolean isEmpty = savedPlayers.isEmpty() && savedFactions.isEmpty() && savedPlanets.isEmpty()
                                && savedFronts.isEmpty();
        if (isEmpty) {
            return;
        }

        List<FileChange> changes = new ArrayList<>();
        boolean isComplete = true;
        Set<SPlayer> done = new HashSet<>();
        for (Optional<SPlayer> player : savedPlayers.values()) {
            // a player who was renamed during the action is noted with both names
            if (player.isPresent() && done.add(player.get()) && !PlayerFiles.isLocked(player.get().getName())) {
                isComplete &= add(changes, player.get().getName(), () -> PlayerFiles.getChange(player.get()));
            }
        }
        CampaignMain campaign = CampaignMain.campaignMain;
        for (SHouse faction : savedFactions) {
            // a faction that was removed during the action must not come back
            if (campaign.getData().getHouse(faction.getId()) == faction) {
                isComplete &= add(changes, faction.getName(), () -> FileChange.of(faction, CampaignMain.getFactionFile(faction), () -> faction + System.lineSeparator()));
            }
        }
        for (SPlanet planet : savedPlanets) {
            if (campaign.getData().getPlanet(planet.getId()) == planet) {
                isComplete &= add(changes, planet.getName(), () -> FileChange.of(planet, CampaignMain.getPlanetFile(planet), () -> planet + System.lineSeparator()));
            }
        }
        for (SFront front : savedFronts) {
            Fronts all = campaign.getFronts();
            String key = front.getFront().key();
            // the next campaign on the same front has the same file
            if (all.getCampaign(key) == front) {
                isComplete &= add(changes, key, () -> FileChange.of(front, all.getFile(key), front::toText));
            }
        }
        if (isComplete) {
            savedPlayers.forEach((name, player) -> {
                if (player.isEmpty()) {
                    changes.add(FileChange.delete(PlayerFiles.getFile(name)));
                }
            });
        }
        // the numbers of new units and pilots, or others would get the same after a crash
        add(changes, "numbers", () -> FileChange.of(campaign, CampaignMain.TOP_IDS, campaign::getTopIDsText));

        try {
            SavedFile.writeAll(changes);
        } catch (IOException | RuntimeException ex) {
            LOGGER.error(ex, "Unable to save an action");
            LOGGER.error("The last change of {} was not saved. The files still have the state before it.",
                  savedPlayers.keySet());
        }
    }

    private static boolean add(List<FileChange> changes, String name, Supplier<FileChange> change) {
        try {
            changes.add(change.get());
            return true;
        } catch (RuntimeException ex) {
            LOGGER.error(ex, "Unable to save a part of an action");
            LOGGER.error("The last change of {} was not saved. The file still has the state before it.", name);
            return false;
        }
    }

    private static String toKey(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
