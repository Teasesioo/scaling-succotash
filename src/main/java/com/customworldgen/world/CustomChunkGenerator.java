package com.customworldgen.world;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.noise.TerrainMath;
import com.customworldgen.populator.StructurePopulator;
import com.customworldgen.populator.TreePopulator;
import com.customworldgen.populator.WinterSurfacePopulator;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Primary ChunkGenerator for CustomWorldGeneration v1.1.0.
 *
 * KEY BUGFIX: Previously shouldGenerateDecorations() and shouldGenerateStructures() returned false,
 * which silently disabled ALL vanilla ores (coal, iron, copper, gold, redstone, lapis, diamond, emerald),
 * monster room spawner dungeons, AND ALL vanilla structures (villages, mineshafts, strongholds,
 * pillager outposts, temples, shipwrecks, ocean ruins, ancient cities, ruined portals, mansions).
 * Both are now configurable and default to true so vanilla generation runs cleanly alongside CWG.
 */
public final class CustomChunkGenerator extends ChunkGenerator {

    private final CustomWorldGenerationPlugin plugin;
    private final CustomBiomeProvider biomeProvider;
    private final StructurePopulator structurePopulator;
    private final TreePopulator treePopulator;
    private final WinterSurfacePopulator winterSurfacePopulator;
    private final ConcurrentHashMap<Long, TerrainMath> terrainCache = new ConcurrentHashMap<>();

    public CustomChunkGenerator(CustomWorldGenerationPlugin plugin,
                                CustomBiomeProvider biomeProvider,
                                StructurePopulator structurePopulator,
                                TreePopulator treePopulator,
                                WinterSurfacePopulator winterSurfacePopulator) {
        this.plugin = plugin;
        this.biomeProvider = biomeProvider;
        this.structurePopulator = structurePopulator;
        this.treePopulator = treePopulator;
        this.winterSurfacePopulator = winterSurfacePopulator;
    }

