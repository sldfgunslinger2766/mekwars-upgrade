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

package mekwars.server.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import megamek.common.units.Entity;
import mekwars.common.SubFaction;
import mekwars.common.Unit;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.operations.OperationEntity;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.util.rss.Feed;
import mekwars.server.util.rss.FeedMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

/** Tests the files for other programs: the news feed, and the players for the Discord bot. */
class PublishedFilesTest {
    private static final Path PLAYER_FILE = Path.of("data", "discord", "players", "Hanse.json");
    private static final Path BATTLES = Path.of("data", "django", "battles");

    @TempDir
    private Path folder;
    private TestCampaign campaign;
    private Path news;

    @BeforeEach
    void createCampaign() {
        news = folder.resolve("news.rdf");
        campaign = new TestCampaign().set("NewsPath", news).set("NewsURL", "http://www.example.com/news");
        when(campaign.server().getConfigParam(anyString())).thenReturn("Test");
    }

    @AfterEach
    void deleteFiles() throws IOException {
        campaign.close();
        Files.deleteIfExists(PLAYER_FILE);
        if (Files.exists(BATTLES)) {
            try (Stream<Path> battles = Files.list(BATTLES)) {
                for (Path battle : battles.toList()) {
                    Files.delete(battle);
                }
            }
        }
    }

    @Test
    void feedHasTheNewsWithoutTags() throws Exception {
        Feed feed = new Feed();
        feed.addMessage(new FeedMessage("First", "Battle", "<b>Davion</b> won<br>"));
        feed.addMessage(new FeedMessage("Second", "Battle", ""));

        Document document = readNews();

        assertEquals(2, document.getElementsByTagName("item").getLength());
        assertEquals("Test News Feed", document.getElementsByTagName("title").item(0).getTextContent());
        assertEquals("First", document.getElementsByTagName("title").item(1).getTextContent());
        assertEquals("Davion won", document.getElementsByTagName("description").item(1).getTextContent());
    }

    @Test
    void feedForgetsOldNews() throws Exception {
        Feed feed = new Feed();
        for (int i = 0; i <= 200; i++) {
            feed.addMessage(new FeedMessage("Message " + i, "Battle", "text"));
        }

        assertEquals(200, readNews().getElementsByTagName("item").getLength());
        assertFalse(Files.readString(news).contains("<title>Message 0<"));
    }

    @Test
    void playerIsWrittenAsJson() throws IOException {
        String json = write(player("First Prince"));

        assertEquals("{\"myLogo\":\"logo\",\"name\":\"Hanse\",\"discordID\":\"1\",\"house\":\"Davion\","
              + "\"fluffText\":\"First Prince\",\"subFaction\":\"Guards\",\"rating\":1600.5,\"experience\":10,"
              + "\"money\":20,\"influence\":30,\"rewardPoints\":40}", json);
        assertEquals(json, write(player("First Prince")), "nothing is left of the previous file");
    }

    @Test
    void playerWithQuotationMarksIsWrittenAsJson() throws IOException {
        String json = write(player("The \"Fox\""));

        assertTrue(json.contains("\"fluffText\":\"The \\\"Fox\\\"\""), json);
    }

    @Test
    void feedCanHaveAmpersands() {
        new Feed().addMessage(new FeedMessage("Davion & Steiner", "Battle", "text"));

        assertDoesNotThrow(this::readNews);
    }

    @Test
    void newsCanHaveALessThanSign() {
        assertDoesNotThrow(() -> new FeedMessage("Title", "Battle", "BV 5 < 6"));
    }

