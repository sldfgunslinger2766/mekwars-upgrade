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

package mekwars.server.campaign.months;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Hashtable;
import java.util.List;
import java.util.StringTokenizer;

import mekwars.common.chaos.RepairTime;
import mekwars.common.CampaignData;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.commands.Command;
import mekwars.server.campaign.commands.admin.AdminAdvanceMonthAllCommand;
import mekwars.server.campaign.commands.admin.AdminAdvanceMonthFactionCommand;
import mekwars.server.campaign.commands.admin.AdminSetMonthCommand;
import mekwars.server.campaign.commands.mod.ModAdvanceMonthCommand;
import mekwars.server.campaign.commands.mod.ModCampaignMonthCommand;
import mekwars.server.campaign.commands.mod.ModOpenDowntimeCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what the staff can do with campaign months, for single players and for groups, online and offline. */
class MonthOrdersTest {
    private final TestCampaign campaign = new TestCampaign().set("UseCampaignMonths", true);
    private SHouse davion;
    private SHouse liga;
    private SPlayer hanse;
    private SPlayer janos;

    @BeforeEach
    void createPlayers() throws IOException {
        deleteFiles();
        when(campaign.server().getUserLevel(anyString())).thenReturn(200);
        davion = house("Davion", 1);
        liga = house("Free Worlds League", 2);
        CampaignData data = mock(CampaignData.class);
        when(data.getAllHouses()).thenReturn(List.of(davion, liga));
        when(data.getHouseByName("Free Worlds League")).thenReturn(liga);
        doReturn(data).when(campaign.main()).getData();
        hanse = player("Hanse", davion);
        janos = player("Janos", liga);
        setOnline(davion, hanse);
        setOnline(liga, janos);
    }

    @AfterEach
    void cleanUp() throws IOException {
        campaign.close();
        deleteFiles();
    }

    private static void deleteFiles() throws IOException {
        Files.deleteIfExists(MonthGrants.FILE);
        Files.deleteIfExists(MonthHistory.FILE);
        MonthOrders.forgetAll();
    }

    private static SHouse house(String name, int id) {
        SHouse house = mock(SHouse.class);
        when(house.getName()).thenReturn(name);
        when(house.getId()).thenReturn(id);
        return house;
    }

    private SPlayer player(String name, SHouse house) {
        SPlayer player = campaign.mockPlayer(name, house);
        when(player.getPlayerMonth()).thenReturn(new PlayerMonth());
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        return player;
    }

    private static void setOnline(SHouse house, SPlayer... players) {
        Hashtable<String, SPlayer> online = new Hashtable<>();
        for (SPlayer player : players) {
            online.put(player.getName().toLowerCase(), player);
        }
        when(house.getAllOnlinePlayers()).thenReturn(online);
    }

    private static int month(SPlayer player) {
        return player.getPlayerMonth().getNumber();
    }

    private static void send(Command command, String arguments) {
        command.process(new StringTokenizer(arguments, "#"), "Carol");
    }

    private void assertMessage(String text) {
        assertTrue(campaign.messages().stream().anyMatch(message -> message.contains(text)),
              text + " is not in " + campaign.messages());
    }

    @Test
    void moderatorAdvancesAPlayerWithoutChangingTheDowntime() {
        send(new ModAdvanceMonthCommand(), "Hanse#3");

        assertEquals(4, month(hanse));
        assertTrue(hanse.getPlayerMonth().isDowntime());
        assertMessage("Hanse: AM:Carol has moved you to month 4");
        assertMessage("Hanse: PL|SCM|4#true#false#0#false#STANDARD");
        assertMessage("Carol: AM:Carol moved Hanse from month 1 to 4");
        assertMessage("moderators: Carol moved Hanse");
    }

    @Test
    void sameOrderMustBeConfirmed() {
        send(new ModAdvanceMonthCommand(), "Hanse#1");
        send(new ModAdvanceMonthCommand(), "Hanse#1");
        assertEquals(2, month(hanse));
        assertMessage("MEKWARS/c modadvancemonth#Hanse#1#CONFIRM");

        send(new ModAdvanceMonthCommand(), "Hanse#1#CONFIRM");
        assertEquals(3, month(hanse));
        send(new ModAdvanceMonthCommand(), "Janos#1");
        assertEquals(2, month(janos));
    }

    @ParameterizedTest
    @ValueSource(strings = { "Hanse", "Hanse#x", "Hanse#0", "Hanse#-1", "Hanse#13", "Nobody#1", "[Bot] Davion#1" })
    void wrongOrdersChangeNothing(String arguments) {
        send(new ModAdvanceMonthCommand(), arguments);

        assertEquals(1, month(hanse));
        assertEquals(1, campaign.messages().size(), campaign.messages().toString());
        verify(hanse, never()).getArmies();
    }

    @Test
    void everyoneGetsMonthsOnceOnlineAndOffline() {
        SPlayer melissa = player("Melissa", davion);
        CampaignMonths.receiveGroupMonths(melissa);

        send(new AdminAdvanceMonthAllCommand(), "2");

        assertEquals(3, month(hanse));
        assertEquals(3, month(janos));
        assertEquals(1, month(melissa));
        assertMessage("You gave everyone 2 month(s). 2 player(s) online");

        CampaignMonths.receiveGroupMonths(melissa);
        CampaignMonths.receiveGroupMonths(melissa);
        CampaignMonths.receiveGroupMonths(hanse);
        assertEquals(3, month(melissa));
        assertEquals(3, month(hanse));
    }

    @Test
    void factionNeedsItsFullName() {
        send(new AdminAdvanceMonthFactionCommand(), "Free#2");
        assertMessage("no faction with the full name Free");
        assertEquals(1, month(janos));

        send(new AdminAdvanceMonthFactionCommand(), "Free Worlds League#2");
        assertEquals(3, month(janos));
        assertEquals(1, month(hanse));
    }

