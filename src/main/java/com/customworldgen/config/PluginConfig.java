package com.customworldgen.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Immutable snapshot of config.yml values for lock-free reads across async chunk generation threads.
 */
public final class PluginConfig {

    public enum IntegrationMode {
        REPLACE,
        HYBRID_POPULATOR,
        AUTO
    }

    private final IntegrationMode integrationMode;
    private final boolean warnIfConflict;
    private final Set<String> managedWorlds;

    private final boolean vanillaDecorations;
    private final boolean vanillaStructures;
    private final boolean vanillaMobs;

    private final boolean customTerrain;
    private final boolean customTrees;
    private final boolean customVillages;
    private final boolean customStructures;
    private final boolean abandonedBuildings;
    private final boolean winterAtmosphere;
    private final boolean winterWeather;
    private final boolean rockyCoastlines;
    private final boolean riversAndIslands;

    private final int seaLevel;
    private final int baseHeight;
    private final double mountainScale;
    private final int maxHeight;
    private final double continentScale;
    private final double ridgeScale;
    private final double cliffSharpness;
    private final boolean caves;
    private final int snowlineHeight;
    private final int rockSlopeThreshold;

    private final double treeDensityMultiplier;
    private final double spruceChance;
    private final double birchChance;
    private final double sakuraChance;
    private final double autumnChance;
    private final double organicChance;
    private final Map<String, Boolean> treeVarieties;
    private final boolean snowOnLeaves;

    private final boolean villagesEnabled;
    private final int villageGridChunks;
    private final double villageSpawnChance;
    private final int villageMinDistanceBlocks;
    private final int villageMaxSlope;
    private final int villageMinHouses;
    private final int villageMaxHouses;
    private final boolean villageWindmills;
    private final boolean villageFields;
    private final boolean villageLanterns;
    private final boolean villageBlacksmith;
    private final boolean villageMarket;
    private final boolean villageBarn;
    private final boolean spawnVillagers;

    private final boolean structuresEnabled;
    private final int structureGridChunks;
    private final double structureSpawnChance;
    private final int structureMinDistanceBlocks;
    private final Map<String, Integer> structureWeights;

    private final boolean abandonedEnabled;
    private final double abandonedMultiplier;

    private final boolean lootEnabled;
    private final int lootMinRolls;
    private final int lootMaxRolls;
    private final double rareChanceMultiplier;
    private final int maxValuableItems;

    private final boolean snowInsteadOfRain;
    private final boolean snowLayersEnabled;
    private final boolean variableSnowDepth;
    private final boolean freezeSurfaceWater;
    private final double snowWeatherBias;
    private final int weatherCheckSeconds;
    private final boolean snowOnStructures;

