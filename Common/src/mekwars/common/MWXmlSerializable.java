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
 * MekWars - Copyright (C) 2013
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
 *
 */
package mekwars.common;

/**
 * Marker/contract interface for objects that can serialize their entire state to XML (via XStream, see
 * {@link MWXMLWriter}), as opposed to {@link MutableSerializable} which only persists the frequently-changing
 * subset of fields through the binary stream format.
 * <p>
 * Implemented by e.g. {@code mekwars.common.campaign.operations.Operation} to save/export operation definitions as
 * standalone XML files.
 *
 * @author Helge Richter
 */
public interface MWXmlSerializable {

    /**
     * Serializes this object to XML and writes it to a file named {@code fileName} inside directory
     * {@code folderName}, creating the directory if necessary.
     *
     * @param folderName the destination directory (created if it does not exist).
     * @param fileName   the name of the file to write within {@code folderName}.
     */
    void writeToXmlFile(String folderName, String fileName);

    /**
     * @return the XML representation of this object as a string, without writing anything to disk.
     */
    String getXmlString();
}
