/*
 * Copyright (C) 2004 Helge Richter (McWizard)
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

package mekwars.common.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Serial;
import java.io.StreamTokenizer;
import java.net.URL;
import java.net.URLClassLoader;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javax.swing.ButtonModel;
import javax.swing.ImageIcon;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.Timer;

import com.thoughtworks.xstream.XStreamException;
import com.thoughtworks.xstream.io.xml.DomDriver;
import jakarta.annotation.Nullable;
import megamek.codeUtilities.MathUtility;
import megamek.logging.MMLogger;
import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.common.Influences;
import mekwars.common.Planet;
import mekwars.common.campaign.CArmy;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.dialogs.PlanetSearchDialog;
import mekwars.common.gui.panels.CMapPanel;
import mekwars.common.gui.starmap.MapLayer;
import mekwars.common.gui.starmap.MapView;
import mekwars.common.gui.starmap.MapWorld;
import mekwars.common.gui.starmap.RecentChanges;
import mekwars.common.gui.starmap.StarMapPainter;
import mekwars.common.gui.starmap.TerritoryMap;
import mekwars.common.util.MMNetXStream;
import mekwars.common.util.Position;
import mekwars.common.util.StringUtils;

/**
 * The actual drawing/interaction surface for the MekWars stellar (star) map, embedded inside {@link CMapPanel}.
 * <p>
 * This {@link JComponent} owns the full lifecycle of the map view: it loads/saves its display and filter
 * preferences (an {@link InnerStellarMapConfig}, persisted to {@code mapconf.xml} via {@link MMNetXStream}), reads
 * an optional overlay line file ({@code data/mapoverlay.txt}), and renders every visible {@link Planet} as a dot
 * scaled and positioned according to the current zoom/pan ("scale"/"offset") state.
 * <p>
 * User interaction is handled directly by this class, which implements the AWT/Swing mouse and action listener
 * interfaces itself (rather than delegating to separate adapter classes):
 * <ul>
 * <li>A left click selects (activates) the nearest planet.</li>
 * <li>Dragging with the left or right button moves the map (see {@link #mouseDragged}).</li>
 * <li>Right-click opens a context menu with information, search, centering, display/filter toggles, and
 * (for privileged users) admin/leader actions.</li>
 * <li>The mouse wheel zooms in and out.</li>
 * <li>Hovering over a planet can show an influence-breakdown tooltip.</li>
 * </ul>
 * Screen-space and map-space (world) coordinates are related through {@link MapView}. {@link StarMapPainter} does the
 * drawing.
 *
 * @author Imi
 */

