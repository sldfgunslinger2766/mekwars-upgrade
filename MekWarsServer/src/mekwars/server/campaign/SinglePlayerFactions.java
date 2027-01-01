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

package mekwars.server.campaign;

import java.io.File;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import jakarta.annotation.Nullable;
import megamek.common.TechConstants;
import megamek.logging.MMLogger;
import mekwars.common.AdvancedTerrain;
import mekwars.common.CampaignData;
import mekwars.common.Continent;
import mekwars.common.House;
import mekwars.common.Influences;
import mekwars.common.Planet;
import mekwars.common.Terrain;
import mekwars.common.UnitFactory;
import mekwars.common.util.Position;
import mekwars.common.util.SafeFileName;
import mekwars.server.campaign.bot.BotPlayers;
import mekwars.server.campaign.mercenaries.ContractInfo;
import mekwars.server.campaign.mercenaries.MercHouse;
import mekwars.server.campaign.saves.PlayerFiles;
import mekwars.server.campaign.saves.SaveGroup;

/**
 * Founds and dissolves the factions that belong to one player. Such a faction has a mark in its file, see
 * {@link SHouse#isSinglePlayerFaction()}. Nobody can defect to it, but an administrator can put any player into it. It
 * is dissolved when its last player defects or leaves the campaign.
 */
