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
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.TextAttribute;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import javax.swing.UIManager;

import jakarta.annotation.Nullable;
import mekwars.common.gui.WindowParts;

/** Draws the galactic map: the territories of the factions, the worlds and their marks. */
public final class StarMapPainter {
    /** From this scale on, worlds have names and marks, and the names of the factions disappear. */
    static final double DETAIL_SCALE = 1.6;

    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.starmap.StarMap");

    /** Below this scale the lines of the grid would be too close to each other. */
    private static final double GRID_SCALE = 0.45;
    private static final int GRID_ALPHA = 70;
    private static final int TEXT_SHADOW_ALPHA = 200;
    private static final Color TEXT = new Color(0xE7E9EB);
    private static final Color SYMBOL = new Color(0xD5E2EE);
    private static final Color CLASSIC_GRID = new Color(0x4F5A65);
    private static final float GROUND_BRIGHTNESS = 0.65f;
    private static final float NAME_SIZE = 12.5f;
    private static final float SCALE_TEXT_SIZE = 12f;
    private static final float LARGEST_FACTION_NAME = 20f;
    private static final float SMALLEST_FACTION_NAME = 10f;
    private static final float LETTER_SPACING = 0.12f;
    private static final int NAME_DISTANCE = 12;
    /** Each name can be at the right, left, top or bottom of its world. */
    private static final int NAME_PLACES = 4;
    /** Names of worlds outside the window can still reach into it. */
    private static final int MARGIN = 150;
    private static final int[] SCALE_LENGTHS = { 5, 10, 30, 60, 120, 300, 600, 1200 };
    private static final int SHORTEST_SCALE = 50;
    private static final int EDGE = 20;

    /**
     * A circle around the selected world.
     *
     * @param range its radius in light years
     * @param color its color
     */
    public record Range(double range, Color color) {}

    /**
     * A line that an operator has drawn.
     *
     * @param path  the line in light years
     * @param color its color
     */
    public record Line(Path2D path, Color color) {}

    /**
     * The picture behind the worlds.
     *
     * @param image  the picture
     * @param bounds its place in light years; y is the upper edge
     */
    public record Background(Image image, Rectangle2D bounds) {}

    private final Collection<MapWorld> worlds;
    private final TerritoryMap territories;
    private final Map<Integer, Color> factionColors;
    private final Map<Integer, String> factionNames;

    /**
     * @param worlds        the worlds that the player can see
     * @param territories   the territories
     * @param factionColors the color of each faction by its number
     * @param factionNames  the name of each faction by its number
     */
    public StarMapPainter(Collection<MapWorld> worlds, TerritoryMap territories, Map<Integer, Color> factionColors,
          Map<Integer, String> factionNames) {
        this.worlds = List.copyOf(worlds);
        this.territories = territories;
        this.factionColors = Map.copyOf(factionColors);
        this.factionNames = Map.copyOf(factionNames);
    }

    /** @return the worlds that the player can see */
    public Collection<MapWorld> getWorlds() {
        return worlds;
    }

    /**
     * @param classicColor the color that the map has in the classic style
     *
     * @return the color behind the map
     */
    public static Color getGround(Color classicColor) {
        Color ground = WindowParts.isConsole() ? UIManager.getColor("TextField.background") : null;
        return (ground == null) ? classicColor
                     : new Color(Math.round(ground.getRed() * GROUND_BRIGHTNESS),
                           Math.round(ground.getGreen() * GROUND_BRIGHTNESS),
                           Math.round(ground.getBlue() * GROUND_BRIGHTNESS));
    }

    /**
     * Makes dark and pale colors strong enough for the dark map.
     *
     * @param color the color of a faction
     *
     * @return the same hue, or a light gray for black
     */
    public static Color makeVivid(Color color) {
        float[] parts = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        return Color.getHSBColor(parts[0], Math.min(parts[1], 0.8f), Math.max(parts[2], 0.78f));
    }

