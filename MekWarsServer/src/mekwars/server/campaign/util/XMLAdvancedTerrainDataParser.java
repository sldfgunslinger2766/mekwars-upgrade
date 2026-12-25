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

/**
 *
 */
package mekwars.server.campaign.util;

import java.io.File;
import java.util.EnumMap;
import java.util.Map;

import megamek.common.planetaryConditions.Atmosphere;
import megamek.common.planetaryConditions.AtmosphericTaint;
import megamek.common.planetaryConditions.EMI;
import megamek.common.planetaryConditions.Fog;
import megamek.common.planetaryConditions.Light;
import megamek.common.planetaryConditions.Wind;
import megamek.common.planetaryConditions.WindDirection;
import megamek.logging.MMLogger;
import mekwars.common.AdvancedTerrain;
import mekwars.common.ConditionFeature;
import mekwars.server.campaign.CampaignMain;

/**
 * @author mike
 *
 */
public class XMLAdvancedTerrainDataParser implements XMLDataResponder {
    private static final MMLogger LOGGER = MMLogger.create(XMLAdvancedTerrainDataParser.class);
    String Name = "";
    String lastElement = "";
    String name;
    String filename;
    int lowtemp = 25;
    int hitemp = 25;
    double gravity = 1.0;
    boolean vacuum = false;
    int nightchance = 0;
    int nightmod = 0;
    int blizzardChance = 0;
    int heavySnowfallChance = 0;
    int lightRainfallChance = 0;
    int heavyRainfallChance = 0;
    int moderateWindsChance = 0;
    int highWindsChance = 0;
    int downPourChance = 0;
    int duskChance = 0;
    int atmo = Atmosphere.STANDARD.ordinal();
    int emiChance = 0;
    boolean emi = false;
    private int windStrength;
    private int windDir;
    private int tornadoF4WindChance;
    private int tornadoF13WindChance;
    private boolean effectTerrain;
    private int stormWindsChance;
    private int strongWindsChance;
    private int temp;
    private int sleetChance;
    private boolean shiftingWindStrength;
    private boolean shiftingWindDirection;
    private int pitchBlackChance;
    private int moonlessNightChance;
    private int moderateSnowFallChance;
    private int moderateRainFallChance;
    private int maxWindStrength;
    private int lightWindChance;
    private int lightSnowfallChance;
    private int lightHailChance;
    private int lightFogChance;
    private int lightConditions;
    private int iceStormChance;
    private int heavyHailChance;
    private int heavyFogChance;
    private int fogChance;

    /** The chances for the newer conditions of MegaMek that the current entry has. */
    private final Map<ConditionFeature, Integer> features = new EnumMap<>(ConditionFeature.class);
    private AtmosphericTaint atmosphericTaint = AtmosphericTaint.BREATHABLE;

    private AdvancedTerrain planetTerrain;

    public XMLAdvancedTerrainDataParser(String filename) {
        this.filename = filename;
        if (!(new java.io.File(filename).exists())) {
            return;
        }
        try {
            XMLDataReader.read(new File(filename), this);
        } catch (Exception ex) {
            LOGGER.error("Error parsing " + filename);
            LOGGER.error(ex, "");
        }
    }

    public static String newLineToBR(String data) {
        java.util.StringTokenizer tokened = new java.util.StringTokenizer(data, "\n");
        String result = new String();
        while (tokened.hasMoreElements()) {
            result += tokened.nextElement();
            if (tokened.hasMoreElements()) {
                result += "<BR>";
            }
        }
        return result;
    }

    @SuppressWarnings("rawtypes")
    /**
     * Converts the light numbers used in the terrain files. MegaMek has since added glare and solar flares in the
     * middle of its own list, so its numbers no longer match.
     */
    private static Light lightFromNumber(int number) {
        return switch (number) {
            case 1 -> Light.DUSK;
            case 2 -> Light.FULL_MOON;
            case 3 -> Light.MOONLESS;
            case 4 -> Light.PITCH_BLACK;
            default -> Light.DAY;
        };
    }

