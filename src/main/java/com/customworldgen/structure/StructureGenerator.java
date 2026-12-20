package com.customworldgen.structure;

import com.customworldgen.config.PluginConfig;
import com.customworldgen.loot.LootManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Snow;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.inventory.Inventory;

import java.util.Random;

/**
 * Generates 18 distinct medieval, ruined, abandoned, underground, and unusual structures
 * with multiple visual variants, stone foundations, stair roofs, interiors, and unique loot chests.
 */
public final class StructureGenerator {

    private final LootManager lootManager;

    public StructureGenerator(LootManager lootManager) {
        this.lootManager = lootManager;
    }

    public void generate(LimitedRegion r, int x, int y, int z, StructureType type, PluginConfig cfg, Random rnd) {
        boolean snow = cfg.isSnowOnStructures();
        switch (type) {
            case STONE_TOWER -> buildStoneTower(r, x, y, z, type, cfg, rnd, false, snow);
            case ABANDONED_WATCHTOWER -> buildStoneTower(r, x, y, z, type, cfg, rnd, true, snow);
            case ABANDONED_HOUSE -> buildCabin(r, x, y, z, type, cfg, rnd, true, snow);
            case FOREST_CABIN -> buildCabin(r, x, y, z, type, cfg, rnd, false, snow);
            case SMALL_HUT -> buildSmallHut(r, x, y, z, type, cfg, rnd, snow);
            case HUNTING_LODGE -> buildHuntingLodge(r, x, y, z, type, cfg, rnd, snow);
            case WATCHPOST -> buildWatchpost(r, x, y, z, type, cfg, rnd, snow);
            case OLD_WINDMILL -> buildWindmill(r, x, y, z, type, cfg, rnd, snow);
            case RUINED_CASTLE -> buildRuinedCastle(r, x, y, z, type, cfg, rnd, snow);
            case COASTAL_RUIN -> buildCoastalRuin(r, x, y, z, type, cfg, rnd, snow);
            case SMALL_RUINS -> buildSmallRuins(r, x, y, z, type, cfg, rnd, snow);
            case ABANDONED_CAMP -> buildAbandonedCamp(r, x, y, z, type, cfg, rnd, snow);
            case ABANDONED_MINING_CAMP -> buildMiningCamp(r, x, y, z, type, cfg, rnd, snow);
            case UNDERGROUND_CHAMBER -> buildUndergroundChamber(r, x, y, z, type, cfg, rnd, snow);
            case SECRET_STASH -> buildSecretStash(r, x, y, z, type, cfg, rnd, snow);
            case UNUSUAL_MONOLITH -> buildUnusualMonolith(r, x, y, z, type, cfg, rnd, snow);
            case FOREST_STONE_SHRINE -> buildStoneShrine(r, x, y, z, type, cfg, rnd, snow);
            case ABANDONED_SETTLEMENT -> buildAbandonedSettlement(r, x, y, z, type, cfg, rnd, snow);
            default -> {}
        }
    }

