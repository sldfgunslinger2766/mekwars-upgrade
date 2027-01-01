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

package mekwars.server.dataProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Vector;

import mekwars.common.Equipment;
import mekwars.common.Influences;
import mekwars.common.persistence.BinWriter;
import mekwars.server.MWServ;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.commands.Command;
import mekwars.server.dataProvider.commands.BMSetting;
import mekwars.server.dataProvider.commands.BannedAmmo;
import mekwars.server.dataProvider.commands.BannedAmmoTimeStamp;
import mekwars.server.dataProvider.commands.CommandAccessLevels;
import mekwars.server.dataProvider.commands.PDiff;
import mekwars.server.dataProvider.commands.ServerConfig;
import mekwars.server.dataProvider.commands.ServerTrait;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests what clients get when they ask for data. */
class DataProviderCommandsTest {
    private static final Path BANNED_AMMO = Path.of("campaign", "banammo.dat");

    @TempDir
    private Path folder;
    private TestCampaign campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new TestCampaign();
    }

    @AfterEach
    void restoreCampaign() throws IOException {
        campaign.close();
        Files.deleteIfExists(BANNED_AMMO);
    }

    @Test
    void commandLevelsAreSent() throws Exception {
        Command command = mock(Command.class);
        when(command.getExecutionLevel()).thenReturn(30);
        doReturn(new Hashtable<>(Map.of("ATTACK", command))).when(campaign.main()).getServerCommands();

        assertEquals(List.of("CommandSize=1", "CommandName=ATTACK", "AccessLevel=30"),
              answer(new CommandAccessLevels(), null));
    }

    @Test
    void equipmentOfTheMarketIsSent() throws Exception {
        Equipment equipment = new Equipment();
        equipment.setMinCost(1.5);
        equipment.setMaxCost(2.5);
        equipment.setMinProduction(3);
        equipment.setMaxProduction(4);
        doReturn(new Hashtable<>(Map.of("Heat Sink", equipment))).when(campaign.main())
              .getBlackMarketEquipmentTable();

        List<String> lines = answer(new BMSetting(), null);

        assertEquals(6, lines.size());
        assertEquals("BMSetting=1", lines.getFirst());
        assertEquals("BMSetting=Heat Sink", lines.get(1));
        assertEquals("BMSetting=4", lines.getLast());
    }

    @Test
    void settingsAreSentAsTheyAreInTheFile() throws Exception {
        Path file = Files.writeString(folder.resolve("config.txt"), "#Timestamp=5\nA=1\n");
        when(campaign.server().getConfigParam("CAMPAIGNCONFIG")).thenReturn(file.toString());

        assertEquals(List.of("ConfigLine=#Timestamp=5", "ConfigLine=A=1"), answer(new ServerConfig(), null));
    }

    @Test
    void listOfBannedAmmoIsCreatedWhenItIsMissing() throws Exception {
        Files.createDirectories(BANNED_AMMO.getParent());
        assertEquals(List.of("BannedAmmoTimeStamp=-1"), answer(new BannedAmmoTimeStamp(), null));

        List<String> lines = answer(new BannedAmmo(), null);

        assertEquals("BannedAmmo=server#", lines.get(1));
        String time = lines.getFirst().substring("BannedAmmo=".length());
        assertEquals(List.of("BannedAmmoTimeStamp=" + time), answer(new BannedAmmoTimeStamp(), null));
    }

    @Test
    void traitsAreSentForEachFaction() throws Exception {
        campaign.main().getData().addHouse(new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS"));
        doReturn(new Vector<>(List.of("Brave"))).when(campaign.main()).getFactionTraits(anyString());

        assertEquals(List.of("TraitLine=common", "TraitLine=1", "TraitLine=Brave", "TraitLine=davion",
              "TraitLine=1", "TraitLine=Brave"), answer(new ServerTrait(), null));
    }

    @Test
    void onlyChangedPlanetsAreSent() throws Exception {
        campaign.main().getData().addHouse(new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS"));
        addPlanet(1, "Oldworld", new Date(1_000));
        addPlanet(2, "Newworld", new Date(9_000));
        doReturn(new Date(0)).when(campaign.main()).getHousePlanetUpdate();

        String changes = String.join("\n", answer(new PDiff(), new Date(5_000)));
        assertTrue(changes.contains("FullUpdate=false"), changes);
        assertTrue(changes.contains("Newworld"), changes);
        assertFalse(changes.contains("Oldworld"), changes);

        String all = String.join("\n", answer(new PDiff(), null));
        assertTrue(all.contains("FullUpdate=true"), all);
        assertTrue(all.contains("Oldworld"), all);

        doReturn(new Date(6_000)).when(campaign.main()).getHousePlanetUpdate();
        assertTrue(answer(new PDiff(), new Date(5_000)).contains("FullUpdate=true"), "the factions have changed");
    }

    @Test
    void connectionCanAskSeveralQuestions() throws Exception {
        campaign.set("ForceUpdateKey", "key7");

        String answer = connect("cmd=ServerVersion\nlasttimestamp=\ncmd=ForceUpdateKey\nlasttimestamp=\n");

        assertTrue(answer.contains("ServerVersion=" + MWServ.SERVER_VERSION), answer);
        assertTrue(answer.contains("ForceUpdateKey=key7"), answer);
        assertEquals(3, answer.split("lasttimestamp=", -1).length, answer);
    }

    @Test
    void onlyClassesOfTheDataProviderCanBeNamed() throws Exception {
        assertEquals("", connect("cmd=java.lang.String\nlasttimestamp=\n"));
        assertEquals("", connect("cmd=../ServerVersion\nlasttimestamp=\n"));
        assertEquals("", connect("cmd=Nothing\nlasttimestamp=\ncmd=ServerVersion\nlasttimestamp=\n"));
    }

    private void addPlanet(int id, String name, Date changed) {
        SPlanet planet = new SPlanet(id, name, new Influences(new HashMap<>(Map.of(1, 100))), 0, 0, 0, 0);
        planet.setTimestamp(changed);
        campaign.main().getData().addPlanet(planet);
    }

    private List<String> answer(ServerCommand command, Date timestamp) throws Exception {
        StringWriter text = new StringWriter();
        BinWriter writer = new BinWriter(new PrintWriter(text));
        command.execute(timestamp, writer, campaign.main().getData());
        writer.flush();
        return text.toString().lines().toList();
    }

    private String connect(String question) throws IOException {
        ByteArrayOutputStream answer = new ByteArrayOutputStream();
        Socket socket = mock(Socket.class);
        when(socket.getInputStream()).thenReturn(new ByteArrayInputStream(question.getBytes(StandardCharsets.UTF_8)));
        when(socket.getOutputStream()).thenReturn(answer);
        new CommandTaskThread(socket, campaign.main().getData()).run();
        return answer.toString(StandardCharsets.UTF_8);
    }
}