    @Override
    public void generateNoise(@NotNull WorldInfo worldInfo, @NotNull Random random,
                              int chunkX, int chunkZ, @NotNull ChunkData chunkData) {
        PluginConfig cfg = plugin.getPluginConfig();
        TerrainMath math = terrainCache.computeIfAbsent(worldInfo.getSeed(), TerrainMath::new);
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int minY = worldInfo.getMinHeight();
        int sea = cfg.getSeaLevel();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = baseX + lx;
                int wz = baseZ + lz;
                TerrainMath.ColumnSample col = math.sample(wx, wz, cfg);
                int topY = Math.min(col.height(), worldInfo.getMaxHeight() - 1);

                for (int y = minY; y <= topY; y++) {
                    Material mat;
                    if (y < 0) {
                        mat = Material.DEEPSLATE;
                    } else if (y < 8 && (Math.abs(wx + wz + y) % 3 == 0)) {
                        mat = Material.DEEPSLATE;
                    } else {
                        mat = Material.STONE;
                    }
                    chunkData.setBlock(lx, y, lz, mat);
                }

                if (topY < sea) {
                    for (int y = topY + 1; y <= sea; y++) {
                        chunkData.setBlock(lx, y, lz, Material.WATER);
                    }
                }
            }
        }
    }

    @Override
    public void generateSurface(@NotNull WorldInfo worldInfo, @NotNull Random random,
                                int chunkX, int chunkZ, @NotNull ChunkData chunkData) {
        PluginConfig cfg = plugin.getPluginConfig();
        TerrainMath math = terrainCache.computeIfAbsent(worldInfo.getSeed(), TerrainMath::new);
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int sea = cfg.getSeaLevel();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = baseX + lx;
                int wz = baseZ + lz;
                TerrainMath.ColumnSample col = math.sample(wx, wz, cfg);
                int topY = Math.min(col.height(), worldInfo.getMaxHeight() - 2);
                int slope = math.sampleSlope(wx, wz, cfg);
                double tex = math.sampleSurfaceNoise(wx, wz, 0.08);
                WorldThemeBiome biome = col.biome();

                if (topY < sea) {
                    Material bed = (biome == WorldThemeBiome.RIVER_VALLEY)
                            ? (tex > 0.15 ? Material.GRAVEL : Material.SAND)
                            : (tex > 0.2 ? Material.GRAVEL : (tex < -0.25 ? Material.CLAY : Material.SAND));
                    setSafe(chunkData, lx, topY, lz, bed);
                    setSafe(chunkData, lx, topY - 1, lz, Material.GRAVEL);
                    continue;
                }

                if (slope >= cfg.getRockSlopeThreshold() || biome == WorldThemeBiome.COASTAL_CLIFFS) {
                    for (int d = 0; d < 5 && topY - d > worldInfo.getMinHeight(); d++) {
                        Material cliffMat;
                        if (biome == WorldThemeBiome.AUTUMN_PEAKS && ((topY - d + (int) (tex * 6)) % 5 < 2)) {
                            cliffMat = Material.TERRACOTTA;
                        } else if (biome == WorldThemeBiome.AUTUMN_PEAKS && (topY - d) % 7 == 0) {
                            cliffMat = Material.ORANGE_TERRACOTTA;
                        } else if (tex > 0.25) {
                            cliffMat = Material.ANDESITE;
                        } else if (tex < -0.25) {
                            cliffMat = Material.TUFF;
                        } else {
                            cliffMat = Material.STONE;
                        }
                        setSafe(chunkData, lx, topY - d, lz, cliffMat);
                    }
                    continue;
                }

                switch (biome) {
                    case FROZEN_BEACH -> {
                        Material top = tex > 0.22 ? Material.GRAVEL : Material.SAND;
                        setSafe(chunkData, lx, topY, lz, top);
                        setSafe(chunkData, lx, topY - 1, lz, Material.SANDSTONE);
                        setSafe(chunkData, lx, topY - 2, lz, Material.SANDSTONE);
                    }
                    case GLACIAL_SPIRES -> {
                        setSafe(chunkData, lx, topY, lz, tex > 0.15 ? Material.PACKED_ICE : Material.SNOW_BLOCK);
                        setSafe(chunkData, lx, topY - 1, lz, Material.BLUE_ICE);
                        setSafe(chunkData, lx, topY - 2, lz, Material.STONE);
                    }
                    case ALPINE_MOUNTAINS -> {
                        Material top = topY >= cfg.getSnowlineHeight() + 8 ? Material.SNOW_BLOCK
                                : (tex > 0.2 ? Material.GRAVEL : Material.STONE);
                        setSafe(chunkData, lx, topY, lz, top);
                        setSafe(chunkData, lx, topY - 1, lz, Material.STONE);
                    }
                    case AUTUMN_PEAKS -> {
                        Material top = (tex > 0.15) ? Material.ORANGE_TERRACOTTA
                                : (tex < -0.15 ? Material.TERRACOTTA : Material.COARSE_DIRT);
                        setSafe(chunkData, lx, topY, lz, top);
                        setSafe(chunkData, lx, topY - 1, lz, Material.TERRACOTTA);
                    }
                    case SNOWY_TAIGA -> {
                        Material top = tex > 0.25 ? Material.PODZOL : (tex < -0.28 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
                        setSafe(chunkData, lx, topY, lz, top);
                        setSafe(chunkData, lx, topY - 1, lz, Material.DIRT);
                        setSafe(chunkData, lx, topY - 2, lz, Material.DIRT);
                    }
                    case BIRCH_WINTER, SAKURA_HIGHLANDS, MEADOW_VALLEY -> {
                        Material top = topY >= cfg.getSnowlineHeight() ? Material.SNOW_BLOCK : Material.GRASS_BLOCK;
                        setSafe(chunkData, lx, topY, lz, top);
                        setSafe(chunkData, lx, topY - 1, lz, Material.DIRT);
                        setSafe(chunkData, lx, topY - 2, lz, Material.DIRT);
                    }
                    default -> {
                        setSafe(chunkData, lx, topY, lz, Material.GRASS_BLOCK);
                        setSafe(chunkData, lx, topY - 1, lz, Material.DIRT);
                    }
                }
            }
        }
    }

    @Override
    public void generateBedrock(@NotNull WorldInfo worldInfo, @NotNull Random random,
                                int chunkX, int chunkZ, @NotNull ChunkData chunkData) {
        int minY = worldInfo.getMinHeight();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                chunkData.setBlock(lx, minY, lz, Material.BEDROCK);
                for (int y = minY + 1; y <= minY + 4; y++) {
                    if (random.nextDouble() < (1.0 - (y - minY) * 0.22)) {
                        chunkData.setBlock(lx, y, lz, Material.BEDROCK);
                    }
                }
            }
        }
    }

    @Override
    public void generateCaves(@NotNull WorldInfo worldInfo, @NotNull Random random,
                              int chunkX, int chunkZ, @NotNull ChunkData chunkData) {
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isCaves()) {
            return;
        }
        TerrainMath math = terrainCache.computeIfAbsent(worldInfo.getSeed(), TerrainMath::new);
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int minY = worldInfo.getMinHeight() + 5;

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = baseX + lx;
                int wz = baseZ + lz;
                int surf = math.sampleHeight(wx, wz, cfg);
                int maxCaveY = Math.min(surf - 6, 96);
                for (int y = minY; y <= maxCaveY; y++) {
                    if (math.isCave(wx, y, wz, surf)) {
                        chunkData.setBlock(lx, y, lz, y <= -50 ? Material.LAVA : Material.CAVE_AIR);
                    }
                }
            }
        }
    }

    @Override
    public int getBaseHeight(@NotNull WorldInfo worldInfo, @NotNull Random random,
                             int x, int z, @NotNull HeightMap heightMap) {
        TerrainMath math = terrainCache.computeIfAbsent(worldInfo.getSeed(), TerrainMath::new);
        return math.sampleHeight(x, z, plugin.getPluginConfig());
    }

    @Override
    public @Nullable BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo worldInfo) {
        return biomeProvider;
    }

    @Override
    public @NotNull List<BlockPopulator> getDefaultPopulators(@NotNull World world) {
        return List.of(structurePopulator, treePopulator, winterSurfacePopulator);
    }

    @Override
    public boolean shouldGenerateNoise() { return false; }

    @Override
    public boolean shouldGenerateSurface() { return false; }

    @Override
    public boolean shouldGenerateBedrock() { return false; }

    @Override
    public boolean shouldGenerateCaves() { return false; }

    // Restores ALL vanilla ores (coal, iron, copper, gold, redstone, lapis, diamond, emerald),
    // spawner dungeons, geodes, springs, and PlacedFeatures!
    @Override
    public boolean shouldGenerateDecorations() {
        return plugin.getPluginConfig().isVanillaDecorations();
    }

    // Restores ALL vanilla structures (mineshafts, strongholds, outposts, temples, shipwrecks,
    // ocean ruins, ancient cities, ruined portals, mansions, and vanilla /locate villages)!
    @Override
    public boolean shouldGenerateStructures() {
        return plugin.getPluginConfig().isVanillaStructures();
    }

    @Override
    public boolean shouldGenerateMobs() {
        return plugin.getPluginConfig().isVanillaMobs();
    }

    public TerrainMath getTerrainMath(long seed) {
        return terrainCache.computeIfAbsent(seed, TerrainMath::new);
    }

    public void clearCache() {
        terrainCache.clear();
    }

    private static void setSafe(ChunkData data, int lx, int y, int lz, Material m) {
        if (y >= data.getMinHeight() && y < data.getMaxHeight()) {
            data.setBlock(lx, y, lz, m);
        }
    }
}
