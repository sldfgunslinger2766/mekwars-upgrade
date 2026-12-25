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

package mekwars.common.util;

import java.awt.Point;
import java.util.Map;
import java.util.Properties;

import com.thoughtworks.xstream.XStream;
import com.thoughtworks.xstream.converters.ConversionException;
import com.thoughtworks.xstream.converters.Converter;
import com.thoughtworks.xstream.converters.MarshallingContext;
import com.thoughtworks.xstream.converters.UnmarshallingContext;
import com.thoughtworks.xstream.converters.reflection.PureJavaReflectionProvider;
import com.thoughtworks.xstream.core.ReferenceByIdMarshallingStrategy;
import com.thoughtworks.xstream.io.HierarchicalStreamDriver;
import com.thoughtworks.xstream.io.HierarchicalStreamReader;
import com.thoughtworks.xstream.io.HierarchicalStreamWriter;

import mekwars.common.House;
import mekwars.common.Planet;


/**
 * MekWars-specific preconfigured {@link XStream} used for XML (de)serialization over the network and to/from disk.
 * Pre-registers short XML element aliases for frequently (de)serialized MekWars domain classes ({@link House} as
 * {@code <faction>}, {@link Planet} as {@code <planet>}) so the full class name is not repeated in every element,
 * and switches to reference-by-id marshalling so that objects shared by multiple references (e.g. the same
 * {@link Planet} referenced from several places) are written once and linked rather than duplicated.
 *
 * XStream only recreates classes it has been told to trust. Code that reads any other MekWars class must allow it
 * first with {@link XStream#allowTypes(Class[])}.
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */
public class MMNetXStream extends XStream {
    /**
     * Creates an instance using XStream's {@link PureJavaReflectionProvider} (avoids relying on
     * sun.misc.Unsafe/JVM-specific instantiation tricks) and the default hierarchical stream driver, then applies
     * the MekWars aliases and reference-by-id marshalling strategy described in the class Javadoc.
     */
    public MMNetXStream() {
        super(new PureJavaReflectionProvider());
        configure();
    }

    /**
     * Creates an instance using the given stream driver (e.g. for a specific XML or binary format) with the
     * default reflection provider, then applies the same MekWars aliases and reference-by-id marshalling strategy
     * as {@link #MMNetXStream()}.
     *
     * @param hierarchicalStreamDriver the stream driver XStream should use to read/write the underlying format
     */
    public MMNetXStream(HierarchicalStreamDriver hierarchicalStreamDriver) {
        super(hierarchicalStreamDriver);
        configure();
    }

    /** Applies the aliases, converters and marshalling strategy shared by all constructors. */
    private void configure() {
        // you may add shortcuts here, so XStream will not
        // write the whole class name each time ;-)
        alias("faction", House.class);
        alias("planet", Planet.class);
        // XStream's own handling of these JDK classes needs reflective access that Java 21 refuses.
        registerConverter(new PointConverter());
        registerConverter(new PropertiesConverter());
        // Enables reference marshalling.
        setMarshallingStrategy(new ReferenceByIdMarshallingStrategy());
    }

    /** Reads and writes a {@link Point} as {@code <x>} and {@code <y>} elements, XStream's original format. */
    private static final class PointConverter implements Converter {
        @Override
        public boolean canConvert(Class type) {
            return Point.class == type;
        }

        @Override
        public void marshal(Object source, HierarchicalStreamWriter writer, MarshallingContext context) {
            Point point = (Point) source;
            writeCoordinate(writer, "x", point.x);
            writeCoordinate(writer, "y", point.y);
        }

        private static void writeCoordinate(HierarchicalStreamWriter writer, String name, int value) {
            writer.startNode(name);
            writer.setValue(Integer.toString(value));
            writer.endNode();
        }

        @Override
        public Object unmarshal(HierarchicalStreamReader reader, UnmarshallingContext context) {
            Point point = new Point();

            while (reader.hasMoreChildren()) {
                reader.moveDown();
                String name = reader.getNodeName();
                try {
                    int value = Integer.parseInt(reader.getValue().trim());
                    if ("x".equals(name)) {
                        point.x = value;
                    } else if ("y".equals(name)) {
                        point.y = value;
                    }
                } catch (NumberFormatException ex) {
                    throw new ConversionException("Invalid point coordinate " + name, ex);
                }
                reader.moveUp();
            }

            return point;
        }
    }

    /**
     * Reads and writes {@link Properties} as {@code <property name="..." value="..."/>} elements, XStream's
     * original format. Fallback values set through {@link Properties#Properties(Properties)} are not written, but
     * are read from files that contain them.
     */
    private static final class PropertiesConverter implements Converter {
        @Override
        public boolean canConvert(Class type) {
            return Properties.class == type;
        }

        @Override
        public void marshal(Object source, HierarchicalStreamWriter writer, MarshallingContext context) {
            for (Map.Entry<Object, Object> entry : ((Properties) source).entrySet()) {
                writer.startNode("property");
                writer.addAttribute("name", entry.getKey().toString());
                writer.addAttribute("value", entry.getValue().toString());
                writer.endNode();
            }
        }

        @Override
        public Object unmarshal(HierarchicalStreamReader reader, UnmarshallingContext context) {
            Properties defaults = new Properties();
            Properties properties = new Properties(defaults);

            while (reader.hasMoreChildren()) {
                reader.moveDown();
                if ("defaults".equals(reader.getNodeName())) {
                    defaults.putAll((Properties) unmarshal(reader, context));
                } else {
                    properties.setProperty(reader.getAttribute("name"), reader.getAttribute("value"));
                }
                reader.moveUp();
            }

            return properties;
        }
    }
}
