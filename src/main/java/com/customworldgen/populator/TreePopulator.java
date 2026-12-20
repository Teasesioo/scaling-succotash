package com.customworldgen.populator;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.noise.FastNoise;
import com.customworldgen.noise.TerrainMath;
import com.customworldgen.tree.TreeGenerator;
import com.customworldgen.tree.TreeStyle;
import com.customworldgen.world.WorldThemeBiome;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stable, chunk-safe tree populator.
 *
 * BUGFIXES for disappearing trees:
 * 1. Scans actual solid surface Y inside LimitedRegion instead of trusting theoretical heightmap.
 * 2. Places tree trunks inside the safe chunk core (4..11) so wide crowns stay fully inside the
 *    3x3 LimitedRegion buffer and never clip at chunk borders.
 * 3. Uses a deterministic chunk-seeded Random so trees remain consistent across reloads.
 */
public final class TreePopulator extends BlockPopulator {

    private final CustomWorldGenerationPlugin plugin;
    private final ConcurrentHashMap<Long, TerrainMath> terrainCache = new ConcurrentHashMap<>();

    public TreePopulator(CustomWorldGenerationPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random,
                         int chunkX, int chunkZ, @NotNull LimitedRegion limitedRegion) {
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isCustomTrees() || cfg.getTreeDensityMultiplier() <= 0.0) {
            return;
        }
        long seed = worldInfo.getSeed();
        TerrainMath math = terrainCache.computeIfAbsent(seed, TerrainMath::new);
        Random chunkRnd = new Random(FastNoise.mixSeed(seed, chunkX, chunkZ, 0x7A3D1C9BL));

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        TerrainMath.ColumnSample center = math.sample(baseX + 8, baseZ + 8, cfg);

        int attempts = switch (center.biome()) {
            case SNOWY_TAIGA -> 3;
            case BIRCH_WINTER -> 3;
            case SAKURA_HIGHLANDS -> 2;
            case AUTUMN_PEAKS -> 2;
            case MEADOW_VALLEY, COASTAL_CLIFFS -> 1;
            default -> 0;
        };
        if (attempts == 0) return;

        int scaledAttempts = Math.max(0, (int) Math.round(attempts * cfg.getTreeDensityMultiplier()));
        for (int i = 0; i < scaledAttempts; i++) {
            // Keep trunk safely inside [4..11] so large crowns never clip outside LimitedRegion.
            int wx = baseX + 4 + chunkRnd.nextInt(8);
            int wz = baseZ + 4 + chunkRnd.nextInt(8);

            if (plugin.getSpatialRegistry().isBlocked(seed, wx, wz, 6)) {
                continue;
            }
            TerrainMath.ColumnSample col = math.sample(wx, wz, cfg);
            if (col.biome().isWater() || col.height() <= cfg.getSeaLevel() + 1) continue;
            if (col.height() >= cfg.getSnowlineHeight() + 26) continue;
            if (math.sampleSlope(wx, wz, cfg) > 6) continue;

            if (!shouldSpawnForBiome(col.biome(), cfg, chunkRnd)) continue;
            TreeStyle style = chooseStyle(col.biome(), cfg, chunkRnd);
            if (style == null) continue;

            int actualGroundY = findActualGroundY(limitedRegion, wx, wz, col.height(), worldInfo.getMinHeight(), worldInfo.getMaxHeight() - 2);
            if (actualGroundY <= cfg.getSeaLevel()) continue;

            TreeGenerator.generate(limitedRegion, wx, actualGroundY + 1, wz, style, chunkRnd, cfg.isSnowOnLeaves());
        }
    }

    private int findActualGroundY(LimitedRegion r, int x, int z, int hintY, int minY, int maxY) {
        int start = Math.min(maxY, Math.max(minY, hintY + 8));
        int end = Math.max(minY, hintY - 12);
        for (int y = start; y >= end; y--) {
            if (!r.isInRegion(x, y, z)) continue;
            Material m = r.getType(x, y, z);
            if (m.isAir() || m == Material.SNOW || m == Material.SHORT_GRASS || m == Material.FERN
                    || m == Material.TALL_GRASS || m == Material.VINE || m == Material.PALE_HANGING_MOSS) {
                continue;
            }
            if (m.name().endsWith("_LEAVES") || m.name().endsWith("_LOG")) {
                return -1; // avoid stacking trees on top of another tree
            }
            if (m == Material.WATER || m == Material.ICE) {
                return -1;
            }
            return y;
        }
        return -1;
    }

    private boolean shouldSpawnForBiome(WorldThemeBiome biome, PluginConfig cfg, Random rnd) {
        double chance = switch (biome) {
            case SNOWY_TAIGA, COASTAL_CLIFFS -> cfg.getSpruceChance();
            case BIRCH_WINTER -> cfg.getBirchChance();
            case SAKURA_HIGHLANDS -> cfg.getSakuraChance();
            case AUTUMN_PEAKS -> cfg.getAutumnChance();
            case MEADOW_VALLEY -> cfg.getOrganicChance() * 0.45;
            default -> 0.0;
        };
        return rnd.nextDouble() < chance;
    }

    private TreeStyle chooseStyle(WorldThemeBiome biome, PluginConfig cfg, Random rnd) {
        List<TreeStyle> candidates = new ArrayList<>();
        switch (biome) {
            case SNOWY_TAIGA, COASTAL_CLIFFS -> {
                addIfEnabled(candidates, cfg, TreeStyle.TALL_NARROW_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.WIDE_LOW_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.GNARLED_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.SPARSE_ASYMMETRIC_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.SLENDER_MOTTLED_SPRUCE);
            }
            case BIRCH_WINTER -> {
                addIfEnabled(candidates, cfg, TreeStyle.DETAILED_BIRCH);
                addIfEnabled(candidates, cfg, TreeStyle.CURVED_BRANCHING_BIRCH);
                addIfEnabled(candidates, cfg, TreeStyle.BROAD_CANOPY_BIRCH);
            }
            case SAKURA_HIGHLANDS -> {
                addIfEnabled(candidates, cfg, TreeStyle.SAKURA_COMPACT);
                addIfEnabled(candidates, cfg, TreeStyle.SAKURA_CURVED);
                addIfEnabled(candidates, cfg, TreeStyle.SAKURA_TALL_TIERED);
            }
            case AUTUMN_PEAKS -> {
                addIfEnabled(candidates, cfg, TreeStyle.AUTUMN_SWEEPING);
                addIfEnabled(candidates, cfg, TreeStyle.DECORATIVE_ORGANIC);
            }
            case MEADOW_VALLEY -> {
                addIfEnabled(candidates, cfg, TreeStyle.DECORATIVE_ORGANIC);
                addIfEnabled(candidates, cfg, TreeStyle.TWIN_TRUNK_ORGANIC);
                addIfEnabled(candidates, cfg, TreeStyle.SLENDER_MOTTLED_SPRUCE);
            }
            default -> {}
        }
        return candidates.isEmpty() ? null : candidates.get(rnd.nextInt(candidates.size()));
    }

    private void addIfEnabled(List<TreeStyle> list, PluginConfig cfg, TreeStyle style) {
        if (cfg.isTreeVarietyEnabled(style.getConfigKey())) {
            list.add(style);
        }
    }

    public void clearCache() {
        terrainCache.clear();
    }
}
