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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.Icon;

import jakarta.annotation.Nullable;

/** Draws the marks of worlds and territories, on the map and in its legend. */
final class MapSymbols {
    /** The diameter of the ring around a contested world. */
    static final double RING_SIZE = 20.0;

    private static final int TERRITORY_ALPHA = 62;
    private static final int OUTLINE_ALPHA = 210;
    private static final int STRIPE_ALPHA = 120;
    private static final int SHINE_ALPHA = 120;
    private static final Color SHADOW = new Color(2, 6, 10, 190);
    private static final Color DISPUTED_OUTLINE = new Color(215, 222, 226, 190);
    private static final float RING_WIDTH = 3.2f;
    private static final float STRIPE_DISTANCE = 2.9f;
    private static final int STAR_POINTS = 5;
    private static final double STAR_INNER_RADIUS = 0.42;
    private static final int FULL_CIRCLE = 360;
    private static final int TOP = 90;

    private MapSymbols() {}

    static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    /**
     * Fills hexes with the colors of their owners.
     *
     * @param graphics    where to draw
     * @param area        the hexes
     * @param colors      the color of the owner, or those of two factions, which appear as stripes
     * @param stripeWidth the width of the stripes
     */
    static void fillTerritory(Graphics2D graphics, Shape area, List<Color> colors, float stripeWidth) {
        graphics.setColor(withAlpha(colors.getFirst(), TERRITORY_ALPHA));
        graphics.fill(area);
        Rectangle2D bounds = area.getBounds2D();
        double start = bounds.getMinX() + bounds.getMinY();
        if (graphics.getClipBounds() != null) {
            bounds = bounds.createIntersection(graphics.getClipBounds());
        }
        if ((colors.size() < 2) || bounds.isEmpty()) {
            return;
        }
        Graphics2D stripes = (Graphics2D) graphics.create();
        stripes.clip(area);
        stripes.setColor(withAlpha(colors.get(1), STRIPE_ALPHA));
        stripes.setStroke(new BasicStroke(stripeWidth));
        double distance = stripeWidth * STRIPE_DISTANCE;
        // the stripes start at the hexes, not at the edge of the window, so that they move with the map
        double offset = start - bounds.getMaxY();
        double left = bounds.getMinX() - bounds.getHeight();
        double first = offset + (Math.floor((left - offset) / distance) * distance);
        for (double x = first; x < bounds.getMaxX(); x += distance) {
            stripes.draw(new Line2D.Double(x, bounds.getMaxY(), x + bounds.getHeight(), bounds.getMinY()));
        }
        stripes.dispose();
    }

    /**
     * Draws the border of hexes.
     *
     * @param graphics where to draw
     * @param outline  the border
     * @param color    the color of the owner; {@code null} for disputed hexes
     */
    static void drawOutline(Graphics2D graphics, Shape outline, @Nullable Color color) {
        graphics.setColor(SHADOW);
        graphics.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(outline);
        graphics.setColor((color == null) ? DISPUTED_OUTLINE : withAlpha(color, OUTLINE_ALPHA));
        graphics.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(outline);
    }

    static void drawWorld(Graphics2D graphics, double x, double y, double size, Color color) {
        graphics.setColor(color);
        graphics.fill(new Ellipse2D.Double(x - (size / 2), y - (size / 2), size, size));
        if (size > 7) {
            graphics.setColor(new Color(255, 255, 255, SHINE_ALPHA));
            graphics.fill(new Ellipse2D.Double(x - (size / 4), y - (size / 2.6), size / 2.6, size / 2.6));
        }
    }

