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
package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.print.PageFormat;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import megamek.common.equipment.EquipmentType;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import megameklab.printing.PaperSize;
import megameklab.printing.PrintMek;
import megameklab.printing.RecordSheetOptions;
import megameklab.util.UnitUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Shows that MekWars can call MegaMekLab and that MegaMekLab finds its data.
 */
class MegaMekLabLibraryTest {
    private static final File ATLAS_FILE = new File("data/mekfiles/meks/3039u/Atlas AS7-D.mtf");
    private static final int ATLAS_MAXIMUM_ARMOR = 307;
    private static final String PDF_SIGNATURE = "%PDF-";
    /** A sheet without its template or fonts would be much smaller. */
    private static final int MINIMUM_SHEET_SIZE = 20_000;

    private Mek atlas;

    @BeforeAll
    static void initializeEquipment() {
        EquipmentType.initializeTypes();
    }

    @BeforeEach
    void loadAtlas() throws Exception {
        Entity entity = new MekFileParser(ATLAS_FILE).getEntity();
        atlas = assertInstanceOf(Mek.class, entity);
    }

    @Test
    void calculatesMaximumArmor() {
        assertEquals("Atlas", atlas.getChassis());
        assertEquals(ATLAS_MAXIMUM_ARMOR, UnitUtil.getMaximumArmorPoints(atlas));
    }

    @Test
    void exportsRecordSheet() throws Exception {
        PageFormat pageFormat = new PageFormat();
        pageFormat.setPaper(PaperSize.US_LETTER.createPaper());
        PrintMek recordSheet = new PrintMek(atlas, 0, new RecordSheetOptions());

        try (InputStream exportedSheet = recordSheet.exportPDF(0, pageFormat)) {
            assertNotNull(exportedSheet);
            byte[] pdf = exportedSheet.readAllBytes();
            String signature = new String(pdf, 0, PDF_SIGNATURE.length(), StandardCharsets.US_ASCII);
            assertEquals(PDF_SIGNATURE, signature);
            assertTrue(pdf.length > MINIMUM_SHEET_SIZE, "The sheet has only " + pdf.length + " bytes");
        }
    }
}
