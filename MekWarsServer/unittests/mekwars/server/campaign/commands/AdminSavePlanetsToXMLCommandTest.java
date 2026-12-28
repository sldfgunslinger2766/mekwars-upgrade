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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.Vector;
import javax.xml.parsers.DocumentBuilderFactory;

import mekwars.common.CampaignData;
import mekwars.common.Influences;
import mekwars.common.PlanetEnvironments;
import mekwars.common.util.Position;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SUnitFactory;
import mekwars.server.campaign.commands.admin.AdminSavePlanetsToXMLCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

/** Tests the file with all planets that an administrator can save. */
class AdminSavePlanetsToXMLCommandTest extends CommandTestBase {
    private static final Path FILE = Path.of("campaign", "saveplanets.xml");

    @BeforeEach
    void createPlanet() throws IOException {
        Files.createDirectories(FILE.getParent());
        Files.deleteIfExists(FILE);
        Influences influences = mock(Influences.class);
        when(influences.getHouses()).thenReturn(Set.of(davion));
        SUnitFactory factory = mock(SUnitFactory.class);
        when(factory.getName()).thenReturn("Johnston & Sons");
        when(factory.getFounder()).thenReturn("Davion");
        when(factory.getSize()).thenReturn("Heavy");
        when(factory.getBuildTableFolder()).thenReturn("standard/R&D");
        SPlanet galax = mock(SPlanet.class);
        when(galax.getName()).thenReturn("Galax <old> & new");
        when(galax.getPosition()).thenReturn(new Position(1, 2));
        when(galax.getInfluence()).thenReturn(influences);
        when(galax.getOriginalOwner()).thenReturn("Davion & Steiner");
        when(galax.getUnitFactories()).thenReturn(new Vector<>(List.of(factory)));
        when(galax.getEnvironments()).thenReturn(new PlanetEnvironments());
        when(galax.getPlanetFlags()).thenReturn(new TreeMap<>());
        galax.getPlanetFlags().put("H&Q", "Head & quarters");
        CampaignData data = mock(CampaignData.class);
        when(data.getAllPlanets()).thenReturn(List.of(galax));
        doReturn(data).when(campaign.main()).getData();
    }

    @AfterEach
    void deleteFile() throws IOException {
        Files.deleteIfExists(FILE);
    }

    @Test
    void namesAreEscaped() throws Exception {
        send(new AdminSavePlanetsToXMLCommand(), "", hanse);

        assertMessage("Hanse: XML saved!");
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        var builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) -> new InputSource(new java.io.StringReader("")));
        Document document = builder.parse(FILE.toFile());
        assertEquals("Galax <old> & new", text(document, "NAME"));
        assertEquals("Davion & Steiner", text(document, "ORIGINALOWNER"));
        assertEquals("Johnston & Sons", text(document, "FACTORYNAME"));
        assertEquals("/R&D", text(document, "BUILDTABLEFOLDER"));
        assertEquals("H&Q", text(document, "OPKEY"));
        assertEquals("Head & quarters", text(document, "OPNAME"));
    }

    @Test
    void errorIsReported() throws IOException {
        // a folder with this name cannot be written
        Files.createDirectory(FILE);

        send(new AdminSavePlanetsToXMLCommand(), "", hanse);

        assertMessage("The planets could not be saved");
        assertEquals(1, campaign.messages().size(), campaign.messages().toString());
        assertTrue(Files.isDirectory(FILE));
    }

    private static String text(Document document, String element) {
        return document.getElementsByTagName(element).item(0).getTextContent();
    }
}
