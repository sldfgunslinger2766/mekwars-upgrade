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

package mekwars.dedicatedhost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import megamek.server.Server;
import mekwars.common.campaign.CUser;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.GameMasterPermission;
import mekwars.common.campaign.operations.HiddenUnitsLimit;
import mekwars.common.campaign.operations.MapAllowance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Tests who may control a host by private message, and what the commands do. */
class MWDedHostCommandTest {
    private static final Path LOG = Path.of("logs", "unified_log.log");

    private final MWDedHost host = mock(MWDedHost.class, CALLS_REAL_METHODS);
    private final DedConfig config = mock(DedConfig.class);

    @BeforeEach
    void setUp() {
        CUser moderator = mock(CUser.class);
        when(moderator.getName()).thenReturn("Mod");
        when(moderator.getUserLevel()).thenReturn(100);
        set("Users", new ArrayList<>(List.of(moderator)));
        set("Config", config);
        set("myUsername", "[Dedicated] Host");
        set("myDedOwners", "Owner$Second");
        set("myPort", 2346);
        doNothing().when(host).sendChat(anyString());
        doNothing().when(host).setConfig();
        doNothing().when(host).stopHost();
        doNothing().when(host).checkForRestart();
        doNothing().when(host).startHost(anyBoolean(), anyBoolean(), anyBoolean());
    }

