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

package mekwars.common.gui.panels;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JSlider;

import megamek.logging.MMLogger;
import mekwars.common.CampaignData;
import mekwars.common.Planet;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.CMainFrame;
import mekwars.common.gui.InnerStellarMap;
import mekwars.common.gui.starmap.LegendBox;
import mekwars.common.gui.starmap.MapBox;
import mekwars.common.gui.starmap.MapLayer;
import mekwars.common.gui.starmap.WorldSearchField;

/**
 * The "Map" tab of the MekWars client: the interactive stellar map ({@link InnerStellarMap}), and over it the box of the
 * selected planet ({@link PlanetPanel}), the search, the layers, the legend and the buttons to zoom.
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */

public class CMapPanel extends JPanel {
    private static final MMLogger LOGGER = MMLogger.create(CMapPanel.class);
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.starmap.StarMap");

    @Serial
    private static final long serialVersionUID = 5547551465585402891L;
    private static final String LAYERS_SETTING = "MAP_LAYERS_OPEN";
    private static final int EDGE = 12;
    private static final int GAP = 8;
    private static final int BUTTON_SIZE = 36;
    /** The space for the scale in the lower left corner of the map. */
    private static final int SCALE_HEIGHT = 50;
    /**
     * The main map
     */
    private final InnerStellarMap map;
    private final IClient client;
    /**
     * Statistics of the current selected planet.
     */
    private PlanetPanel planetPanel;
    private WorldSearchField search;
    private JPanel filterPanel;
    private JButton filterButton;
    private MapBox layersBox;
    private LegendBox legend;
    private JPanel zoomButtons;

    /**
     * Assembles the map with its controls, and — if the map tab is configured as initially visible — activates
     * (selects) the previously-remembered planet from client config.
     *
     * @param client    used to read map/planet configuration and data
     * @param mainFrame the top-level client window, passed through to the map for dialog parenting etc.
     * @param xsize     unused; the panel is sized by its container instead
     * @param ysize     unused; the panel is sized by its container instead
     */
    public CMapPanel(IClient client, CMainFrame mainFrame, int xsize, int ysize) {
        this.client = client;
        setLayout(null);
        map = new InnerStellarMap(this, this.client, mainFrame);
        createControls();

        //if the map is visible, select the correct planet last (since this involves several updates)
        if (client.getConfig().isParam("MAP_TAB_VISIBLE")) {
            try {
                map.activate(client.getData().getPlanet(map.getConf().getPlanetID()));
            } catch (Exception ex) {
                LOGGER.error(ex, "Unable to access planet. {}", ex.getLocalizedMessage());
            }
        }

    }

    /** Creates everything over the map, with the colors of the active theme. */
    private void createControls() {
        Planet planet = (planetPanel == null) ? null : planetPanel.getPlanet();
        removeAll();
        planetPanel = new PlanetPanel(this, client);
        search = new WorldSearchField(this::getWorldNames, this::selectWorld);
        filterButton = new JButton();
        filterButton.setFocusable(false);
        filterButton.addActionListener(event -> map.showFilterMenu(filterButton));
        filterPanel = new JPanel(new BorderLayout());
        filterPanel.add(filterButton);
        layersBox = createLayersBox();
        legend = new LegendBox();
        zoomButtons = new JPanel(new GridLayout(0, 1, 0, GAP / 2));
        zoomButtons.setOpaque(false);
        zoomButtons.add(createZoomButton("+", "zoomIn.toolTip", map::zoomIn));
        zoomButtons.add(createZoomButton("\u2013", "zoomOut.toolTip", map::zoomOut));
        zoomButtons.add(createZoomButton("\u25A3", "zoomFit.toolTip", map::showAllWorlds));
        for (Component part : List.of(search, filterPanel, planetPanel, layersBox, legend, zoomButtons, map)) {
            add(part);
        }
        if (planet != null) {
            planetPanel.update(planet);
        }
        updateControls();
    }

    private MapBox createLayersBox() {
        return new MapBox(MESSAGES.getString("layers"), client.getConfig().isParam(LAYERS_SETTING), isOpen -> {
            client.getConfig().setParam(LAYERS_SETTING, Boolean.toString(isOpen));
            client.getConfig().saveConfig();
        }) {
            {
                for (MapLayer layer : map.getAvailableLayers()) {
                    JCheckBox box = new JCheckBox(layer.toString());
                    box.setModel(map.getLayerModel(layer));
                    box.setFocusable(false);
                    addRow(box, 0);
                }
            }
        };
    }