    private void buildStoneTower(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                 PluginConfig cfg, Random rnd, boolean ruined, boolean snow) {
        int rad = 3;
        int height = ruined ? 14 + rnd.nextInt(5) : 19 + rnd.nextInt(6);
        boolean darkVariant = rnd.nextBoolean();
        fillFoundation(r, cx, baseY, cz, rad + 1, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, rnd);

        Material[] wallPalette = ruined
                ? new Material[]{Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.CRACKED_STONE_BRICKS, Material.TUFF}
                : darkVariant
                    ? new Material[]{Material.DEEPSLATE_BRICKS, Material.TUFF, Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS}
                    : new Material[]{Material.STONE_BRICKS, Material.CALCITE, Material.DIORITE, Material.CRACKED_STONE_BRICKS};

        for (int dy = 0; dy <= height; dy++) {
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d >= rad - 0.6 && d <= rad + 0.35) {
                        if (ruined && dy > height - 4 && rnd.nextDouble() < 0.42) continue;
                        boolean isWindow = dy > 2 && dy < height - 2 && dy % 4 == 0
                                && ((dx == 0 && Math.abs(dz) == rad) || (dz == 0 && Math.abs(dx) == rad));
                        if (isWindow) {
                            setType(r, cx + dx, baseY + dy, cz + dz, ruined ? Material.AIR : Material.IRON_BARS);
                        } else {
                            setType(r, cx + dx, baseY + dy, cz + dz, pick(rnd, wallPalette));
                        }
                    } else if (d < rad - 0.6) {
                        if (dy == 0 || dy == height - 3 || dy == height) {
                            setType(r, cx + dx, baseY + dy, cz + dz, Material.SPRUCE_PLANKS);
                        } else {
                            setType(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                        }
                    }
                }
            }
            if (dy > 0 && dy < height) {
                setType(r, cx, baseY + dy, cz, Material.SPRUCE_LOG);
                int ang = dy % 4;
                setType(r, cx + (ang == 0 ? 1 : ang == 2 ? -1 : 0), baseY + dy,
                        cz + (ang == 1 ? 1 : ang == 3 ? -1 : 0), Material.SPRUCE_SLAB);
            }
        }
        for (int dy = 1; dy <= 3; dy++) {
            setType(r, cx, baseY + dy, cz + rad, Material.AIR);
        }
        if (!ruined) {
            for (int dx = -rad - 1; dx <= rad + 1; dx++) {
                for (int dz = -rad - 1; dz <= rad + 1; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d >= rad && d <= rad + 1.1) {
                        setType(r, cx + dx, baseY + height, cz + dz, Material.DEEPSLATE_BRICK_WALL);
                        if (snow && rnd.nextDouble() < 0.7) setSnow(r, cx + dx, baseY + height + 1, cz + dz);
                    }
                }
            }
            placeLantern(r, cx, baseY + height + 1, cz, false);
        }
        placeLootChest(r, cx + 1, baseY + 1, cz - 1, type, cfg, rnd);
    }

    private void buildCabin(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                            PluginConfig cfg, Random rnd, boolean ruined, boolean snow) {
        int hx = 4, hz = 3;
        boolean darkTimber = rnd.nextBoolean();
        Material logMat = darkTimber ? Material.DARK_OAK_LOG : Material.SPRUCE_LOG;
        Material plankMat = darkTimber ? Material.SPRUCE_PLANKS : Material.OAK_PLANKS;
        Material roofStair = darkTimber ? Material.DARK_OAK_STAIRS : Material.SPRUCE_STAIRS;
        Material roofPlank = darkTimber ? Material.DARK_OAK_PLANKS : Material.SPRUCE_PLANKS;

        fillFoundation(r, cx, baseY, cz, Math.max(hx, hz) + 1, Material.COBBLESTONE, Material.STONE_BRICKS, rnd);

        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -hx; dx <= hx; dx++) {
                for (int dz = -hz; dz <= hz; dz++) {
                    boolean corner = Math.abs(dx) == hx && Math.abs(dz) == hz;
                    boolean wall = Math.abs(dx) == hx || Math.abs(dz) == hz;
                    if (corner) {
                        setType(r, cx + dx, baseY + dy, cz + dz, logMat);
                    } else if (wall) {
                        if (ruined && dy >= 3 && rnd.nextDouble() < 0.40) {
                            setType(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                        } else if (dy == 2 && (dx == 0 || dz == 0) && Math.abs(dx) + Math.abs(dz) > 0) {
                            setType(r, cx + dx, baseY + dy, cz + dz, ruined ? Material.AIR : Material.GLASS_PANE);
                        } else if (ruined && rnd.nextDouble() < 0.14) {
                            setType(r, cx + dx, baseY + dy, cz + dz, Material.MOSSY_COBBLESTONE);
                        } else {
                            setType(r, cx + dx, baseY + dy, cz + dz, dy == 1 ? Material.STONE_BRICKS : plankMat);
                        }
                    } else {
                        setType(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }
        for (int dx = -hx + 1; dx < hx; dx++) {
            for (int dz = -hz + 1; dz < hz; dz++) {
                setType(r, cx + dx, baseY, cz + dz, plankMat);
            }
        }
        setType(r, cx, baseY + 1, cz + hz, Material.AIR);
        setType(r, cx, baseY + 2, cz + hz, Material.AIR);
        if (!ruined) placeLantern(r, cx + 1, baseY + 3, cz + hz + 1, true);

        // Overhanging stair roof
        for (int step = 0; step <= hz + 1; step++) {
            int ry = baseY + 4 + step;
            for (int dx = -hx - 1; dx <= hx + 1; dx++) {
                if (ruined && rnd.nextDouble() < 0.30) continue;
                setStair(r, cx + dx, ry, cz - (hz + 1 - step), roofStair, BlockFace.SOUTH);
                setStair(r, cx + dx, ry, cz + (hz + 1 - step), roofStair, BlockFace.NORTH);
                if (snow && rnd.nextDouble() < 0.72) {
                    setSnow(r, cx + dx, ry + 1, cz - (hz + 1 - step));
                    setSnow(r, cx + dx, ry + 1, cz + (hz + 1 - step));
                }
            }
        }
        for (int dx = -hx - 1; dx <= hx + 1; dx++) {
            if (!ruined || rnd.nextDouble() > 0.35) {
                setType(r, cx + dx, baseY + 4 + hz + 1, cz, roofPlank);
                if (snow) setSnow(r, cx + dx, baseY + 4 + hz + 2, cz);
            }
        }
        // Chimney
        for (int dy = 1; dy <= 9; dy++) {
            setType(r, cx - hx + 1, baseY + dy, cz - hz + 1, Material.COBBLESTONE);
        }
        setType(r, cx - hx + 1, baseY + 10, cz - hz + 1, ruined ? Material.AIR : Material.CAMPFIRE);

        placeLootChest(r, cx + 2, baseY + 1, cz - 1, type, cfg, rnd);
        setType(r, cx - 2, baseY + 1, cz - 1, ruined ? Material.COBWEB : Material.CRAFTING_TABLE);
    }

    private void buildHuntingLodge(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                   PluginConfig cfg, Random rnd, boolean snow) {
        buildCabin(r, cx, baseY, cz, type, cfg, rnd, false, snow);
        // Porch awning & meat smoker / barrel outside
        for (int dx = -2; dx <= 2; dx++) {
            setType(r, cx + dx, baseY + 3, cz + 4, Material.SPRUCE_SLAB);
            if (snow) setSnow(r, cx + dx, baseY + 4, cz + 4);
        }
        setType(r, cx - 2, baseY + 1, cz + 4, Material.SPRUCE_FENCE);
        setType(r, cx - 2, baseY + 2, cz + 4, Material.SPRUCE_FENCE);
        setType(r, cx + 2, baseY + 1, cz + 4, Material.SPRUCE_FENCE);
        setType(r, cx + 2, baseY + 2, cz + 4, Material.SPRUCE_FENCE);
        setType(r, cx + 3, baseY + 1, cz + 2, Material.SMOKER);
        setType(r, cx - 3, baseY + 1, cz + 2, Material.BARREL);
    }

    private void buildWatchpost(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                PluginConfig cfg, Random rnd, boolean snow) {
        fillFoundation(r, cx, baseY, cz, 3, Material.COBBLESTONE, Material.STONE_BRICKS, rnd);
        // 4 sturdy log stilts + raised lookout deck
        for (int dy = 1; dy <= 5; dy++) {
            setType(r, cx - 2, baseY + dy, cz - 2, Material.SPRUCE_LOG);
            setType(r, cx + 2, baseY + dy, cz - 2, Material.SPRUCE_LOG);
            setType(r, cx - 2, baseY + dy, cz + 2, Material.SPRUCE_LOG);
            setType(r, cx + 2, baseY + dy, cz + 2, Material.SPRUCE_LOG);
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                setType(r, cx + dx, baseY + 5, cz + dz, Material.SPRUCE_PLANKS);
                boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                if (edge) {
                    setType(r, cx + dx, baseY + 6, cz + dz, Material.SPRUCE_FENCE);
                }
            }
        }
        // Small canopy roof
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                setType(r, cx + dx, baseY + 9, cz + dz, Material.DARK_OAK_SLAB);
                if (snow && rnd.nextDouble() < 0.78) setSnow(r, cx + dx, baseY + 10, cz + dz);
            }
        }
        for (int dy = 6; dy <= 8; dy++) {
            setType(r, cx - 2, baseY + dy, cz - 2, Material.SPRUCE_FENCE);
            setType(r, cx + 2, baseY + dy, cz - 2, Material.SPRUCE_FENCE);
            setType(r, cx - 2, baseY + dy, cz + 2, Material.SPRUCE_FENCE);
            setType(r, cx + 2, baseY + dy, cz + 2, Material.SPRUCE_FENCE);
        }
        placeLantern(r, cx, baseY + 8, cz, true);
        setType(r, cx, baseY + 6, cz, Material.CAMPFIRE);
        placeLootChest(r, cx + 1, baseY + 6, cz - 1, type, cfg, rnd);
    }

    private void buildSmallHut(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                               PluginConfig cfg, Random rnd, boolean snow) {
        int rad = 2;
        fillFoundation(r, cx, baseY, cz, rad + 1, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, rnd);
        for (int dy = 1; dy <= 3; dy++) {
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    boolean corner = Math.abs(dx) == rad && Math.abs(dz) == rad;
                    boolean wall = Math.abs(dx) == rad || Math.abs(dz) == rad;
                    if (corner) setType(r, cx + dx, baseY + dy, cz + dz, Material.DARK_OAK_LOG);
                    else if (wall) setType(r, cx + dx, baseY + dy, cz + dz, Material.SPRUCE_PLANKS);
                    else setType(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                }
            }
        }
        setType(r, cx, baseY + 1, cz + rad, Material.AIR);
        setType(r, cx, baseY + 2, cz + rad, Material.AIR);
        for (int dy = 0; dy <= 2; dy++) {
            int span = rad + 1 - dy;
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    Material m = dy == 0 ? Material.SPRUCE_PLANKS : (rnd.nextDouble() < 0.5 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
                    setType(r, cx + dx, baseY + 4 + dy, cz + dz, m);
                    if (snow && dy >= 1 && rnd.nextDouble() < 0.72) setSnow(r, cx + dx, baseY + 5 + dy, cz + dz);
                }
            }
        }
        placeLootChest(r, cx - 1, baseY + 1, cz - 1, type, cfg, rnd);
        setType(r, cx + 1, baseY + 1, cz - 1, Material.BARREL);
    }

    public void buildWindmill(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                              PluginConfig cfg, Random rnd, boolean snow) {
        fillFoundation(r, cx, baseY, cz, 4, Material.COBBLESTONE, Material.STONE_BRICKS, rnd);
        int height = 14;
        for (int dy = 1; dy <= height; dy++) {
            int rad = dy < 4 ? 3 : (dy < 10 ? 2 : 1);
            Material wall = dy < 5 ? Material.COBBLESTONE : (dy < 11 ? Material.SPRUCE_PLANKS : Material.DARK_OAK_PLANKS);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    boolean edge = Math.abs(dx) == rad || Math.abs(dz) == rad;
                    if (edge) {
                        setType(r, cx + dx, baseY + dy, cz + dz, (Math.abs(dx) == rad && Math.abs(dz) == rad) ? Material.SPRUCE_LOG : wall);
                    } else if (dy == 1) {
                        setType(r, cx + dx, baseY, cz + dz, Material.OAK_PLANKS);
                    } else {
                        setType(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }
        setType(r, cx, baseY + 1, cz + 3, Material.AIR);
        setType(r, cx, baseY + 2, cz + 3, Material.AIR);
        setType(r, cx, baseY + height + 1, cz, Material.DARK_OAK_PLANKS);
        if (snow) setSnow(r, cx, baseY + height + 2, cz);

        int hubY = baseY + height - 2;
        int hubZ = cz + 3;
        setType(r, cx, hubY, hubZ - 1, Material.DARK_OAK_LOG);
        setType(r, cx, hubY, hubZ, Material.DARK_OAK_LOG);
        for (int i = 1; i <= 6; i++) {
            setType(r, cx, hubY + i, hubZ, Material.SPRUCE_FENCE);
            setType(r, cx, hubY - i, hubZ, Material.SPRUCE_FENCE);
            setType(r, cx + i, hubY, hubZ, Material.SPRUCE_FENCE);
            setType(r, cx - i, hubY, hubZ, Material.SPRUCE_FENCE);
            if (i >= 2) {
                setType(r, cx + 1, hubY + i, hubZ, Material.WHITE_WOOL);
                setType(r, cx - 1, hubY - i, hubZ, Material.WHITE_WOOL);
                setType(r, cx + i, hubY - 1, hubZ, Material.WHITE_WOOL);
                setType(r, cx - i, hubY + 1, hubZ, Material.WHITE_WOOL);
            }
        }
        placeLootChest(r, cx + 1, baseY + 1, cz - 1, type, cfg, rnd);
    }

    private void buildRuinedCastle(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                   PluginConfig cfg, Random rnd, boolean snow) {
        int rad = 7;
        fillFoundation(r, cx, baseY, cz, rad + 1, Material.STONE, Material.DEEPSLATE, rnd);
        Material[] castle = {Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS, Material.MOSSY_STONE_BRICKS, Material.COBBLESTONE, Material.TUFF};
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                boolean wall = Math.abs(dx) == rad || Math.abs(dz) == rad;
                boolean corner = Math.abs(dx) >= rad - 1 && Math.abs(dz) >= rad - 1;
                setType(r, cx + dx, baseY, cz + dz, pick(rnd, castle));
                if (corner) {
                    int th = 8 + rnd.nextInt(5);
                    for (int dy = 1; dy <= th; dy++) {
                        setType(r, cx + dx, baseY + dy, cz + dz, pick(rnd, castle));
                    }
                    if (snow) setSnow(r, cx + dx, baseY + th + 1, cz + dz);
                } else if (wall) {
                    int wh = 3 + rnd.nextInt(5);
                    // Gate on south side
                    if (dz == rad && Math.abs(dx) <= 1) wh = 0;
                    for (int dy = 1; dy <= wh; dy++) {
                        setType(r, cx + dx, baseY + dy, cz + dz, pick(rnd, castle));
                    }
                    if (snow && wh > 0 && rnd.nextDouble() < 0.7) setSnow(r, cx + dx, baseY + wh + 1, cz + dz);
                }
            }
        }
        placeLootChest(r, cx - 3, baseY + 1, cz - 3, type, cfg, rnd);
        placeLootChest(r, cx + 3, baseY + 1, cz - 2, type, cfg, rnd);
        setType(r, cx, baseY + 1, cz, Material.IRON_BARS);
    }

    private void buildCoastalRuin(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                  PluginConfig cfg, Random rnd, boolean snow) {
        int rad = 5;
        fillFoundation(r, cx, baseY, cz, rad + 1, Material.STONE, Material.COBBLESTONE, rnd);
        Material[] ruin = {Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS, Material.TUFF};
        for (int dy = 1; dy <= 11; dy++) {
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d >= rad - 0.7 && d <= rad + 0.35) {
                        if (dy > 5 && rnd.nextDouble() < (dy - 4) * 0.14) continue;
                        if (dz >= rad - 1 && Math.abs(dx) <= 1 && dy <= 5) continue;
                        setType(r, cx + dx, baseY + dy, cz + dz, pick(rnd, ruin));
                    } else if (dy == 1 && d < rad - 0.7) {
                        setType(r, cx + dx, baseY, cz + dz, pick(rnd, ruin));
                    }
                }
            }
        }
        if (snow) {
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (rnd.nextDouble() < 0.6) setSnowOnTop(r, cx + dx, baseY + 1, baseY + 13, cz + dz);
                }
            }
        }
        placeLootChest(r, cx - 2, baseY + 1, cz - 2, type, cfg, rnd);
    }

    private void buildSmallRuins(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                 PluginConfig cfg, Random rnd, boolean snow) {
        Material[] ruin = {Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.CRACKED_STONE_BRICKS, Material.TUFF};
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                    int h = rnd.nextInt(5);
                    for (int dy = 0; dy < h; dy++) {
                        setType(r, cx + dx, baseY + dy, cz + dz, pick(rnd, ruin));
                    }
                    if (snow && h > 0 && rnd.nextDouble() < 0.7) setSnow(r, cx + dx, baseY + h, cz + dz);
                } else {
                    setType(r, cx + dx, baseY - 1, cz + dz, pick(rnd, ruin));
                }
            }
        }
        placeLootChest(r, cx, baseY, cz, type, cfg, rnd);
    }

    private void buildAbandonedCamp(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                    PluginConfig cfg, Random rnd, boolean snow) {
        setType(r, cx, baseY, cz, Material.COBBLESTONE);
        setType(r, cx + 1, baseY, cz, Material.SPRUCE_SLAB);
        setType(r, cx - 1, baseY, cz, Material.SPRUCE_SLAB);
        setType(r, cx, baseY, cz + 1, Material.SPRUCE_SLAB);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -4; dz <= -2; dz++) {
                setType(r, cx + dx, baseY + (dx == 0 ? 2 : 1), cz + dz, dx == 0 ? Material.WHITE_WOOL : Material.LIGHT_GRAY_WOOL);
                if (snow && rnd.nextDouble() < 0.8) setSnow(r, cx + dx, baseY + (dx == 0 ? 3 : 2), cz + dz);
            }
        }
        placeLootChest(r, cx + 2, baseY, cz - 2, type, cfg, rnd);
    }

    private void buildMiningCamp(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                 PluginConfig cfg, Random rnd, boolean snow) {
        fillFoundation(r, cx, baseY, cz, 5, Material.COBBLESTONE, Material.GRAVEL, rnd);
        // Short framed mine entrance tunnel
        for (int dz = -4; dz <= 2; dz++) {
            setType(r, cx, baseY, cz + dz, Material.RAIL);
            if (dz % 2 == 0) {
                setType(r, cx - 1, baseY, cz + dz, Material.OAK_FENCE);
                setType(r, cx - 1, baseY + 1, cz + dz, Material.OAK_FENCE);
                setType(r, cx + 1, baseY, cz + dz, Material.OAK_FENCE);
                setType(r, cx + 1, baseY + 1, cz + dz, Material.OAK_FENCE);
                setType(r, cx - 1, baseY + 2, cz + dz, Material.OAK_PLANKS);
                setType(r, cx, baseY + 2, cz + dz, Material.OAK_PLANKS);
                setType(r, cx + 1, baseY + 2, cz + dz, Material.OAK_PLANKS);
                if (snow) setSnow(r, cx, baseY + 3, cz + dz);
            }
        }
        setType(r, cx + 3, baseY, cz, Material.BARREL);
        setType(r, cx + 3, baseY + 1, cz, Material.LANTERN);
        setType(r, cx - 3, baseY, cz + 1, Material.RAW_IRON_BLOCK);
        placeLootChest(r, cx - 3, baseY, cz - 1, type, cfg, rnd);
    }

    /** Small carved underground cellar/chamber with stone brick walls, lantern, and surface trapdoor entrance. */
    private void buildUndergroundChamber(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                         PluginConfig cfg, Random rnd, boolean snow) {
        int chamberY = Math.max(18, baseY - 9);
        // Surface mossy ring & ladder shaft
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setType(r, cx + dx, baseY, cz + dz, Material.MOSSY_COBBLESTONE);
            }
        }
        for (int y = chamberY + 1; y <= baseY; y++) {
            setType(r, cx, y, cz, Material.AIR);
        }
        // Carve chamber
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3 || dy == 0 || dy == 4;
                    setType(r, cx + dx, chamberY + dy, cz + dz, edge ? Material.DEEPSLATE_BRICKS : Material.AIR);
                }
            }
        }
        placeLantern(r, cx, chamberY + 3, cz, true);
        setType(r, cx - 2, chamberY + 1, cz - 2, Material.BOOKSHELF);
        setType(r, cx + 2, chamberY + 1, cz - 2, Material.BARREL);
        placeLootChest(r, cx, chamberY + 1, cz - 2, type, cfg, rnd);
        if (snow) setSnow(r, cx + 1, baseY + 1, cz + 1);
    }

    /** Subtle hidden stone cache tucked just below the ground with a mossy marker boulder. */
    private void buildSecretStash(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                  PluginConfig cfg, Random rnd, boolean snow) {
        setType(r, cx, baseY, cz, Material.MOSSY_COBBLESTONE);
        setType(r, cx + 1, baseY, cz, Material.TUFF);
        setType(r, cx, baseY - 1, cz, Material.BARREL);
        placeLootChest(r, cx, baseY - 2, cz, type, cfg, rnd);
        setType(r, cx + 1, baseY - 2, cz, Material.AMETHYST_BLOCK);
        if (snow) setSnow(r, cx, baseY + 1, cz);
    }

    /** Unusual ancient deepslate + amethyst + crying obsidian monolith ring. */
    private void buildUnusualMonolith(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                      PluginConfig cfg, Random rnd, boolean snow) {
        fillFoundation(r, cx, baseY, cz, 4, Material.DEEPSLATE, Material.TUFF, rnd);
        int h = 11 + rnd.nextInt(5);
        for (int dy = 1; dy <= h; dy++) {
            setType(r, cx, baseY + dy, cz, dy % 3 == 0 ? Material.CRYING_OBSIDIAN : Material.DEEPSLATE_BRICKS);
            if (dy == h / 2) {
                setType(r, cx + 1, baseY + dy, cz, Material.AMETHYST_BLOCK);
                setType(r, cx - 1, baseY + dy, cz, Material.AMETHYST_BLOCK);
            }
        }
        placeLantern(r, cx, baseY + h + 1, cz, false);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI * 0.5;
            int px = cx + (int) Math.round(Math.cos(a) * 3);
            int pz = cz + (int) Math.round(Math.sin(a) * 3);
            for (int dy = 1; dy <= 3; dy++) {
                setType(r, px, baseY + dy, pz, Material.POLISHED_DEEPSLATE_WALL);
            }
            if (snow) setSnow(r, px, baseY + 4, pz);
        }
        placeLootChest(r, cx + 1, baseY + 1, cz + 1, type, cfg, rnd);
    }

    private void buildStoneShrine(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                  PluginConfig cfg, Random rnd, boolean snow) {
        fillFoundation(r, cx, baseY, cz, 3, Material.MOSSY_COBBLESTONE, Material.STONE_BRICKS, rnd);
        for (int dx = -2; dx <= 2; dx += 4) {
            for (int dz = -2; dz <= 2; dz += 4) {
                for (int dy = 1; dy <= 4; dy++) {
                    setType(r, cx + dx, baseY + dy, cz + dz, Material.CHISELED_STONE_BRICKS);
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            setType(r, cx + dx, baseY + 5, cz - 2, Material.STONE_BRICK_SLAB);
            setType(r, cx + dx, baseY + 5, cz + 2, Material.STONE_BRICK_SLAB);
            if (snow) {
                setSnow(r, cx + dx, baseY + 6, cz - 2);
                setSnow(r, cx + dx, baseY + 6, cz + 2);
            }
        }
        setType(r, cx, baseY + 1, cz, Material.LODESTONE);
        placeLantern(r, cx, baseY + 2, cz, false);
        placeLootChest(r, cx - 1, baseY + 1, cz, type, cfg, rnd);
    }

    private void buildAbandonedSettlement(LimitedRegion r, int cx, int baseY, int cz, StructureType type,
                                          PluginConfig cfg, Random rnd, boolean snow) {
        buildCabin(r, cx - 6, baseY, cz - 4, type, cfg, rnd, true, snow);
        buildSmallHut(r, cx + 6, baseY, cz - 3, type, cfg, rnd, snow);
        buildAbandonedCamp(r, cx, baseY, cz + 5, type, cfg, rnd, snow);
    }

    private void fillFoundation(LimitedRegion r, int cx, int baseY, int cz, int radius, Material a, Material b, Random rnd) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int y = baseY - 1; y >= baseY - 8; y--) {
                    if (!r.isInRegion(cx + dx, y, cz + dz)) break;
                    if (r.getType(cx + dx, y, cz + dz).isSolid()) break;
                    r.setType(cx + dx, y, cz + dz, rnd.nextBoolean() ? a : b);
                }
            }
        }
    }

    private void placeLootChest(LimitedRegion r, int x, int y, int z, StructureType type, PluginConfig cfg, Random rnd) {
        if (!r.isInRegion(x, y, z)) return;
        r.setType(x, y, z, Material.CHEST);
        BlockState state = r.getBlockState(x, y, z);
        if (state instanceof Chest chest) {
            Inventory inv = chest.getBlockInventory();
            lootManager.fillInventory(inv, type, cfg, rnd);
            chest.update(true, false);
        }
    }

    private void placeLantern(LimitedRegion r, int x, int y, int z, boolean hanging) {
        if (!r.isInRegion(x, y, z)) return;
        BlockData data = Bukkit.createBlockData(Material.LANTERN);
        if (data instanceof Lantern l) l.setHanging(hanging);
        r.setBlockData(x, y, z, data);
    }

    private void setStair(LimitedRegion r, int x, int y, int z, Material stairMat, BlockFace facing) {
        if (!r.isInRegion(x, y, z)) return;
        BlockData data = Bukkit.createBlockData(stairMat);
        if (data instanceof Stairs s) {
            s.setFacing(facing);
            s.setHalf(Stairs.Half.BOTTOM);
        }
        r.setBlockData(x, y, z, data);
    }

    private void setSnow(LimitedRegion r, int x, int y, int z) {
        if (!r.isInRegion(x, y, z)) return;
        if (r.getType(x, y, z).isAir()) {
            BlockData d = Bukkit.createBlockData(Material.SNOW);
            if (d instanceof Snow s) s.setLayers(1);
            r.setBlockData(x, y, z, d);
        }
    }

    private void setSnowOnTop(LimitedRegion r, int x, int minY, int maxY, int z) {
        for (int y = maxY; y >= minY; y--) {
            if (!r.isInRegion(x, y, z)) continue;
            if (r.getType(x, y, z).isSolid()) {
                setSnow(r, x, y + 1, z);
                return;
            }
        }
    }

    private void setType(LimitedRegion r, int x, int y, int z, Material m) {
        if (!r.isInRegion(x, y, z)) return;
        r.setType(x, y, z, m);
    }

    private static Material pick(Random rnd, Material[] arr) {
        return arr[rnd.nextInt(arr.length)];
    }
}
