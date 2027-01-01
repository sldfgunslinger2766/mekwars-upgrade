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
package mekwars.common.campaign.fronts;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;

import mekwars.common.campaign.fronts.FrontState.Outcome;
import mekwars.common.chaos.ForceRules;
import mekwars.common.util.SafeXml;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Writes campaigns on fronts as XML and reads them again. */
public final class FrontSaveXml {
    private static final String ROOT = "frontCampaign";

    private FrontSaveXml() {}

    /**
     * @param save a campaign
     *
     * @return the content of its file. It has only ASCII characters, so that the character set of the server does not matter
     */
    public static String write(FrontSave save) {
        try {
            Document document = SafeXml.createBuilder().newDocument();
            Element root = document.createElement(ROOT);
            document.appendChild(root);
            set(root, Map.of("version", FrontXml.FORMAT_VERSION, "front", save.front()));
            writeParty(root, "invader", save.invader());
            writeParty(root, "defender", save.defender());

            FrontRules rules = save.rules();
            set(append(root, "rules"), Map.of("winsPerRegion", rules.winsPerRegion(), "regionLimit", rules.regionLimit(),
                  "hasMomentum", rules.hasMomentum(), "momentumChance", rules.momentumChance(), "balancedChance",
                  rules.balancedChance()));
            ForceRules forces = save.forces();
            set(append(root, "forces"), Map.of("size", save.size(), "budget", forces.budget(), "pilotSteps",
                  forces.pilotSteps(), "freeSupport", forces.freeSupport(), "budgetPerPoint", forces.budgetPerPoint(),
                  "battlePerPoint", forces.battlePerPoint(), "isOnlyForSupport", forces.isOnlyForSupport()));
            writeState(append(root, "state"), save.state());
            Element battles = append(root, "battles");
            battles.setAttribute("last", String.valueOf(save.lastBattle()));
            save.battles().forEach(battle -> set(append(battles, "battle"), Map.of("number", battle.number(), "invader",
                  battle.invader(), "defender", battle.defender(), "region", battle.region(), "regionsDone",
                  battle.regionsDone(), "track", battle.track(), "attacker", battle.attacker(), "stage", battle.stage(),
                  "since", battle.since())));
            if (!save.state().choices().isEmpty()) {
                FrontChoice choice = save.choice();
                Element element = append(root, "regionChoice");
                set(element, Map.of("winner", choice.winner(), "since", choice.since()));
                choice.votes().forEach((player, region) -> set(append(element, "vote"), Map.of("player", player, "region",
                      region)));
            }
            return SafeXml.toText(document, StandardCharsets.US_ASCII) + System.lineSeparator();
        } catch (ParserConfigurationException | TransformerException ex) {
            throw new IllegalStateException("Unable to write the front " + save.front(), ex);
        }
    }

    private static void writeParty(Element root, String tag, FrontParty party) {
        set(append(root, tag), Map.of("kind", party.kind(), "number", party.number(), "name", party.name()));
    }

    private static void writeState(Element element, FrontState state) {
        set(element, Map.of("outcome", state.outcome(), "isAfterLoss", state.isAfterLoss(), "isReturn", state.isReturn(),
              "invaderWins", state.invaderWins(), "defenderWins", state.defenderWins(), "battles", state.battles(),
              "regionsDone", state.regionsDone(), "momentum", state.momentum()));
        if (!state.region().isEmpty()) {
            element.setAttribute("region", state.region());
        }
        writeKeys(element, "choice", state.choices());
        writeKeys(element, "objective", state.objectives());
        writeKeys(element, "visited", state.visited());
        writeKeys(element, "played", state.played());
        writeKeys(element, "playedHere", state.playedHere());
        writeKeys(element, "won", state.won());
    }

    private static void writeKeys(Element parent, String tag, Collection<String> keys) {
        keys.forEach(key -> append(parent, tag).setAttribute("key", key));
    }

    private static Element append(Element parent, String tag) {
        Element element = parent.getOwnerDocument().createElement(tag);
        parent.appendChild(element);
        return element;
    }

    private static void set(Element element, Map<String, Object> attributes) {
        attributes.forEach((name, value) -> element.setAttribute(name, String.valueOf(value)));
    }

