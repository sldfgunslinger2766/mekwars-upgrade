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
package mekwars.server.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the window that shows how the server is created and starts. It needs a screen, but never becomes visible. */
class ServerProgressWindowTest {
    private final AtomicInteger cancellations = new AtomicInteger();

    @BeforeEach
    void needScreen() {
        assumeFalse(GraphicsEnvironment.isHeadless());
    }

    @Test
    void stepsAndResultAreShown() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage picture = new BufferedImage(900, 300, BufferedImage.TYPE_INT_RGB);
            ServerProgressWindow window = new ServerProgressWindow("My Server", picture, cancellations::incrementAndGet);
            window.showStep("First");
            window.getButton().doClick(0);
            assertEquals(1, cancellations.get());

            window.showStart("Report");
            window.showStep("Second");
            assertFalse(window.getButton().isVisible(), "The start cannot be cancelled");
            assertEquals(2, window.getSteps().getComponentCount());
            assertEquals("Second", ((JLabel) window.getSteps().getComponent(1)).getText());
            assertTrue(window.isWorking());

            window.showResult("Port 1", true);
            assertFalse(window.isWorking());
            assertTrue(window.getResult().contains("Port 1"));
            window.getButton().doClick(0);
            assertEquals(1, cancellations.get(), "The button closes the window now");
            window.dispose();
        });
    }
}
