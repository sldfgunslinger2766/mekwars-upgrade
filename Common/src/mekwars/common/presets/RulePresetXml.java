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

package mekwars.common.presets;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/** Turns presets into the text of an XML file and back. */
public final class RulePresetXml {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.presets.RulePresets");
    /** Change this only if older versions of the program would misunderstand a new file. */
    private static final String FORMAT_VERSION = "1";
    private static final String ROOT = "rulePreset";
    private static final String SETTING = "setting";
    private static final String NAME = "name";
    private static final String DESCRIPTION = "description";
    private static final Pattern FORBIDDEN = Pattern.compile("[^\\t\\n\\r\\x20-\\uD7FF\\uE000-\\uFFFD\\x{10000}-\\x{10FFFF}]");

    /**
     * What a file contains.
     *
     * @param preset  the preset with all settings that can be used
     * @param ignored the settings in the file that are unknown or have an impossible value
     */
    public record Content(RulePreset preset, List<String> ignored) {}

    private RulePresetXml() {}

    private static DocumentBuilder createBuilder() throws ParserConfigurationException {
        // the one of Java, whatever other libraries bring along
        DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
        // operators pass these files on, so they must not be able to read other files or addresses
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        // without this, Java prints errors to the console
        builder.setErrorHandler(new DefaultHandler());
        return builder;
    }

    /**
     * Writes a preset.
     *
     * @param preset the preset
     *
     * @return the text of the file
     *
     * @throws RulePresetException if the preset has characters that XML does not allow, or cannot be written
     */
    public static String write(RulePreset preset) throws RulePresetException {
        if (FORBIDDEN.matcher(preset.name() + preset.description()).find()) {
            throw new RulePresetException(MESSAGES.getString("forbiddenCharacters"));
        }
        try {
            Document document = createBuilder().newDocument();
            document.setXmlStandalone(true);
            Element root = document.createElement(ROOT);
            root.setAttribute("version", FORMAT_VERSION);
            root.setAttribute("group", preset.group().getKey());
            document.appendChild(root);
            append(root, NAME, preset.name());
            append(root, DESCRIPTION, preset.description());
            preset.values().forEach((setting, value) -> append(root, SETTING, value).setAttribute(NAME, setting));

            Transformer transformer = TransformerFactory.newDefaultInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            StringWriter text = new StringWriter();
            transformer.transform(new DOMSource(document), new StreamResult(text));
            return text.toString();
        } catch (ParserConfigurationException | TransformerException ex) {
            throw new RulePresetException(ex.getMessage(), ex);
        }
    }

    private static Element append(Element parent, String name, String text) {
        Element element = parent.getOwnerDocument().createElement(name);
        element.setTextContent(text);
        parent.appendChild(element);
        return element;
    }

    /**
     * Reads a preset. Settings that cannot be used are left out and reported, never guessed.
     *
     * @param file the content of the file
     *
     * @return the preset and what was left out
     *
     * @throws RulePresetException if the file is not a preset that this version can read
     */
    public static Content read(byte[] file) throws RulePresetException {
        Element root = parse(file);
        String version = root.getAttribute("version");
        if (!ROOT.equals(root.getTagName()) || version.isEmpty()) {
            throw new RulePresetException(MESSAGES.getString("damaged"));
        }
        if (!FORMAT_VERSION.equals(version)) {
            throw new RulePresetException(MessageFormat.format(MESSAGES.getString("otherVersion"), version));
        }
        String groupKey = root.getAttribute("group");
        RulePresetGroup group = RulePresetGroup.find(groupKey)
                                      .orElseThrow(() -> new RulePresetException(MessageFormat.format(
                                            MESSAGES.getString("unknownGroup"), groupKey)));

        Map<String, String> texts = new LinkedHashMap<>();
        Map<String, String> settings = new LinkedHashMap<>();
        for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) {
                boolean isSetting = SETTING.equals(element.getTagName());
                String key = isSetting ? element.getAttribute(NAME) : element.getTagName();
                String previous = (isSetting ? settings : texts).put(key, element.getTextContent().strip());
                if (previous != null) {
                    // two values for one setting: nobody knows which one is meant
                    throw new RulePresetException(MESSAGES.getString("damaged"));
                }
            }
        }
        String name = texts.getOrDefault(NAME, "");
        if (name.isEmpty() || name.chars().anyMatch(Character::isISOControl)) {
            throw new RulePresetException(MESSAGES.getString("noName"));
        }

        Map<String, String> values = new LinkedHashMap<>();
        List<String> ignored = new ArrayList<>();
        settings.forEach((setting, value) -> {
            if (group.isValid(setting, value)) {
                values.put(setting, value);
            } else {
                ignored.add(setting);
            }
        });
        return new Content(new RulePreset(name, texts.getOrDefault(DESCRIPTION, ""), group, values), ignored);
    }

    private static Element parse(byte[] file) throws RulePresetException {
        try {
            return createBuilder().parse(new ByteArrayInputStream(file)).getDocumentElement();
        } catch (IOException | SAXException | ParserConfigurationException ex) {
            throw new RulePresetException(MESSAGES.getString("damaged"), ex);
        }
    }
}
