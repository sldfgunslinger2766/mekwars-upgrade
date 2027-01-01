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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.StringTokenizer;
import java.util.Vector;

import megamek.common.equipment.EquipmentType;
import megamek.common.equipment.WeaponMounted;
import megamek.common.equipment.WeaponType;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.campaign.fronts.FrontBattleRules;
import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.commands.FrontRegionCommand;
import mekwars.server.campaign.commands.mod.ModFrontRegionCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests who chooses the next region of a front, and which units the operator allows. */
class FrontRegionsTest {
    private static final Path SUPPLIED = Path.of(System.getProperty("mekwars.templates"), "server-dist", "data", "fronts");
    private static final long HOUR = 3_600_000;

    @TempDir
    private Path saves;

    private TestCampaign campaign;
    private SHouse wolf;
    private Fronts fronts;
    private SFront front;
    private SPlayer ulric;
    private SPlayer natasha;

    @BeforeEach
    void startCampaign() {
        campaign = new TestCampaign().set("UseFronts", true);
        wolf = new SHouse(11, "Clan Wolf", "#FFFF00", 4, 5, "CW");
        SHouse comStar = new SHouse(12, "ComStar", "#FFFFFF", 4, 5, "CS");
        campaign.main().getData().addHouse(wolf);
        campaign.main().getData().addHouse(comStar);
        ulric = login("Ulric", 21, wolf);
        natasha = login("Natasha", 22, wolf);
        login("Focht", 31, comStar);
        begin(new FrontParty(Kind.FACTION, 11, "Clan Wolf"));
    }

    private void begin(FrontParty invader) {
        fronts = Fronts.load(SUPPLIED, saves);
        doReturn(fronts).when(campaign.main()).getFronts();
        front = fronts.start(fronts.getDescription("ClanWolf"), invader, new FrontParty(Kind.FACTION, 12, "ComStar"),
              new ChaosRules(campaign.main()::getConfig)).orElseThrow();
    }

    @AfterEach
    void closeCampaign() throws IOException {
        campaign.close();
        Files.deleteIfExists(Path.of("campaign", "topserverid.dat"));
        Files.deleteIfExists(Path.of("campaign", "topserverid.bak"));
    }

    private SPlayer login(String name, int number, SHouse house) {
        SPlayer player = campaign.mockPlayer(name, house);
        when(player.getPlayerId()).thenReturn(number);
        house.getReservePlayers().put(name.toLowerCase(Locale.ROOT), player);
        return player;
    }

    /** Ulric wins the first region. Two regions follow it. */
    private void win() {
        int number = front.startBattle(21, 31, () -> 3).number();
        fronts.getBattles().onResult(new FrontReference("ClanWolf", number),
              front.getSave().findBattle(number).orElseThrow().attacker() == FrontSide.INVADER);
        assertEquals(List.of("GolijaPalisades", "PozoristuMountains"), front.getSave().state().choices());
    }

    private String send(String userName, String arguments) {
        campaign.messages().clear();
        new FrontRegionCommand().process(new StringTokenizer(arguments, "#"), userName);
        return String.join("\n", campaign.messages());
    }

    private String getRegion() {
        return front.getSave().state().region();
    }

    /** As if the choice had begun so many hours earlier. */
    private void letTimePass(int hours) {
        front.setChoiceSince(front.getSave().choice().since() - (hours * HOUR));
    }

    @Test
    void theWinnerOfTheBattleChooses() {
        win();
        String offer = String.join("\n", campaign.messages());
        assertTrue(offer.contains("Ulric: AM:Choose the next region"), offer);
        assertFalse(offer.contains("Natasha: AM:Choose"), offer);

        assertTrue(send("Natasha", "ClanWolf#GolijaPalisades").contains("You cannot choose"));
        assertTrue(send("Focht", "ClanWolf#GolijaPalisades").contains("You cannot choose"));
        assertTrue(send("Ulric", "ClanWolf#Atlantis").contains("frontregion#ClanWolf#PozoristuMountains"));
        assertEquals("", getRegion());

        assertTrue(send("Ulric", "ClanWolf#golija palisades").contains("The next region is Golija Palisades"));
        assertEquals("GolijaPalisades", getRegion());
        assertTrue(send("Ulric", "ClanWolf#PozoristuMountains").contains("no region to choose"));
    }

    @Test
    void theLeadersChoose() {
        campaign.set("FrontRegionChoice", "Leader");
        wolf.addLeader("Natasha");
        win();

        assertTrue(send("Ulric", "ClanWolf#GolijaPalisades").contains("You cannot choose"));
        send("Natasha", "ClanWolf#PozoristuMountains");

        assertEquals("PozoristuMountains", getRegion());
    }