    private void set(String name, Object value) {
        for (Class<?> type = MWDedHost.class; type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(host, value);
                return;
            } catch (NoSuchFieldException ex) {
                // declared by a parent class
            } catch (IllegalAccessException ex) {
                throw new AssertionError(ex);
            }
        }
        throw new AssertionError("No field " + name);
    }

    private void message(String sender, String command) {
        host.parseDedDataInput("PM|" + sender + "|" + command);
    }

    private List<String> sent() {
        ArgumentCaptor<String> lines = ArgumentCaptor.forClass(String.class);
        verify(host, atLeastOnce()).sendChat(lines.capture());
        return lines.getAllValues();
    }

    @Test
    void hostTakesTheRulesOfTheBattleFromTheServer() {
        set("commands", new HashMap<>());
        doNothing().when(host).setGameMasterPermission(any());
        doNothing().when(host).setHiddenUnitsLimit(any());
        doNothing().when(host).setBattleRole(any());
        doNothing().when(host).setMapAllowance(any());

        host.parseDedDataInput("GMP|Referee|true");
        host.parseDedDataInput("HUL|3|2");
        host.parseDedDataInput("BTR|Hanse|FIGHTER|a1b2");
        host.parseDedDataInput("MRA|Hanse|12|2");

        verify(host).setGameMasterPermission(new GameMasterPermission("Referee", true));
        verify(host).setBattleRole(new BattleRole("Hanse", BattleRole.Role.FIGHTER, "a1b2"));
        verify(host).setMapAllowance(new MapAllowance("Hanse", 12, 2));
        verify(host).setHiddenUnitsLimit(new HiddenUnitsLimit(HiddenUnitsLimit.Type.UNITS, 2));
    }

    @Test
    void strangersCannotManageAHostWithOwners() {
        message("Stranger", "port 3000");

        verify(config, never()).setParam(anyString(), anyString());
        assertTrue(sent().stream().anyMatch(line -> line.contains("You do not have management rights")));
    }

    @Test
    void listedOwnersAndModeratorsCanSetThePort() {
        message("Second", "port 3000");
        message("Mod", "port 3001");

        verify(config).setParam("PORT", "3000");
        verify(config).setParam("PORT", "3001");
        verify(config, times(2)).saveConfig();
    }

    @Test
    void portsOutsideTheRangeAreNotUsed() {
        message("Owner", "port 70000");

        verify(config, never()).setParam(anyString(), anyString());
    }

    @Test
    void theNumberOfPlayersIsANumber() {
        message("Owner", "players abc");
        message("Owner", "players -3");
        verify(config, never()).setParam(anyString(), anyString());

        message("Owner", "players 6");
        verify(config).setParam("MAXPLAYERS", "6");
    }

    @Test
    void aPortThatIsNoNumberChangesNothing() {
        message("Owner", "port abc");

        verify(config, never()).setParam(anyString(), anyString());
    }

    @Test
    void anyoneCanManageAHostWithoutOwners() {
        set("myDedOwners", "");

        message("Stranger", "comment hello");

        verify(config).setParam("COMMENT", "hello");
    }

    @Test
    void strangersCannotMakeThemselvesOwnersOfAHostWithoutOwners() {
        set("myDedOwners", "");

        message("Stranger", "owner Stranger");

        verify(config, never()).setParam(anyString(), anyString());
    }

    @Test
    void ownersCanAddAndClearOwners() {
        message("Owner", "owner Third");
        verify(config).setParam("DEDICATEDOWNERNAME", "Owner$Second$Third");

        message("Third", "clearowners");
        verify(config).setParam("DEDICATEDOWNERNAME", "");
    }

    @Test
    void theLogsAreOnlyForOwnersEvenWithoutOwnerList() {
        set("myDedOwners", "");

        message("Stranger", "displaydedlog");

        verify(host).sendChat(contains("Only the owners of this host and moderators can read its logs"));
        verify(host, never()).sendChat(contains("sendtomisc"));
    }

    @Test
    void onlyTheLastErrorsOfALogAreSent() throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("12:00:00,000 INFO  starting");
        for (int number = 1; number <= 150; number++) {
            lines.add("12:00:00,000 ERROR failure " + number);
            lines.add("    at line " + number);
            lines.add("12:00:00,000 INFO  still running");
        }
        boolean existed = Files.exists(LOG);
        byte[] old = existed ? Files.readAllBytes(LOG) : null;
        Files.createDirectories(LOG.getParent());
        Files.write(LOG, lines);
        try {
            message("Owner", "displaydederrorlog");
        } finally {
            if (existed) {
                Files.write(LOG, old);
            }
        }

        String prefix = "/c sendtomisc#Owner#";
        List<String> log = sent().stream().filter(line -> line.startsWith(prefix)).map(line -> line.substring(prefix.length()))
              .toList();
        assertEquals("Error Log from [Dedicated] Host", log.get(0));
        assertEquals(201, log.size());
        assertEquals("12:00:00,000 ERROR failure 51", log.get(1));
        assertEquals("    at line 150", log.get(200));
    }

    @Test
    void theRestartCountNeedsANumber() {
        message("Owner", "restartcount many");
        verify(config, never()).setParam(anyString(), anyString());

        message("Owner", "restartcount 5");
        verify(config).setParam("DEDAUTORESTART", "5");
    }

    @Test
    void theDaysOfSavedGamesCanBeChanged() {
        message("Owner", "savegamepurge 3");
        message("Owner", "savegamepurge");

        verify(config).setParam("MAXSAVEDGAMEDAYS", "3");
        verify(host).sendChat(eq("/mail Owner, I purge saved games that are 3 days old, or older."));
    }

    @Test
    void stopDoesNotHoldUpTheNextCommand() {
        set("myServer", mock(Server.class));
        assertTimeout(Duration.ofSeconds(3), () -> message("Owner", "stop"));
        verify(host).stopHost();
        assertTrue(sent().getLast().contains("used the stop command"));
    }

    @Test
    void restartDoesNotHoldUpOtherMessages() {
        doNothing().when(host).planRestart(any());
        assertTimeout(Duration.ofSeconds(3), () -> message("Owner", "restart"));
        verify(host).stopHost();
        verify(host).planRestart(any());
        assertTrue(sent().getLast().contains("used the restart command"));
    }

    @Test
    void restartAfterManyGamesIsPlannedOnceAndDoesNotHoldUpOtherMessages() {
        set("gameCount", 10);
        set("dedRestartAt", 5);
        doCallRealMethod().when(host).checkForRestart();
        doNothing().when(host).planRestart(any());

        assertTimeout(Duration.ofSeconds(3), () -> message("Stranger", "checkrestartcount"));
        message("Stranger", "checkrestartcount");

        verify(host, times(1)).planRestart(any());
        verify(host, never()).stopHost();
    }

    @Test
    void noCommandsAreTakenBeforeARestart() {
        doReturn(true).when(host).isRestartPlanned();
        message("Owner", "start");
        message("Owner", "restart");
        verify(host, never()).startHost(anyBoolean(), anyBoolean(), anyBoolean());
        verify(host, never()).planRestart(any());
    }

    @Test
    void startStartsAGameIfNoneRuns() {
        message("Owner", "start");

        verify(host).startHost(true, false, false);
    }

    @Test
    void theHostIgnoresItsOwnMessagesAndOtherChat() {
        message("[Dedicated] Host", "start");
        host.parseDedDataInput("CH|Owner|start");
        host.parseDedDataInput("PM|Owner");

        verify(host, never()).startHost(anyBoolean(), anyBoolean(), anyBoolean());
        verify(host, never()).sendChat(anyString());
    }

    @Test
    void anyoneCanAskToCheckTheRestartCount() {
        message("Stranger", "checkrestartcount");

        verify(host).checkForRestart();
    }

    @Test
    void theHostOfABotBattleTakesNoCommands() {
        set("botBattle", mock(mekwars.common.campaign.bot.BotBattleSettings.class));

        message("Owner", "start");

        verify(host, never()).startHost(anyBoolean(), anyBoolean(), anyBoolean());
    }

    @Test
    void aNewNameIsSavedWithoutThePrefixOfHosts() {
        when(config.getParam("NAME")).thenReturn("[Dedicated] Second Host");

        message("Owner", "name Second Host");

        verify(config).setParam("NAME", "Second Host");
        verify(config).saveConfig();
        verify(config).setParam("NAME", "[Dedicated] Second Host");
    }

    @Test
    void unknownCommandsOfAnOwnerDoNothing() {
        message("Owner", "dance");

        verify(config, never()).setParam(anyString(), anyString());
        verify(host, never()).sendChat(anyString());
    }
}
