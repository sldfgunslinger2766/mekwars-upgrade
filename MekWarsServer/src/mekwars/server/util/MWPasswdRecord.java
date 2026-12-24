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
 * Copyright (c) 2000 Lyrisoft Solutions, Inc.
 * Used by permission
 */

/*
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * Changes to IAuthenticator made by Helge Richter and MMNET
 * developers. 2002-2003.
 */

package mekwars.server.util;


/**
 * Represents a line in the passwd file.  All fields are public
 */
public class MWPasswdRecord {
    public String userId;
    public String passwd;
    public int access;
    public long time;
    private Long id;

    public MWPasswdRecord() {
        //for serialization
    }

    /**
     * Constructor for convenience
     */
    public MWPasswdRecord(String userId, int access, String cryptedPasswd, long time, String logo) {
        this.userId = userId;
        this.access = access;
        this.passwd = cryptedPasswd;
        this.time = time;
    }

    /**
     * @return Returns the id.
     */
    public Long getId() {
        return id;
    }

    /**
     * @param id The id to set.
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * @return Returns the passwd.
     */
    public String getPasswd() {
        return passwd;
    }

    /**
     * @param passwd The passwd to set.
     */
    public void setPasswd(String passwd) {
        this.passwd = passwd;
    }

    /**
     * @return Returns the userId.
     */
    public String getUserId() {
        return userId;
    }

    /**
     * @param userId The userId to set.
     */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /**
     * @return Returns the access.
     */
    public int getAccess() {
        return access;
    }

    /**
     * @param access The access to set.
     */
    public void setAccess(int access) {
        this.access = access;
    }

    /**
     * @return Returns the time.
     */
    public long getTime() {
        return time;
    }

    /**
     * @param time The time to set.
     */
    public void setTime(long time) {
        this.time = time;
    }

}
