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

package mekwars.common.gui;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.awt.Image;
import java.awt.Toolkit;
import java.awt.image.ImageObserver;
import java.io.StringReader;
import javax.swing.text.Element;
import javax.swing.text.View;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLDocument;

import org.junit.jupiter.api.Test;
import org.mockito.AdditionalAnswers;
import org.mockito.MockedStatic;

/** Tests pictures of a page that cannot be loaded. */
class MyImageViewTest {

    /** The thread that loads the picture can report the failure while the page asks for its size. */
    @Test
    void pictureCanFailAtAnyTime() throws Exception {
        Element element = createPicture();
        Image image = mock(Image.class);
        when(image.getWidth(any())).thenAnswer(call -> {
            call.<ImageObserver>getArgument(0).imageUpdate(image, ImageObserver.ERROR, 0, 0, -1, -1);
            return -1;
        });
        Toolkit realToolkit = Toolkit.getDefaultToolkit();
        Toolkit toolkit = mock(Toolkit.class, AdditionalAnswers.delegatesTo(realToolkit));
        doReturn(image).when(toolkit).createImage(anyString());
        doReturn(ImageObserver.ERROR).when(toolkit).checkImage(any(), anyInt(), anyInt(), any());

        MyImageView view;
        try (MockedStatic<Toolkit> toolkits = mockStatic(Toolkit.class, CALLS_REAL_METHODS)) {
            toolkits.when(Toolkit::getDefaultToolkit).thenReturn(toolkit);
            view = new MyImageView(element);
        }

        assertTrue(view.getPreferredSpan(View.X_AXIS) > 0, "it has the size of the replacement");
    }

    private static Element createPicture() throws Exception {
        MyHTMLEditorKit kit = new MyHTMLEditorKit();
        HTMLDocument document = (HTMLDocument) kit.createDefaultDocument();
        kit.read(new StringReader("<body><img src=\"data/images/missing.gif\"></body>"), document, 0);
        return document.getElement(document.getDefaultRootElement(), HTML.Attribute.SRC, "data/images/missing.gif");
    }
}
