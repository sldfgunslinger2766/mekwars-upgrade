/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.starmap;

import java.awt.Color;
import java.util.List;
import javax.swing.Icon;
import javax.swing.JLabel;

import mekwars.common.gui.WindowParts;

/** Explains the marks of the galactic map. */
public class LegendBox extends MapBox {
    private static final int ICON_SIZE = 24;
    private static final int ICON_GAP = 10;
    private static final int HEX_SIZE = 20;
    private static final int WORLD_SIZE = 10;
    private static final Color FIRST = new Color(0x3C8CC8);
    private static final Color SECOND = new Color(0xE0B93A);

    /** Creates the legend with the colors of the theme. */
    public LegendBox() {
        super(MESSAGES.getString("legend"), true, isOpen -> {});
        List<MapWorld.Share> shares = List.of(new MapWorld.Share("", FIRST, 0.65), new MapWorld.Share("", SECOND, 0.35));
        Color symbolColor = WindowParts.getAccentColor();
        addEntry("territory", createHexIcon(List.of(FIRST)));
        addEntry("disputed", createHexIcon(List.of(FIRST, SECOND)));
        addEntry("contested", MapSymbols.createIcon(ICON_SIZE, graphics -> {
            MapSymbols.drawInfluence(graphics, 0, 0, shares);
            MapSymbols.drawWorld(graphics, 0, 0, WORLD_SIZE, FIRST);
        }));
        addEntry("factory", MapSymbols.createIcon(ICON_SIZE,
              graphics -> MapSymbols.drawFactory(graphics, -5.5, 0, symbolColor)));
        addEntry("warehouse", MapSymbols.createIcon(ICON_SIZE,
              graphics -> MapSymbols.drawWarehouse(graphics, -5.5, 0, symbolColor)));
        addEntry("homeWorld", MapSymbols.createIcon(ICON_SIZE,
              graphics -> MapSymbols.drawHomeWorld(graphics, 0, 0, 7, Color.WHITE)));
        addEntry("changed", MapSymbols.createIcon(ICON_SIZE, graphics -> {
            MapSymbols.drawWorld(graphics, 0, 0, WORLD_SIZE, FIRST);
            MapSymbols.drawChange(graphics, 0, 0, WORLD_SIZE + 5);
        }));
    }

    private static Icon createHexIcon(List<Color> colors) {
        return MapSymbols.createIcon(ICON_SIZE, graphics -> {
            graphics.setColor(Color.BLACK);
            graphics.fill(MapSymbols.createHex(HEX_SIZE));
            MapSymbols.fillTerritory(graphics, MapSymbols.createHex(HEX_SIZE), colors, 3);
            MapSymbols.drawOutline(graphics, MapSymbols.createHex(HEX_SIZE),
                  (colors.size() > 1) ? null : colors.getFirst());
        });
    }

    private void addEntry(String key, Icon icon) {
        JLabel label = new JLabel(MESSAGES.getString("legend." + key), icon, JLabel.LEADING);
        label.setIconTextGap(ICON_GAP);
        addRow(label, 0);
    }
}