    static void useSmoothLines(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private static Font getFont(int style, float size) {
        return UIManager.getFont("Label.font").deriveFont(style, size);
    }

    /**
     * Draws what changes only if the player moves the map or the influence changes.
     *
     * @param graphics   where to draw
     * @param view       the visible part of the map
     * @param layers     what to show
     * @param ground     the color behind the map
     * @param background the picture behind the worlds, if there is one
     * @param lines      the lines of the operator
     */
    public void paintMap(Graphics2D graphics, MapView view, Set<MapLayer> layers, Color ground,
          @Nullable Background background, Collection<Line> lines) {
        useSmoothLines(graphics);
        graphics.setColor(ground);
        graphics.fillRect(0, 0, view.width(), view.height());
        graphics.setClip(0, 0, view.width(), view.height());
        AffineTransform transform = view.createTransform();
        if ((background != null) && layers.contains(MapLayer.PICTURE)) {
            Rectangle2D bounds = background.bounds();
            graphics.drawImage(background.image(), (int) view.toScreenX(bounds.getX()),
                  (int) view.toScreenY(bounds.getY()), (int) (bounds.getWidth() * view.scale()),
                  (int) (bounds.getHeight() * view.scale()), null);
        }
        if (layers.contains(MapLayer.GRID) && (view.scale() >= GRID_SCALE)) {
            paintGrid(graphics, view, transform);
        }
        if (layers.contains(MapLayer.TERRITORIES)) {
            paintTerritories(graphics, view, transform);
        }
        if (layers.contains(MapLayer.LINES)) {
            graphics.setStroke(new BasicStroke(1));
            for (Line line : lines) {
                graphics.setColor(line.color());
                graphics.draw(transform.createTransformedShape(line.path()));
            }
        }
        paintWorlds(graphics, view, layers);
        if (layers.contains(MapLayer.FACTION_NAMES) && (view.scale() < DETAIL_SCALE)) {
            paintFactionNames(graphics, view);
        }
    }

    /**
     * Draws the marks that can change at any time, and the scale.
     *
     * @param graphics where to draw
     * @param view     the visible part of the map
     * @param selected the selected world, if there is one and the player can see it
     * @param ranges   the ranges of the attacks that the player can make
     * @param changed  the numbers of the worlds to mark as changed
     */
    public void paintMarks(Graphics2D graphics, MapView view, @Nullable MapWorld selected, Collection<Range> ranges,
          Set<Integer> changed) {
        useSmoothLines(graphics);
        double size = getWorldSize(view.scale());
        for (MapWorld world : worlds) {
            if (changed.contains(world.id())) {
                MapSymbols.drawChange(graphics, view.toScreenX(world.x()), view.toScreenY(world.y()), size + 5);
            }
        }
        if (selected != null) {
            double x = view.toScreenX(selected.x());
            double y = view.toScreenY(selected.y());
            paintRanges(graphics, view, x, y, ranges);
            MapSymbols.drawSelection(graphics, x, y, isDetailed(view) ? 17 : 9);
        }
        paintScale(graphics, view);
    }

    private void paintRanges(Graphics2D graphics, MapView view, double x, double y, Collection<Range> ranges) {
        for (Range range : ranges) {
            double radius = range.range() * view.scale();
            Shape circle = new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius);
            graphics.setColor(MapSymbols.withAlpha(range.color(), 16));
            graphics.fill(circle);
            graphics.setColor(range.color());
            graphics.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1,
                  new float[] { 8, 6 }, 0));
            graphics.draw(circle);
            String text = MessageFormat.format(MESSAGES.getString("range"), formatNumber(range.range()));
            graphics.setFont(getFont(Font.PLAIN, NAME_SIZE));
            int width = graphics.getFontMetrics().stringWidth(text);
            graphics.setColor(new Color(0, 0, 0, TEXT_SHADOW_ALPHA));
            graphics.fill(new Rectangle2D.Double(x - (width / 2.0) - 5, y - radius - 9, width + 10, 18));
            graphics.setColor(range.color());
            graphics.drawString(text, (float) (x - (width / 2.0)), (float) ((y - radius) + 4.5));
        }
    }

    private static String formatNumber(double number) {
        return (number == Math.rint(number)) ? String.valueOf(Math.round(number)) : String.valueOf(number);
    }

    private static boolean isDetailed(MapView view) {
        return view.scale() >= DETAIL_SCALE;
    }

    /**
     * @param scale the pixels for each light year
     *
     * @return the diameter of a world in pixels
     */
    public static double getWorldSize(double scale) {
        return Math.clamp(1.4 + (2.2 * scale), 2.4, 12);
    }

    private static void paintGrid(Graphics2D graphics, MapView view, AffineTransform transform) {
        Color line = WindowParts.isConsole() ? UIManager.getColor("Component.borderColor") : null;
        graphics.setColor(MapSymbols.withAlpha((line == null) ? CLASSIC_GRID : line, GRID_ALPHA));
        graphics.setStroke(new BasicStroke(0.7f));
        Point2D first = view.toMap(0, view.height());
        Point2D last = view.toMap(view.width(), 0);
        graphics.draw(transform.createTransformedShape(
              TerritoryMap.createGrid(first.getX(), first.getY(), last.getX(), last.getY())));
    }

    private void paintTerritories(Graphics2D graphics, MapView view, AffineTransform transform) {
        float stripeWidth = (float) Math.clamp(view.scale() * 2.4, 3, 14);
        for (TerritoryMap.Territory territory : territories.getTerritories()) {
            MapSymbols.fillTerritory(graphics, transform.createTransformedShape(territory.area()),
                  territory.owners().stream().map(this::getColor).toList(), stripeWidth);
        }
        for (TerritoryMap.Territory territory : territories.getTerritories()) {
            MapSymbols.drawOutline(graphics, transform.createTransformedShape(territory.outline()),
                  territory.isDisputed() ? null : getColor(territory.owners().getFirst()));
        }
    }

    private Color getColor(int faction) {
        return factionColors.getOrDefault(faction, Color.LIGHT_GRAY);
    }

    private void paintWorlds(Graphics2D graphics, MapView view, Set<MapLayer> layers) {
        double size = getWorldSize(view.scale());
        boolean isDetailed = isDetailed(view);
        List<MapWorld> visible = worlds.stream().filter(world -> isVisible(world, view)).toList();
        for (MapWorld world : visible) {
            double x = view.toScreenX(world.x());
            double y = view.toScreenY(world.y());
            boolean hasRing = isDetailed && world.isContested() && layers.contains(MapLayer.INFLUENCE);
            if (hasRing) {
                MapSymbols.drawInfluence(graphics, x, y, world.shares());
            }
            MapSymbols.drawWorld(graphics, x, y, size, world.color());
            double symbolX = x + (hasRing ? 13 : 9);
            if (isDetailed && (world.factories() > 0) && layers.contains(MapLayer.FACTORIES)) {
                MapSymbols.drawFactory(graphics, symbolX, y + 4, SYMBOL);
                symbolX += 14;
            }
            if (isDetailed && (world.warehouses() > 0) && layers.contains(MapLayer.WAREHOUSES)) {
                MapSymbols.drawWarehouse(graphics, symbolX, y + 4, SYMBOL);
                graphics.setFont(getFont(Font.BOLD, SCALE_TEXT_SIZE - 1));
                graphics.drawString(String.valueOf(world.warehouses()), (float) symbolX + 13, (float) y + 10);
            }
            if (world.homeWorld()) {
                MapSymbols.drawHomeWorld(graphics, isDetailed ? (x - 15) : x, y, isDetailed ? 6.5 : 5, Color.WHITE);
            }
        }
        if (isDetailed && layers.contains(MapLayer.NAMES)) {
            paintNames(graphics, view, visible);
        }
    }

    private static boolean isVisible(MapWorld world, MapView view) {
        double x = view.toScreenX(world.x());
        double y = view.toScreenY(world.y());
        return (x > -MARGIN) && (x < (view.width() + MARGIN)) && (y > -MARGIN) && (y < (view.height() + MARGIN));
    }

    /** Writes the names of the worlds. Names that would cover others are left out, those of important worlds last. */
    private static void paintNames(Graphics2D graphics, MapView view, List<MapWorld> visible) {
        Font font = getFont(Font.PLAIN, NAME_SIZE);
        graphics.setFont(font);
        FontMetrics metrics = graphics.getFontMetrics();
        UsedSpace used = new UsedSpace();
        for (MapWorld world : visible) {
            double radius = world.isContested() ? (MapSymbols.RING_SIZE / 2) : 4;
            used.add(new Rectangle2D.Double(view.toScreenX(world.x()) - radius, view.toScreenY(world.y()) - radius,
                  2 * radius, 2 * radius));
        }
        List<MapWorld> sorted = new ArrayList<>(visible);
        sorted.sort(Comparator.comparing(MapWorld::homeWorld)
                          .thenComparing(MapWorld::isContested)
                          .thenComparing(MapWorld::factories)
                          .reversed()
                          .thenComparing(MapWorld::id));
        int height = metrics.getAscent() + metrics.getDescent();
        for (MapWorld world : sorted) {
            double x = view.toScreenX(world.x());
            double y = view.toScreenY(world.y());
            int width = metrics.stringWidth(world.name());
            for (int place = 0; place < NAME_PLACES; place++) {
                Rectangle2D space = switch (place) {
                    case 0 -> new Rectangle2D.Double(x + NAME_DISTANCE, y - height - 2, width, height);
                    case 1 -> new Rectangle2D.Double(x - NAME_DISTANCE - width, y - height - 2, width, height);
                    case 2 -> new Rectangle2D.Double(x - (width / 2.0), y + NAME_DISTANCE, width, height);
                    default -> new Rectangle2D.Double(x - (width / 2.0), y - NAME_DISTANCE - height, width, height);
                };
                if (used.isFree(space)) {
                    used.add(space);
                    drawText(graphics, world.name(), space.getX(), space.getY() + metrics.getAscent(), TEXT);
                    break;
                }
            }
        }
    }

    private void paintFactionNames(Graphics2D graphics, MapView view) {
        List<Rectangle2D> used = new ArrayList<>();
        for (TerritoryMap.Label label : territories.getLabels()) {
            String name = factionNames.getOrDefault(label.faction(), "").toUpperCase(Locale.getDefault());
            double space = Math.sqrt(label.hexes()) * TerritoryMap.HEX_SIZE * view.scale();
            Font font = getFont(Font.BOLD, LARGEST_FACTION_NAME).deriveFont(
                  Map.of(TextAttribute.TRACKING, LETTER_SPACING));
            double width = graphics.getFontMetrics(font).stringWidth(name);
            float size = (float) Math.min(LARGEST_FACTION_NAME, (LARGEST_FACTION_NAME * space) / width);
            if (size < SMALLEST_FACTION_NAME) {
                continue;
            }
            graphics.setFont(font.deriveFont(size));
            FontMetrics metrics = graphics.getFontMetrics();
            width = metrics.stringWidth(name);
            double x = view.toScreenX(label.center().getX()) - (width / 2);
            double y = view.toScreenY(label.center().getY());
            Rectangle2D bounds = new Rectangle2D.Double(x, y - metrics.getAscent(), width, metrics.getHeight());
            if (used.stream().noneMatch(other -> other.intersects(bounds))) {
                used.add(bounds);
                drawText(graphics, name, x, y, Color.WHITE);
            }
        }
    }

    private static void drawText(Graphics2D graphics, String text, double x, double y, Color color) {
        graphics.setColor(new Color(0, 0, 0, TEXT_SHADOW_ALPHA));
        graphics.drawString(text, (float) x + 1, (float) y + 1);
        graphics.drawString(text, (float) x - 1, (float) y + 1);
        graphics.setColor(color);
        graphics.drawString(text, (float) x, (float) y);
    }

    private static void paintScale(Graphics2D graphics, MapView view) {
        int length = SCALE_LENGTHS[SCALE_LENGTHS.length - 1];
        for (int i = SCALE_LENGTHS.length - 1; i >= 0; i--) {
            if ((SCALE_LENGTHS[i] * view.scale()) >= SHORTEST_SCALE) {
                length = SCALE_LENGTHS[i];
            }
        }
        double width = length * view.scale();
        double y = view.height() - EDGE;
        graphics.setColor(SYMBOL);
        graphics.setStroke(new BasicStroke(1.5f));
        graphics.draw(new Line2D.Double(EDGE, y, EDGE + width, y));
        graphics.draw(new Line2D.Double(EDGE, y - 5, EDGE, y + 5));
        graphics.draw(new Line2D.Double(EDGE + width, y - 5, EDGE + width, y + 5));
        graphics.setFont(getFont(Font.PLAIN, SCALE_TEXT_SIZE));
        drawText(graphics, MessageFormat.format(MESSAGES.getString("scale"), formatNumber(length)), EDGE, y - 10, TEXT);
    }

    /** The parts of the map that already have a name or a world, in a grid so that the search is short. */
    private static final class UsedSpace {
        private static final int CELL = 64;

        private final Map<Long, List<Rectangle2D>> cells = new HashMap<>();

        void add(Rectangle2D space) {
            for (long cell : getCells(space)) {
                cells.computeIfAbsent(cell, key -> new ArrayList<>()).add(space);
            }
        }

        boolean isFree(Rectangle2D space) {
            for (long cell : getCells(space)) {
                for (Rectangle2D used : cells.getOrDefault(cell, List.of())) {
                    if (used.intersects(space)) {
                        return false;
                    }
                }
            }
            return true;
        }

        private static List<Long> getCells(Rectangle2D space) {
            List<Long> result = new ArrayList<>();
            for (int x = Math.floorDiv((int) space.getMinX(), CELL); x <= Math.floorDiv((int) space.getMaxX(), CELL);
                  x++) {
                for (int y = Math.floorDiv((int) space.getMinY(), CELL);
                      y <= Math.floorDiv((int) space.getMaxY(), CELL); y++) {
                    result.add(((long) x << Integer.SIZE) ^ (y & 0xFFFFFFFFL));
                }
            }
            return result;
        }
    }
}
