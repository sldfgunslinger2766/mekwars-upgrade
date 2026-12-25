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

package mekwars.server.tools;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

import megamek.common.universe.Faction2;
import megamek.common.universe.FactionTag;
import megamek.common.universe.Factions2;
import org.jspecify.annotations.Nullable;

/**
 * Makes the {@code factions.xml} of a new campaign from MegaMek's faction data, the files in
 * {@code data/universe/factions} of mm-data.
 * <p>
 * The file holds the factions that exist in one game year, under the name they have in that year. Entries that do not
 * stand for a faction, such as "Abandoned" or "Inner Sphere - General", are always left out.
 */
public final class FactionGenerator {
    private static final Set<FactionTag> MINOR_TAGS = Set.of(FactionTag.MINOR, FactionTag.SMALL);
    private static final Set<FactionTag> IMPORTANT_TAGS =
          Set.of(FactionTag.SUPER, FactionTag.MAJOR, FactionTag.PLAYABLE);
    private static final Set<FactionTag> PLACEHOLDER_TAGS =
          Set.of(FactionTag.SPECIAL, FactionTag.INACTIVE, FactionTag.ABANDONED, FactionTag.HIDDEN);

    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    /** Everything else is a separator in saved campaigns and messages, or not allowed in the names of files. */
    private static final Pattern UNSAFE_CHARACTERS = Pattern.compile("[^A-Za-z0-9 .()&-]");
    private static final Pattern UNSAFE_PLANET_CHARACTERS = Pattern.compile("[^A-Za-z0-9 .()&'-]");
    private static final Pattern PLANET_FACTION = Pattern.compile("<FACTION>([^<]*)</FACTION>");

    private static final String START_MONEY = "180";
    private static final String NO_LOGO = "http://www.megamek.com/NoLogo.jpg";
    private static final String BASE_GUNNERY = "4";
    private static final String BASE_PILOTING = "5";

    private FactionGenerator() {}

    /**
     * Reads the faction files in a folder and selects those for a campaign.
     *
     * @param factionDirectory the folder with MegaMek's faction files, usually {@code data/universe/factions}
     * @param year             the game year
     * @param selection        which of the factions to use
     *
     * @return the factions, sorted by name
     *
     * @throws IOException if the folder has no readable faction files, or the Master Unit List cannot be read
     */
    public static List<GeneratedFaction> generate(Path factionDirectory, int year, FactionSelection selection)
          throws IOException {
        Collection<Faction2> factions = new Factions2(factionDirectory.toString()).getFactions();
        if (factions.isEmpty()) {
            throw new IOException(FactionGeneratorMessages.get("error.noData", factionDirectory.toAbsolutePath()));
        }
        if (selection == FactionSelection.MASTER_UNIT_LIST) {
            return selectFromMul(factionDirectory, year, MulFactionList.load()).factions();
        }
        return select(factions, year, selection);
    }

    /**
     * Selects the factions of the Master Unit List for a campaign.
     *
     * @param factionDirectory the folder with MegaMek's faction files, usually {@code data/universe/factions}. The folder
     *                         {@code commands} next to it has the mercenary commands.
     * @param year             the game year
     * @param list             the Master Unit List
     *
     * @return the factions and what to tell the operator about them
     *
     * @throws IOException if the folder has no readable faction files
     */
    static MulFactionSelector.Selection selectFromMul(Path factionDirectory, int year, MulFactionList list)
          throws IOException {
        List<Faction2> factions = new ArrayList<>(new Factions2(factionDirectory.toString()).getFactions());
        if (factions.isEmpty()) {
            throw new IOException(FactionGeneratorMessages.get("error.noData", factionDirectory.toAbsolutePath()));
        }
        Path commandDirectory = factionDirectory.resolveSibling("commands");
        if (Files.isDirectory(commandDirectory)) {
            factions.addAll(new Factions2(commandDirectory.toString()).getFactions());
        }
        return new MulFactionSelector(list, factions, year).select();
    }

    /**
     * Reads the faction files in a folder and selects those for a campaign.
     *
     * @param factionDirectory the folder with MegaMek's faction files, usually {@code data/universe/factions}
     * @param year             the game year
     * @param includeMinor     {@code false} to leave out minor factions
     *
     * @return the factions, sorted by name
     *
     * @throws IOException if the folder has no readable faction files
     * @deprecated use {@link #generate(Path, int, FactionSelection)}
     */
    @Deprecated(since = "0.8.0.0", forRemoval = true)
    public static List<GeneratedFaction> generate(Path factionDirectory, int year, boolean includeMinor)
          throws IOException {
        return generate(factionDirectory, year, includeMinor ? FactionSelection.ALL : FactionSelection.NO_MINOR);
    }

