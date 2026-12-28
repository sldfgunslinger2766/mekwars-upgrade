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

package mekwars.common;

import java.io.IOException;

import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;


/**
 * Implementing this interface allows the object to be serialized with only mutable fields. Mutable fields are those
 * which change often and thus required to be transferred between Server and client a lot.
 * <p>
 * Since it could be impossible to decide which data to be transferred (when encoding) or what object instance should be
 * created (decoding), a data provider is given as argument to retrieve necessary cross references.
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */
public interface MutableSerializable {
    /**
     * Encode all mutable fields into the stream. Use as few bits as possible.
     *
     * @param out          the binary writer to append the encoded fields to.
     * @param dataProvider the owning campaign data set, used to resolve/write cross-references (e.g. ids of other
     *                     campaign objects) that this object's mutable fields point to.
     * @throws IOException if the underlying stream fails while writing.
     */
    void encodeMutableFields(BinWriter out, CampaignData dataProvider) throws IOException;

    /**
     * Decode all mutable fields from the stream, in the same order they were written by
     * {@link #encodeMutableFields}.
     *
     * @param in           the binary reader to read the encoded fields from.
     * @param dataProvider the owning campaign data set, used to resolve cross-references (e.g. look up other
     *                     campaign objects by id) encoded alongside the mutable fields.
     * @throws IOException if the underlying stream fails while reading, or the data is malformed.
     */
    void decodeMutableFields(BinReader in, CampaignData dataProvider) throws IOException;
}
