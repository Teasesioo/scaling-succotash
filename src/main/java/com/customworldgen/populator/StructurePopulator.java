package com.customworldgen.populator;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.noise.FastNoise;
import com.customworldgen.noise.TerrainMath;
import com.customworldgen.structure.StructureGenerator;
import com.customworldgen.structure.StructureType;
import com.customworldgen.structure.VillageGenerator;
import com.customworldgen.world.SpatialRegistry;
import com.customworldgen.world.WorldThemeBiome;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Deterministic grid-based populator placing medieval villages and 18 distinct structures
 * with minimum distance guarantees, terrain slope filtering, and /cwg locate support.
 */
public final class StructurePopulator extends BlockPopulator {

    public record LocateResult(int x, int y, int z, String label) {}

    private final CustomWorldGenerationPlugin plugin;
    private final StructureGenerator structureGenerator;
    private final VillageGenerator villageGenerator;
    private final ConcurrentHashMap<Long, TerrainMath> terrainCache = new ConcurrentHashMap<>();

    public StructurePopulator(CustomWorldGenerationPlugin plugin,
                              StructureGenerator structureGenerator,
                              VillageGenerator villageGenerator) {
        this.plugin = plugin;
        this.structureGenerator = structureGenerator;
        this.villageGenerator = villageGenerator;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random,
                         int chunkX, int chunkZ, @NotNull LimitedRegion limitedRegion) {
        PluginConfig cfg = plugin.getPluginConfig();
        long seed = worldInfo.getSeed();
        TerrainMath math = terrainCache.computeIfAbsent(seed, TerrainMath::new);
        SpatialRegistry registry = plugin.getSpatialRegistry();

        // 1. Check village grid anchor
        if (cfg.isVillagesEnabled()) {
            int grid = cfg.getVillageGridChunks();
            int gx = Math.floorDiv(chunkX, grid);
            int gz = Math.floorDiv(chunkZ, grid);
            Random cellRnd = new Random(FastNoise.mixSeed(seed, gx, gz, 0x51A7F31DL));
            int anchorCX = gx * grid + 2 + cellRnd.nextInt(Math.max(1, grid - 4));
            int anchorCZ = gz * grid + 2 + cellRnd.nextInt(Math.max(1, grid - 4));

            if (anchorCX == chunkX && anchorCZ == chunkZ && cellRnd.nextDouble() < cfg.getVillageSpawnChance()) {
                int wx = (chunkX << 4) + 8;
                int wz = (chunkZ << 4) + 8;
                TerrainMath.ColumnSample sample = math.sample(wx, wz, cfg);
                if (!sample.biome().isWater()
                        && sample.height() > cfg.getSeaLevel() + 2
                        && sample.height() < cfg.getSnowlineHeight() + 4
                        && math.sampleSlope(wx, wz, cfg) <= cfg.getVillageMaxSlope()) {
                    int rad = 24;
                    int minDistPad = Math.max(16, cfg.getVillageMinDistanceBlocks() / 8);
                    if (!registry.intersectsAny(seed, wx - rad, wz - rad, wx + rad, wz + rad, minDistPad)) {
                        registry.register(seed, new SpatialRegistry.Footprint(wx - rad, wz - rad, wx + rad, wz + rad, "village"));
                        villageGenerator.generate(limitedRegion, wx, wz, math, cfg, cellRnd);
                        return;
                    }
                }
            }
        }

        // 2. Check 18 rare structures & abandoned buildings grid anchor
        if (!cfg.isStructuresEnabled() && !cfg.isAbandonedEnabled()) {
            return;
        }
        int grid = cfg.getStructureGridChunks();
        int gx = Math.floorDiv(chunkX, grid);
        int gz = Math.floorDiv(chunkZ, grid);
        Random cellRnd = new Random(FastNoise.mixSeed(seed, gx, gz, 0x9B4E2A77L));
        int anchorCX = gx * grid + 1 + cellRnd.nextInt(Math.max(1, grid - 2));
        int anchorCZ = gz * grid + 1 + cellRnd.nextInt(Math.max(1, grid - 2));

        if (anchorCX != chunkX || anchorCZ != chunkZ) return;
        if (cellRnd.nextDouble() >= cfg.getStructureSpawnChance()) return;

        int wx = (chunkX << 4) + 8;
        int wz = (chunkZ << 4) + 8;
        TerrainMath.ColumnSample sample = math.sample(wx, wz, cfg);
        if (sample.biome().isWater() || sample.height() <= cfg.getSeaLevel() + 1) return;

        StructureType chosen = pickStructureType(sample.biome(), cfg, cellRnd);
        if (chosen == null) return;

        int rad = chosen.getRadius();
        int pad = Math.max(8, cfg.getStructureMinDistanceBlocks() / 16);
        if (registry.intersectsAny(seed, wx - rad, wz - rad, wx + rad, wz + rad, pad)) {
            return;
        }
        registry.register(seed, new SpatialRegistry.Footprint(wx - rad, wz - rad, wx + rad, wz + rad, chosen.getConfigKey()));
        structureGenerator.generate(limitedRegion, wx, sample.height(), wz, chosen, cfg, cellRnd);
    }

