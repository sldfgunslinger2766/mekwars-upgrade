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

package mekwars.server.campaign.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.Map;
import java.util.Random;

import mekwars.common.BMEquipment;
import mekwars.common.Equipment;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the parts market: production, prices and the saved stock. */
class PartsMarketTest {
    // the market reads and writes this file in the working folder, which no other test uses
    private static final Path FILE = Path.of("data", "partsblackmarket.dat");
    private static final String PART = "Test Part";

    private final Hashtable<String, Equipment> table = new Hashtable<>();
    private TestCampaign campaign;
    private Equipment part;

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(FILE.getParent());
        Files.deleteIfExists(FILE);
        campaign = new TestCampaign();
        part = new Equipment();
        part.setMinCost(10);
        part.setMaxCost(1000);
        part.setMinProduction(2);
        part.setMaxProduction(10);
        table.put(PART, part);
        doReturn(table).when(campaign.main()).getBlackMarketEquipmentTable();
        doReturn(new Random(1)).when(campaign.main()).getRandom();
    }

    @AfterEach
    void tearDown() throws IOException {
        campaign.close();
        Files.deleteIfExists(FILE);
    }

    private PartsMarket stocked(int amount, double cost) throws IOException {
        Files.writeString(FILE, PART + "#" + cost + "#" + amount + "#");
        return new PartsMarket();
    }

    @Test
    void newPartIsProducedWithinItsLimitsAndSaved() {
        PartsMarket market = new PartsMarket();

        market.tick();

        BMEquipment stock = market.getEquipmentList().get(PART);
        // the random number is 0, so the amount is the minimum
        assertEquals(2, stock.getAmount());
        assertTrue((stock.getCost() >= 10) && (stock.getCost() <= 1000), "cost " + stock.getCost());
        BMEquipment loaded = new PartsMarket().getEquipmentList().get(PART);
        assertEquals(2, loaded.getAmount());
        assertEquals(stock.getCost(), loaded.getCost());
    }

    @Test
    void unsoldStockGrowsAndGetsCheaperByAtMostATenth() throws IOException {
        PartsMarket market = stocked(5, 500);

        market.tick();

        BMEquipment stock = market.getEquipmentList().get(PART);
        assertEquals(6, stock.getAmount());
        assertTrue((stock.getCost() >= 450) && (stock.getCost() <= 500), "cost " + stock.getCost());
        assertFalse(stock.isCostUp());
    }

    @Test
    void boughtPartsGetDearer() throws IOException {
        PartsMarket market = stocked(8, 100);
        market.getEquipmentList().get(PART).setAmount(5);

        market.tick();

        // half of the production is missing, so the price rises by half
        BMEquipment stock = market.getEquipmentList().get(PART);
        assertEquals(150.0, stock.getCost(), 0.001);
        assertTrue(stock.isCostUp());
    }

    @Test
    void priceDoesNotRiseAboveTheMaximum() throws IOException {
        PartsMarket market = stocked(8, 900);
        market.getEquipmentList().get(PART).setAmount(2);

        market.tick();

        assertEquals(1000.0, market.getEquipmentList().get(PART).getCost(), 0.001);
    }

    @Test
    void partThatIsNoLongerProducedIsRemoved() throws IOException {
        PartsMarket market = stocked(5, 500);
        part.setMaxProduction(0);

        market.tick();

        assertFalse(market.getEquipmentList().containsKey(PART));
        assertEquals("", Files.readString(FILE));
    }

    @Test
    void playersGetNameAmountPriceAndTrend() throws IOException {
        PartsMarket market = stocked(5, 500);

        market.tick();

        BMEquipment stock = market.getEquipmentList().get(PART);
        String expected = "PL|UPBM|" + PART + "#6#" + stock.getCost() + "#false#";
        assertEquals("*: " + expected, campaign.messages().getLast());
    }

    @Test
    void damagedFileKeepsTheReadParts() throws IOException {
        Files.writeString(FILE, PART + "#500#5#Other Part#not a number#1#");

        assertEquals(Map.of(PART, 5).keySet(), new PartsMarket().getEquipmentList().keySet());
    }

    @Test
    void stockGrowsByUpToHalfOfWhatIsMissing() throws IOException {
        doReturn(5).when(campaign.main()).getRandomNumber(anyInt());
        PartsMarket market = stocked(2, 500);

        market.tick();

        assertEquals(6, market.getEquipmentList().get(PART).getAmount());
    }

    @Test
    void stockAlsoGrowsAfterPartsWereBought() throws IOException {
        doReturn(3).when(campaign.main()).getRandomNumber(anyInt());
        PartsMarket market = stocked(8, 500);
        market.getEquipmentList().get(PART).setAmount(2);

        market.tick();

        assertEquals(6, market.getEquipmentList().get(PART).getAmount());
    }

    @Test
    void stockReachesTheMaximumAndStaysThere() throws IOException {
        PartsMarket market = stocked(9, 500);

        market.tick();
        market.tick();

        assertEquals(10, market.getEquipmentList().get(PART).getAmount());
    }

    @ParameterizedTest
    @CsvSource({"0, 2", "-5, 2", "1, 3", "25, 4", "50, 6", "100, 10", "900, 10"})
    void operatorsChooseHowFastTheStockGrows(int percent, int amount) throws IOException {
        // the best roll: all of the 8 missing parts
        doReturn(7).when(campaign.main()).getRandomNumber(anyInt());
        campaign.set("PartsMarketRefillPercent", percent);
        PartsMarket market = stocked(2, 500);

        market.tick();

        assertEquals(amount, market.getEquipmentList().get(PART).getAmount());
    }
}
