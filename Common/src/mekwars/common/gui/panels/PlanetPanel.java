/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 * Original author Helge Richter (McWizard)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.common.gui.panels;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.io.Serial;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.UIManager;

import jakarta.annotation.Nullable;
import mekwars.common.House;
import mekwars.common.Planet;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.AttackMenu;
import mekwars.common.gui.InnerStellarMap;
import mekwars.common.gui.StatusColors;
import mekwars.common.gui.WindowParts;
import mekwars.common.gui.starmap.MapBox;
import mekwars.common.gui.starmap.MapWorld;

/**
 * A box in the corner of the stellar map ({@link CMapPanel}) that shows who controls the selected {@link Planet}, and
 * what is on it.
 *
 * @author Imi
 */

public class PlanetPanel extends MapBox {

    /** Serialization version identifier. */
    @Serial
    private static final long serialVersionUID = -2092699724451823560L;
    private static final String OPEN_SETTING = "MAP_PLANET_OPEN";
    private static final int WIDTH = 290;
    private static final int LABEL_WIDTH = 82;
    private static final int ROW_GAP = 4;
    private static final int PART_GAP = 12;
    private static final int COLOR_SIZE = 10;
    private static final int BAR_HEIGHT = 12;
    private static final int PERCENT = 100;

    private final CMapPanel map;
    private final IClient client;
    /** The planet currently being displayed; {@code null} until {@link #update(Planet)} is called. */
    private Planet planet;

    /**
     * Builds the panel with a hint; call {@link #update(Planet)} once a planet has been selected on the map.
     *
     * @param panel  the owning map panel
     * @param client used to resolve house/faction data when displaying ownership
     */
    PlanetPanel(CMapPanel panel, IClient client) {
        super(MESSAGES.getString("title"), client.getConfig().isParam(OPEN_SETTING), isOpen -> {
            client.getConfig().setParam(OPEN_SETTING, Boolean.toString(isOpen));
            client.getConfig().saveConfig();
        });
        this.client = client;
        this.map = panel;
        showHint();
    }

    private void showHint() {
        addRow(new JLabel(MESSAGES.getString("hint.select")), 0);
        addRow(WindowParts.createNote(MESSAGES.getString("hint.move")), ROW_GAP);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(WIDTH, super.getPreferredSize().height);
    }

    /**
     * Shows the given planet.
     *
     * @param planet the planet to display
     */
    public void update(Planet planet) {
        this.planet = planet;
        InnerStellarMap stellarMap = map.getMap();
        House owner = stellarMap.findOwner(planet);
        MapWorld world = stellarMap.findWorld(planet);
        setTitle(planet.getName());
        getContent().removeAll();
        addValue("owner", (owner == null) ? MESSAGES.getString("owner.disputed") : owner.getName(),
              (owner == null) ? StatusColors.parse(client.getConfigParam(StatusColors.SETTING))
                                      .getColor(StatusColors.Meaning.WARNING, UIManager.getColor("Panel.background")) :
                    null, 0);
        addValue("position", String.format("%.0f / %.0f", planet.getPosition().x, planet.getPosition().y), null,
              ROW_GAP);
        if (planet.getFactoryCount() > 0) {
            addValue("factories", String.valueOf(planet.getFactoryCount()), null, ROW_GAP);
        }
        if (planet.getBaysProvided() > 0) {
            addValue("warehouses", String.valueOf(planet.getBaysProvided()), null, ROW_GAP);
        }
        if (world != null) {
            addInfluence(world.shares());
        }
        addRow(createButtons(), PART_GAP);
        revalidate();
        repaint();
    }

    private void addValue(String key, String text, @Nullable Color color, int distance) {
        JPanel row = new JPanel(new BorderLayout());
        JLabel label = new JLabel(MESSAGES.getString(key));
        label.setForeground(WindowParts.getMutedColor());
        label.setPreferredSize(new Dimension(LABEL_WIDTH, label.getPreferredSize().height));
        JLabel value = new JLabel(text);
        value.setFont(value.getFont().deriveFont(Font.BOLD));
        if (color != null) {
            value.setForeground(color);
        }
        row.add(label, BorderLayout.WEST);
        row.add(value, BorderLayout.CENTER);
        addRow(row, distance);
    }

    private void addInfluence(List<MapWorld.Share> shares) {
        List<MapWorld.Share> all = new ArrayList<>(shares);
        double rest = 1 - shares.stream().mapToDouble(MapWorld.Share::portion).sum();
        if (Math.round(rest * PERCENT) > 0) {
            all.add(new MapWorld.Share(MESSAGES.getString("influence.nobody"), WindowParts.getMutedColor(), rest));
        }
        addRow(WindowParts.createHeading(MESSAGES.getString("influence")), PART_GAP);
        addRow(new InfluenceBar(all), ROW_GAP);
        for (MapWorld.Share share : all) {
            JPanel row = new JPanel(new BorderLayout(COLOR_SIZE, 0));
            JLabel color = new JLabel();
            color.setOpaque(true);
            color.setBackground(share.color());
            color.setPreferredSize(new Dimension(COLOR_SIZE, COLOR_SIZE));
            JPanel colorPlace = new JPanel(new GridBagLayout());
            colorPlace.add(color);
            row.add(colorPlace, BorderLayout.WEST);
            row.add(new JLabel(share.faction()), BorderLayout.CENTER);
            row.add(new JLabel(MessageFormat.format(MESSAGES.getString("percent"),
                  Math.round(share.portion() * PERCENT))), BorderLayout.EAST);
            addRow(row, ROW_GAP);
        }
    }

    private JPanel createButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        JButton attack = new JButton(MESSAGES.getString("attack"));
        attack.addActionListener(event -> showAttacks(attack));
        JButton details = new JButton(MESSAGES.getString("details"));
        details.addActionListener(event -> map.getMap().showPlanetInformation());
        JButton center = new JButton(MESSAGES.getString("center"));
        center.addActionListener(event -> {
            map.getMap().activate(planet, true);
            map.repaint();
        });
        for (JButton button : List.of(attack, details, center)) {
            button.setFocusable(false);
            buttons.add(button);
            buttons.add(Box.createHorizontalStrut(2 * ROW_GAP));
        }
        return buttons;
    }

    /** Shows the same attacks as the menu of the map. */
    private void showAttacks(JButton button) {
        AttackMenu attacks = new AttackMenu(client, -1, planet.getName());
        attacks.updateMenuItems(false);
        JPopupMenu menu = attacks.getPopupMenu();
        if (menu.getComponentCount() == 0) {
            JMenuItem nothing = new JMenuItem(MESSAGES.getString("attack.none"));
            nothing.setEnabled(false);
            menu.add(nothing);
        }
        menu.show(button, 0, button.getHeight());
    }

    /**
     * @return Returns the planet.
     */
    public Planet getPlanet() {
        return planet;
    }

    /**
     * @param planet The planet to set.
     */
    public void setPlanet(Planet planet) {
        this.planet = planet;
    }

    /** A bar with the influence of each faction. */
    private static class InfluenceBar extends JComponent {
        private final transient List<MapWorld.Share> shares;

        InfluenceBar(List<MapWorld.Share> shares) {
            this.shares = shares;
            setBorder(BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor")));
            setPreferredSize(new Dimension(WIDTH, BAR_HEIGHT));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, BAR_HEIGHT));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            double position = 0;
            for (MapWorld.Share share : shares) {
                int start = (int) Math.round(position * getWidth());
                position += share.portion();
                graphics.setColor(share.color());
                graphics.fillRect(start, 0, (int) Math.round(position * getWidth()) - start, getHeight());
            }
        }
    }
}