    @Test
    void aSinglePlayerAlwaysChooses() {
        front.end(null);
        campaign.set("FrontRegionChoice", "Leader");
        begin(new FrontParty(Kind.PLAYER, 21, "Ulric"));
        win();

        send("Natasha", "ClanWolf#GolijaPalisades");
        assertEquals("", getRegion());
        send("Ulric", "ClanWolf#GolijaPalisades");

        assertEquals("GolijaPalisades", getRegion());
    }

    @Test
    void votesCountWhenTheTimeIsOver() {
        campaign.set("FrontRegionChoice", "Vote");
        login("Anastasius", 23, wolf);
        win();
        send("Ulric", "ClanWolf#GolijaPalisades");
        send("Natasha", "ClanWolf#GolijaPalisades");
        send("Anastasius", "ClanWolf#PozoristuMountains");
        String answer = send("Natasha", "ClanWolf#PozoristuMountains");
        assertTrue(answer.contains("You have voted for Pozoristu Mountains"), answer);
        assertEquals(2, front.getSave().choice().countVotes("PozoristuMountains"), "A new vote replaces the old one");

        // votes outlive a restart
        fronts = Fronts.load(SUPPLIED, saves);
        doReturn(fronts).when(campaign.main()).getFronts();
        front = fronts.getCampaign("ClanWolf");

        letTimePass(23);
        fronts.getRegions().checkTime();
        assertEquals("", getRegion());
        letTimePass(1);
        fronts.getRegions().checkTime();
        assertEquals("PozoristuMountains", getRegion());
    }

    @Test
    void theDiceDecideIfNobodyChooses() {
        doReturn(1).when(campaign.main()).getRandomNumber(anyInt());
        win();
        letTimePass(24);

        fronts.getRegions().checkTime();

        assertEquals("PozoristuMountains", getRegion());
    }

    @Test
    void withoutALimitOnlyTheStaffCanHelp() {
        campaign.set("FrontRegionHours", 0);
        win();
        letTimePass(10_000);
        fronts.getRegions().checkTime();
        assertEquals("", getRegion());

        when(campaign.server().getUserLevel(anyString())).thenReturn(IAuthenticator.NONE);
        new ModFrontRegionCommand().process(new StringTokenizer("ClanWolf#GolijaPalisades", "#"), "Focht");
        assertEquals("", getRegion());
        when(campaign.server().getUserLevel(anyString())).thenReturn(IAuthenticator.MODERATOR);
        new ModFrontRegionCommand().process(new StringTokenizer("ClanWolf#GolijaPalisades", "#"), "Focht");
        assertEquals("GolijaPalisades", getRegion());
    }

    @Test
    void whoLogsInSeesTheChoice() {
        win();
        campaign.messages().clear();

        FrontOrders.onLogin(ulric);
        FrontOrders.onLogin(natasha);

        String messages = String.join("\n", campaign.messages());
        assertTrue(messages.contains("Ulric: AM:Choose the next region"), messages);
        assertFalse(messages.contains("Natasha"), messages);
    }

    private static SArmy armyWith(int type, String weapon) {
        EquipmentType.initializeTypes();
        WeaponMounted mounted = mock(WeaponMounted.class);
        when(mounted.getType()).thenReturn((WeaponType) EquipmentType.get(weapon));
        Entity entity = mock(Entity.class);
        when(entity.getWeaponList()).thenReturn(List.of(mounted));
        SUnit unit = mock(SUnit.class);
        when(unit.getType()).thenReturn(type);
        when(unit.getEntity()).thenReturn(entity);
        SArmy army = mock(SArmy.class);
        when(army.getUnits()).thenReturn(new Vector<>(List.of(unit)));
        return army;
    }

    @ParameterizedTest
    @CsvSource({ "false, false, 0, ISLongTom, noArtillery", "false, true, 0, ISLongTom,", "false, true, 5, ISMediumLaser, noAerospace",
                 "true, false, 5, ISMediumLaser,", "false, false, 0, ISMediumLaser,", "true, false, 5, ISLongTom, noArtillery" })
    void theOperatorDecidesAboutAerospaceUnitsAndArtillery(boolean hasAerospace, boolean hasArtillery, int type,
          String weapon, String problem) {
        assertEquals(5, Unit.AERO);
        FrontBattleRules rules = new FrontBattleRules("Front", "Tukayyid", false, 33, 100, 30, true, hasAerospace,
              hasArtillery);

        assertEquals(Optional.ofNullable(problem), FrontArmies.findForbidden(armyWith(type, weapon), rules));
    }
}