    public PluginConfig(FileConfiguration cfg) {
        String modeStr = cfg.getString("integration.terraform.mode", "REPLACE").toUpperCase(Locale.ROOT);
        IntegrationMode parsed;
        try {
            parsed = IntegrationMode.valueOf(modeStr);
        } catch (IllegalArgumentException ex) {
            parsed = IntegrationMode.REPLACE;
        }
        this.integrationMode = parsed;
        this.warnIfConflict = cfg.getBoolean("integration.terraform.warn-if-conflict", true);

        List<String> worlds = cfg.getStringList("integration.managed-worlds");
        Set<String> worldSet = new HashSet<>();
        for (String w : worlds) {
            if (w != null && !w.isBlank()) {
                worldSet.add(w.trim());
            }
        }
        this.managedWorlds = Collections.unmodifiableSet(worldSet);

        this.vanillaDecorations = cfg.getBoolean("vanilla.generate-decorations", true);
        this.vanillaStructures = cfg.getBoolean("vanilla.generate-structures", true);
        this.vanillaMobs = cfg.getBoolean("vanilla.generate-mobs", true);

        this.customTerrain = cfg.getBoolean("features.custom-terrain", true);
        this.customTrees = cfg.getBoolean("features.custom-trees", true);
        this.customVillages = cfg.getBoolean("features.custom-villages", true);
        this.customStructures = cfg.getBoolean("features.custom-structures", true);
        this.abandonedBuildings = cfg.getBoolean("features.abandoned-buildings", true);
        this.winterAtmosphere = cfg.getBoolean("features.winter-atmosphere", true);
        this.winterWeather = cfg.getBoolean("features.winter-weather", true);
        this.rockyCoastlines = cfg.getBoolean("features.rocky-coastlines", true);
        this.riversAndIslands = cfg.getBoolean("features.rivers-and-islands", true);

        this.seaLevel = clampInt(cfg.getInt("terrain.sea-level", 62), 32, 120);
        this.baseHeight = clampInt(cfg.getInt("terrain.base-height", 70), seaLevel + 2, 160);
        this.mountainScale = clampDouble(cfg.getDouble("terrain.mountain-scale", 1.35), 0.3, 2.5);
        this.maxHeight = clampInt(cfg.getInt("terrain.max-height", 248), 120, 310);
        this.continentScale = clampDouble(cfg.getDouble("terrain.continent-scale", 0.00085), 0.0002, 0.01);
        this.ridgeScale = clampDouble(cfg.getDouble("terrain.ridge-scale", 0.0024), 0.0005, 0.02);
        this.cliffSharpness = clampDouble(cfg.getDouble("terrain.cliff-sharpness", 1.15), 0.0, 1.8);
        this.caves = cfg.getBoolean("terrain.caves", true);
        this.snowlineHeight = clampInt(cfg.getInt("terrain.snowline-height", 118), seaLevel + 10, 260);
        this.rockSlopeThreshold = clampInt(cfg.getInt("terrain.rock-slope-threshold", 3), 1, 10);

        this.treeDensityMultiplier = clampDouble(cfg.getDouble("trees.density-multiplier", 1.0), 0.0, 2.5);
        this.spruceChance = clampDouble(cfg.getDouble("trees.spruce-chance", 0.92), 0.0, 1.0);
        this.birchChance = clampDouble(cfg.getDouble("trees.birch-chance", 0.85), 0.0, 1.0);
        this.sakuraChance = clampDouble(cfg.getDouble("trees.sakura-chance", 0.72), 0.0, 1.0);
        this.autumnChance = clampDouble(cfg.getDouble("trees.autumn-chance", 0.68), 0.0, 1.0);
        this.organicChance = clampDouble(cfg.getDouble("trees.organic-chance", 0.78), 0.0, 1.0);
        this.snowOnLeaves = cfg.getBoolean("trees.snow-on-leaves", true);

        Map<String, Boolean> tv = new HashMap<>();
        var tvSec = cfg.getConfigurationSection("trees.varieties");
        if (tvSec != null) {
            for (String key : tvSec.getKeys(false)) {
                tv.put(key.toLowerCase(Locale.ROOT), tvSec.getBoolean(key, true));
            }
        }
        this.treeVarieties = Collections.unmodifiableMap(tv);

        this.villagesEnabled = cfg.getBoolean("villages.enabled", true);
        this.villageGridChunks = clampInt(cfg.getInt("villages.grid-size-chunks", 18), 10, 80);
        this.villageSpawnChance = clampDouble(cfg.getDouble("villages.spawn-chance", 0.62), 0.0, 1.0);
        this.villageMinDistanceBlocks = clampInt(cfg.getInt("villages.min-distance-blocks", 260), 120, 2000);
        this.villageMaxSlope = clampInt(cfg.getInt("villages.max-slope", 4), 1, 10);
        this.villageMinHouses = clampInt(cfg.getInt("villages.min-houses", 6), 2, 14);
        this.villageMaxHouses = clampInt(cfg.getInt("villages.max-houses", 11), villageMinHouses, 18);
        this.villageWindmills = cfg.getBoolean("villages.include-windmills", true);
        this.villageFields = cfg.getBoolean("villages.include-fields", true);
        this.villageLanterns = cfg.getBoolean("villages.include-lanterns", true);
        this.villageBlacksmith = cfg.getBoolean("villages.include-blacksmith", true);
        this.villageMarket = cfg.getBoolean("villages.include-market", true);
        this.villageBarn = cfg.getBoolean("villages.include-barn", true);
        this.spawnVillagers = cfg.getBoolean("villages.spawn-villagers", true);

        this.structuresEnabled = cfg.getBoolean("structures.enabled", true);
        this.structureGridChunks = clampInt(cfg.getInt("structures.grid-size-chunks", 10), 6, 60);
        this.structureSpawnChance = clampDouble(cfg.getDouble("structures.spawn-chance", 0.42), 0.0, 1.0);
        this.structureMinDistanceBlocks = clampInt(cfg.getInt("structures.min-distance-blocks", 120), 64, 1500);

        Map<String, Integer> sw = new HashMap<>();
        var swSec = cfg.getConfigurationSection("structures.weights");
        if (swSec != null) {
            for (String key : swSec.getKeys(false)) {
                sw.put(key.toLowerCase(Locale.ROOT), Math.max(0, swSec.getInt(key, 10)));
            }
        }
        this.structureWeights = Collections.unmodifiableMap(sw);

        this.abandonedEnabled = cfg.getBoolean("abandoned.enabled", true);
        this.abandonedMultiplier = clampDouble(cfg.getDouble("abandoned.frequency-multiplier", 1.0), 0.0, 3.0);

        this.lootEnabled = cfg.getBoolean("loot.enabled", true);
        this.lootMinRolls = clampInt(cfg.getInt("loot.min-rolls", 3), 1, 15);
        this.lootMaxRolls = clampInt(cfg.getInt("loot.max-rolls", 8), lootMinRolls, 20);
        this.rareChanceMultiplier = clampDouble(cfg.getDouble("loot.rare-chance-multiplier", 1.0), 0.1, 3.0);
        this.maxValuableItems = clampInt(cfg.getInt("loot.max-valuable-items", 1), 0, 5);

        this.snowInsteadOfRain = cfg.getBoolean("winter.snow-instead-of-rain", true);
        this.snowLayersEnabled = cfg.getBoolean("winter.snow-layers-enabled", true);
        this.variableSnowDepth = cfg.getBoolean("winter.variable-snow-depth", true);
        this.freezeSurfaceWater = cfg.getBoolean("winter.freeze-surface-water", true);
        this.snowWeatherBias = clampDouble(cfg.getDouble("winter.snow-weather-bias", 0.65), 0.0, 1.0);
        this.weatherCheckSeconds = clampInt(cfg.getInt("winter.weather-check-seconds", 30), 5, 300);
        this.snowOnStructures = cfg.getBoolean("winter.snow-on-structures", true);
    }

