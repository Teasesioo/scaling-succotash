package com.customworldgen.populator;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Snow;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.Random;

/**
 * Adds natural layered winter snow and gently freezes exposed surface water without damaging
 * custom trees, village roofs, crops, beds, workstations, or structures.
 */
public final class WinterSurfacePopulator extends BlockPopulator {

    private final CustomWorldGenerationPlugin plugin;

    public WinterSurfacePopulator(CustomWorldGenerationPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random,
                         int chunkX, int chunkZ, @NotNull LimitedRegion r) {
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isWinterAtmosphere()) {
            return;
        }
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int maxY = Math.min(worldInfo.getMaxHeight() - 1, cfg.getMaxHeight() + 24);
        int sea = cfg.getSeaLevel();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = baseX + lx;
                int z = baseZ + lz;
                for (int y = maxY; y >= sea - 2; y--) {
                    if (!r.isInRegion(x, y, z)) continue;
                    Material m = r.getType(x, y, z);
                    if (m.isAir()) continue;

                    if (m == Material.WATER && cfg.isFreezeSurfaceWater()) {
                        if (random.nextDouble() < 0.72) {
                            r.setType(x, y, z, Material.ICE);
                        }
                        break;
                    }
                    if (cfg.isSnowLayersEnabled() && canHoldSnow(m) && r.isInRegion(x, y + 1, z)
                            && r.getType(x, y + 1, z).isAir()) {
                        int layers = 1;
                        if (cfg.isVariableSnowDepth() && y > cfg.getSnowlineHeight()) {
                            layers = 1 + random.nextInt(3);
                        }
                        BlockData d = Bukkit.createBlockData(Material.SNOW);
                        if (d instanceof Snow s) s.setLayers(layers);
                        r.setBlockData(x, y + 1, z, d);
                    }
                    break;
                }
            }
        }
    }

    private boolean canHoldSnow(Material m) {
        if (!m.isSolid()) return false;
        String name = m.name();
        return m != Material.ICE && m != Material.PACKED_ICE && m != Material.BLUE_ICE
                && m != Material.WATER && m != Material.LAVA && m != Material.SNOW
                && m != Material.LANTERN && m != Material.TORCH && m != Material.CAMPFIRE
                && m != Material.CHEST && m != Material.BARREL && m != Material.CRAFTING_TABLE
                && m != Material.GLASS_PANE && m != Material.IRON_BARS && m != Material.BELL
                && m != Material.ANVIL && m != Material.SMITHING_TABLE && m != Material.BLAST_FURNACE
                && m != Material.SMOKER && m != Material.GRINDSTONE && m != Material.LECTERN
                && m != Material.COMPOSTER && m != Material.FARMLAND && m != Material.RAIL
                && m != Material.DIRT_PATH && m != Material.LAVA_CAULDRON && m != Material.LOOM
                && m != Material.CARTOGRAPHY_TABLE && m != Material.FLETCHING_TABLE
                && !name.endsWith("_BED") && !name.endsWith("_FENCE") && !name.endsWith("_WALL")
                && !name.endsWith("_TRAPDOOR") && !name.endsWith("_DOOR");
    }
}
