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

package mekwars.common.gui.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.TreeMap;

import mekwars.common.BMEquipment;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** Tests the table of the parts on the black market. */
class BlackMarketPartsModelTest {
    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private final TreeMap<String, BMEquipment> parts = new TreeMap<>();

    @Test
    void onlyPartsOfTheChosenKindAreListed() {
        add("Plating", BMEquipment.PART_ARMOR, 5);
        add("Gun", BMEquipment.PART_WEAPON, 2);

        BlackMarketPartsModel model = model(BMEquipment.PART_WEAPON);

        assertEquals(1, model.getRowCount());
        assertEquals("Gun", model.getValueAt(0, BlackMarketPartsModel.INTERNAL_PART));
        assertEquals("", model.getValueAt(-1, 0));
        assertEquals("", model.getValueAt(1, 0));
    }

    @Test
    void theOwnStockIsShownWithTheAmount() {
        add("Gun", BMEquipment.PART_WEAPON, 2);
        when(client.getPlayer().getPartsCache().getPartsCritCount("Gun")).thenReturn(4);

        assertEquals("2(4)", model(BMEquipment.PART_WEAPON).getValueAt(0, BlackMarketPartsModel.AMOUNT));
    }

    @Test
    @Disabled("Bug: the last parts of a kind stay listed after they are gone from the market")
    void soldOutPartsLeaveTheTable() {
        add("Gun", BMEquipment.PART_WEAPON, 2);
        BlackMarketPartsModel model = model(BMEquipment.PART_WEAPON);

        parts.clear();
        model.refreshModel();

        assertEquals(0, model.getRowCount());
    }

    private BlackMarketPartsModel model(String type) {
        when(client.getCampaign().getBlackMarketParts()).thenReturn(parts);
        return new BlackMarketPartsModel(client, type);
    }

    private void add(String name, String type, int amount) {
        BMEquipment part = new BMEquipment();
        part.setEquipmentInternalName(name);
        part.setEquipmentName(name);
        part.setEquipmentType(type);
        part.setAmount(amount);
        parts.put(name, part);
    }
}