    /**
     * Selects the factions for a campaign.
     *
     * @param factions  the factions to choose from
     * @param year      the game year
     * @param selection which of the factions to use; not {@link FactionSelection#MASTER_UNIT_LIST}
     *
     * @return the factions, sorted by name
     */
    static List<GeneratedFaction> select(Collection<Faction2> factions, int year, FactionSelection selection) {
        List<Faction2> selected = factions.stream()
              .filter(faction -> isPlayableFaction(faction) && faction.isActiveInYear(year))
              .filter(faction -> isSelected(faction, selection))
              .sorted(Comparator.comparing(Faction2::getKey))
              .toList();

        List<GeneratedFaction> result = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();
        for (Faction2 faction : selected) {
            String name = toSafeName(faction.getName(year));
            // The server finds factions by name, and saves each in a file with that name
            if (!usedNames.add(name.toLowerCase(Locale.ROOT))) {
                name = "%s (%s)".formatted(name, faction.getKey());
                usedNames.add(name.toLowerCase(Locale.ROOT));
            }
            result.add(convert(faction, name));
        }
        result.sort(Comparator.comparing(GeneratedFaction::name));
        return result;
    }

    /**
     * @param faction a faction of MegaMek
     * @param name    its name for MekWars
     *
     * @return the faction for {@code factions.xml}
     */
    static GeneratedFaction convert(Faction2 faction, String name) {
        String color = "#%06x".formatted(faction.getColor().getRGB() & 0xFFFFFF);
        return new GeneratedFaction(faction.getKey(), name, color, faction.is(FactionTag.MERC));
    }

    private static boolean isSelected(Faction2 faction, FactionSelection selection) {
        return switch (selection) {
            case ALL -> true;
            case MASTER_UNIT_LIST -> throw new IllegalArgumentException(selection.name());
            case NO_MINOR -> !isMinor(faction);
            case PLAYABLE -> faction.is(FactionTag.PLAYABLE);
        };
    }

    /**
     * MegaMek does not mark every small faction as minor. One without any mark counts as minor as well, unless it is
     * meant for players: that keeps the Taurian Concordat but not the Axumite Providence.
     */
    private static boolean isMinor(Faction2 faction) {
        boolean isMarkedAsMinor = faction.getTags().stream().anyMatch(MINOR_TAGS::contains);
        boolean isImportant = faction.getTags().stream().anyMatch(IMPORTANT_TAGS::contains);
        return isMarkedAsMinor || !isImportant;
    }

    /**
     * Some entries of MegaMek only group others or mark empty space. Of the groups, mercenaries and pirates for example
     * are meant for players, and are marked as such.
     */
    private static boolean isPlayableFaction(Faction2 faction) {
        boolean isPlaceholder = faction.getTags().stream().anyMatch(PLACEHOLDER_TAGS::contains);
        boolean isGroupOnly = faction.isAggregate() && !faction.is(FactionTag.PLAYABLE);
        return !isPlaceholder && !isGroupOnly;
    }

    /**
     * Removes accents, apostrophes and other characters that MekWars uses as separators or that file names cannot have.
     *
     * @param name the name in MegaMek's data
     *
     * @return the name for MekWars
     */
    static String toSafeName(String name) {
        String withoutAccents = ACCENTS.matcher(Normalizer.normalize(name, Normalizer.Form.NFD)).replaceAll("");
        return UNSAFE_CHARACTERS.matcher(withoutAccents).replaceAll("").trim();
    }

    /**
     * Removes accents and characters that MekWars cannot store from the name of a planet. Planets can have apostrophes.
     *
     * @param name the name in MegaMek's data
     *
     * @return the name for MekWars
     */
    static String toSafePlanetName(String name) {
        String latinName = name.replace("\u00d8", "O").replace("\u00f8", "o").replace("\u0141", "L")
              .replace("\u0142", "l").replace("\u00c6", "Ae").replace("\u00e6", "ae").replace("\u00df", "ss")
              .replace('/', '-').replace('\u2019', '\'');
        String withoutAccents = ACCENTS.matcher(Normalizer.normalize(latinName, Normalizer.Form.NFD)).replaceAll("");
        return UNSAFE_PLANET_CHARACTERS.matcher(withoutAccents).replaceAll("").trim();
    }