    /** Deterministically locates the nearest custom village center around (originX, originZ). */
    public LocateResult locateNearestVillage(long seed, int originX, int originZ, int maxCellRadius, PluginConfig cfg) {
        if (!cfg.isVillagesEnabled()) return null;
        TerrainMath math = terrainCache.computeIfAbsent(seed, TerrainMath::new);
        int grid = cfg.getVillageGridChunks();
        int baseGX = Math.floorDiv(originX >> 4, grid);
        int baseGZ = Math.floorDiv(originZ >> 4, grid);

        LocateResult best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (int r = 0; r <= maxCellRadius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int gx = baseGX + dx, gz = baseGZ + dz;
                    Random cellRnd = new Random(FastNoise.mixSeed(seed, gx, gz, 0x51A7F31DL));
                    int anchorCX = gx * grid + 2 + cellRnd.nextInt(Math.max(1, grid - 4));
                    int anchorCZ = gz * grid + 2 + cellRnd.nextInt(Math.max(1, grid - 4));
                    if (cellRnd.nextDouble() >= cfg.getVillageSpawnChance()) continue;

                    int wx = (anchorCX << 4) + 8;
                    int wz = (anchorCZ << 4) + 8;
                    TerrainMath.ColumnSample sample = math.sample(wx, wz, cfg);
                    if (!sample.biome().isWater()
                            && sample.height() > cfg.getSeaLevel() + 2
                            && sample.height() < cfg.getSnowlineHeight() + 4
                            && math.sampleSlope(wx, wz, cfg) <= cfg.getVillageMaxSlope()) {
                        double d2 = (double) (wx - originX) * (wx - originX) + (double) (wz - originZ) * (wz - originZ);
                        if (d2 < bestDistSq) {
                            bestDistSq = d2;
                            best = new LocateResult(wx, sample.height(), wz, "village");
                        }
                    }
                }
            }
            if (best != null) return best;
        }
        return best;
    }

    /** Deterministically locates the nearest custom structure (or any if target is null). */
    public LocateResult locateNearestStructure(long seed, int originX, int originZ,
                                                 StructureType target, int maxCellRadius, PluginConfig cfg) {
        TerrainMath math = terrainCache.computeIfAbsent(seed, TerrainMath::new);
        int grid = cfg.getStructureGridChunks();
        int baseGX = Math.floorDiv(originX >> 4, grid);
        int baseGZ = Math.floorDiv(originZ >> 4, grid);

        for (int r = 0; r <= maxCellRadius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int gx = baseGX + dx, gz = baseGZ + dz;
                    Random cellRnd = new Random(FastNoise.mixSeed(seed, gx, gz, 0x9B4E2A77L));
                    int anchorCX = gx * grid + 1 + cellRnd.nextInt(Math.max(1, grid - 2));
                    int anchorCZ = gz * grid + 1 + cellRnd.nextInt(Math.max(1, grid - 2));
                    if (cellRnd.nextDouble() >= cfg.getStructureSpawnChance()) continue;

                    int wx = (anchorCX << 4) + 8;
                    int wz = (anchorCZ << 4) + 8;
                    TerrainMath.ColumnSample sample = math.sample(wx, wz, cfg);
                    if (sample.biome().isWater() || sample.height() <= cfg.getSeaLevel() + 1) continue;

                    StructureType chosen = pickStructureType(sample.biome(), cfg, cellRnd);
                    if (chosen == null) continue;
                    if (target == null || chosen == target) {
                        return new LocateResult(wx, sample.height(), wz, chosen.getConfigKey());
                    }
                }
            }
        }
        return null;
    }

    private StructureType pickStructureType(WorldThemeBiome biome, PluginConfig cfg, Random rnd) {
        List<StructureType> pool = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int total = 0;

        for (StructureType st : StructureType.values()) {
            if (!st.isWorldSpawnable()) continue;
            if (st.isAbandoned() && !cfg.isAbandonedEnabled()) continue;
            if (!st.isAbandoned() && !cfg.isStructuresEnabled()) continue;

            if (st == StructureType.COASTAL_RUIN && biome != WorldThemeBiome.COASTAL_CLIFFS && biome != WorldThemeBiome.FROZEN_BEACH) {
                continue;
            }
            if (st == StructureType.FOREST_STONE_SHRINE && biome != WorldThemeBiome.SNOWY_TAIGA && biome != WorldThemeBiome.BIRCH_WINTER) {
                continue;
            }

            int w = cfg.getStructureWeight(st.getConfigKey());
            if (st.isAbandoned()) {
                w = (int) Math.round(w * cfg.getAbandonedMultiplier());
            }
            if (w <= 0) continue;
            pool.add(st);
            weights.add(w);
            total += w;
        }
        if (total <= 0) return null;
        int roll = rnd.nextInt(total);
        int acc = 0;
        for (int i = 0; i < pool.size(); i++) {
            acc += weights.get(i);
            if (roll < acc) return pool.get(i);
        }
        return pool.get(0);
    }

    public void clearCache() {
        terrainCache.clear();
    }
}