    @Override
    public void recordElementStart(String name) {
        // MWLogger.mainLog(prefix+"Element: "+name);
        lastElement = name;
    }

    @Override
    public void recordElementEnd(String tagName) {
        LOGGER.info("Advanced Terrain READ");
        if (tagName.equals("ADVANCEDTERRAIN")) {
            planetTerrain = new AdvancedTerrain();
            planetTerrain.setAtmosphere(Atmosphere.getAtmosphere(atmo));
            planetTerrain.setDownPourChance(downPourChance);
            planetTerrain.setDuskChance(duskChance);
            planetTerrain.setEMI(emi ? EMI.EMI : EMI.EMI_NONE);
            planetTerrain.setEMIChance(emiChance);
            planetTerrain.setFog(Fog.getFog(fogChance));
            planetTerrain.setGravity(gravity);
            planetTerrain.setHeavyFogChance(heavyFogChance);
            planetTerrain.setHeavyHailChance(heavyHailChance);
            planetTerrain.setHeavyRainfallChance(heavyRainfallChance);
            planetTerrain.setHeavySnowfallChance(heavySnowfallChance);
            planetTerrain.setHighTemp(hitemp);
            planetTerrain.setIceStormChance(iceStormChance);
            planetTerrain.setLightConditions(lightFromNumber(lightConditions));
            planetTerrain.setLightFogChance(lightFogChance);
            planetTerrain.setLightHailChance(lightHailChance);
            planetTerrain.setLightRainfallChance(lightRainfallChance);
            planetTerrain.setLightSnowfallChance(lightSnowfallChance);
            planetTerrain.setLightWindChance(lightWindChance);
            planetTerrain.setLowTemp(lowtemp);
            planetTerrain.setMaxWindStrength(Wind.getWind(maxWindStrength));
            planetTerrain.setModerateRainFallChance(moderateRainFallChance);
            planetTerrain.setModerateSnowFallChance(moderateSnowFallChance);
            planetTerrain.setModerateWindsChance(moderateWindsChance);
            planetTerrain.setMoonLessNightChance(moonlessNightChance);
            planetTerrain.setNightChance(nightchance);
            planetTerrain.setNightTempMod(nightmod);
            planetTerrain.setPitchBlackNightChance(pitchBlackChance);
            planetTerrain.setShiftingWindDirection(shiftingWindDirection);
            planetTerrain.setShiftingWindStrength(shiftingWindStrength);
            planetTerrain.setSleetChance(sleetChance);
            planetTerrain.setStormWindsChance(stormWindsChance);
            planetTerrain.setStrongWindsChance(strongWindsChance);
            planetTerrain.setTemperature(temp);
            planetTerrain.setTerrainAffected(effectTerrain);
            planetTerrain.setTornadoF13WindChance(tornadoF13WindChance);
            planetTerrain.setTornadoF4WindsChance(tornadoF4WindChance);
            planetTerrain.setWindDirection(WindDirection.getWindDirection(windDir));
            planetTerrain.setWindStrength(Wind.getWind(windStrength));
            features.forEach(planetTerrain::setFeature);
            planetTerrain.setAtmosphericTaint(atmosphericTaint);
            resetConditions();

            planetTerrain.setName(name);
            planetTerrain.setDisplayName(name);
            LOGGER.info("ADVTERRAIN: adding " + planetTerrain.getName());
            CampaignMain.campaignMain.getData().addAdvancedTerrain(planetTerrain);
            name = "reset";
        }
        if (tagName.equals("ADVTERRAIN")) {
        }
    }

