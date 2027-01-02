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
 * Original File: GraphicGimicks.java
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

package mekwars.updaters;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.font.TextAttribute;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;

/**
 * The window with a picture and a progress bar that the updater and the client show while they start.
 */
public class SplashWindow {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.updaters.SplashWindow");

    private static final int STANDARD_SIZE = 330;
    /** The largest picture of an operator, so that the window fits on small screens */
    private static final int MAX_WIDTH = 640;
    private static final int MAX_HEIGHT = 480;
    private static final int CONTENT_WIDTH = 410;
    private static final int PROGRESS_HEIGHT = 6;
    private static final int GAP = 10;
    private static final float LETTER_SPACING = 0.16f;

    public final int STATUS_INITIALIZING = 0;
    public final int STATUS_FETCHING_DATA = 1;
    public final int STATUS_CONSTRUCTING_GUI = 2;
    public final int STATUS_CONNECTING = 3;
    public final int STATUS_INPUT_WAIT = 4;
    public final int STATUS_DATA_ERROR = 5;
    public final int STATUS_CONNECT_FAILED = 6;
    private final JLabel versionLabel;
    private final AnimationThread animator;
    private final JProgressBar progressBar;
    public JFrame splashWindow;
    private boolean continueAnimating;
    private int currentStatus;

    public SplashWindow() {

        continueAnimating = true;
        currentStatus = STATUS_INITIALIZING;

        splashWindow = new JFrame();
        splashWindow.setUndecorated(true);
        splashWindow.setTitle(MESSAGES.getString("mekwarsClientUpdate.title"));
        progressBar = new JProgressBar(0, 9);
        versionLabel = new JLabel(MESSAGES.getString("initializing"), SwingConstants.CENTER);
        splashWindow.setContentPane(createContent(versionLabel, progressBar));
        splashWindow.pack();
        splashWindow.setLocationRelativeTo(null);

        splashWindow.setVisible(true);
        animator = new AnimationThread(this);
        animator.start();
    }

    /** Arranges the content like the splash window of the client, which the updater cannot use. */
    static JPanel createContent(JLabel status, JProgressBar progress) {
        JLabel heading = new JLabel(MESSAGES.getString("heading"));
        heading.setFont(heading.getFont().deriveFont(Font.BOLD).deriveFont(Map.of(TextAttribute.TRACKING, LETTER_SPACING)));

        JLabel imageLabel = new JLabel(createPicture(findPicture(new File("data/images"))), SwingConstants.CENTER);
        Border line = BorderFactory.createLineBorder(UIManager.getColor("controlShadow"));
        imageLabel.setBorder(BorderFactory.createCompoundBorder(line, BorderFactory.createEmptyBorder(10, 10, 10, 10)));

        progress.setBorderPainted(false);
        progress.setPreferredSize(new Dimension(CONTENT_WIDTH, PROGRESS_HEIGHT));
        JPanel footer = new JPanel(new BorderLayout(0, GAP));
        footer.add(progress, BorderLayout.NORTH);
        footer.add(status, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, GAP));
        content.setBorder(BorderFactory.createCompoundBorder(line, BorderFactory.createEmptyBorder(14, 16, 12, 16)));
        content.add(heading, BorderLayout.NORTH);
        content.add(imageLabel, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        return content;
    }

    /**
     * @param isStandard {@code true} for the picture that comes with the client
     * @param width      the width of the picture
     * @param height     the height of the picture
     *
     * @return the size on the window, which adapts to the picture; large pictures become smaller and keep their shape
     */
    static Dimension getPictureSize(boolean isStandard, int width, int height) {
        int maxWidth = isStandard ? STANDARD_SIZE : MAX_WIDTH;
        int maxHeight = isStandard ? STANDARD_SIZE : MAX_HEIGHT;
        double scale = Math.min(1, Math.min((double) maxWidth / width, (double) maxHeight / height));
        return new Dimension(Math.max(1, (int) Math.round(width * scale)), Math.max(1, (int) Math.round(height * scale)));
    }

    private static ImageIcon createPicture(File file) {
        ImageIcon picture = new ImageIcon(file.getPath());
        if (picture.getIconWidth() <= 0) {
            return picture;
        }
        boolean isStandard = file.getName().contains("-standard") || file.getName().endsWith(".gif");
        Dimension size = getPictureSize(isStandard, picture.getIconWidth(), picture.getIconHeight());
        picture.setImage(picture.getImage().getScaledInstance(size.width, size.height, Image.SCALE_SMOOTH));
        return picture;
    }

    /**
     * @param folder the folder with the pictures
     *
     * @return the picture that the operator has chosen in the server wizard (PNG) or has sent (JPG), or else the
     *       standard picture
     */
    static File findPicture(File folder) {
        for (String name : List.of("mekwarssplash.png", "mekwarssplash.jpg", "mekwarssplash-standard.png")) {
            File picture = new File(folder, name);
            if (picture.isFile()) {
                return picture;
            }
        }
        // clients that were installed earlier only have the old picture
        return new File(folder, "mekwarssplash.gif");
    }

    public void dispose() {
        continueAnimating = false;
        splashWindow.setVisible(false);
        splashWindow.dispose();
    }

    public boolean shouldAnimate() {
        return continueAnimating;
    }

    public JProgressBar getProgressBar() {
        return progressBar;
    }

    public JLabel getImageLabel() {
        return versionLabel;
    }

    public int getStatus() {
        return currentStatus;
    }

    public void setStatus(int i) {
        currentStatus = i;
    }

    public AnimationThread getAnimator() {
        return animator;
    }

}