    @Test
    void newPlayersAndNewMembersOfAFactionStartWithThePresentNumbers() {
        send(new AdminAdvanceMonthFactionCommand(), "Free Worlds League#5");
        SPlayer duncan = player("Duncan", liga);
        CampaignMonths.receiveGroupMonths(duncan);
        assertEquals(1, month(duncan));

        when(hanse.getMyHouse()).thenReturn(liga);
        CampaignMonths.receiveGroupMonths(hanse);
        assertEquals(1, month(hanse));
        setOnline(davion);
        setOnline(liga, hanse, janos);
        send(new AdminAdvanceMonthFactionCommand(), "Free Worlds League#1");
        assertEquals(2, month(hanse));
        assertEquals(7, month(janos));
    }

    @Test
    void receivedMonthsAreSavedWithThePlayer() {
        send(new AdminAdvanceMonthAllCommand(), "1");
        PlayerMonth loaded = new PlayerMonth();
        loaded.load(hanse.getPlayerMonth().toSaveText());
        when(hanse.getPlayerMonth()).thenReturn(loaded);

        CampaignMonths.receiveGroupMonths(hanse);

        assertEquals(2, month(hanse));
    }

    @Test
    void damagedCountsGiveNothing() throws IOException {
        send(new AdminAdvanceMonthAllCommand(), "1");
        Files.writeString(MonthGrants.FILE, "everyone=many");

        send(new AdminAdvanceMonthAllCommand(), "3");
        assertMessage("could not be saved");
        assertEquals(2, month(hanse));
        assertEquals("everyone=many", Files.readString(MonthGrants.FILE));

        Files.writeString(MonthGrants.FILE, "everyone=1");
        send(new AdminAdvanceMonthAllCommand(), "3");
        assertEquals(5, month(hanse));
    }

    @Test
    void downtimeIsReopenedButNotOnDuty() {
        hanse.getPlayerMonth().advance(1);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new ModOpenDowntimeCommand(), "Hanse");
        assertFalse(hanse.getPlayerMonth().isDowntime());

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_LOGGED_OUT);
        send(new ModOpenDowntimeCommand(), "Hanse");
        assertTrue(hanse.getPlayerMonth().isDowntime());
        assertEquals(2, month(hanse));

        send(new ModOpenDowntimeCommand(), "Hanse");
        assertMessage("Hanse already has a downtime");
    }

    @Test
    void administratorCorrectsTheMonth() {
        send(new AdminSetMonthCommand(), "Hanse#40");
        assertEquals(40, month(hanse));
        send(new AdminSetMonthCommand(), "Hanse#0");
        send(new AdminSetMonthCommand(), "Hanse#10000");
        assertEquals(40, month(hanse));
    }

    @Test
    void historyShowsThePlayerAndTheGroups() {
        CampaignMonths.advance(hanse);
        CampaignMonths.advance(janos);
        send(new AdminAdvanceMonthAllCommand(), "1");
        campaign.messages().clear();

        send(new ModCampaignMonthCommand(), "Hanse");
        String text = campaign.messages().getFirst();
        assertTrue(text.contains("Hanse: month 3, ready"), text);
        assertTrue(text.contains("Hanse: advanced to month 2"), text);
        assertTrue(text.contains("everyone: +1 month(s) by Carol"), text);
        assertTrue(text.indexOf("everyone") < text.indexOf("advanced to"), text);
        assertFalse(text.contains("Janos"), text);

        send(new ModCampaignMonthCommand(), "");
        assertTrue(campaign.messages().getLast().contains("Janos: advanced to month 2"));
    }

    @Test
    void historyIsLimitedToTheLatest() {
        for (int number = 1; number <= 30; number++) {
            MonthHistory.add("Hanse", "entry " + number);
        }

        List<String> lines = MonthHistory.read("hanse", 20);

        assertEquals(20, lines.size());
        assertTrue(lines.getFirst().endsWith("entry 30"));
        assertTrue(lines.getLast().endsWith("entry 11"));
    }

    @Test
    void withoutCampaignMonthsNothingHappens() {
        campaign.set("UseCampaignMonths", false);

        send(new ModAdvanceMonthCommand(), "Hanse#1");
        send(new AdminAdvanceMonthAllCommand(), "1");

        assertEquals(1, month(hanse));
        assertFalse(Files.exists(MonthGrants.FILE));
        assertMessage("does not use campaign months");
    }

    @Test
    void monthsDuringAPauseBeginANewMonth() {
        campaign.set("BattlesPerMonth", 2);
        CampaignMonths.receiveGroupMonths(hanse);
        PlayerMonth month = hanse.getPlayerMonth();
        month.advance(2);
        month.endBattle(2, RepairTime.STANDARD);
        send(new ModCampaignMonthCommand(), "Hanse");
        assertMessage("month 2, pause between two battles, battles left: 1");

        send(new ModAdvanceMonthCommand(), "Hanse#1");
        assertEquals(3, month(hanse));
        assertFalse(month.isPause());
        assertEquals(2, month.getBattlesLeft());

        month.endBattle(2, RepairTime.STANDARD);
        send(new AdminAdvanceMonthAllCommand(), "1");
        assertEquals(4, month(hanse));
        assertFalse(month.isPause());
        assertEquals(2, month.getBattlesLeft());

        month.endBattle(2, RepairTime.STANDARD);
        send(new ModOpenDowntimeCommand(), "Hanse");
        assertTrue(month.isDowntime());
        assertEquals(0, month.getBattlesLeft());
    }
}