    public IntegrationMode getIntegrationMode() { return integrationMode; }
    public boolean isWarnIfConflict() { return warnIfConflict; }
    public boolean isManagedWorld(String worldName) {
        return managedWorlds.isEmpty() || managedWorlds.contains(worldName);
    }

    public boolean isVanillaDecorations() { return vanillaDecorations; }
    public boolean isVanillaStructures() { return vanillaStructures; }
    public boolean isVanillaMobs() { return vanillaMobs; }

    public boolean isCustomTerrain() { return customTerrain; }
    public boolean isCustomTrees() { return customTrees; }
    public boolean isCustomVillages() { return customVillages; }
    public boolean isCustomStructures() { return customStructures; }
    public boolean isAbandonedBuildings() { return abandonedBuildings; }
    public boolean isWinterAtmosphere() { return winterAtmosphere; }
    public boolean isWinterWeather() { return winterWeather; }
    public boolean isRockyCoastlines() { return rockyCoastlines; }
    public boolean isRiversAndIslands() { return riversAndIslands; }

    public int getSeaLevel() { return seaLevel; }
    public int getBaseHeight() { return baseHeight; }
    public double getMountainScale() { return mountainScale; }
    public int getMaxHeight() { return maxHeight; }
    public double getContinentScale() { return continentScale; }
    public double getRidgeScale() { return ridgeScale; }
    public double getCliffSharpness() { return cliffSharpness; }
    public boolean isCaves() { return caves; }
    public int getSnowlineHeight() { return snowlineHeight; }
    public int getRockSlopeThreshold() { return rockSlopeThreshold; }

    public double getTreeDensityMultiplier() { return treeDensityMultiplier; }
    public double getSpruceChance() { return spruceChance; }
    public double getBirchChance() { return birchChance; }
    public double getSakuraChance() { return sakuraChance; }
    public double getAutumnChance() { return autumnChance; }
    public double getOrganicChance() { return organicChance; }
    public boolean isTreeVarietyEnabled(String key) {
        return treeVarieties.getOrDefault(key.toLowerCase(Locale.ROOT), true);
    }
    public boolean isSnowOnLeaves() { return snowOnLeaves; }

    public boolean isVillagesEnabled() { return villagesEnabled && customVillages; }
    public int getVillageGridChunks() { return villageGridChunks; }
    public double getVillageSpawnChance() { return villageSpawnChance; }
    public int getVillageMinDistanceBlocks() { return villageMinDistanceBlocks; }
    public int getVillageMaxSlope() { return villageMaxSlope; }
    public int getVillageMinHouses() { return villageMinHouses; }
    public int getVillageMaxHouses() { return villageMaxHouses; }
    public boolean isVillageWindmills() { return villageWindmills; }
    public boolean isVillageFields() { return villageFields; }
    public boolean isVillageLanterns() { return villageLanterns; }
    public boolean isVillageBlacksmith() { return villageBlacksmith; }
    public boolean isVillageMarket() { return villageMarket; }
    public boolean isVillageBarn() { return villageBarn; }
    public boolean isSpawnVillagers() { return spawnVillagers; }

    public boolean isStructuresEnabled() { return structuresEnabled && customStructures; }
    public int getStructureGridChunks() { return structureGridChunks; }
    public double getStructureSpawnChance() { return structureSpawnChance; }
    public int getStructureMinDistanceBlocks() { return structureMinDistanceBlocks; }
    public int getStructureWeight(String key) {
        return structureWeights.getOrDefault(key.toLowerCase(Locale.ROOT), 10);
    }

    public boolean isAbandonedEnabled() { return abandonedEnabled && abandonedBuildings; }
    public double getAbandonedMultiplier() { return abandonedMultiplier; }

    public boolean isLootEnabled() { return lootEnabled; }
    public int getLootMinRolls() { return lootMinRolls; }
    public int getLootMaxRolls() { return lootMaxRolls; }
    public double getRareChanceMultiplier() { return rareChanceMultiplier; }
    public int getMaxValuableItems() { return maxValuableItems; }

    public boolean isSnowInsteadOfRain() { return snowInsteadOfRain; }
    public boolean isSnowLayersEnabled() { return snowLayersEnabled && winterAtmosphere; }
    public boolean isVariableSnowDepth() { return variableSnowDepth; }
    public boolean isFreezeSurfaceWater() { return freezeSurfaceWater && winterAtmosphere; }
    public double getSnowWeatherBias() { return snowWeatherBias; }
    public int getWeatherCheckSeconds() { return weatherCheckSeconds; }
    public boolean isSnowOnStructures() { return snowOnStructures && winterAtmosphere; }

    private static int clampInt(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }

    private static double clampDouble(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}
