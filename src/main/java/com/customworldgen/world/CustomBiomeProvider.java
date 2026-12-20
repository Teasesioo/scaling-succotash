package com.customworldgen.world;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.noise.TerrainMath;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Provides cold/snowy biomes across the entire world so Minecraft natively renders snowfall
 * instead of rain in every region.
 */
public final class CustomBiomeProvider extends BiomeProvider {

    private static final List<Biome> WINTER_BIOMES = Arrays.stream(WorldThemeBiome.values())
            .map(WorldThemeBiome::getBukkitBiome)
            .distinct()
            .toList();

    private final CustomWorldGenerationPlugin plugin;
    private final ConcurrentHashMap<Long, TerrainMath> terrainCache = new ConcurrentHashMap<>();

    public CustomBiomeProvider(CustomWorldGenerationPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull Biome getBiome(@NotNull WorldInfo worldInfo, int x, int y, int z) {
        TerrainMath math = terrainCache.computeIfAbsent(worldInfo.getSeed(), TerrainMath::new);
        return math.sample(x, z, plugin.getPluginConfig()).biome().getBukkitBiome();
    }

    @Override
    public @NotNull List<Biome> getBiomes(@NotNull WorldInfo worldInfo) {
        return WINTER_BIOMES;
    }

    public void clearCache() {
        terrainCache.clear();
    }
}