    /** Draws a ring that shows the influence of each faction, from the top and clockwise. */
    static void drawInfluence(Graphics2D graphics, double x, double y, List<MapWorld.Share> shares) {
        graphics.setStroke(new BasicStroke(RING_WIDTH, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        double start = TOP;
        for (MapWorld.Share share : shares) {
            double angle = -FULL_CIRCLE * share.portion();
            graphics.setColor(share.color());
            graphics.draw(new Arc2D.Double(x - (RING_SIZE / 2), y - (RING_SIZE / 2), RING_SIZE, RING_SIZE, start, angle,
                  Arc2D.OPEN));
            start += angle;
        }
    }

    static void drawFactory(Graphics2D graphics, double x, double y, Color color) {
        Path2D factory = new Path2D.Double();
        factory.moveTo(x, y + 6);
        factory.lineTo(x, y - 1);
        factory.lineTo(x + 4, y + 2);
        factory.lineTo(x + 4, y - 1);
        factory.lineTo(x + 8, y + 2);
        factory.lineTo(x + 8, y - 5);
        factory.lineTo(x + 11, y - 5);
        factory.lineTo(x + 11, y + 6);
        factory.closePath();
        graphics.setColor(color);
        graphics.fill(factory);
    }

    static void drawWarehouse(Graphics2D graphics, double x, double y, Color color) {
        Path2D warehouse = new Path2D.Double();
        warehouse.moveTo(x, y + 6);
        warehouse.lineTo(x, y);
        warehouse.lineTo(x + 5.5, y - 5);
        warehouse.lineTo(x + 11, y);
        warehouse.lineTo(x + 11, y + 6);
        warehouse.lineTo(x + 8, y + 6);
        warehouse.lineTo(x + 8, y + 1);
        warehouse.lineTo(x + 3, y + 1);
        warehouse.lineTo(x + 3, y + 6);
        warehouse.closePath();
        graphics.setColor(color);
        graphics.fill(warehouse);
    }

    static void drawHomeWorld(Graphics2D graphics, double x, double y, double radius, Color color) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < (2 * STAR_POINTS); i++) {
            double length = ((i % 2) == 0) ? radius : (radius * STAR_INNER_RADIUS);
            double angle = ((Math.PI * i) / STAR_POINTS) - (Math.PI / 2);
            double cornerX = x + (length * Math.cos(angle));
            double cornerY = y + (length * Math.sin(angle));
            if (i == 0) {
                star.moveTo(cornerX, cornerY);
            } else {
                star.lineTo(cornerX, cornerY);
            }
        }
        star.closePath();
        graphics.setColor(Color.BLACK);
        graphics.setStroke(new BasicStroke(2.4f));
        graphics.draw(star);
        graphics.setColor(color);
        graphics.fill(star);
    }

    static void drawChange(Graphics2D graphics, double x, double y, double size) {
        graphics.setColor(Color.WHITE);
        graphics.setStroke(new BasicStroke(1.8f));
        graphics.draw(new Ellipse2D.Double(x - (size / 2), y - (size / 2), size, size));
    }

    /** Draws the corners of a square around the selected world. */
    static void drawSelection(Graphics2D graphics, double x, double y, double distance) {
        graphics.setColor(Color.WHITE);
        graphics.setStroke(new BasicStroke(1.6f));
        double length = distance * 0.4;
        for (int horizontal = -1; horizontal <= 1; horizontal += 2) {
            for (int vertical = -1; vertical <= 1; vertical += 2) {
                double cornerX = x + (horizontal * distance);
                double cornerY = y + (vertical * distance);
                graphics.draw(new Line2D.Double(cornerX, cornerY, cornerX - (horizontal * length), cornerY));
                graphics.draw(new Line2D.Double(cornerX, cornerY, cornerX, cornerY - (vertical * length)));
            }
        }
    }

    /** @return a hex around the point 0, 0 */
    static Shape createHex(double height) {
        TerritoryMap.Territory hex = TerritoryMap.create(List.of(
              new TerritoryMap.World(0, 0, Map.of(0, 1.0))), 1).getTerritories().getFirst();
        double scale = height / TerritoryMap.HEX_SIZE;
        return AffineTransform.getScaleInstance(scale, scale).createTransformedShape(hex.area());
    }

    /**
     * @param size    the width and height
     * @param painter draws the picture around the point 0, 0
     *
     * @return a picture for the legend
     */
    static Icon createIcon(int size, Consumer<Graphics2D> painter) {
        return new Icon() {
            @Override
            public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D copy = (Graphics2D) graphics.create();
                copy.translate(x + (size / 2.0), y + (size / 2.0));
                StarMapPainter.useSmoothLines(copy);
                painter.accept(copy);
                copy.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }
}
