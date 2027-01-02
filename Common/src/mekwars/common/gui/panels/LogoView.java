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

package mekwars.common.gui.panels;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.SwingWorker;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;

/**
 * Shows the logo of the player, which is a picture on the web. The logo keeps its shape. Players can give it a light
 * background, because dark logos are hard to see on a dark window.
 */
class LogoView extends JComponent {
    private static final MMLogger LOGGER = MMLogger.create(LogoView.class);

    @Serial
    private static final long serialVersionUID = 1L;
    /** The size in the bar at the top of the window */
    static final int SMALL = 108;
    /** The size above the list of players */
    static final int LARGE = 150;
    private static final int PADDING = 4;
    private static final int ARC = 10;
    private static final Color BACKGROUND = new Color(0xE8ECF0);
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private String address = "";
    private transient Image logo;
    private boolean isBackgroundVisible;

    LogoView() {
        setLogoSize(SMALL);
        setVisible(false);
    }

    /** @param isVisible {@code true} for a light background, {@code false} if the window shows through the logo */
    void setBackgroundVisible(boolean isVisible) {
        isBackgroundVisible = isVisible;
        repaint();
    }

    /** @param size the longest side of the logo with its background */
    void setLogoSize(int size) {
        setPreferredSize(new Dimension(size, size));
    }

    /**
     * Loads the logo in the background if it is a new one. Without a logo, this component is invisible.
     *
     * @param newAddress the web address of the logo; empty for none
     */
    void setAddress(String newAddress) {
        if (newAddress.equals(address)) {
            return;
        }
        address = newAddress;
        setLogo(null);
        if (!isWebAddress(newAddress)) {
            return;
        }
        new SwingWorker<Image, Void>() {
            @Override
            protected @Nullable Image doInBackground() throws Exception {
                return load(newAddress);
            }

            @Override
            protected void done() {
                try {
                    Image image = get();
                    // the player can have chosen another logo meanwhile
                    if (newAddress.equals(address)) {
                        setLogo(image);
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException exception) {
                    LOGGER.warn(exception.getCause(), "Could not load the logo {}", newAddress);
                }
            }
        }.execute();
    }

    static boolean isWebAddress(String address) {
        return address.startsWith("http://") || address.startsWith("https://");
    }

    private static @Nullable Image load(String address) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(address)).timeout(TIMEOUT).build();
        try (HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
              .connectTimeout(TIMEOUT).build();
              InputStream in = client.send(request, HttpResponse.BodyHandlers.ofInputStream()).body()) {
            return ImageIO.read(in);
        }
    }

    /** @param logo the picture, or {@code null} to hide this component */
    void setLogo(@Nullable Image logo) {
        this.logo = logo;
        setVisible(logo != null);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (logo == null) {
            return;
        }
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        double scale = Math.min((double) (getWidth() - (2 * PADDING)) / logo.getWidth(null),
              (double) (getHeight() - (2 * PADDING)) / logo.getHeight(null));
        int width = Math.max(1, (int) Math.round(logo.getWidth(null) * scale));
        int height = Math.max(1, (int) Math.round(logo.getHeight(null) * scale));
        int left = (getWidth() - width) / 2;
        int top = (getHeight() - height) / 2;
        if (isBackgroundVisible) {
            canvas.setColor(BACKGROUND);
            canvas.fillRoundRect(left - PADDING, top - PADDING, width + (2 * PADDING), height + (2 * PADDING), ARC,
                  ARC);
        }
        canvas.drawImage(logo, left, top, width, height, null);
        canvas.dispose();
    }
}