public class InnerStellarMap extends JComponent
      implements MouseListener, MouseMotionListener, MouseWheelListener, ActionListener {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.InnerStellarMap");

    private static final MMLogger LOGGER = MMLogger.create(InnerStellarMap.class);

    @Serial
    private static final long serialVersionUID = 8655078955521790260L;
    /** The names of the filters in the texts, in the same order as the {@code FILTER_*} indices. */
    private static final String[] FILTER_KEYS = { "filter.all", "", "filter.factories", "filter.facilities",
                                                  "filter.faction", "filter.disputed", "filter.contested" };
    /** Name of the client setting with the state of all filters, separated by {@code "$"}. */
    private static final String FILTER_SETTING = "MAP_FILTER_1";
    /** Index: show all planets, ignoring the other filter toggles. */
    private static final int FILTER_ALL = 0;
    /** Index: unused placeholder entry (rendered as a menu separator; label is intentionally blank). */
    private static final int FILTER_SEP = 1;
    /** Index: show planets that have at least one factory. */
    private static final int FILTER_FACTORIES = 2;
    /** Index: show planets that provide at least one storage bay/facility. */
    private static final int FILTER_FACILITIES = 3;
    /** Index: show planets the local player's house has any influence on. */
    private static final int FILTER_FACTION = 4;
    /** Index: show planets with no clear/majority owner (disputed ownership). */
    private static final int FILTER_DISPUTED = 5;
    /** Index: show planets with more than one house holding influence (contested). */
    private static final int FILTER_CONTESTED = 6;
    /** The setting of the server with the share of the influence that a faction needs to own a hex, in percent. */
    private static final String MAJORITY_SETTING = "TerritoryMajority";
    /** The pixels for each light year are this number divided by the limits in {@link InnerStellarMapConfig}. */
    private static final double SCALE_DIVIDEND = 50.0;
    /** How much one click of the mouse wheel or a button changes the scale. */
    static final double ZOOM_STEP = 1.2;
    /** How far from a world the player can click to select it, in pixels. */
    private static final int CLICK_DISTANCE = 40;
    /** How far from a world the mouse pointer can be to show its tooltip, in pixels. */
    private static final int TOOLTIP_DISTANCE = 14;
    /** The mouse has to move this far before the map does, in pixels, so that a click is not taken for a drag. */
    private static final int DRAG_DISTANCE = 4;
    /** Attacks with a longer range can go anywhere, a circle would not help. */
    private static final int LONGEST_RANGE = 2000;
    private static final int BLINK_TIME = 1000;
    /** How often the map asks for changes while the player sees it, in milliseconds. */
    private static final int UPDATE_TIME = 15_000;
    /** How long a changed world blinks while the player sees the map, in steps of {@link #BLINK_TIME}. */
    private static final int CHANGE_DURATION = UPDATE_TIME / BLINK_TIME;
    private static final int FIRST_UPDATE_TIME = 500;
    /** The picture is larger than the map on each side, so that the player can drag the map without a new one. */
    private static final int PICTURE_MARGIN = 200;
    /** The enclosing panel that hosts this map component (provides the selected-planet panel, etc). */
    private final CMapPanel mapPanel;
    /**
     * The main client to access
     */
    private final IClient client;
    /**
     * Various display options
     *
     * @see InnerStellarMapConfig
     */
    private final JCheckBoxMenuItem[] display = new JCheckBoxMenuItem[MapLayer.values().length];
    /** Checkbox menu items backing the "Filter" submenu, parallel to {@link #filterSettings}. */
    private final JCheckBoxMenuItem[] filter = new JCheckBoxMenuItem[FILTER_KEYS.length];
    /**
     * A data structure to hold all planets marked as "changed" since last update. - see
     * common.CampaignData.decodeMutablePlanets()
     */
    private final Map<Integer, Influences> changesSinceLastRefresh;
    /**
     * The current configuration and filtration options.
     */
    InnerStellarMapConfig conf = new InnerStellarMapConfig();
    /** Polylines loaded from the optional {@code data/mapoverlay.txt} file, drawn when overlay display is on. */
    ArrayList<ArrayList<Position>> overlayLines = new ArrayList<>();
    /**
     * Map filtering options ; ALL, _FILLER_, Factories, Facilities, Disputed, Contested
     */
    boolean[] filterSettings = new boolean[] { true, false, true, true, true, true, true };
    /** Last known mouse position within this component, used to compute drag deltas; {@code null} when the mouse
     *  has left the component. */
    Point lastMousePos = null;
    /** The mouse button held down during the current drag, as an {@link MouseEvent} button constant, or 0 if none. */
    int mouseMod = 0;
    /** Where the mouse was when the button was pressed; {@code null} if no button is pressed. */
    private Point pressPosition = null;
    private boolean isDragging = false;
    /** The lines of {@link #overlayLines}, ready to draw. */
    private final List<StarMapPainter.Line> lines = new ArrayList<>();
    /** The picture of the operator behind the worlds; {@code null} if there is none. */
    private final StarMapPainter.Background background;
    /** Increases when new planets and influence arrive. */
    private final AtomicInteger dataVersion = new AtomicInteger();
    private final AtomicBoolean isUpdating = new AtomicBoolean();
    private SceneKey sceneKey = null;
    private StarMapPainter painter = null;
    private PictureKey pictureKey = null;
    /** Where the map was when the picture was drawn, see {@link InnerStellarMapConfig#getOffset()}. */
    private Point pictureOffset = new Point();
    /** The map without the marks that change often, see {@link PictureKey}. */
    private BufferedImage picture = null;
    /** The planet most recently selected by a left-click, used to keep the view centered on it while zooming. */
    private Planet selectedPlanet = null;
    /**
     * Used to indicate the blinking of a planet. If true, the planets are drawn white.
     */
    private boolean blinkPhase = false;

    /**
     * Constructs the ISMap, wiring up mouse/wheel listeners, loading persisted map configuration (zoom, pan,
     * display/filter toggles, last-selected planet) from disk, parsing the optional overlay-line file, and starting
     * a timer that toggles {@link #blinkPhase} once per second so recently-changed planets can
     * flash on screen.
     *
     * @param panel     - The panel it belongs to.
     * @param client    the client used to read/write config, server settings, and campaign data
     * @param mainFrame the main application window; a window-closing listener is added to it so the map config is
     *                  saved on shutdown (see {@link #processTick()})
     */
    public InnerStellarMap(CMapPanel panel, IClient client, CMainFrame mainFrame) {
        this.client = client;
        setBackground(java.awt.Color.BLACK);
        mapPanel = panel;
        setOpaque(true);
        addMouseListener(this);
        addMouseMotionListener(this);
        addMouseWheelListener(this);

        MMNetXStream xml = new MMNetXStream(new DomDriver());
        xml.allowTypes(new Class<?>[] { InnerStellarMapConfig.class });

        try {
            File dir = new File(client.getCacheDir());
            if (!dir.exists() && dir.mkdirs()) {
                LOGGER.info("Made cache dir...");
            }

            try (FileReader reader = new FileReader(String.format("%s/mapconf.xml", client.getCacheDir()))) {
                conf = (InnerStellarMapConfig) xml.fromXML(reader);
            }
            // files of older versions have a smaller range, which does not reach the homeworlds of the Clans
            conf.setReverseScaleMax(Math.max(conf.getReverseScaleMax(),
                  new InnerStellarMapConfig().getReverseScaleMax()));

            if (conf.getDisplay().length != MapLayer.values().length) {
                conf = new InnerStellarMapConfig();
            }
        } catch (Exception e) {
            LOGGER.debug(e, "Unable to load map config file.. {}", e.getLocalizedMessage());
            conf = new InnerStellarMapConfig();
        }

        try {
            parseOverlayFile();
            createLines();
        } catch (Exception e) {
            LOGGER.error(e, "Could not read map overlay file: {}", e.getLocalizedMessage());
        }

        background = loadBackground();

        for (MapLayer layer : MapLayer.values()) {
            int i = layer.ordinal();
            display[i] = new JCheckBoxMenuItem(layer.toString(), conf.getDisplay()[i]);
            display[i].addActionListener(this);
        }

        StringTokenizer tokenizer = new StringTokenizer(this.client.getConfigParam(FILTER_SETTING), "$");
        for (int i = 0; i < FILTER_KEYS.length; i++) {
            boolean filterState = !tokenizer.hasMoreTokens()
                                        || MathUtility.parseBoolean(tokenizer.nextToken(), false);
            if (i != FILTER_SEP) {
                filterSettings[i] = filterState;
                filter[i] = new JCheckBoxMenuItem(MESSAGES.getString(FILTER_KEYS[i]), filterState);
                filter[i].addActionListener(this);
            }
        }

        mainFrame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evt) {
                processTick();
            }
        });

        changesSinceLastRefresh = client.getChangesSinceLastRefresh();
        RecentChanges recentChanges = new RecentChanges(changesSinceLastRefresh, CHANGE_DURATION);
        new Timer(BLINK_TIME, event -> {
            blinkPhase = !blinkPhase;
            if (!changesSinceLastRefresh.isEmpty() && isShowing()) {
                recentChanges.countSeen();
                mapPanel.repaint();
            }
        }).start();
        Timer updateTimer = new Timer(UPDATE_TIME, event -> requestUpdate());
        updateTimer.setInitialDelay(FIRST_UPDATE_TIME);
        updateTimer.start();
        // new data as soon as the player opens the map
        addHierarchyListener(event -> {
            if (((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) && isShowing()) {
                updateTimer.restart();
            }
        });

        // restore previous zoom level
        double storedValue = Double.parseDouble(client.getConfigParam("MAP_ZOOM_LEVEL"));

        if (storedValue != 0) {
            conf.setScale(storedValue);
        }

        // restore previous offset
        int storedXOffset = Integer.parseInt(client.getConfigParam("MAP_X_OFFSET"));
        int storedYOffset = Integer.parseInt(client.getConfigParam("MAP_Y_OFFSET"));
        conf.setOffset(new Point(storedXOffset, storedYOffset));

        // restore previously selected planet
        String storedPlanetName = client.getConfigParam("SELECTED_PLANET");
        if (storedPlanetName != null && !storedPlanetName.trim().isEmpty()) {
            // planet setting exists. lets see if the planet does ...
            Planet currPlan = client.getData().getPlanetByName(storedPlanetName);
            if ((currPlan != null) && !currPlan.isConnector()) {
                this.activate(currPlan, false);
            }
        }

    }

    /**
     * Reads {@code data/mapoverlay.txt} (if present) and populates {@link #overlayLines} with the polylines it
     * describes. The tiny file format, tokenized with {@link StreamTokenizer}: numeric token pairs are
     * {@code x y} map-coordinate points appended to the current line; the word token {@code LINE} closes off the
     * current (non-empty) line and starts a new one; a word token starting with {@code COLOR} (e.g.
     * {@code COLORff0000}) changes the color applied to subsequently-read points; {@code #} starts a comment.
     * Any trailing points not terminated by a final {@code LINE} token are still added as a line.
     *
     * @throws Exception if the overlay file cannot be opened/read
     */
    private void parseOverlayFile() throws Exception {
        File file = new File("data/mapoverlay.txt");
        try (BufferedReader bufferedReader = new BufferedReader(new FileReader(file))) {
            parseOverlay(bufferedReader);
        }
    }

    /**
     * Adds the lines of an overlay to {@link #overlayLines}; see {@link #parseOverlayFile()} for the format.
     *
     * @param bufferedReader the text of the overlay
     *
     * @throws IOException if it cannot be read
     */
    private void parseOverlay(BufferedReader bufferedReader) throws IOException {
        StreamTokenizer streamTokenizer = new StreamTokenizer(bufferedReader);
        streamTokenizer.eolIsSignificant(true);
        streamTokenizer.commentChar('#');
        ArrayList<Position> line = new ArrayList<>();
        Position position;
        String color = client.getConfigParam("MAP_OVERLAY_COLOR");

        while (streamTokenizer.nextToken() != StreamTokenizer.TT_EOF) {
            if (streamTokenizer.ttype == StreamTokenizer.TT_WORD &&
                      streamTokenizer.sval.equals("LINE") &&
                      !line.isEmpty()) {
                overlayLines.add(line);
                line = new ArrayList<>();
            } else if (streamTokenizer.ttype == StreamTokenizer.TT_WORD && streamTokenizer.sval.startsWith("COLOR")) {
                color = streamTokenizer.sval.substring("COLOR".length());
            } else if (streamTokenizer.ttype == StreamTokenizer.TT_NUMBER) {
                double x = streamTokenizer.nval;

                if (streamTokenizer.nextToken() == StreamTokenizer.TT_NUMBER) {
                    position = new Position(x, streamTokenizer.nval);
                    position.setColor(color);
                    line.add(position);
                }

                while (streamTokenizer.ttype != StreamTokenizer.TT_EOF &&
                             streamTokenizer.ttype != StreamTokenizer.TT_EOL) {
                    streamTokenizer.nextToken();
                }
            }
        }

        if (!line.isEmpty()) {
            overlayLines.add(line);
        }
    }

    /** Prepares the overlay for drawing. Each part of a line has the color of the point at its end. */
    private void createLines() {
        Map<String, Path2D> paths = new LinkedHashMap<>();
        for (List<Position> points : overlayLines) {
            for (int i = 1; i < points.size(); i++) {
                Path2D path = paths.computeIfAbsent(points.get(i).getColor(), color -> new Path2D.Double());
                path.moveTo(points.get(i - 1).x, points.get(i - 1).y);
                path.lineTo(points.get(i).x, points.get(i).y);
            }
        }
        paths.forEach((color, path) -> lines.add(new StarMapPainter.Line(path, StringUtils.html2Color(color))));
    }

    /** Reads the picture that an operator can put behind the worlds. */
    private @Nullable StarMapPainter.Background loadBackground() {
        for (String file : List.of("data/images/mekwarsmap.jpg", "data/images/mekwarsmap.gif")) {
            if (new File(file).exists()) {
                return new StarMapPainter.Background(new ImageIcon(file).getImage(),
                      new Rectangle2D.Double(client.getConfig().getIntParam("MAP_IMAGE_X"),
                            client.getConfig().getIntParam("MAP_IMAGE_Y"),
                            client.getConfig().getIntParam("MAP_IMAGE_WIDTH"),
                            client.getConfig().getIntParam("MAP_IMAGE_HEIGHT")));
            }
        }
        return null;
    }

    /** @return the layers that there is something to show for */
    public List<MapLayer> getAvailableLayers() {
        List<MapLayer> result = new ArrayList<>(List.of(MapLayer.TERRITORIES, MapLayer.GRID, MapLayer.FACTION_NAMES,
              MapLayer.NAMES, MapLayer.INFLUENCE, MapLayer.FACTORIES, MapLayer.WAREHOUSES, MapLayer.RANGES,
              MapLayer.CHANGES, MapLayer.TOOLTIPS, MapLayer.PICTURE, MapLayer.LINES, MapLayer.LEGEND));
        if (lines.isEmpty()) {
            result.remove(MapLayer.LINES);
        }
        if (background == null) {
            result.remove(MapLayer.PICTURE);
        }
        return result;
    }

    /**
     * @param layer a layer
     *
     * @return the state of the layer, for another control that switches it
     */
    public ButtonModel getLayerModel(MapLayer layer) {
        return display[layer.ordinal()].getModel();
    }

    /** @return {@code true} if the player sees all worlds, {@code false} if only those that the filters choose */
    public boolean isShowingAllWorlds() {
        return filterSettings[FILTER_ALL];
    }

    /** Adds the filters to a menu. They can be in only one menu at a time. */
    private void addFilters(Consumer<JMenuItem> items, Runnable separator) {
        for (JCheckBoxMenuItem item : filter) {
            if (item == null) {
                separator.run();
            } else {
                items.accept(item);
            }
        }
    }

    /**
     * Shows the menu with the filters.
     *
     * @param invoker the button that the menu belongs to
     */
    public void showFilterMenu(Component invoker) {
        JPopupMenu menu = new JPopupMenu();
        addFilters(menu::add, menu::addSeparator);
        menu.show(invoker, 0, invoker.getHeight());
    }

    /** Asks for changes of the planets, without waiting for them. */
    private void requestUpdate() {
        if (isShowing() && isUpdating.compareAndSet(false, true)) {
            Thread.ofPlatform().daemon().name("Map update").start(() -> {
                try {
                    client.updateMap();
                } finally {
                    isUpdating.set(false);
                }
            });
        }
    }

    /**
     * At each tick, save the config file... (I just needed a time to do this)
     * <p>
     * A failure to save is logged and otherwise ignored, so that it cannot interrupt the message being handled.
     */
    public void processTick() {
        try (FileWriter writer = new FileWriter(String.format("%s/mapconf.xml", client.getCacheDir()))) {
            new MMNetXStream().toXML(conf, writer);
        } catch (IOException | XStreamException e1) {
            LOGGER.error(e1, "Error saving map conf... {}", e1.getLocalizedMessage());
        }
    }

    /**
     * Activates (selects) the given planet via {@link #activate(Planet)} and, if {@code center} is true, also
     * re-centers the map view on it by adjusting the pan offset in {@link #conf}. Does nothing if {@code planet} is
     * {@code null}.
     *
     * @param planet the planet to select and possibly center on
     * @param center whether to recenter the map view on the planet's position
     */
    public void activate(Planet planet, boolean center) {

        if (planet == null) {
            return;
        }

        // activate normally
        this.activate(planet);

        // then center on the world
        if (center) {
            conf.getOffset()
                  .setLocation(-planet.getPosition().x * conf.getScale(), planet.getPosition().y * conf.getScale());
        }

    }// end activate(planet,center)

    /**
     * Activate a specific planet.
     * <p>
     * Updates the map panel's planet-detail sub-panel, records the planet's id as the persisted selection, repaints
     * the map, and saves the map selection to config. Note: the update only happens if the planet panel's currently
     * displayed planet is a different object reference than {@code planet} (identity comparison, not
     * {@code equals}) — re-activating the already-selected planet is a no-op.
     *
     * @param planet This planet becomes the selected one.
     */
    public void activate(Planet planet) {

        if (planet == null) {
            return;
        }

        if (mapPanel.getPPanel() != null && mapPanel.getPPanel().getPlanet() != planet) {

            mapPanel.getPPanel().update(planet);
            conf.setPlanetID(planet.getId());
            mapPanel.repaint();

            saveMapSelection(planet);
        }
    }

    /**
     * Method which saves current map properties. Called when a new planet is selected. The settings are restored when a
     * client is loaded, preserving map selections between user sessions.
     */
    public void saveMapSelection(Planet planet) {

        // save the config
        client.getConfig().setParam("SELECTED_PLANET", planet.getName());
        client.getConfig().setParam("MAP_ZOOM_LEVEL", String.format("%s", conf.getScale()));
        client.getConfig().setParam("MAP_Y_OFFSET", String.format("%s", (int) conf.getOffset().getY()));
        client.getConfig().setParam("MAP_X_OFFSET", String.format("%s", (int) conf.getOffset().getX()));

        client.getConfig().saveConfig();
        client.setConfig();

    }

    /** @return the current map display/filter/zoom/pan configuration. */
    public InnerStellarMapConfig getConf() {
        return conf;
    }

    /**
     * Method which returns the panel underlying the map. This is used by the AdminMapPopupMenu class in admin package.
     */
    public CMapPanel getMapPanel() {
        return mapPanel;
    }

    /**
     * Handles left- and right-clicks on the map.
     * <p>
     * Right-click (BUTTON3): activates the nearest planet under the cursor (if any), then builds and shows a
     * context menu offering: planet information (an HTML dialog describing the planet, using either the
     * "static maps" advance-description format or the long-description format depending on server config), an
     * attack menu (when a planet is selected), a "Find Planet" search dialog, "Center Map" actions, the
     * Display/Filter toggle submenus, a leader-only "Purchase Factory" item, a "Refresh" item that clears the
     * recent-changes set and re-fetches campaign data, and (for mods, if present) a dynamically loaded
     * {@code mekwars.admin.AdminMapPopupMenu} from an optional {@code MekWarsAdmin.jar} plugin, loaded via reflection so
     * this module has no compile-time dependency on the admin package.
     * <p>
     * Left-click (BUTTON1) double-click: shows the same kind of planet-information dialog directly, without a
     * context menu.
     *
     * @see MouseListener#mouseClicked(MouseEvent)
     */
    @Override
    public void mouseClicked(MouseEvent e) {

        if (e.getButton() == MouseEvent.BUTTON3) {

            // popup menu
            final Planet planet = nearestNeighbour(scr2mapX(e.getX()), scr2mapY(e.getY()));

            if (planet != null) {
                activate(planet);
            }

            JPopupMenu popup = new JPopupMenu();

            // Information
            JMenuItem info = new JMenuItem(MESSAGES.getString("information"));
            info.addActionListener(actionEvent -> showPlanetInformation());
            popup.add(info);

            /*
             * If a planet is selected and the player is active, build an attack menu and include it in the popup.
             */
            if (planet != null) {
                AttackMenu aMenu = new AttackMenu(client, -1, planet.getName());
                aMenu.updateMenuItems(false);
                popup.add(aMenu);
            }

            // Separator!
            popup.addSeparator();

            // Search, using planet dialog.
            JMenuItem search = new JMenuItem(MESSAGES.getString("findPlanet"));
            search.addActionListener(actionEvent -> createPlanetSearchDialog());
            popup.add(search);

            // CENTER Menu.
            JMenu centerM = new JMenu(MESSAGES.getString("centerMap"));
            JMenuItem item = new JMenuItem(MESSAGES.getString("onSelectedPlanet"));

            if (planet != null) {// only add if there is a planet to center on
                item.addActionListener(actionEvent -> {
                    activate(planet, true);
                    mapPanel.repaint();
                });

                centerM.add(item);
            }

            item = new JMenuItem(MESSAGES.getString("onNaturalCenter"));
            item.addActionListener(actionEvent -> {
                conf.setOffset(new Point());
                conf.setScale(1);
                mapPanel.repaint();
            });
            centerM.add(item);
            popup.add(centerM);

            // DISPLAY options
            JMenu displayMenu = new JMenu(MESSAGES.getString("display"));
            popup.add(displayMenu);

            getAvailableLayers().forEach(layer -> displayMenu.add(display[layer.ordinal()]));

            // FILTER options
            JMenu filterMenu = new JMenu(MESSAGES.getString("filter"));
            popup.add(filterMenu);

            addFilters(filterMenu::add, filterMenu::addSeparator);

            if (client.isLeader() &&
                      client.getUserLevel() >= client.getData().getAccessLevel("PurchaseFactory")) {
                item = new JMenuItem(MESSAGES.getString("purchaseFactory"));
                item.addActionListener(actionEvent -> client.getMainFrame()
                                                  .jMenuLeaderPurchaseFactory_actionPerformed(planet == null ?
                                                                                                    null :
                                                                                                    planet.getName()));
                popup.add(item);
            }

            popup.addSeparator();

            // REFRESH - one button
            item = new JMenuItem(MESSAGES.getString("refresh"));
            item.addActionListener(actionEvent -> {
                changesSinceLastRefresh.clear();
                client.refreshData();
                mapPanel.repaint();
            });
            popup.add(item);

            if (client.isMod()) {

                try {

                    File loadJar = new File("./MekWarsAdmin.jar");
                    if (!loadJar.exists()) {
                        LOGGER.debug("AdminMapPopupMenu creation skipped. No MekWarsAdmin.jar present.");
                    } else {
                        URLClassLoader loader = new URLClassLoader(new URL[] { loadJar.toURI().toURL() });
                        Class<?> clazz = loader.loadClass("mekwars.admin.AdminMapPopupMenu");
                        Object object = clazz.getDeclaredConstructor().newInstance();
                        clazz.getDeclaredMethod("createMenu",
                                    new Class[] { IClient.class, mekwars.common.gui.InnerStellarMap.class,
                                                  Integer.class, Integer.class, Planet.class })
                              .invoke(object,
                                    client, this, (int) scr2mapX(e.getX()), (int) scr2mapY(e.getY()),
                                    mapPanel.getPPanel().getPlanet());
                        popup.add((javax.swing.JMenu) object);
                    }
                } catch (Exception ex) {
                    LOGGER.error(ex, "AdminMapPopupMenu creation FAILED!");
                }
            }

            popup.show(this, e.getX() + 10, e.getY() + 10);
        } else if (e.getButton() == MouseEvent.BUTTON1) {
            if (e.getClickCount() == 2) {
                showPlanetInformation();
            }
        }
    }

    /** Opens a window with everything about the selected world. */
    public void showPlanetInformation() {
        Planet planet = mapPanel.getPPanel().getPlanet();
        if (planet == null) {
            return;
        }
        House house = client.getData().getHouseByName(planet.getOriginalOwner());
        String color = (house == null) ? client.getServerConfigs("DisputedPlanetColor") : house.getHouseColor();
        String name = (house == null) ? MESSAGES.getString("nobody") : house.getName();
        String description = MathUtility.parseBoolean(client.getServerConfigs("UseStaticMaps"), false) ?
                                   planet.getAdvanceDescription(client.getUser(client.getUsername()).getUserLevel()).toString() :
                                   planet.getLongDescription(true).toString();
        JEditorPane label = createPlanetInfo(MessageFormat.format(MESSAGES.getString("planetInformation"), description,
              color, name));
        label.setEditable(false);
        label.setCaretPosition(0);
        label.setPreferredSize(new Dimension(500, 400));
        JOptionPane.showMessageDialog(this, new JScrollPane(label),
              MessageFormat.format(MESSAGES.getString("informationFor"), planet.getName()),
              JOptionPane.INFORMATION_MESSAGE);
    }

    /** Creates the text of the planet information. The editor kit keeps the colors of the factions readable. */
    private static JEditorPane createPlanetInfo(String html) {
        JEditorPane planetInfo = new JEditorPane();
        planetInfo.setEditorKit(new MyHTMLEditorKit());
        planetInfo.setText(html);
        return planetInfo;
    }

    /**
     * Calculate the nearest neighbour for the given point If anyone has a better algorithm than this stupid kind of
     * shit, please, feel free to exchange my brute force thing... An good idea would be an voronoi diagram and the
     * sweep algorithm from Steven Fortune.
     * <p>
     * Implementation: brute-force O(n) linear scan over every planet in the campaign data, comparing squared
     * distance ({@link Position#distanceSq}) to avoid a sqrt per candidate, skipping any planet currently hidden by
     * {@link #planetIsVisible}. Used to translate a mouse click/hover position into "the planet the user meant".
     *
     * @param x map-space x coordinate (see {@link #scr2mapX})
     * @param y map-space y coordinate (see {@link #scr2mapY})
     *
     * @return the closest visible planet to (x, y), or {@code null} if no planet is visible
     */
    private Planet nearestNeighbour(double x, double y) {
        return nearestNeighbour(x, y, Double.MAX_VALUE);
    }

    /** Finds the closest visible planet that is not farther away than {@code maxDistance} light years. */
    private @Nullable Planet nearestNeighbour(double x, double y, double maxDistance) {
        double minDiff = maxDistance;
        Planet minPlanet = null;

        for (Planet p : mapPanel.getData().getAllPlanets()) {
            // the distance itself, not its square
            double diff = p.getPosition().distanceSq(x, y);
            if (diff < minDiff && planetIsVisible(p)) {
                minDiff = diff;
                minPlanet = p;
            }
        }

        return minPlanet;
    }

    /** Finds the visible planet at a position of the mouse. */
    private @Nullable Planet findPlanetAt(MouseEvent mouseEvent, int maxPixels) {
        Point2D position = createView().toMap(mouseEvent.getX(), mouseEvent.getY());
        return nearestNeighbour(position.getX(), position.getY(), maxPixels / conf.getScale());
    }

    /**
     * Computes the map-coordinate from the screen coordinate system
     * <p>
     * Undoes the component-centering, pan offset, and zoom scale that were applied when
     * converting a map x-coordinate to a screen pixel x-coordinate.
     *
     * @param x screen-space (pixel) x coordinate, e.g. from a {@link MouseEvent}
     *
     * @return the corresponding map-space x coordinate
     */
    private double scr2mapX(int x) {
        return Math.round((x - (double) getWidth() / 2 - conf.getOffset().x) / conf.getScale());
    }

    /**
     * Computes the map-coordinate from the screen coordinate system. Note the y-axis is flipped relative to screen
     * space (map "up"/positive-y is screen "up", i.e. smaller pixel y).
     *
     * @param y screen-space (pixel) y coordinate, e.g. from a {@link MouseEvent}
     *
     * @return the corresponding map-space y coordinate
     */
    private double scr2mapY(int y) {
        return Math.round(((double) getHeight() / 2 - (y - conf.getOffset().y)) / conf.getScale());
    }

    /*
     * Called from action listeners, or stand alone from a button on a non-map panel.
     */
    /** Opens the {@link PlanetSearchDialog} used to jump the map to a planet by name. */
    public void createPlanetSearchDialog() {
        PlanetSearchDialog searchDialog = new PlanetSearchDialog(this, client);
        searchDialog.setVisible(true);
    }

    /**
     * Utility method that checks the visibility of a given planet.
     * <p>
     * A {@code null} planet is never visible. Otherwise, a planet is visible if the "All" filter is on, or if any
     * one of the enabled filter toggles ({@code FACTORIES}, {@code FACILITIES}, {@code DISPUTED}, {@code CONTESTED},
     * {@code FACTION}) matches the planet's current state. The checks are evaluated as an OR chain and return as
     * soon as one matches; a planet not matching any enabled filter is considered not visible.
     *
     * @param planet the planet to test, may be {@code null}
     *
     * @return {@code true} if the planet should currently be drawn/selectable on the map
     */
    private boolean planetIsVisible(Planet planet) {

        if ((null == planet) || planet.isConnector()) {
            return false;
        }

        // first, make sure its not "All"
        if (filterSettings[FILTER_ALL]) {
            return true;
        }

        /*
         * Not showing all, so do check all relevant server options and determine whether this particular world should be visible @ this time.
         */
        if (filterSettings[FILTER_FACTORIES] && planet.getFactoryCount() > 0) {
            return true;
        }

        if (filterSettings[FILTER_FACILITIES] && planet.getBaysProvided() > 0) {
            return true;
        }

        if (filterSettings[FILTER_DISPUTED]) {

            Integer houseID = planet.getInfluence().getOwner();

            // no owner means disputed
            if (houseID == null) {
                return true;
            }

            // there's a high ID, but it doesn't own enough of the world to be undisputed
            if (planet.getInfluence().getInfluence(houseID) < client.getMinPlanetOwnerShip(planet)) {
                return true;
            }
        }

        if (filterSettings[FILTER_CONTESTED] && planet.getInfluence().getHouses().size() > 1) {
            return true;
        }

        return filterSettings[FILTER_FACTION] &&
                     planet.getInfluence().getInfluence(client.getPlayer().getMyHouse().getId()) > 0;

        // no qualifiers. we shouldn't see the world.
    }

    /**
     * Records which mouse button is currently down, and where, for {@link #mouseDragged} and
     * {@link #mouseReleased}.
     *
     * @see MouseListener#mousePressed(MouseEvent)
     */
    @Override
    public void mousePressed(MouseEvent mouseEvent) {
        mouseMod = mouseEvent.getButton();
        pressPosition = mouseEvent.getPoint();
        isDragging = false;
    }

    /** Ends a drag, or selects the planet near the mouse if there was none. */
    @Override
    public void mouseReleased(MouseEvent mouseEvent) {
        if (!isDragging && (mouseMod == MouseEvent.BUTTON1)) {
            Planet planet = findPlanetAt(mouseEvent, CLICK_DISTANCE);
            if (planet != null) {
                selectedPlanet = planet;
                activate(planet);
            }
        }
        mouseMod = 0;
        pressPosition = null;
        isDragging = false;
        setCursor(Cursor.getDefaultCursor());
    }

    /** Tracks the mouse entering the component so drag deltas have a valid starting point. */
    @Override
    public void mouseEntered(MouseEvent mouseEvent) {
        // mp.requestFocus();
        lastMousePos = new Point(mouseEvent.getX(), mouseEvent.getY());
    }

    /** Clears the tracked mouse position when the cursor leaves the component. */
    @Override
    public void mouseExited(MouseEvent mouseEvent) {
        lastMousePos = null;
    }

    /**
     * What the painter was made from. If one of these values changes, the worlds and territories are prepared again.
     *
     * @param data    the data of the campaign
     * @param version the number of the last change, see {@link #dataVersion}
     * @param houseId the number of the faction of the player, which a filter uses
     * @param filters the filters
     * @param isDark  whether the player wants the colors of the factions as they are
     */
    private record SceneKey(CampaignData data, int version, int houseId, List<Boolean> filters, boolean isDark) {}

    /**
     * What the picture of the map shows. It is drawn again if one of these values changes.
     *
     * @param painter    the worlds and territories
     * @param width      the width of the map
     * @param height     the height of the map
     * @param scale      the pixels for each light year
     * @param layers     the layers that are shown
     * @param ground     the color behind the map, which depends on the theme
     * @param pixelScale the pixels of the screen for each pixel of the window
     */
    private record PictureKey(StarMapPainter painter, int width, int height, double scale, Set<MapLayer> layers,
          Color ground, double pixelScale) {}

    /**
     * Draws the map. The territories, worlds and names are a picture that is only drawn again if it changes; the
     * selection, the ranges of attacks and the blinking of changed worlds are drawn on it each time.
     *
     * @param graphics the graphics context to paint into
     */
    @Override
    public void paint(Graphics graphics) {
        if ((getWidth() <= 0) || (getHeight() <= 0)) {
            return;
        }
        Graphics2D target = (Graphics2D) graphics.create();
        try {
            updatePainter();
            MapView view = createView();
            Set<MapLayer> layers = MapLayer.getShown(conf.getDisplay());
            drawPicture(target, view, layers);
            boolean isBlinking = blinkPhase && layers.contains(MapLayer.CHANGES);
            MapWorld selected = findSelectedWorld();
            painter.paintMarks(target, view, selected,
                  layers.contains(MapLayer.RANGES) ? findRanges() : List.of(),
                  isBlinking ? changesSinceLastRefresh.keySet() : Set.of());
        } catch (ConcurrentModificationException ex) {
            // new data arrives at this moment
            LOGGER.debug(ex, "The map is drawn again after the data has arrived");
            sceneKey = null;
            repaint();
        } catch (RuntimeException ex) {
            LOGGER.error(ex, "Paint error: {}", ex.getLocalizedMessage());
        } finally {
            target.dispose();
        }
    }

    private MapView createView() {
        return new MapView(getWidth(), getHeight(), conf.getScale(), conf.getOffset().x, conf.getOffset().y);
    }

    private void drawPicture(Graphics2D target, MapView view, Set<MapLayer> layers) {
        double pixelScale = target.getTransform().getScaleX();
        PictureKey key = new PictureKey(painter, view.width(), view.height(), view.scale(), layers,
              StarMapPainter.getGround(StringUtils.html2Color(conf.getBackgroundColor())), pixelScale);
        boolean isMovedFar = (Math.abs(view.offsetX() - pictureOffset.x) > PICTURE_MARGIN)
                                   || (Math.abs(view.offsetY() - pictureOffset.y) > PICTURE_MARGIN);
        int pictureWidth = view.width() + (2 * PICTURE_MARGIN);
        int pictureHeight = view.height() + (2 * PICTURE_MARGIN);
        if (isMovedFar || !key.equals(pictureKey)) {
            int width = (int) Math.ceil(pictureWidth * pixelScale);
            int height = (int) Math.ceil(pictureHeight * pixelScale);
            if ((picture == null) || (picture.getWidth() != width) || (picture.getHeight() != height)) {
                picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            }
            Graphics2D content = picture.createGraphics();
            content.scale(pixelScale, pixelScale);
            painter.paintMap(content, new MapView(pictureWidth, pictureHeight, view.scale(), view.offsetX(),
                  view.offsetY()), layers, key.ground(), background, lines);
            content.dispose();
            pictureKey = key;
            pictureOffset = new Point(view.offsetX(), view.offsetY());
        }
        target.drawImage(picture, view.offsetX() - pictureOffset.x - PICTURE_MARGIN,
              view.offsetY() - pictureOffset.y - PICTURE_MARGIN, pictureWidth, pictureHeight, null);
    }

    /** Prepares the worlds and territories if something has changed, see {@link SceneKey}. */
    private void updatePainter() {
        CampaignData data = mapPanel.getData();
        House playerHouse = (client.getPlayer() == null) ? null : client.getPlayer().getMyHouse();
        List<Boolean> filters = new ArrayList<>();
        for (boolean setting : filterSettings) {
            filters.add(setting);
        }
        SceneKey key = new SceneKey(data, dataVersion.get(), (playerHouse == null) ? -1 : playerHouse.getId(), filters,
              MathUtility.parseBoolean(client.getConfigParam("DARKER_MAP"), false));
        if (key.equals(sceneKey)) {
            return;
        }
        Map<Integer, Color> colors = new HashMap<>();
        Map<Integer, String> names = new HashMap<>();
        for (House house : data.getAllHouses()) {
            names.put(house.getId(), house.getName());
            colors.put(house.getId(), getMapColor(house.getHouseColor(), key.isDark()));
        }
        Color disputedColor = getMapColor(client.getServerConfigs("DisputedPlanetColor"), key.isDark());
        List<MapWorld> worlds = new ArrayList<>();
        List<TerritoryMap.World> influence = new ArrayList<>();
        for (Planet planet : data.getAllPlanets()) {
            if (!planet.isConnector()) {
                influence.add(new TerritoryMap.World(planet.getPosition().x, planet.getPosition().y,
                      getShares(planet)));
                if (planetIsVisible(planet)) {
                    worlds.add(createWorld(planet, colors, disputedColor));
                }
            }
        }
        int majority = MathUtility.parseInt(client.getServerConfigs(MAJORITY_SETTING), -1);
        painter = new StarMapPainter(worlds,
              TerritoryMap.create(influence, (majority < 0) ? TerritoryMap.DEFAULT_MAJORITY : majority), colors,
              names);
        sceneKey = key;
    }

    private static Color getMapColor(String color, boolean isDark) {
        Color result = StringUtils.html2Color(color);
        return isDark ? result : StarMapPainter.makeVivid(result);
    }

    /** @return the part of a world that each faction controls, by the number of the faction */
    private static Map<Integer, Double> getShares(Planet planet) {
        Map<Integer, Double> result = new HashMap<>();
        double total = Math.max(1, planet.getConquestPoints());
        for (House house : planet.getInfluence().getHouses()) {
            if ((house != null) && (house.getId() >= 0)) {
                int influence = planet.getInfluence().getInfluence(house.getId());
                if (influence > 0) {
                    result.put(house.getId(), Math.min(1, influence / total));
                }
            }
        }
        return result;
    }

    private MapWorld createWorld(Planet planet, Map<Integer, Color> colors, Color disputedColor) {
        List<MapWorld.Share> shares = new ArrayList<>();
        getShares(planet).forEach((id, share) -> shares.add(
              new MapWorld.Share(client.getData().getHouse(id).getName(), colors.getOrDefault(id, disputedColor),
                    share)));
        shares.sort(Comparator.comparingDouble(MapWorld.Share::portion).reversed()
                          .thenComparing(MapWorld.Share::faction));
        House owner = findOwner(planet);
        return new MapWorld(planet.getId(), planet.getName(), planet.getPosition().x, planet.getPosition().y,
              (owner == null) ? disputedColor : colors.getOrDefault(owner.getId(), disputedColor), List.copyOf(shares),
              planet.getFactoryCount(), planet.getBaysProvided(), planet.isHomeWorld());
    }

    /**
     * @param planet a planet
     *
     * @return the faction that has enough influence to own it; {@code null} if it is disputed
     */
    public @Nullable House findOwner(Planet planet) {
        Integer houseId = planet.getInfluence().getOwner();
        if ((houseId == null) || (houseId < 0)
                  || (planet.getInfluence().getInfluence(houseId) < client.getMinPlanetOwnerShip(planet))) {
            return null;
        }
        return client.getData().getHouse(houseId);
    }

    /**
     * @param planet a planet
     *
     * @return the planet as the map shows it, with the colors of the factions; {@code null} if the filters hide it
     */
    public @Nullable MapWorld findWorld(Planet planet) {
        updatePainter();
        for (MapWorld world : painter.getWorlds()) {
            if (world.id() == planet.getId()) {
                return world;
            }
        }
        return null;
    }

    private @Nullable MapWorld findSelectedWorld() {
        Planet planet = (mapPanel.getPPanel() == null) ? null : mapPanel.getPPanel().getPlanet();
        return (planet == null) ? null : findWorld(planet);
    }

    /** Finds the ranges of the attacks that the armies of the player can make, each only once. */
    private Collection<StarMapPainter.Range> findRanges() {
        Map<Double, StarMapPainter.Range> ranges = new TreeMap<>();
        if (client.getPlayer() != null) {
            Set<String> operations = new TreeSet<>();
            for (CArmy army : client.getPlayer().getArmies()) {
                operations.addAll(army.getLegalOperations());
            }
            for (String operation : operations) {
                String[] values = client.getAllOps().get(operation);
                double range = (values == null) ? 0 : MathUtility.parseDouble(values[0], 0.0);
                if ((range > 0) && (range < LONGEST_RANGE)) {
                    ranges.putIfAbsent(range, new StarMapPainter.Range(range,
                          StarMapPainter.makeVivid(StringUtils.html2Color(values[1]))));
                }
            }
        }
        return ranges.values();
    }

    /**
     * Adjust the color according to the current colorAdjustment...
     *
     * @param color the house/faction color to brighten
     *
     * @return a new {@link Color} with each channel passed through {@link #adj}
     *
     * @deprecated use {@link StarMapPainter#makeVivid(Color)}
     */
    @Deprecated(since = "0.8.0", forRemoval = true)
    public Color adjustColor(Color color) {
        return new Color(adj(color.getRed()), adj(color.getGreen()), adj(color.getBlue()));
    }

    /**
     * What we NOT want, is to wash out the color tone by adding simple gray to the color. I preferre the code from
     * Color.brighter() which simple looks good. (But it had to be adjusted a bit) Imi
     * <p>
     * {@code conf.getColorAdjustment()} of 0 leaves the channel unchanged; 1 forces full brightness (255);
     * otherwise the channel is floored at {@code 1/adjustment} and then scaled up by {@code 1/(1-adjustment)},
     * clamped to 255 — brightening dim colors more than already-bright ones.
     *
     * @param r a single color channel value (0-255)
     *
     * @return the brightness-adjusted channel value (0-255)
     */
    private int adj(int r) {
        if (conf.getColorAdjustment() == 0) {
            return r;
        }
        if (conf.getColorAdjustment() == 1) {
            return 255;
        }

        int i = (int) (1.0 / conf.getColorAdjustment());

        if (r > 0 && r < i) {
            r = i;
        }

        return Math.min((int) (r / (1 - conf.getColorAdjustment())), 255);
    }

    /**
     * Moves the map with the mouse while the left or right button is pressed.
     *
     * @see MouseMotionListener#mouseDragged(MouseEvent)
     */
    @Override
    public void mouseDragged(MouseEvent mouseEvent) {
        if ((pressPosition == null) || (mouseMod == MouseEvent.BUTTON2)) {
            return;
        }
        if (!isDragging && (pressPosition.distance(mouseEvent.getPoint()) < DRAG_DISTANCE)) {
            return;
        }
        if (!isDragging) {
            isDragging = true;
            lastMousePos = pressPosition;
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        }
        conf.getOffset().translate(mouseEvent.getX() - lastMousePos.x, mouseEvent.getY() - lastMousePos.y);
        lastMousePos = mouseEvent.getPoint();
        mapPanel.repaint();
    }

    /**
     * Shows the influence on the planet near the mouse as a tooltip, if the player wants tooltips.
     *
     * @see MouseMotionListener#mouseMoved(MouseEvent)
     */
    @Override
    public void mouseMoved(MouseEvent mouseEvent) {
        lastMousePos = mouseEvent.getPoint();
        Planet planet = conf.getDisplay()[MapLayer.TOOLTIPS.ordinal()] ?
                              findPlanetAt(mouseEvent, TOOLTIP_DISTANCE) :
                              null;
        setToolTipText((planet == null) ? null : createToolTip(planet));
    }

    private String createToolTip(Planet planet) {
        StringBuilder rows = new StringBuilder();
        for (House house : planet.getInfluence().getHouses()) {
            String color = (house == null) ? client.getServerConfigs("DisputedPlanetColor") : house.getHouseColor();
            String name = (house == null) ? MESSAGES.getString("nobody") : house.getName();
            int influence = planet.getInfluence().getInfluence((house == null) ? -1 : house.getId());
            rows.append(MessageFormat.format(MESSAGES.getString("toolTip.faction"),
                  ClientTheme.readableHtml(color, "ToolTip.background"), name,
                  (100 * influence) / Math.max(1, planet.getConquestPoints())));
        }
        return MessageFormat.format(MESSAGES.getString("toolTip"), planet.getName(), rows);
    }

    /**
     * Handle the key pressed event from the text field.
     * <p>
     * Nudges the pan offset by one scale-unit per arrow key press. NOTE (apparent quirk): the axes look crossed —
     * left/right arrow (key codes 37/39) adjust {@code conf.getOffset().y} while up/down arrow (38/40) adjust
     * {@code conf.getOffset().x} — rather than left/right moving x and up/down moving y as would normally be
     * expected. Any other key code is ignored (no repaint).
     *
     * @param keyEvent the key event; only {@code VK_LEFT}/{@code VK_UP}/{@code VK_RIGHT}/{@code VK_DOWN}
     *                 (codes 37-40) have any effect
     */
    public void keyPressed(KeyEvent keyEvent) {
        int keyCode = keyEvent.getKeyCode();

        if (keyCode == 37)// left arrow
        {
            conf.getOffset().y -= (int) conf.getScale();
        } else if (keyCode == 38) // uparrow
        {
            conf.getOffset().x -= (int) conf.getScale();
        } else if (keyCode == 39)// right arrow
        {
            conf.getOffset().y += (int) conf.getScale();
        } else if (keyCode == 40)// down arrow
        {
            conf.getOffset().x += (int) conf.getScale();
        } else {
            return;
        }
        mapPanel.repaint();
    }

    /**
     * Zooms the map in or out. The place under the mouse stays where it is.
     *
     * @see MouseWheelListener#mouseWheelMoved(MouseWheelEvent)
     */
    @Override
    public void mouseWheelMoved(MouseWheelEvent mouseWheelEvent) {
        zoom(Math.pow(ZOOM_STEP, -mouseWheelEvent.getPreciseWheelRotation()), mouseWheelEvent.getPoint());
    }

    /** Zooms in; the middle of the map stays where it is. */
    public void zoomIn() {
        zoom(ZOOM_STEP * ZOOM_STEP, new Point(getWidth() / 2, getHeight() / 2));
    }

    /** Zooms out; the middle of the map stays where it is. */
    public void zoomOut() {
        zoom(1 / (ZOOM_STEP * ZOOM_STEP), new Point(getWidth() / 2, getHeight() / 2));
    }

    private void zoom(double factor, Point anchor) {
        Point2D position = createView().toMap(anchor.x, anchor.y);
        conf.setScale(limitScale(conf.getScale() * factor));
        conf.getOffset().setLocation(anchor.x - (getWidth() / 2.0) - (position.getX() * conf.getScale()),
              (anchor.y - (getHeight() / 2.0)) + (position.getY() * conf.getScale()));
        mapPanel.repaint();
    }

    private double limitScale(double scale) {
        return Math.clamp(scale, SCALE_DIVIDEND / conf.getReverseScaleMax(),
              SCALE_DIVIDEND / conf.getReverseScaleMin());
    }

    /** Shows all worlds that the filters do not hide. */
    public void showAllWorlds() {
        updatePainter();
        Rectangle2D bounds = null;
        for (MapWorld world : painter.getWorlds()) {
            Rectangle2D position = new Rectangle2D.Double(world.x(), world.y(), 1, 1);
            bounds = (bounds == null) ? position : bounds.createUnion(position);
        }
        if (bounds != null) {
            double border = 2 * TerritoryMap.HEX_SIZE;
            conf.setScale(limitScale(Math.min(getWidth() / (bounds.getWidth() + border),
                  getHeight() / (bounds.getHeight() + border))));
            conf.getOffset().setLocation(-bounds.getCenterX() * conf.getScale(),
                  bounds.getCenterY() * conf.getScale());
            mapPanel.repaint();
        }
    }

    /**
     * Sets the zoom scale and, if a planet is selected, re-centers the pan offset on it at the new scale.
     *
     * @param scale The scale to set.
     */
    public void setScale(double scale) {
        conf.setScale(scale);
        if (selectedPlanet != null) {
            conf.getOffset().setLocation(-selectedPlanet.getPosition().x * conf.getScale(),
                  selectedPlanet.getPosition().y * conf.getScale());
        }
    }

    /**
     * @param off The conf.offset.x to set.
     */
    public void setXOff(int off) {
        conf.getOffset().x = off;
    }

    /**
     * @param off The conf.offset.y to set.
     */
    public void setYOff(int off) {
        conf.getOffset().y = off;
    }

    /**
     * Method to set the selected world. - Called by the HyperLinkListener
     *
     * @param planet the planet to mark as selected, without triggering any of the side effects of
     *               {@link #activate(Planet)} (no repaint, no panel update, no config save)
     */
    public void setSelectedPlanet(Planet planet) {
        selectedPlanet = planet;
    }

    /**
     * The event listener for all the display options...
     * <p>
     * Shared handler registered on every {@link #display} and {@link #filter} checkbox menu item. On any toggle, it
     * repaints the map, copies every display checkbox's selected state back into {@code conf.getDisplay()}, and
     * copies every filter checkbox's selected state back into {@link #filterSettings} while rebuilding a
     * {@code "$"}-delimited string of those settings, which is saved as {@link #FILTER_SETTING}.
     *
     * @see ActionListener#actionPerformed(ActionEvent)
     */
    @Override
    public void actionPerformed(ActionEvent actionEvent) {

        mapPanel.repaint();

        // save display settings
        for (int i = 0; i < display.length; ++i) {
            conf.getDisplay()[i] = display[i].isSelected();
        }

        // save filter settings
        StringBuilder filterString = new StringBuilder();
        for (int i = 0; i < filterSettings.length; i++) {

            if (i == FILTER_SEP) {
                filterString.append("false$");
                continue;
            }

            filterSettings[i] = filter[i].isSelected();
            filterString.append(filterSettings[i]).append("$");
        }

        client.getConfig().setParam(FILTER_SETTING, filterString.toString());
        client.getConfig().saveConfig();
        mapPanel.updateControls();
    }

    /**
     * Solves events of data fetches by adding the changes to the current change set.
     * <p>
     * For each planet id in {@code changes}, merges the newly-fetched {@link Influences} into any already-pending
     * entry in {@link #changesSinceLastRefresh} (summing them via {@link Influences#add}) and repaints the map so
     * newly-changed planets can start blinking.
     *
     * @param changes map of planet id to the influence delta fetched from the server
     */
    public void dataFetched(Map<Integer, Influences> changes) {
        dataVersion.incrementAndGet();
        // the client hands over the same changes that are already here
        for (int id : (changes == changesSinceLastRefresh) ? Set.<Integer>of() : changes.keySet()) {
            try {
                Influences addInfluences = changes.get(id);
                Influences oldInfluences = changesSinceLastRefresh.get(id);

                if (oldInfluences != null) {
                    addInfluences.add(oldInfluences);
                }

                changesSinceLastRefresh.put(id, addInfluences);

                if (mapPanel != null) {
                    mapPanel.repaint();
                }
            } catch (Exception ex) {
                LOGGER.error(ex, "Error with Planet: {}", client.getData().getPlanet(id).getName());
            }
        }
        // the lock of the client is held here, so do not wait for the window
        WindowThread.run(() -> {
            mapPanel.updateControls();
            mapPanel.repaint();
        });
    }

    /**
     * @return Returns the changesSinceLastRefresh.
     */
    public Map<Integer, Influences> getChangesSinceLastRefresh() {
        return changesSinceLastRefresh;
    }
}
