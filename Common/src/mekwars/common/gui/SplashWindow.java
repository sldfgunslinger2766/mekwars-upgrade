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

package mekwars.common.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Image;
import java.io.File;
import java.text.MessageFormat;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.threads.AnimationThread;

/**
 * The MekWars client's startup splash/loading screen: an undecorated {@link JFrame} showing the client logo/splash
 * image, a status label, and a progress bar, displayed while the client fetches data, connects to the server, and
 * builds its main GUI. Progress is driven externally (via {@link #setStatus(int)}/{@link #getProgressBar()}) by the
 * client bootstrap code, while a background {@link AnimationThread} animates the window (e.g. pulsing/cycling
 * the display) for as long as {@link #shouldAnimate()} returns {@code true}.
 * <p>
 * Note: the {@code STATUS_*} constants are declared as non-static instance fields, so distinct status values are
 * only guaranteed to be internally consistent between {@link #getStatus()}/{@link #setStatus(int)} calls on the
 * same instance; they behave like an enum in practice since only one {@code SplashWindow} is normally created.
 */
public class SplashWindow {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.SplashWindow");

    private static final File IMAGE_FOLDER = new File("data/images");
    private static final int STANDARD_SIZE = 330;
    /** The largest picture of an operator, so that the window fits on small screens */
    private static final int MAX_WIDTH = 640;
    private static final int MAX_HEIGHT = 480;
    private static final int CONTENT_WIDTH = 410;
    private static final int PROGRESS_HEIGHT = 6;
    private static final int GAP = 10;

    /** Status code: client is starting up. */
    public final int STATUS_INITIALIZING = 0;
    /** Status code: client is retrieving campaign/game data from the server. */
    public final int STATUS_FETCHING_DATA = 1;
    /** Status code: client is building its main Swing GUI. */
    public final int STATUS_CONSTRUCTING_GUI = 2;
    /** Status code: client is connecting to the server. */
    public final int STATUS_CONNECTING = 3;
    /** Status code: client is waiting on user input (e.g. login credentials). */
    public final int STATUS_INPUT_WAIT = 4;
    /** Status code: an error occurred while fetching data. */
    public final int STATUS_DATA_ERROR = 5;
    /** Status code: the connection attempt to the server failed. */
    public final int STATUS_CONNECT_FAILED = 6;
    /** Status code: client is reading the unit files, which takes minutes the first time. */
    public final int STATUS_LOADING_UNITS = 7;
    /** Label showing the current status text (despite the name, it doubles as the status message label). */
    private final JLabel versionLabel;
    private final JLabel pictureLabel = new JLabel("", SwingConstants.CENTER);
    /** Progress bar shown at the bottom of the splash window. */
    private final JProgressBar progressBar;
    /** The undecorated top-level frame that hosts the splash content. */
    public JFrame splashWindow;
    /** Whether the background {@link AnimationThread} should keep animating; cleared by {@link #dispose()}. */
    private boolean continueAnimating;
    /** The current status code, one of the {@code STATUS_*} constants. */
    private int currentStatus;
    /** How many unit files were read so far, for {@link #STATUS_LOADING_UNITS}. */
    private volatile int loadedUnitFiles;

    /**
     * Shows the splash window in the middle of the screen, and starts a background {@link AnimationThread} that updates
     * the status text and the progress bar.
     */
    public SplashWindow() {
        continueAnimating = true;
        currentStatus = STATUS_INITIALIZING;
        progressBar = new JProgressBar(0, 9);
        // the second line keeps room for the statuses that have two lines, because the window is not packed again
        versionLabel = new JLabel(MESSAGES.getString("initializing"), SwingConstants.CENTER);

        splashWindow = new JFrame();
        splashWindow.setUndecorated(true);
        splashWindow.setTitle(MESSAGES.getString("window.title"));
        splashWindow.setContentPane(createContent(pictureLabel, versionLabel, progressBar));
        splashWindow.pack();
        splashWindow.setLocationRelativeTo(null);

        splashWindow.setVisible(true);
        AnimationThread animator = new AnimationThread(this);
        animator.start();
    }

    /**
     * @param picture  shows the picture
     * @param status   shows what the client does
     * @param progress shows that the client works
     *
     * @return the content of the window: the name and version of the program, the picture, and the progress below it
     */
    static JPanel createContent(JLabel picture, JLabel status, JProgressBar progress) {
        JPanel heading = new JPanel(new BorderLayout());
        heading.add(WindowParts.createHeading(MESSAGES.getString("heading")), BorderLayout.WEST);
        heading.add(WindowParts.createNote(MessageFormat.format(MESSAGES.getString("version"), IClient.CLIENT_VERSION)),
              BorderLayout.EAST);

        picture.setIcon(createPicture(findPicture(IMAGE_FOLDER)));
        picture.setBorder(WindowParts.createFrame(10));

        progress.setPreferredSize(new Dimension(CONTENT_WIDTH, PROGRESS_HEIGHT));
        JPanel footer = new JPanel(new BorderLayout(0, GAP));
        footer.add(progress, BorderLayout.NORTH);
        footer.add(status, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, GAP));
        content.setBorder(BorderFactory.createCompoundBorder(ClientTheme.createLineBorder(),
              BorderFactory.createEmptyBorder(14, 16, 12, 16)));
        content.add(heading, BorderLayout.NORTH);
        content.add(picture, BorderLayout.CENTER);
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

    /** Shows the picture that has just been saved for this server. */
    public void showNewPicture() {
        EventQueue.invokeLater(() -> {
            pictureLabel.setIcon(createPicture(findPicture(IMAGE_FOLDER)));
            splashWindow.pack();
            splashWindow.setLocationRelativeTo(null);
        });
    }

    /**
     * Stops the background animation thread (by clearing the flag checked by {@link #shouldAnimate()}), hides the
     * splash window, and releases its native resources.
     */
    public void dispose() {
        continueAnimating = false;
        splashWindow.setVisible(false);
        splashWindow.dispose();
    }

    /**
     * @return {@code true} if the {@link AnimationThread} started in the constructor should keep running.
     */
    public boolean shouldAnimate() {
        return continueAnimating;
    }

    /**
     * @return the status label. Despite the method name ("image label"), this returns the text status label
     *       ({@link #versionLabel}), not the image/logo label built locally in the constructor.
     */
    public javax.swing.JLabel getImageLabel() {
        return versionLabel;
    }

    /**
     * @return the progress bar shown in the splash window, so external bootstrap code can drive its value.
     */
    public javax.swing.JProgressBar getProgressBar() {
        return progressBar;
    }

    /**
     * @return the current status code, one of the {@code STATUS_*} constants.
     */
    public int getStatus() {
        return currentStatus;
    }

    /**
     * Sets the current status code (one of the {@code STATUS_*} constants). Note this only updates the stored
     * value - it does not update the displayed label text; callers are expected to also update the label (e.g. via
     * {@link #getImageLabel()}) separately.
     */
    public void setStatus(int i) {
        currentStatus = i;
    }

    /**
     * @return how many unit files were read so far, not counting those that MegaMek already knows
     */
    public int getLoadedUnitFiles() {
        return loadedUnitFiles;
    }

    /**
     * @param count how many unit files were read so far; shown while the status is {@link #STATUS_LOADING_UNITS}
     */
    public void setLoadedUnitFiles(int count) {
        loadedUnitFiles = count;
    }


}