    private Document readNews() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(news.toFile());
    }

    private SPlayer player(String fluff) {
        SPlayer player = campaign.mockPlayer("Hanse", new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS"));
        when(player.getMyLogo()).thenReturn("logo");
        when(player.getDiscordID()).thenReturn("1");
        when(player.getFluffText()).thenReturn(fluff);
        when(player.getSubFaction()).thenReturn(new SubFaction("Guards"));
        when(player.getRating()).thenReturn(1600.5);
        when(player.getExperience()).thenReturn(10);
        when(player.getMoney()).thenReturn(20);
        when(player.getInfluence()).thenReturn(30);
        when(player.getReward()).thenReturn(40);
        return player;
    }

    private static String write(SPlayer player) throws IOException {
        SPlayerToJSON.writeToFile(player);
        return Files.readString(PLAYER_FILE);
    }

    @Test
    void newsKeepSpecialCharactersButNoTags() throws Exception {
        when(campaign.server().getConfigParam("SERVERNAME")).thenReturn("Meks & More");
        campaign.set("NewsURL", "http://www.example.com/news?a=1&b=2");

        new Feed().addMessage(new FeedMessage("<a href=\"x\">Davion</a> & Co", "Battle", "BV 5 < 6 & <b>7 > 6</b>"));

        Document document = readNews();
        assertEquals("Meks & More News Feed", document.getElementsByTagName("title").item(0).getTextContent());
        assertEquals("Davion & Co", document.getElementsByTagName("title").item(1).getTextContent());
        assertEquals("BV 5 < 6 & 7 > 6", document.getElementsByTagName("description").item(1).getTextContent());
        assertEquals("http://www.example.com/news?a=1&b=2",
              document.getElementsByTagName("link").item(1).getTextContent());
    }

    @Test
    void battleIsWrittenAsJson() throws IOException {
        SPlayer winner = player("");
        SPlayer loser = campaign.mockPlayer("Takashi", new SHouse(2, "Kurita", "#FF0000", 4, 5, "DC"));
        addUnit(winner, 1, "Atlas", "AS7-D \"Boar\"");
        addUnit(loser, 2, "Back\\slash", "X");
        ShortOperation operation = mock(ShortOperation.class);
        SPlanet planet = mock(SPlanet.class);
        when(planet.getName()).thenReturn("Luthien");
        when(operation.getTargetWorld()).thenReturn(planet);
        when(operation.getWinners()).thenReturn(new TreeMap<>(Map.of("hanse", winner)));
        when(operation.getLosers()).thenReturn(new TreeMap<>(Map.of("takashi", loser)));

        BattleToJSON.writeToFile(operation, new TreeMap<>(Map.of(1, reported("Hanse", 1))),
              new TreeMap<>(Map.of(2, reported("Takashi", 2))), false);

        JsonNode battle;
        try (Stream<Path> files = Files.list(BATTLES)) {
            battle = new ObjectMapper().readTree(Files.readString(files.findFirst().orElseThrow()));
        }
        assertEquals("Hanse", battle.get("winner").asText());
        assertEquals("Kurita", battle.get("faction_lost").asText());
        assertEquals("Luthien", battle.get("location").asText());
        assertEquals(2, battle.get("units").size());
        assertEquals("{\"unit_id\":1,\"owner\":\"Hanse\",\"chassis\":\"Atlas\",\"model\":\"AS7-D \\\"Boar\\\"\","
              + "\"type\":0,\"battle_value\":1897,\"value\":9626000,\"status\":\"alive\",\"destroyed_by\":\"\"}",
              battle.get("units").get(0).toString());
        assertEquals("Back\\slash", battle.get("units").get(1).get("chassis").asText());
        assertEquals("dead", battle.get("units").get(1).get("status").asText());
        assertEquals("Hanse", battle.get("units").get(1).get("destroyed_by").asText());
    }

    private static void addUnit(SPlayer owner, int id, String chassis, String model) {
        Entity entity = mock(Entity.class);
        when(entity.getChassis()).thenReturn(chassis);
        when(entity.getModel()).thenReturn(model);
        when(entity.getCost(true)).thenReturn(9_626_000.0);
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(id);
        when(unit.getEntity()).thenReturn(entity);
        when(unit.getType()).thenReturn(Unit.MEK);
        when(unit.getBaseBV()).thenReturn(1897);
        when(owner.getUnit(id)).thenReturn(unit);
    }

    private static OperationEntity reported(String owner, int id) {
        OperationEntity unit = mock(OperationEntity.class);
        when(unit.getOwnerName()).thenReturn(owner);
        when(unit.getID()).thenReturn(id);
        return unit;
    }

    @Test
    void feedCanHaveLettersOfOtherLanguages() throws Exception {
        new Feed().addMessage(new FeedMessage("J\u00e4ger\u2019s \u015amier\u0107", "Battle", "text"));

        assertEquals("J\u00e4ger\u2019s \u015amier\u0107",
              readNews().getElementsByTagName("title").item(1).getTextContent());
    }
}
