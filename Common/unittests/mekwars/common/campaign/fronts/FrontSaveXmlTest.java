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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.chaos.ForceRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests that a campaign on a front is the same after it was saved and read. */
class FrontSaveXmlTest {
    private static final FrontRules RULES = new FrontRules(2, 7, false, 5, 2);
    private static final ForceRules FORCES = new ForceRules(40_000, 1, 12, 500, 165, true);

    private Front front;
    private FrontCampaign campaign;
    private FrontSave save;

    @BeforeEach
    void begin() throws IOException {
        front = SuppliedFrontsTest.read("ClanWolf");
        campaign = new FrontCampaign(front, RULES);
        save = new FrontSave(front.key(), new FrontParty(Kind.PLAYER, 7, "Jürgen <\"&>"),
              new FrontParty(Kind.BOT, -3, "ComStar"), RULES, "Star", FORCES, campaign.begin(), List.of(), 0,
              FrontChoice.NONE);
    }

    private void win(FrontSide side) {
        FrontState state = save.state();
        save = save.withState(campaign.finishBattle(state, campaign.rollTrack(state, () -> 1).key(), side));
    }

    @Test
    void everyStateOfACampaignIsTheSameAfterReading() throws IOException {
        assertEquals(save, FrontSaveXml.read(FrontSaveXml.write(save)));
        win(FrontSide.DEFENDER);
        win(FrontSide.INVADER);
        assertEquals(save, FrontSaveXml.read(FrontSaveXml.write(save)));
        win(FrontSide.INVADER);
        assertEquals(2, save.state().choices().size(), "The invader must choose");
        assertEquals(save, FrontSaveXml.read(FrontSaveXml.write(save)));

        save = save.withState(campaign.choose(save.state(), "GolijaPalisades"));
        win(FrontSide.INVADER);
        win(FrontSide.INVADER);
        assertEquals(Set.of("GolijaPalisades"), save.state().objectives());
        assertEquals(save, FrontSaveXml.read(FrontSaveXml.write(save)));
        save = save.withState(campaign.giveUp(save.state(), FrontSide.DEFENDER));
        assertEquals(save, FrontSaveXml.read(FrontSaveXml.write(save)));
    }

    @Test
    void battlesAreTheSameAfterReading() throws IOException {
        save = save.startBattle(campaign, 7, 9, () -> 2, 1_800_000_000_000L).startBattle(campaign, 8, 10, () -> 5, 3);
        save = save.withStage(2, FrontBattle.Stage.RUNNING, 4);

        assertEquals(save, FrontSaveXml.read(FrontSaveXml.write(save)));
        assertThrows(IOException.class,
              () -> FrontSaveXml.read(FrontSaveXml.write(save).replace("last=\"2\"", "last=\"1\"")));
    }

    @Test
    void votesAreTheSameAfterReading() throws IOException {
        win(FrontSide.INVADER);
        save = save.startBattle(campaign, 7, 9, () -> 2, 3).finishBattle(campaign, 1, FrontSide.INVADER, 1_800_000_000_000L);
        assertEquals(new FrontChoice(7, 1_800_000_000_000L, Map.of()), save.choice());
        save = save.withVote(8, "GolijaPalisades").withVote(7, "PozoristuMountains");

        String text = FrontSaveXml.write(save);

        assertEquals(save, FrontSaveXml.read(text));
        assertThrows(IllegalArgumentException.class, () -> save.withVote(9, "NewPannonianPlains"));
        assertThrows(IOException.class, () -> FrontSaveXml.read(text.replace("player=\"8\" region=\"GolijaPalisades\"",
              "player=\"8\" region=\"Atlantis\"")));
        assertEquals(FrontChoice.NONE, save.withState(campaign.choose(save.state(), "GolijaPalisades")).choice());
    }

    /** The server writes its files in the character set of the computer. */
    @Test
    void theFileHasOnlyAsciiCharacters() {
        String text = FrontSaveXml.write(save);

        assertTrue(text.chars().allMatch(character -> character < 128), text);
        assertTrue(text.endsWith("\n"));
    }

    @ParameterizedTest
    @CsvSource({ "momentum=\"1\", momentum=\"2\"", "battles=\"0\", battles=\"-1\"", "battles=\"0\", battles=\"many\"",
                 "region=\"NewPannonianPlains\", region=\"\"", "invaderWins=\"0\", invaderWins=\"2\"",
                 "winsPerRegion=\"2\", winsPerRegion=\"0\"", "hasMomentum=\"false\", hasMomentum=\"no\"",
                 "outcome=\"RUNNING\", outcome=\"OVER\"", "budget=\"40000\", budget=\"0\"",
                 "kind=\"BOT\", kind=\"NOBODY\"", "version=\"1\", version=\"2\"", "</frontCampaign>, ''" })
    void nonsenseIsRefused(String before, String after) {
        String text = FrontSaveXml.write(save);
        assertTrue(text.contains(before), text);

        assertThrows(IOException.class, () -> FrontSaveXml.read(text.replaceFirst(before, after)));
    }

    @Test
    void nobodyFightsAgainstThemselves() {
        FrontParty other = new FrontParty(Kind.PLAYER, 7, "Another name");

        assertThrows(IllegalArgumentException.class,
              () -> new FrontSave(front.key(), save.invader(), other, RULES, "Star", FORCES, save.state(), List.of(), 0,
                    FrontChoice.NONE));
    }

    @Test
    void aRegionThatTheFrontNoLongerHasIsMissing() throws IOException {
        assertEquals(Set.of(), save.findMissing(front));

        assertEquals(Set.of("NewPannonianPlains"), save.findMissing(SuppliedFrontsTest.read("ClanGhostBear")));
    }

    @Test
    void aRegionThatIsNoObjectiveAnyMoreIsMissing() {
        FrontState state = new FrontState("PozoristuMountains", List.of(), false, false, 0, 0, 0, 2, 1,
              Set.of("NewPannonianPlains"), Set.of(), Set.of(), Set.of(), Set.of("Unknown"), FrontState.Outcome.RUNNING);

        assertEquals(Set.of("NewPannonianPlains", "Unknown"), save.withState(state).findMissing(front));
    }

    @Test
    void aNewNameIsOnlyForTheSameParty() {
        assertEquals("Hans", save.withName(new FrontParty(Kind.PLAYER, 7, "Hans")).invader().name());
        assertEquals(save, save.withName(new FrontParty(Kind.FACTION, 7, "Hans")));
    }
}