    private static JButton createZoomButton(String text, String toolTip, Runnable action) {
        JButton button = new JButton(text);
        button.setToolTipText(MESSAGES.getString(toolTip));
        button.setFont(button.getFont().deriveFont(Font.BOLD, button.getFont().getSize2D() + 4));
        button.setPreferredSize(new Dimension(BUTTON_SIZE, BUTTON_SIZE));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setFocusable(false);
        button.addActionListener(event -> action.run());
        return button;
    }

    private List<String> getWorldNames() {
        return getData().getAllPlanets().stream().filter(planet -> !planet.isConnector()).map(Planet::getName).toList();
    }

    private void selectWorld(String name) {
        Planet planet = getData().getPlanetByName(name);
        if (planet != null) {
            map.setSelectedPlanet(planet);
            map.activate(planet, true);
            repaint();
        }
    }

    /** Shows the current filters, layers and data in the controls. */
    public void updateControls() {
        if (legend == null) {
            return;
        }
        filterButton.setText(MESSAGES.getString(map.isShowingAllWorlds() ? "show.all" : "show.some"));
        legend.setVisible(map.getLayerModel(MapLayer.LEGEND).isSelected());
        Planet selected = planetPanel.getPlanet();
        if (selected != null) {
            // new data can have a new object for the same planet
            Planet current = getData().getPlanet(selected.getId());
            if (current != null) {
                planetPanel.update(current);
            }
        }
        revalidate();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (legend != null) {
            createControls();
        }
    }

    /** The controls are over the map, so Swing has to draw them after it. */
    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    @Override
    public void doLayout() {
        int width = getWidth();
        int height = getHeight();
        map.setBounds(0, 0, width, height);
        place(planetPanel, EDGE, EDGE, height - (2 * EDGE));
        place(layersBox, width - EDGE - layersBox.getPreferredSize().width, EDGE, height - (2 * EDGE));

        int searchWidth = search.getPreferredSize().width;
        int filterWidth = filterPanel.getPreferredSize().width;
        int left = planetPanel.getX() + planetPanel.getWidth() + EDGE;
        int searchX = Math.max(left, (width - searchWidth - filterWidth) / 2);
        place(search, searchX, EDGE, height - (2 * EDGE));
        place(filterPanel, searchX + searchWidth, EDGE, height);

        int zoomHeight = zoomButtons.getPreferredSize().height;
        int zoomX = width - EDGE - zoomButtons.getPreferredSize().width;
        int zoomY = height - EDGE - zoomHeight;
        if (zoomY < (layersBox.getY() + layersBox.getHeight() + GAP)) {
            zoomX = layersBox.getX() - GAP - zoomButtons.getPreferredSize().width;
        }
        place(zoomButtons, zoomX, zoomY, zoomHeight);

        int legendHeight = legend.getPreferredSize().height;
        int legendY = height - SCALE_HEIGHT - legendHeight;
        boolean isBesidePlanet = legendY < (planetPanel.getY() + planetPanel.getHeight() + GAP);
        place(legend, isBesidePlanet ? left : EDGE, Math.max(EDGE, legendY), height - (2 * EDGE));
    }

    private static void place(Component part, int x, int y, int maxHeight) {
        Dimension size = part.getPreferredSize();
        part.setBounds(x, y, size.width, Math.min(size.height, maxHeight));
    }

    /**
     * @return Returns the data.
     */
    public CampaignData getData() {
        return client.getData();
    }

    /**
     * @return a slider without any effect
     *
     * @deprecated the map has buttons to zoom; use {@link InnerStellarMap#zoomIn()} and {@link InnerStellarMap#zoomOut()}
     */
    @Deprecated(since = "0.8.0", forRemoval = true)
    public JSlider getSlider() {
        return new JSlider();
    }

    /**
     * @return Returns the planetPanel.
     */
    public PlanetPanel getPPanel() {
        return planetPanel;
    }

    /**
     * @return the box of the selected planet
     *
     * @deprecated use {@link #getPPanel()}
     */
    @Deprecated(since = "0.8.0", forRemoval = true)
    public JPanel getMapControl() {
        return planetPanel;
    }

    /**
     * @return Returns the map.
     */
    public InnerStellarMap getMap() {
        return map;
    }
}
