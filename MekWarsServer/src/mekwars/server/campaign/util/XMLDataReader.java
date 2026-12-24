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
package mekwars.server.campaign.util;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Reads the campaign data files (factions, planets and terrain) with the XML parser included in Java.
 *
 * <p>The DTD files are never read. Nothing in them affects the data, and some of the ones that operators already have
 * are not valid.</p>
 */
final class XMLDataReader {

    private XMLDataReader() {}

    /**
     * Reads a file and passes its contents to a responder.
     *
     * @param file      the file to read
     * @param responder receives the elements and their text
     *
     * @throws IOException                  if the file cannot be read
     * @throws SAXException                 if the file is not well-formed XML
     * @throws ParserConfigurationException if Java has no usable XML parser
     */
    static void read(File file, XMLDataResponder responder)
          throws IOException, SAXException, ParserConfigurationException {
        SAXParserFactory.newInstance().newSAXParser().parse(file, new ResponderAdapter(responder));
    }

    /** Joins the pieces of text that the parser delivers and forwards everything to the responder. */
    private static final class ResponderAdapter extends DefaultHandler {
        private final XMLDataResponder responder;
        private final StringBuilder text = new StringBuilder();

        ResponderAdapter(XMLDataResponder responder) {
            this.responder = responder;
        }

        @Override
        public InputSource resolveEntity(String publicId, String systemId) {
            return new InputSource(new StringReader(""));
        }

        @Override
        public void startElement(String uri, String localName, String qualifiedName, Attributes attributes) {
            forwardText();
            responder.recordElementStart(qualifiedName);
        }

        @Override
        public void endElement(String uri, String localName, String qualifiedName) {
            forwardText();
            responder.recordElementEnd(qualifiedName);
        }

        @Override
        public void characters(char[] characters, int start, int length) {
            text.append(characters, start, length);
        }

        @Override
        public void error(SAXParseException exception) {
            // Only reports differences from the DTD, which is not read
        }

        private void forwardText() {
            if (!text.isEmpty()) {
                String charData = text.toString().trim();
                text.setLength(0);
                responder.recordCharData(charData);
            }
        }
    }
}
