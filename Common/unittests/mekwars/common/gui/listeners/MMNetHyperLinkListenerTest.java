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

package mekwars.common.gui.listeners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JEditorPane;
import javax.swing.event.HyperlinkEvent;

import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Checks that the client knows the links that the server and the panels write.
 */
class MMNetHyperLinkListenerTest {
    private final List<String> calledMethods = new ArrayList<>();
    private final List<String> sentChat = new ArrayList<>();

    /** Clicks a link. The client has no window, so links that open one stop with an exception after asking for it. */
    private void click(String link) {
        IClient client = (IClient) Proxy.newProxyInstance(IClient.class.getClassLoader(),
              new Class<?>[] { IClient.class },
              (proxy, method, arguments) -> {
                  calledMethods.add(method.getName());
                  if (method.getName().equals("sendChat")) {
                      sentChat.add((String) arguments[0]);
                  }
                  return null;
              });
        HyperlinkEvent event = new HyperlinkEvent(new JEditorPane(), HyperlinkEvent.EventType.ACTIVATED, null, link);
        try {
            new MMNetHyperLinkListener(client).hyperlinkUpdate(event);
        } catch (NullPointerException expected) {
            calledMethods.add("stopped");
        }
    }

    @ParameterizedTest
    @CsvSource({
          "MWREG, getMainFrame",
          "MWSOLDEFECT, getMainFrame",
          "MWUSERP, rewardPointsDialog",
          "MEKINFOAtlas AS7-D.mtf#1897#4#5#, getMainFrame",
          "JUMPTOPLANETTerra#, getMainFrame",
          "REMOVEQUEUEDWORKORDER|1|2, getRMT",
          "REMOVESALVAGEQUEUEDWORKORDER|1|2, getSMT"
    })
    void linkReachesItsAction(String link, String expectedMethod) {
        click(link);
        assertTrue(calledMethods.contains(expectedMethod), () -> link + " called " + calledMethods);
    }

    @Test
    void commandLinksSendTheWholeCommand() {
        click("MEKWARS/c enroll");
        click("MEKMAILSomeone*loadgame a.sav");
        assertEquals(List.of("/c enroll", "/mail Someone, loadgame a.sav"), sentChat);
    }
}
