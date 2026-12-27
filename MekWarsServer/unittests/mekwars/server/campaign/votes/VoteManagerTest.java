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

package mekwars.server.campaign.votes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests who can vote for whom, and how votes are counted and withdrawn. */
class VoteManagerTest {
    private final CampaignMain campaign = mock(CampaignMain.class);
    private final SHouse davion = mock(SHouse.class);
    private final SHouse liao = mock(SHouse.class);
    private final VoteManager votes = new VoteManager(campaign);

    @BeforeEach
    void setUp() {
        for (String name : new String[] {"Ann", "Bob", "Cid"}) {
            when(campaign.getHouseForPlayer(name)).thenReturn(davion);
        }
        when(campaign.getHouseForPlayer("Lee")).thenReturn(liao);
        when(campaign.getHouseForPlayer("Mai")).thenReturn(liao);
    }

    private static SPlayer player(String name) {
        SPlayer player = mock(SPlayer.class);
        when(player.getName()).thenReturn(name);
        return player;
    }

    private boolean vote(int type, String caster, String recipient) {
        return votes.addVote(new Vote(type, caster, recipient));
    }

    private static List<String> names(List<Vote> list) {
        return list.stream().map(vote -> vote.getCaster() + ">" + vote.getRecipient()).toList();
    }

    @ParameterizedTest
    @CsvSource({"Ann, Lee", "Ann, Nobody", "Nobody, Ann", "Nobody, Stranger"})
    void voteOutsideTheOwnFactionIsRejected(String caster, String recipient) {
        assertFalse(vote(Vote.POSITIVE_VOTE, caster, recipient));
        assertTrue(votes.getAllVotesBy(player(caster)).isEmpty());
    }

    @Test
    void onlyOneVoteForTheSamePlayer() {
        assertTrue(vote(Vote.POSITIVE_VOTE, "Ann", "Bob"));

        assertFalse(vote(Vote.NEGATIVE_VOTE, "Ann", "Bob"));
        assertTrue(vote(Vote.NEGATIVE_VOTE, "Ann", "Cid"));
        assertTrue(vote(Vote.NEGATIVE_VOTE, "Bob", "Ann"));
    }

    @Test
    void votesAreListedByPlayerFactionAndKind() {
        vote(Vote.POSITIVE_VOTE, "Ann", "Bob");
        vote(Vote.NEGATIVE_VOTE, "Cid", "Bob");
        vote(Vote.POSITIVE_VOTE, "Ann", "Cid");
        vote(Vote.POSITIVE_VOTE, "Lee", "Mai");

        assertEquals(List.of("Ann>Bob", "Cid>Bob"), names(votes.getAllVotesFor(player("Bob"))));
        assertEquals(List.of("Cid>Bob"), names(votes.getAllVotesFor(player("Bob"), Vote.NEGATIVE_VOTE)));
        assertEquals(List.of("Ann>Bob", "Ann>Cid"), names(votes.getAllVotesBy(player("Ann"))));
        assertEquals(List.of(), names(votes.getAllVotesBy(player("Ann"), Vote.NEGATIVE_VOTE)));
        assertEquals(List.of("Lee>Mai"), names(votes.getAllHouseVotes(liao)));
        assertEquals(List.of("Ann>Bob", "Ann>Cid"), names(votes.getAllHouseVotes(davion, Vote.POSITIVE_VOTE)));
    }

    @Test
    void onlyAVoteOfTheSameKindIsRemoved() {
        vote(Vote.POSITIVE_VOTE, "Ann", "Bob");

        assertFalse(votes.removeVote(new Vote(Vote.NEGATIVE_VOTE, "Ann", "Bob")));
        assertTrue(votes.removeVote(new Vote(Vote.POSITIVE_VOTE, "Ann", "Bob")));
        assertFalse(votes.removeVote(new Vote(Vote.POSITIVE_VOTE, "Ann", "Bob")));
        assertTrue(vote(Vote.NEGATIVE_VOTE, "Ann", "Bob"));
    }

    @Test
    void votesForOrByAPlayerCanAllBeRemoved() {
        vote(Vote.POSITIVE_VOTE, "Ann", "Bob");
        vote(Vote.NEGATIVE_VOTE, "Cid", "Bob");
        vote(Vote.POSITIVE_VOTE, "Bob", "Ann");
        vote(Vote.POSITIVE_VOTE, "Bob", "Cid");
        vote(Vote.POSITIVE_VOTE, "Ann", "Cid");

        votes.removeAllVotesForPlayer(player("Bob"));
        assertEquals(List.of("Bob>Ann", "Bob>Cid", "Ann>Cid"), names(votes.getAllHouseVotes(davion)));

        votes.removeAllVotesByPlayer(player("Bob"));
        assertEquals(List.of("Ann>Cid"), names(votes.getAllHouseVotes(davion)));
    }
}
