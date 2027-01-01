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
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Image;
import java.io.File;
import java.util.ResourceBundle;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;

/**
 * The window with a picture and a progress bar that the updater and the client show while they start.
 */
public class SplashWindow {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.updaters.SplashWindow");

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
        progressBar.setMaximumSize(new Dimension(350, 10));
        progressBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        progressBar.setAlignmentY(Component.LEFT_ALIGNMENT);

        // load and scale the splash image
        ImageIcon splashImage;
        boolean useJPGImage = new File("data/images/mekwarssplash.jpg").exists();
        if (useJPGImage) {splashImage = new ImageIcon("data/images/mekwarssplash.jpg");} else {
            splashImage = new ImageIcon("data/images/mekwarssplash.gif");
        }
        Image tempImage = splashImage.getImage().getScaledInstance(350, 350, Image.SCALE_SMOOTH);
        splashImage.setImage(tempImage);

        // format the label
        JLabel imageLabel = new JLabel(MESSAGES.getString("updatingMekwarsClientPleaseWait"),
              splashImage,
              SwingConstants.CENTER);
        imageLabel.setVerticalTextPosition(SwingConstants.BOTTOM);
        imageLabel.setHorizontalTextPosition(SwingConstants.CENTER);
        imageLabel.setVerticalTextPosition(SwingConstants.BOTTOM);
        imageLabel.setIconTextGap(6);

        // create a version label
        versionLabel = new JLabel(MESSAGES.getString("initializing"), SwingConstants.CENTER);

        // place the labels in a panel
        JPanel windowPanel = new JPanel();

        // give the labels a fixed amount of buffer space
        imageLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        versionLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        // use a box layout to align panel components vertically
        windowPanel.setLayout(new BoxLayout(windowPanel, BoxLayout.Y_AXIS));

        // format the panel - Colours, JLabels and a divider
        windowPanel.add(imageLabel);
        windowPanel.add(new JSeparator());
        windowPanel.add(versionLabel);

        windowPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        windowPanel.setAlignmentY(Component.CENTER_ALIGNMENT);

        // give the panel an attractive border
        windowPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(imageLabel.getForeground(), 1),
              BorderFactory.createEmptyBorder(6, 6, 6, 6)));

        splashWindow.getContentPane().add(windowPanel);
        splashWindow.getContentPane().add(progressBar, BorderLayout.SOUTH);
        splashWindow.pack();
        splashWindow.setLocationRelativeTo(null);

        splashWindow.setVisible(true);
        animator = new AnimationThread(this);
        animator.start();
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