public final class SinglePlayerFactions {
    private static final MMLogger LOGGER = MMLogger.create(SinglePlayerFactions.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");

    /** The build tables that all factions share */
    private static final String COMMON_TABLE = "Common";
    /** What the saves, the protocol and the names of files allow */
    private static final Pattern ALLOWED_NAME = Pattern.compile("[\\p{L}\\p{N} .,()-]+");
    private static final int NO_FACTION = -1;
    private static final int CONQUEST_POINTS = 1000;
    private static final int COMPONENT_PRODUCTION = 1000;
    /** What a planet has that belongs to nobody */
    private static final int UNOWNED_CONQUEST_POINTS = 100;
    private static final int COMPLETE = 100;

    /** A new planet has no neighbor that is nearer, in light-years. */
    private static final double MINIMUM_DISTANCE = 10;
    private static final int DIRECTIONS = 12;

    private static final String[] FACTORY_NAMES = { "Alpha", "Beta", "Gamma", "Delta", "Epsilon", "Zeta", "Eta",
                                                    "Theta", "Iota", "Kappa", "Lamda", "Mu", "Nu", "Xi", "Omikron",
                                                    "Pi", "Rho", "Sigma", "Tau", "Upsilon", "Phi", "Chi", "Psi",
                                                    "Omega" };

    private SinglePlayerFactions() {}

    /**
     * Tells whether this is a server for single player factions. Only there do new factions get a planet with factories.
     *
     * @return {@code true} if every player can have a faction with a planet
     */
    public static boolean isSinglePlayerServer() {
        return CampaignMain.campaignMain.getBooleanConfig("AllowSinglePlayerFactions");
    }

    /**
     * @param name a full or short name for a new faction
     *
     * @return {@code true} if it can be saved, sent and used for files
     */
    public static boolean isNameAllowed(String name) {
        return ALLOWED_NAME.matcher(name).matches() && !name.trim().equalsIgnoreCase(COMMON_TABLE);
    }

    /**
     * Creates a faction for one player. On a server for single player factions, it also gets a planet.
     *
     * @param name      the name; the end is cut off if it is longer than the server allows
     * @param shortName the short name, which is cut off in the same way
     *
     * @return the faction, or {@code null} if there is already one with this name
     */
    public static @Nullable SHouse found(String name, String shortName) {
        // the tick has this lock, too; without it, two factions could get the same name, number or planet
        synchronized (CampaignMain.campaignMain) {
            return foundLocked(name, shortName);
        }
    }

    private static @Nullable SHouse foundLocked(String name, String shortName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        String factionName = shorten(name, campaign.getIntegerConfig("MaxFactionName"));
        if (campaign.getData().getHouseByName(factionName) != null) {
            return null;
        }

        SHouse faction = new SHouse();
        faction.createNoneHouse();
        faction.setName(factionName);
        faction.setAbbreviation(shorten(shortName, campaign.getIntegerConfig("MaxFactionShortName")));
        faction.setBaseGunner(4);
        faction.setBasePilot(5);
        faction.setConquerable(true);
        faction.setTechLevel(TechConstants.T_INTRO_BOX_SET);
        faction.setSinglePlayerFaction(true);
        // the owner may leave, but nobody may join
        faction.setHouseDefectionFrom(true);
        faction.setHouseDefectionTo(false);
        campaign.addHouse(faction);
        // together with its owner, who would lose the faction if the server stopped before the next regular save
        SaveGroup.addFaction(faction);
        campaign.doSendToAllOnlinePlayers("PL|ANH|" + faction.addNewHouse(), false);

        int components = campaign.getIntegerConfig("BaseFactoryComponents");
        for (int type = 0; type < SUnit.MAX_BUILD; type++) {
            for (int weight = 0; weight <= SUnit.ASSAULT; weight++) {
                faction.addPP(weight, type, components, false);
            }
        }

        if (isSinglePlayerServer()) {
            assignPlanet(faction);
            protect(faction, "NewFactionProtection", System.currentTimeMillis());
        }
        faction.updated();
        return faction;
    }

    private static String shorten(String name, int length) {
        // without the space that a cut can leave at the end
        return ((name.length() > length) ? name.substring(0, length) : name).trim();
    }

    /**
     * Gives a faction a planet with factories and build tables: one that belongs to nobody, or else a new one. With the
     * setting {@code NewFactionsGetNewPlanets}, it is always a new one.
     *
     * @param faction the faction
     */
    public static void assignPlanet(SHouse faction) {
        synchronized (CampaignMain.campaignMain) {
            assignPlanet(faction, COMPLETE);
        }
    }

    /** The caller must hold the lock of the campaign. */
    private static SPlanet assignPlanet(SHouse faction, int percent) {
        synchronized (SPlanet.OWNERSHIP_LOCK) {
            return choosePlanet(faction, percent);
        }
    }

    private static SPlanet choosePlanet(SHouse faction, int percent) {
        CampaignMain campaign = CampaignMain.campaignMain;
        List<Planet> freePlanets = new ArrayList<>();
        Collection<Planet> candidates = campaign.getBooleanConfig("NewFactionsGetNewPlanets")
              ? List.of() : campaign.getData().getAllPlanets();
        for (Planet planet : candidates) {
            boolean isFree = planet.getInfluence().getInfluence(NO_FACTION) == planet.getConquestPoints();
            if (isFree && !planet.isConnector()) {
                freePlanets.add(planet);
            }
        }

        SPlanet planet = freePlanets.isEmpty()
                               ? createPlanet(faction.getName())
                               : (SPlanet) freePlanets.get(campaign.getRandomNumber(freePlanets.size()));

        SaveGroup.addPlanet(planet);
        planet.setConquestPoints(CONQUEST_POINTS);
        planet.setCompProduction(scale(COMPONENT_PRODUCTION, percent));
        // the light ones come first, so a smaller planet has those
        List<UnitFactory> factories = new ArrayList<>();
        for (int weight = 0; weight <= SUnit.ASSAULT; weight++) {
            for (int type = 0; type < SUnit.MAX_BUILD; type++) {
                addFactories(faction, planet, factories, weight, type);
                writeBuildTables(faction, weight, type);
            }
        }
        planet.getUnitFactories().addAll(factories.subList(0, Math.min(factories.size(),
              scale(factories.size(), percent))));
        planet.getInfluence().setInfluence(new HashMap<>(Map.of(faction.getId(), CONQUEST_POINTS)));
        planet.setBaysProvided(scale(campaign.getIntegerConfig("StartingPlanetBays"), percent));
        planet.setOwner(null, planet.checkOwner(), true);
        faction.setInitialHouseRanking(planet.getConquestPoints());
        planet.updated();
        return planet;
    }

    /** Rounds up, so that something remains of everything that a complete planet has. */
    private static int scale(int amount, int percent) {
        return (int) Math.ceil((amount * (double) Math.max(1, percent)) / COMPLETE);
    }

    private static void protect(SHouse faction, String setting, long now) {
        int hours = CampaignMain.campaignMain.getIntegerConfig(setting);
        faction.setProtectedUntil((hours > 0) ? (now + TimeUnit.HOURS.toMillis(hours)) : 0);
    }

    /**
     * Describes the protection of a faction that has just begun, for the answer to a player.
     *
     * @param faction the faction
     *
     * @return the text, or an empty one if the faction is not protected
     */
    public static String describeNewProtection(SHouse faction) {
        long remaining = faction.getProtectedUntil() - System.currentTimeMillis();
        return (remaining > 0) ? getText("protection.begins", getHours(remaining)) : "";
    }

    /**
     * Tells whether nobody can attack a planet, because it belongs to a single player faction that is new, or that has
     * just got a new planet.
     *
     * @param planet   the planet
     * @param attacker the faction of the attacker, who can always fight on the own planets
     *
     * @return {@code true} if an attack must be refused
     */
    public static boolean isProtected(SPlanet planet, SHouse attacker) {
        // SPlanet.getOwner still returns the last owner when the planet belongs to nobody
        SHouse owner = planet.checkOwner();
        return (owner != null) && !owner.equals(attacker) && owner.isSinglePlayerFaction()
                     && (owner.getProtectedUntil() > System.currentTimeMillis());
    }

    /**
     * Ends the protection of a faction that attacks a planet on which another one has influence, even if nobody has enough
     * of it to own the planet. The operator can turn this off with the setting {@code ProtectionEndsWithAttack}. Nobody
     * and the training faction do not count.
     *
     * @param attacker the faction of the attacker
     * @param target   the planet
     */
    public static void onAttack(SHouse attacker, SPlanet target) {
        if (!attacker.isSinglePlayerFaction() || (attacker.getProtectedUntil() == 0)) {
            return;
        }
        boolean isAgainstOthers = false;
        for (House faction : target.getInfluence().getHouses()) {
            // the number of a faction that is gone has no faction
            isAgainstOthers |= (faction instanceof SHouse other) && (other.getId() != NO_FACTION)
                                     && !other.isNewbieHouse() && !other.equals(attacker)
                                     && (target.getInfluence().getInfluence(other.getId()) > 0);
        }
        if (isAgainstOthers && CampaignMain.campaignMain.getBooleanConfig("ProtectionEndsWithAttack")) {
            attacker.setProtectedUntil(0);
            tell(attacker, "protection.endsWithAttack");
        }
    }

    /** Ends the protection of factions whose time is over, and gives new planets to those who have waited for one. */
    public static void updateAll() {
        long now = System.currentTimeMillis();
        for (House faction : List.copyOf(CampaignMain.campaignMain.getData().getAllHouses())) {
            if (((SHouse) faction).isSinglePlayerFaction()) {
                update((SHouse) faction, now);
            }
        }
    }

    /**
     * Brings the faction of a player up to date who has just logged in, and tells the player how long the protection
     * lasts, or when a new planet comes.
     *
     * @param player the player, who is already in the list of the faction
     */
    public static void onLogin(SPlayer player) {
        SHouse faction = player.getMyHouse();
        if (!faction.isSinglePlayerFaction()) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean wasWithoutPlanet = faction.getWithoutPlanetSince() > 0;
        update(faction, now);
        int delay = CampaignMain.campaignMain.getIntegerConfig("ReplacementPlanetDelay");
        String text = null;
        if (faction.getProtectedUntil() > now) {
            text = getText("protection.remains", getHours(faction.getProtectedUntil() - now));
        } else if ((faction.getWithoutPlanetSince() > 0) && (delay >= 0)) {
            text = getText("planet.wait",
                  getHours((faction.getWithoutPlanetSince() + TimeUnit.HOURS.toMillis(delay)) - now));
        } else if (wasWithoutPlanet && (faction.getWithoutPlanetSince() > 0) && isSinglePlayerServer()) {
            // the loss may have come while the player was away, and there will be no new planet
            text = getText("planet.lost");
        }
        if (text != null) {
            CampaignMain.campaignMain.toUser("AM:" + text, player.getName(), true);
        }
    }

    /** Rounds up, so that there is always at least one hour left. */
    private static long getHours(long milliseconds) {
        return Math.max(1, (long) Math.ceil(milliseconds / (double) TimeUnit.HOURS.toMillis(1)));
    }

    /**
     * Compares the state of a faction with the time.
     *
     * @param faction a single player faction
     * @param now     the time in milliseconds
     */
    static void update(SHouse faction, long now) {
        // the tick has this lock, too; without it, a login at the same time could give a second planet
        synchronized (CampaignMain.campaignMain) {
            if (CampaignMain.campaignMain.getData().getHouse(faction.getId()) != faction) {
                // dissolved in the meantime
                return;
            }
            try (SaveGroup group = SaveGroup.begin()) {
                if ((faction.getProtectedUntil() > 0) && (faction.getProtectedUntil() <= now)) {
                    faction.setProtectedUntil(0);
                    tell(faction, "protection.ends");
                }
                if (isSinglePlayerServer()) {
                    updatePlanet(faction, now);
                }
            }
        }
    }

    private static void updatePlanet(SHouse faction, long now) {
        if (!faction.getPlanets().isEmpty()) {
            if (faction.getWithoutPlanetSince() > 0) {
                faction.setWithoutPlanetSince(0);
            }
            return;
        }

        CampaignMain campaign = CampaignMain.campaignMain;
        int delay = campaign.getIntegerConfig("ReplacementPlanetDelay");
        if (faction.getWithoutPlanetSince() == 0) {
            // normally noted with the loss, but not if the server was not for single player factions then
            noteLoss(faction, now);
        }
        boolean isDue = (delay >= 0) && (now >= (faction.getWithoutPlanetSince() + TimeUnit.HOURS.toMillis(delay)));
        // the protection would be wasted while the owner is away
        boolean isOnline = faction.getAllOnlinePlayers().values().stream()
                                 .anyMatch(player -> !BotPlayers.isBot(player.getName()));
        if (isDue && isOnline) {
            SPlanet planet = assignPlanet(faction, campaign.getIntegerConfig("ReplacementPlanetSize"));
            faction.setWithoutPlanetSince(0);
            protect(faction, "ReplacementPlanetProtection", now);
            tell(faction, "planet.replaced", planet.getNameAsColoredLink(), describeNewProtection(faction));
        }
    }

    /**
     * Notes at once when a single player faction loses its last planet or gets one again, so that it is saved together
     * with the planet.
     *
     * @param lastOwner the faction that had the planet before, or {@code null}
     * @param newOwner  the faction that has it now, or {@code null}
     */
    static void onOwnerChange(@Nullable SHouse lastOwner, @Nullable SHouse newOwner) {
        if ((newOwner != null) && newOwner.isSinglePlayerFaction() && (newOwner.getWithoutPlanetSince() > 0)) {
            newOwner.setWithoutPlanetSince(0);
        }
        boolean isLoss = (lastOwner != null) && !lastOwner.equals(newOwner) && lastOwner.isSinglePlayerFaction()
                               && (lastOwner.getWithoutPlanetSince() == 0) && lastOwner.getPlanets().isEmpty();
        if (isLoss && isSinglePlayerServer()) {
            noteLoss(lastOwner, System.currentTimeMillis());
        }
    }

    private static void noteLoss(SHouse faction, long now) {
        faction.setWithoutPlanetSince(now);
        int delay = CampaignMain.campaignMain.getIntegerConfig("ReplacementPlanetDelay");
        if (delay < 0) {
            tell(faction, "planet.lost");
        } else if (delay > 0) {
            tell(faction, "planet.lostWithDelay", delay);
        }
    }

    private static void tell(SHouse faction, String key, Object... arguments) {
        CampaignMain.campaignMain.doSendToAllOnlinePlayers(faction, "AM:" + getText(key, arguments), true);
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }

    /** Adds a planet that belongs to nobody. Its terrain is that of a planet nearby. */
    private static SPlanet createPlanet(String factionName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        CampaignData data = campaign.getData();
        List<Planet> worlds = data.getAllPlanets().stream().filter(planet -> !planet.isConnector()).toList();
        Planet neighbor = worlds.isEmpty() ? null : worlds.get(campaign.getRandomNumber(worlds.size()));
        Position center = (neighbor == null) ? new Position(0, 0) : neighbor.getPosition();
        Position position = findFreePosition(center, data.getAllPlanets());

        SPlanet planet = new SPlanet(data.getUnusedPlanetID(), findPlanetName(factionName, data),
              new Influences(new HashMap<>(Map.of(NO_FACTION, 100))), 0, 0, position.getX(), position.getY());
        planet.setOriginalOwner(campaign.getHouseById(NO_FACTION).getName());
        copyTerrain(neighbor, planet, data);
        campaign.addPlanet(planet);
        // otherwise the clients would only ask for changes of the planets that they know
        campaign.updateHousePlanetUpdate();
        LOGGER.info("Created the planet {} for a single player faction.", planet.getName());
        return planet;
    }

    private static String findPlanetName(String factionName, CampaignData data) {
        String firstName = factionName + " Prime";
        String name = firstName;
        for (int number = 2; data.getPlanetByName(name) != null; number++) {
            name = firstName + " " + number;
        }
        return name;
    }

    /** Looks for a place without near neighbors, in growing circles around another one. */
    private static Position findFreePosition(Position center, Collection<Planet> planets) {
        for (double radius = MINIMUM_DISTANCE; ; radius += MINIMUM_DISTANCE) {
            for (int direction = 0; direction < DIRECTIONS; direction++) {
                double angle = (2 * Math.PI * direction) / DIRECTIONS;
                Position position = new Position(roundPosition(center.getX() + (radius * Math.cos(angle))),
                      roundPosition(center.getY() + (radius * Math.sin(angle))));
                boolean isFree = planets.stream()
                                       .allMatch(planet -> isFarEnough(planet.getPosition(), position));
                if (isFree) {
                    return position;
                }
            }
        }
    }

    private static double roundPosition(double coordinate) {
        return Math.round(coordinate * 100) / 100.0;
    }

    private static boolean isFarEnough(Position first, Position second) {
        // a little less, because the positions are rounded; despite its name, the method returns the distance itself
        return first.distanceSq(second) >= (MINIMUM_DISTANCE - 0.1);
    }

    private static void copyTerrain(@Nullable Planet source, SPlanet target, CampaignData data) {
        if ((source != null) && (source.getEnvironments().size() > 0)) {
            for (Continent continent : source.getEnvironments().toArray()) {
                target.getEnvironments().add(new Continent(continent.getSize(), continent.getEnvironment(),
                      continent.getAdvancedTerrain()));
            }
            return;
        }
        Collection<Terrain> terrains = data.getAllTerrains();
        Collection<AdvancedTerrain> climates = data.getAllAdvancedTerrains();
        if (!terrains.isEmpty() && !climates.isEmpty()) {
            target.getEnvironments()
                  .add(new Continent(100, terrains.iterator().next(), climates.iterator().next()));
        }
    }

    private static void addFactories(SHouse faction, SPlanet planet, List<UnitFactory> factories, int weight,
          int type) {
        CampaignMain campaign = CampaignMain.campaignMain;
        String weightName = SUnit.getWeightClassDesc(weight);
        String typeName = SUnit.getTypeClassDesc(type);
        int factoryType = switch (type) {
            case SUnit.VEHICLE -> UnitFactory.BUILD_VEHICLES;
            case SUnit.INFANTRY -> UnitFactory.BUILD_INFANTRY;
            case SUnit.BATTLEARMOR -> UnitFactory.BUILD_BATTLEARMOR;
            case SUnit.AERO -> UnitFactory.BUILD_AERO;
            case SUnit.PROTOMEK -> UnitFactory.BUILD_PROTOMEKS;
            default -> UnitFactory.BUILD_MEK;
        };
        int wanted = campaign.getIntegerConfig("Starting" + weightName + typeName + "Factory");
        int count = Math.min(wanted, FACTORY_NAMES.length);
        for (int number = 0; number < count; number++) {
            factories.add(new SUnitFactory(
                  FACTORY_NAMES[number] + " " + weightName + " " + typeName + " Factory",
                  planet,
                  weightName,
                  faction.getName(),
                  0,
                  campaign.getIntegerConfig("BaseFactoryRefreshRate"),
                  factoryType,
                  BuildTable.STANDARD,
                  0));
        }
    }

    /** Writes tables that lead to the common ones. Tables that the operator made for a faction of this name stay. */
    private static void writeBuildTables(SHouse faction, int weight, int type) {
        String typeName = (type == SUnit.MEK) ? "" : SUnit.getTypeClassDesc(type);
        String fileName = SafeFileName.of(faction.getName() + "_" + SUnit.getWeightClassDesc(weight) + typeName + ".txt");
        ConcurrentHashMap<String, Integer> onlyCommon = new ConcurrentHashMap<>();
        onlyCommon.put(BuildTable.TABLE_MARK + COMMON_TABLE,
              CampaignMain.campaignMain.getIntegerConfig("BaseCommonBuildTableShares"));
        for (String folder : List.of(BuildTable.STANDARD, BuildTable.REWARD)) {
            File file = new File("./data/buildtables/" + folder + "/" + fileName);
            if (!file.exists()) {
                BuildTable.saveBuildTableFile(file, onlyCommon);
            }
        }
    }

    /**
     * Tells whether a faction will be dissolved when a player leaves it.
     *
     * @param faction the faction
     * @param leaver  the name of the player who leaves
     *
     * @return {@code true} if it is a single player faction without other players, online or not
     */
    public static boolean isLastPlayer(SHouse faction, String leaver) {
        if (!faction.isSinglePlayerFaction()) {
            return false;
        }
        boolean isOtherOnline = faction.getAllOnlinePlayers().values().stream()
                                      .anyMatch(player -> !player.getName().equalsIgnoreCase(leaver));
        return !isOtherOnline && !PlayerFiles.hasOtherMembers(faction.getName(), leaver);
    }

    /**
     * Removes a single player faction after its last player has left. Its planets then belong to nobody, and its
     * contracts with mercenaries end. Other factions, and those that still have a player, do not change.
     *
     * @param faction the faction that the player has left
     * @param leaver  the name of the player
     *
     * @return {@code true} if the faction was removed
     */
    public static boolean dissolveIfEmpty(SHouse faction, String leaver) {
        synchronized (CampaignMain.campaignMain) {
            return dissolveLocked(faction, leaver);
        }
    }

    private static boolean dissolveLocked(SHouse faction, String leaver) {
        if (!isLastPlayer(faction, leaver)) {
            return false;
        }

        CampaignMain campaign = CampaignMain.campaignMain;
        for (MercHouse mercenaries : campaign.getMercHouses()) {
            for (ContractInfo contract : List.copyOf(mercenaries.getOutstandingContracts().values())) {
                if (faction.equals(contract.getEmployingHouse())) {
                    mercenaries.endContractOfEmployer(contract);
                }
            }
        }
        campaign.getUnresolvedContracts().removeIf(offer -> faction.equals(offer.getEmployingHouse()));

        for (Planet planet : campaign.getData().getAllPlanets()) {
            if (planet.getInfluence().getInfluence(faction.getId()) > 0) {
                synchronized (SPlanet.OWNERSHIP_LOCK) {
                    releasePlanet((SPlanet) planet, faction);
                }
            }
        }

        campaign.getData().removeHouse(faction.getId());
        // remembers that the number of the faction was used
        campaign.saveTopUnitID();
        campaign.updateHousePlanetUpdate();
        campaign.doSendToAllOnlinePlayers("PL|RPF|" + faction.getId(), false);
        return true;
    }

    private static void releasePlanet(SPlanet planet, SHouse faction) {
        SaveGroup.addPlanet(planet);
        Influences influences = planet.getInfluence();
        int released = influences.getInfluence(faction.getId());
        int unowned = influences.getInfluence(NO_FACTION);
        influences.removeHouse(faction);
        influences.updateHouse(NO_FACTION, unowned + released);
        if (planet.isNullOwner()) {
            // as much as other planets of nobody have
            planet.setConquestPoints(UNOWNED_CONQUEST_POINTS);
            influences.setInfluence(new HashMap<>(Map.of(NO_FACTION, UNOWNED_CONQUEST_POINTS)));
        }

        SHouse oldOwner = planet.getOwner();
        planet.setOwner(oldOwner, planet.checkOwner(), true);
        planet.getUnitFactories().removeIf(factory -> factory.getFounder().equalsIgnoreCase(faction.getName()));
        if (faction.equals(oldOwner)) {
            planet.setBaysProvided(0);
        }
        planet.updateInfluences();
        planet.updated();
    }
}