    /**
     * Reads a campaign. It does not check if the front still has all regions, see {@link FrontSave#findMissing}.
     *
     * @param text the content of the file
     *
     * @return the campaign
     *
     * @throws IOException if the content makes no sense
     */
    public static FrontSave read(String text) throws IOException {
        Element root = FrontXml.parse(text.getBytes(StandardCharsets.UTF_8), ROOT);
        Element rules = FrontXml.getChild(root, "rules");
        Element forces = FrontXml.getChild(root, "forces");
        try {
            FrontState state = readState(FrontXml.getChild(root, "state"));
            return new FrontSave(FrontXml.getAttribute(root, "front"), readParty(root, "invader"),
                  readParty(root, "defender"),
                  new FrontRules(getNumber(rules, "winsPerRegion"), getNumber(rules, "regionLimit"),
                        getSwitch(rules, "hasMomentum"), getNumber(rules, "momentumChance"),
                        getNumber(rules, "balancedChance")), FrontXml.getAttribute(forces, "size"),
                  new ForceRules(getNumber(forces, "budget"), getNumber(forces, "pilotSteps"),
                        getNumber(forces, "freeSupport"), getNumber(forces, "budgetPerPoint"),
                        getNumber(forces, "battlePerPoint"), getSwitch(forces, "isOnlyForSupport")),
                  state, readBattles(FrontXml.getChild(root, "battles")),
                  getNumber(FrontXml.getChild(root, "battles"), "last"),
                  state.choices().isEmpty() ? FrontChoice.NONE : readChoice(FrontXml.getChild(root, "regionChoice")));
        } catch (IllegalArgumentException ex) {
            throw new IOException(ex.getMessage(), ex);
        }
    }

    private static FrontChoice readChoice(Element element) throws IOException {
        Map<Integer, String> votes = new HashMap<>();
        for (Element vote : FrontXml.getChildren(element, "vote")) {
            votes.put(getNumber(vote, "player"), FrontXml.getAttribute(vote, "region"));
        }
        return new FrontChoice(getNumber(element, "winner"), Long.parseLong(FrontXml.getAttribute(element, "since")), votes);
    }

    private static List<FrontBattle> readBattles(Element parent) throws IOException {
        List<FrontBattle> battles = new ArrayList<>();
        for (Element element : FrontXml.getChildren(parent, "battle")) {
            battles.add(new FrontBattle(getNumber(element, "number"), getNumber(element, "invader"),
                  getNumber(element, "defender"), FrontXml.getAttribute(element, "region"),
                  getNumber(element, "regionsDone"), FrontXml.getAttribute(element, "track"),
                  FrontXml.find(FrontSide.class, FrontXml.getAttribute(element, "attacker")),
                  FrontXml.find(FrontBattle.Stage.class, FrontXml.getAttribute(element, "stage")),
                  Long.parseLong(FrontXml.getAttribute(element, "since"))));
        }
        return battles;
    }

    private static FrontParty readParty(Element root, String tag) throws IOException {
        Element element = FrontXml.getChild(root, tag);
        return new FrontParty(FrontXml.find(FrontParty.Kind.class, FrontXml.getAttribute(element, "kind")),
              getNumber(element, "number"), FrontXml.getAttribute(element, "name"));
    }

    private static FrontState readState(Element element) throws IOException {
        return new FrontState(element.getAttribute("region"), readKeys(element, "choice"),
              getSwitch(element, "isAfterLoss"), getSwitch(element, "isReturn"), getNumber(element, "invaderWins"),
              getNumber(element, "defenderWins"), getNumber(element, "battles"), getNumber(element, "regionsDone"),
              getNumber(element, "momentum"), new HashSet<>(readKeys(element, "objective")),
              new HashSet<>(readKeys(element, "visited")), new HashSet<>(readKeys(element, "played")),
              new HashSet<>(readKeys(element, "playedHere")), new HashSet<>(readKeys(element, "won")),
              FrontXml.find(Outcome.class, FrontXml.getAttribute(element, "outcome")));
    }

    private static List<String> readKeys(Element parent, String tag) throws IOException {
        return FrontXml.getAttributes(parent, tag, "key");
    }

    private static int getNumber(Element element, String attribute) throws IOException {
        // NumberFormatException is an IllegalArgumentException, too
        return Integer.parseInt(FrontXml.getAttribute(element, attribute));
    }

    private static boolean getSwitch(Element element, String attribute) throws IOException {
        String value = FrontXml.getAttribute(element, attribute);
        if (!"true".equals(value) && !"false".equals(value)) {
            throw new IOException("Neither true nor false: " + value);
        }
        return "true".equals(value);
    }
}