    /**
     * Writes the factions in the format of {@code factions.xml}.
     *
     * @param factions the factions to write
     *
     * @return the text of the file
     *
     * @throws IOException if the XML cannot be created
     */
    static String toXml(List<GeneratedFaction> factions) throws IOException {
        StringWriter text = new StringWriter();
        try {
            XMLStreamWriter xml = XMLOutputFactory.newInstance().createXMLStreamWriter(text);
            xml.writeStartDocument("UTF-8", "1.0");
            xml.writeCharacters("\n");
            xml.writeDTD("<!DOCTYPE DOCUMENT SYSTEM \"factions.dtd\">");
            xml.writeCharacters("\n");
            xml.writeStartElement("DOCUMENT");
            xml.writeCharacters("\n\t");
            xml.writeStartElement("MEGAMEKNETFACTIONDATA");
            for (int id = 0; id < factions.size(); id++) {
                writeFaction(xml, factions.get(id), id);
            }
            xml.writeCharacters("\n\t");
            xml.writeEndElement();
            xml.writeCharacters("\n");
            xml.writeEndElement();
            xml.writeCharacters("\n");
            xml.writeEndDocument();
            xml.close();
        } catch (XMLStreamException exception) {
            throw new IOException(exception);
        }
        return text.toString();
    }

    private static void writeFaction(XMLStreamWriter xml, GeneratedFaction faction, int id) throws XMLStreamException {
        xml.writeCharacters("\n\t\t");
        xml.writeStartElement("FACTION");
        writeValue(xml, "NAME", faction.name());
        writeValue(xml, "MONEY", START_MONEY);
        writeValue(xml, "COLOR", faction.color());
        writeValue(xml, "ABBREVIATION", faction.key());
        writeValue(xml, "ISMERCENARY", String.valueOf(faction.mercenary()));
        writeValue(xml, "LOGO", NO_LOGO);
        writeValue(xml, "BASEGUNNER", BASE_GUNNERY);
        writeValue(xml, "BASEPILOT", BASE_PILOTING);
        writeValue(xml, "CONQUERABLE", "true");
        writeValue(xml, "INHOUSEATTACKS", "false");
        writeValue(xml, "MAYUSEBM", "true");
        writeValue(xml, "HOUSEPLAYERCOLOR", faction.color());
        writeValue(xml, "DEFECTTO", "true");
        writeValue(xml, "DEFECTFROM", "true");
        writeValue(xml, "ISNEWBIE", "false");
        writeValue(xml, "ID", String.valueOf(id));
        xml.writeCharacters("\n\t\t");
        xml.writeEndElement();
    }

    private static void writeValue(XMLStreamWriter xml, String element, String value) throws XMLStreamException {
        xml.writeCharacters("\n\t\t\t");
        xml.writeStartElement(element);
        xml.writeCharacters(value);
        xml.writeEndElement();
    }

    /**
     * Writes {@code factions.xml}. A file that is already there is kept under a new name that ends with {@code .bak}.
     *
     * @param factions the factions to write
     * @param output   the file to write
     *
     * @return the copy of the previous file, or {@code null} if there was none
     *
     * @throws IOException if a file cannot be written
     */
    public static @Nullable Path write(List<GeneratedFaction> factions, Path output) throws IOException {
        return writeFile(toXml(factions), output);
    }

    /**
     * Writes a text file. A file that is already there is kept under a new name that ends with {@code .bak}.
     *
     * @param text   the text to write
     * @param output the file to write
     *
     * @return the copy of the previous file, or {@code null} if there was none
     *
     * @throws IOException if a file cannot be written
     */
    static @Nullable Path writeFile(String text, Path output) throws IOException {
        Path target = output.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path backup = null;
        if (Files.exists(target)) {
            backup = findUnusedBackup(target);
            Files.copy(target, backup);
        }
        Files.writeString(target, text, StandardCharsets.UTF_8);
        return backup;
    }

    private static Path findUnusedBackup(Path file) {
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        for (int number = 2; Files.exists(backup); number++) {
            backup = file.resolveSibling("%s.%d.bak".formatted(file.getFileName(), number));
        }
        return backup;
    }

    /**
     * Finds the factions that own planets in {@code planets.xml} but are not among the generated ones. The server cannot
     * give these planets to anyone.
     *
     * @param factions            the generated factions
     * @param planetFile          the {@code planets.xml} of the campaign; it does not have to exist
     * @param trainingFactionName the faction for new players, which the server adds by itself
     *
     * @return the names that are missing, sorted
     *
     * @throws IOException if the file cannot be read
     */
    public static Set<String> findMissingPlanetOwners(List<GeneratedFaction> factions, Path planetFile,
          String trainingFactionName) throws IOException {
        Set<String> missing = new TreeSet<>();
        if (Files.exists(planetFile)) {
            // old planet files are not always valid UTF-8; the names of the factions are plain ASCII
            Matcher owners = PLANET_FACTION.matcher(Files.readString(planetFile, StandardCharsets.ISO_8859_1));
            while (owners.find()) {
                missing.add(owners.group(1).trim());
            }
            missing.remove(trainingFactionName);
            for (GeneratedFaction faction : factions) {
                missing.remove(faction.name());
            }
        }
        return missing;
    }
}
