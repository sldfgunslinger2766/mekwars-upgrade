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

package mekwars.server.campaign.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.CampaignData;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.ImmunityThread;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.util.ExclusionList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests who can be attacked while fighting a bot. Theodore does, and Hanse wants to attack. */
class BotBattleGuestsTest {
    private final TestCampaign campaign = new TestCampaign();
    private final SHouse davion = mock(SHouse.class);
    private final SHouse kurita = mock(SHouse.class);
    private final ImmunityThread immunity = mock(ImmunityThread.class);
    private final Operation raid = mock(Operation.class);
    private final ShortOperation battle = mock(ShortOperation.class);
    private final SArmy attackers = mock(SArmy.class);
    private final SArmy target = mock(SArmy.class);
    private SPlayer hanse;
    private SPlayer theodore;

    @BeforeEach
    void createBattle() {
        campaign.set("IPCheck", false);
        CampaignData data = mock(CampaignData.class);
        when(data.getAllHouses()).thenReturn(List.of(davion, kurita));
        doReturn(data).when(campaign.main()).getData();
        doReturn(immunity).when(campaign.main()).getImmunityThread();
        hanse = player("Hanse", davion, attackers);
        theodore = player("Theodore", kurita, target);
        when(davion.getFightingPlayers()).thenReturn(new ConcurrentHashMap<>());
        when(kurita.getFightingPlayers()).thenReturn(new ConcurrentHashMap<>(Map.of("theodore", theodore)));
        when(attackers.getOpponents()).thenReturn(new Vector<>());
        doReturn(new TreeMap<>(Map.of("Raid", ""))).when(attackers).getLegalOperations();
        when(attackers.matches(target, raid)).thenReturn(true);
        when(raid.getBooleanValue(BotBattleGuests.KEY)).thenReturn(true);
        when(campaign.operations().getOperation("Raid")).thenReturn(raid);
        when(campaign.operations().getShortOpForPlayer(theodore)).thenReturn(battle);
        when(battle.getName()).thenReturn("Raid");
        when(battle.isBotBattle()).thenReturn(true);
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    private SPlayer player(String name, SHouse house, SArmy army) {
        SPlayer player = campaign.mockPlayer(name, house);
        ExclusionList exclusions = mock(ExclusionList.class);
        when(exclusions.checkExclude(anyString())).thenReturn(ExclusionList.NO_EXCLUSION);
        when(player.getExclusionList()).thenReturn(exclusions);
        when(player.getArmies()).thenReturn(new Vector<>(List.of(army)));
        return player;
    }

    @Test
    void operationDecidesWhetherPlayersCanLeave() {
        assertSame(battle, BotBattleGuests.findBattle(theodore));
        assertEquals(List.of(target), BotBattleGuests.getOpponents(attackers, hanse));

        when(raid.getBooleanValue(BotBattleGuests.KEY)).thenReturn(false);

        assertNull(BotBattleGuests.findBattle(theodore));
        assertEquals(List.of(), BotBattleGuests.getOpponents(attackers, hanse));
    }

    @Test
    void onlyRunningBattlesWithBotsCount() {
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_REPORTING);
        assertNull(BotBattleGuests.findBattle(theodore));
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        when(battle.isBotBattle()).thenReturn(false);
        assertNull(BotBattleGuests.findBattle(theodore));
        assertNull(BotBattleGuests.findBattle(hanse));
    }

    @Test
    void usualLimitsOfOpponentsCount() {
        when(immunity.isImmune(theodore)).thenReturn(true);
        assertEquals(List.of(), BotBattleGuests.getOpponents(attackers, hanse));
        when(immunity.isImmune(theodore)).thenReturn(false);
        when(attackers.matches(any(), any())).thenReturn(false);
        assertEquals(List.of(), BotBattleGuests.getOpponents(attackers, hanse));
        when(attackers.matches(any(), any())).thenReturn(true);
        when(target.isDisabled()).thenReturn(true);
        assertEquals(List.of(), BotBattleGuests.getOpponents(attackers, hanse));
    }

    @Test
    void factionMembersNeedPermission() {
        when(theodore.getHouseFightingFor()).thenReturn(davion);
        assertEquals(List.of(), BotBattleGuests.getOpponents(attackers, hanse));
        when(raid.getBooleanValue("AllowInFaction")).thenReturn(true);
        assertEquals(List.of(target), BotBattleGuests.getOpponents(attackers, hanse));
    }
}
