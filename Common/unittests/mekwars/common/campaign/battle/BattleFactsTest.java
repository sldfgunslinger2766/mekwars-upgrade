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

package mekwars.common.campaign.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import megamek.common.OffBoardDirection;
import megamek.common.enums.GamePhase;
import mekwars.common.campaign.battle.UnitFacts.State;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the message with the facts about a battle, and how the campaign server puts several of them together. */
class BattleFactsTest {
    private static final BattleMoment EARLY = new BattleMoment(2, GamePhase.FIRING);
    private static final BattleMoment LATE = new BattleMoment(5, GamePhase.MOVEMENT);

    private static UnitFacts unit(int id, State state, BattleMoment crippledSince, BattleMoment goneSince) {
        OffBoardDirection edge = (state == State.LEFT) ? OffBoardDirection.NORTH : OffBoardDirection.NONE;
        return new UnitFacts(id, 100 + id, "Hanse", 1, 1500, 2, state, edge, true, false, crippledSince, goneSince);
    }

    private static BattleFacts facts(boolean isNew, int round, UnitFacts... units) {
        return new BattleFacts(isNew, round, false, false, List.of(units));
    }

    @Test
    void theMessageHasAllFacts() {
        BattleFacts facts = new BattleFacts(true, 7, true, true,
              List.of(unit(1, State.LEFT, EARLY, LATE), unit(2, State.ON_MAP, null, null)));

        assertEquals(facts, BattleFacts.parse(facts.toString()));
        assertEquals("BFR|" + facts, facts.toMessage());
    }

    @Test
    void namesCannotBreakTheMessage() {
        UnitFacts facts = new UnitFacts(1, -1, "Bot*1#|", 1, 0, 0, State.OFF_MAP, OffBoardDirection.NONE, false, false,
              null, null);

        assertEquals("Bot_1__", UnitFacts.parse(facts.toString()).owner());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "true*1*false", "true*x*false*false", "true*1*false*false#", "true*1*false*false#1*2*Ann",
                             "true*1*false*false#1*2*Ann*1*0*0*ON_MAP*NONE*false*false*-*3",
                             "true*1*false*false#1*2*Ann*1*0*0*ASLEEP*NONE*false*false*-*-" })
    void damagedMessagesAreRefused(String text) {
        assertThrows(IllegalArgumentException.class, () -> BattleFacts.parse(text));
    }

    @Test
    void newsReplaceOnlyTheUnitsTheyName() {
        BattleFacts known = facts(true, 2, unit(1, State.ON_MAP, null, null), unit(2, State.ON_MAP, null, null));

        BattleFacts all = known.add(facts(false, 5, unit(2, State.DESTROYED, null, LATE)));

        assertEquals(5, all.round());
        assertEquals(List.of(unit(1, State.ON_MAP, null, null), unit(2, State.DESTROYED, null, LATE)), all.units());
    }

    @Test
    void aNewBattleForgetsTheOneBefore() {
        BattleFacts known = facts(true, 5, unit(1, State.DESTROYED, null, LATE));
        BattleFacts next = facts(true, 0, unit(2, State.OFF_MAP, null, null));

        assertEquals(next, known.add(next));
    }

    @Test
    void aLoadedBattleKeepsTheMomentsThatWereKnown() {
        BattleFacts known = facts(true, 3, unit(1, State.ON_MAP, EARLY, null), unit(2, State.DESTROYED, null, EARLY),
              unit(3, State.DESTROYED, EARLY, EARLY));

        BattleFacts all = known.add(facts(false, 5, unit(1, State.ON_MAP, LATE, null),
              unit(2, State.DESTROYED, null, LATE), unit(3, State.ON_MAP, null, null)));

        assertEquals(List.of(unit(1, State.ON_MAP, EARLY, null), unit(2, State.DESTROYED, null, EARLY),
              unit(3, State.ON_MAP, null, null)), all.units(), "unit 3 was saved before it was destroyed");
    }

    @Test
    void phasesWithReportsBelongToThePhaseBefore() {
        assertEquals(EARLY, BattleMoment.of(2, GamePhase.FIRING_REPORT));
        assertEquals(new BattleMoment(2, GamePhase.END), BattleMoment.of(2, GamePhase.VICTORY));
        assertEquals(-1, Integer.signum(EARLY.compareTo(new BattleMoment(2, GamePhase.PHYSICAL))));
        assertEquals(-1, Integer.signum(EARLY.compareTo(LATE)), "a later round counts more than the phase");
    }
}