    /** Goes back to normal conditions, so that an entry does not get values of the one before it. */
    private void resetConditions() {
        lowtemp = 25;
        hitemp = 25;
        temp = 0;
        gravity = 1.0;
        vacuum = false;
        atmo = Atmosphere.STANDARD.ordinal();
        effectTerrain = false;

        lightConditions = 0;
        duskChance = 0;
        nightchance = 0;
        nightmod = 0;
        moonlessNightChance = 0;
        pitchBlackChance = 0;

        lightRainfallChance = 0;
        moderateRainFallChance = 0;
        heavyRainfallChance = 0;
        downPourChance = 0;
        lightSnowfallChance = 0;
        moderateSnowFallChance = 0;
        heavySnowfallChance = 0;
        blizzardChance = 0;
        sleetChance = 0;
        iceStormChance = 0;
        lightHailChance = 0;
        heavyHailChance = 0;

        windStrength = 0;
        maxWindStrength = 0;
        windDir = 0;
        shiftingWindStrength = false;
        shiftingWindDirection = false;
        lightWindChance = 0;
        moderateWindsChance = 0;
        highWindsChance = 0;
        strongWindsChance = 0;
        stormWindsChance = 0;
        tornadoF13WindChance = 0;
        tornadoF4WindChance = 0;

        fogChance = 0;
        lightFogChance = 0;
        heavyFogChance = 0;
        emi = false;
        emiChance = 0;

        features.clear();
        atmosphericTaint = AtmosphericTaint.BREATHABLE;
    }

    @Override
    public void recordCharData(String charData) {
        if (!charData.equalsIgnoreCase("")) {
            LOGGER.info(lastElement + " --> " + charData);
        } else {
            lastElement = "";
        }

        if (lastElement.equalsIgnoreCase("NAME")) {
            name = charData;
            LOGGER.info(name);
        } else if (lastElement.equalsIgnoreCase("lowtemp")) {
            lowtemp = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("hitemp")) {
            hitemp = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("gravity")) {
            gravity = Double.parseDouble(charData);
        } else if (lastElement.equalsIgnoreCase("vacuum")) {
            vacuum = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("nightchance")) {
            nightchance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("nightmod")) {
            nightmod = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("blizzardchance")) {
            blizzardChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("heavysnowfallchance")) {
            heavySnowfallChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("lightRainfallChance")) {
            lightRainfallChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("heavyRainfallChance")) {
            heavyRainfallChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("moderateWindsChance")) {
            moderateWindsChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("highWindsChance")) {
            highWindsChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("downPourChance")) {
            downPourChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("duskChance")) {
            duskChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("atmosphere")) {
            atmo = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("emiChance")) {
            emiChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("emi")) {
            emi = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("windStrength")) {
            windStrength = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("windDir")) {
            windDir = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("tornadoF4WindChance")) {
            tornadoF4WindChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("tornadoF13WindChance")) {
            tornadoF13WindChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("effectTerrain")) {
            effectTerrain = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("stormWindsChance")) {
            stormWindsChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("strongWindsChance")) {
            strongWindsChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("temp")) {
            temp = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("sleetchance")) {
            sleetChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("shiftingwindstrength")) {
            shiftingWindStrength = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("shiftingWindDirection")) {
            shiftingWindDirection = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("pitchBlackChance")) {
            pitchBlackChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("moonlessNightChance")) {
            moonlessNightChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("moderateSnowFallChance")) {
            moderateSnowFallChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("moderateRainFallChance")) {
            moderateRainFallChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("maxWindsStrength")) {
            maxWindStrength = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("lightWindChance")) {
            lightWindChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("ligthSnowfallChance")) {
            lightSnowfallChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("lightHailChance")) {
            lightHailChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("lightFogChance")) {
            lightFogChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("lightConditions")) {
            lightConditions = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("iceStormChance")) {
            iceStormChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("HeavyHailChance")) {
            heavyHailChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("HeavyFogChance")) {
            heavyFogChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("fogChance")) {
            fogChance = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("atmosphericTaint")) {
            atmosphericTaint = AtmosphericTaint.fromString(charData);
        } else {
            for (ConditionFeature feature : ConditionFeature.values()) {
                if (lastElement.equalsIgnoreCase(feature.getXmlTag())) {
                    features.put(feature, Integer.parseInt(charData));
                }
            }
        }
    }

}
