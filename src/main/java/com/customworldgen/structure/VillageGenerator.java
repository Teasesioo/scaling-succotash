package com.customworldgen.structure;

import com.customworldgen.config.PluginConfig;
import com.customworldgen.loot.LootManager;
import com.customworldgen.noise.TerrainMath;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Snow;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.Villager;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

/**
 * Completely redesigned medieval winter village builder with 3 architectural styles
 * (NORDIC_TIMBER, ALPINE_STONE, RUSTIC_BIRCH), overhanging stair roofs, timber beams,
 * shuttered windows, chimneys, porches, blacksmith forge, granary barn, market stall with bell,
 * roofed well, windmill, terraced farms, real two-part beds, villager workstations (POIs),
 * and starter villagers.
 */
public final class VillageGenerator {

    private enum Style {
        NORDIC_TIMBER(Material.DARK_OAK_LOG, Material.SPRUCE_PLANKS, Material.STONE_BRICKS, Material.DARK_OAK_STAIRS, Material.DARK_OAK_PLANKS, Material.SPRUCE_TRAPDOOR),
        ALPINE_STONE(Material.SPRUCE_LOG, Material.COBBLED_DEEPSLATE, Material.STONE_BRICKS, Material.SPRUCE_STAIRS, Material.SPRUCE_PLANKS, Material.OAK_TRAPDOOR),
        RUSTIC_BIRCH(Material.DARK_OAK_LOG, Material.CALCITE, Material.COBBLESTONE, Material.SPRUCE_STAIRS, Material.SPRUCE_PLANKS, Material.BIRCH_TRAPDOOR);

        final Material beam;
        final Material wall;
        final Material foundation;
        final Material roofStair;
        final Material roofCap;
        final Material shutter;

        Style(Material beam, Material wall, Material foundation, Material roofStair, Material roofCap, Material shutter) {
            this.beam = beam;
            this.wall = wall;
            this.foundation = foundation;
            this.roofStair = roofStair;
            this.roofCap = roofCap;
            this.shutter = shutter;
        }
    }

    private final LootManager lootManager;
    private final StructureGenerator structureGenerator;

    public VillageGenerator(LootManager lootManager, StructureGenerator structureGenerator) {
        this.lootManager = lootManager;
        this.structureGenerator = structureGenerator;
    }

    public void generate(LimitedRegion r, int cx, int cz, TerrainMath math, PluginConfig cfg, Random rnd) {
        int baseY = math.sampleHeight(cx, cz, cfg);
        boolean snow = cfg.isSnowOnStructures();
        Style style = Style.values()[rnd.nextInt(Style.values().length)];

        // Central paved plaza + roofed well + village bell
        buildWellPlaza(r, cx, baseY, cz, style, cfg.isVillageLanterns(), snow);

        // Optional functional village buildings
        if (cfg.isVillageBlacksmith()) {
            int bx = cx + 12, bz = cz + 2;
            if (isBuildable(r, bx, bz, baseY, math, cfg)) {
                int by = math.sampleHeight(bx, bz, cfg);
                carvePath(r, cx, cz, bx, bz, math, cfg, rnd);
                buildBlacksmith(r, bx, by, bz, style, snow, cfg, rnd);
            }
        }
        if (cfg.isVillageBarn()) {
            int ax = cx - 12, az = cz - 2;
            if (isBuildable(r, ax, az, baseY, math, cfg)) {
                int ay = math.sampleHeight(ax, az, cfg);
                carvePath(r, cx, cz, ax, az, math, cfg, rnd);
                buildBarn(r, ax, ay, az, style, snow, cfg, rnd);
            }
        }
        if (cfg.isVillageMarket()) {
            int mx = cx + 6, mz = cz - 7;
            if (isBuildable(r, mx, mz, baseY, math, cfg)) {
                int my = math.sampleHeight(mx, mz, cfg);
                carvePath(r, cx, cz, mx, mz, math, cfg, rnd);
                buildMarketStall(r, mx, my, mz, style, snow, cfg, rnd);
            }
        }

        // Residential houses in organic ring
        int houseCount = cfg.getVillageMinHouses()
                + rnd.nextInt(Math.max(1, cfg.getVillageMaxHouses() - cfg.getVillageMinHouses() + 1));

        int spawnedHouses = 0;
        for (int i = 0; i < houseCount; i++) {
            double angle = (Math.PI * 2.0 / houseCount) * i + (rnd.nextDouble() - 0.5) * 0.28;
            int dist = 14 + rnd.nextInt(9);
            int hx = cx + (int) Math.round(Math.cos(angle) * dist);
            int hz = cz + (int) Math.round(Math.sin(angle) * dist);

            if (!isBuildable(r, hx, hz, baseY, math, cfg)) continue;
            int hy = math.sampleHeight(hx, hz, cfg);

            carvePath(r, cx, cz, hx, hz, math, cfg, rnd);
            Material workstation = pickWorkstation(i);
            buildDetailedHouse(r, hx, hy, hz, style, workstation, snow, cfg, rnd);
            spawnedHouses++;

            if (cfg.isVillageLanterns() && i % 2 == 0) {
                buildLampPost(r, hx + 4, hy, hz + 3);
            }
            if (cfg.isSpawnVillagers() && spawnedHouses <= 5 && r.isInRegion(hx, hy + 1, hz)) {
                try {
                    r.spawn(new Location(null, hx + 0.5, hy + 1.0, hz + 0.5), Villager.class);
                } catch (IllegalArgumentException | NullPointerException ignored) {
                    // Safely skip if server implementation rejects null-world LimitedRegion spawn
                }
            }
        }

        // Optional windmill near village outskirts
        if (cfg.isVillageWindmills()) {
            int wx = cx + 18, wz = cz - 14;
            if (isBuildable(r, wx, wz, baseY, math, cfg)) {
                int wy = math.sampleHeight(wx, wz, cfg);
                carvePath(r, cx, cz, wx, wz, math, cfg, rnd);
                structureGenerator.buildWindmill(r, wx, wy, wz, StructureType.OLD_WINDMILL, cfg, rnd, snow);
            }
        }

        // Terraced farm with crops and composter workstation
        if (cfg.isVillageFields()) {
            int fx = cx - 15, fz = cz + 12;
            if (r.isInRegion(fx, baseY, fz)) {
                buildTerracedField(r, fx, fz, 5, 4, math, cfg);
            }
        }
    }

    private boolean isBuildable(LimitedRegion r, int x, int z, int refY, TerrainMath math, PluginConfig cfg) {
        if (!r.isInRegion(x, refY, z)) return false;
        int y = math.sampleHeight(x, z, cfg);
        return y > cfg.getSeaLevel() + 1 && Math.abs(y - refY) <= 8;
    }

    private void buildWellPlaza(LimitedRegion r, int cx, int y, int cz, Style style, boolean lanterns, boolean snow) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= 4.4) {
                    Material floor = (dx + dz) % 2 == 0 ? Material.COBBLESTONE : style.foundation;
                    setType(r, cx + dx, y - 1, cz + dz, floor);
                    setType(r, cx + dx, y, cz + dz, Material.AIR);
                }
            }
        }
        // Well rim & water
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    setType(r, cx, y - 1, cz, Material.WATER);
                    setType(r, cx, y - 2, cz, Material.WATER);
                    setType(r, cx, y, cz, Material.AIR);
                } else {
                    setType(r, cx + dx, y, cz + dz, style.foundation);
                }
            }
        }
        for (int dy = 1; dy <= 3; dy++) {
            setType(r, cx - 1, y + dy, cz - 1, Material.SPRUCE_FENCE);
            setType(r, cx + 1, y + dy, cz - 1, Material.SPRUCE_FENCE);
            setType(r, cx - 1, y + dy, cz + 1, Material.SPRUCE_FENCE);
            setType(r, cx + 1, y + dy, cz + 1, Material.SPRUCE_FENCE);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                setType(r, cx + dx, y + 4, cz + dz, Material.SPRUCE_SLAB);
                if (snow) setSnow(r, cx + dx, y + 5, cz + dz);
            }
        }
        // Village Bell beside plaza
        setType(r, cx + 3, y, cz + 1, Material.SPRUCE_FENCE);
        setType(r, cx + 3, y + 1, cz + 1, Material.BELL);
        if (lanterns) {
            placeLantern(r, cx, y + 3, cz, true);
            buildLampPost(r, cx + 4, y, cz);
            buildLampPost(r, cx - 4, y, cz);
        }
    }

    private void buildDetailedHouse(LimitedRegion r, int cx, int y, int cz, Style style,
                                    Material workstation, boolean snow, PluginConfig cfg, Random rnd) {
        int hx = 3, hz = 4;
        fillFoundation(r, cx, y, cz, hx + 1, hz + 1, style.foundation, Material.COBBLESTONE, rnd);

        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -hx; dx <= hx; dx++) {
                for (int dz = -hz; dz <= hz; dz++) {
                    boolean corner = Math.abs(dx) == hx && Math.abs(dz) == hz;
                    boolean wall = Math.abs(dx) == hx || Math.abs(dz) == hz;
                    if (corner) {
                        setType(r, cx + dx, y + dy, cz + dz, style.beam);
                    } else if (wall) {
                        if (dy == 1) {
                            setType(r, cx + dx, y + dy, cz + dz, style.foundation);
                        } else if (dy == 2 && (dx == 0 || dz == 0)) {
                            setType(r, cx + dx, y + dy, cz + dz, Material.GLASS_PANE);
                        } else {
                            setType(r, cx + dx, y + dy, cz + dz, style.wall);
                        }
                    } else {
                        setType(r, cx + dx, y + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }
        // Interior floor
        for (int dx = -hx + 1; dx < hx; dx++) {
            for (int dz = -hz + 1; dz < hz; dz++) {
                setType(r, cx + dx, y, cz + dz, Material.OAK_PLANKS);
            }
        }
        // Doorway & covered front porch
        setType(r, cx, y + 1, cz + hz, Material.AIR);
        setType(r, cx, y + 2, cz + hz, Material.AIR);
        for (int dx = -1; dx <= 1; dx++) {
            setType(r, cx + dx, y + 3, cz + hz + 1, Material.SPRUCE_SLAB);
            if (snow) setSnow(r, cx + dx, y + 4, cz + hz + 1);
        }
        placeLantern(r, cx + 1, y + 2, cz + hz + 1, true);

        // Shutters beside front windows
        placeShutter(r, cx - 1, y + 2, cz - hz - 1, style.shutter, BlockFace.NORTH);
        placeShutter(r, cx + 1, y + 2, cz - hz - 1, style.shutter, BlockFace.NORTH);

        // Overhanging pitched stair roof
        for (int step = 0; step <= hx + 1; step++) {
            int ry = y + 4 + step;
            for (int dz = -hz - 1; dz <= hz + 1; dz++) {
                placeStair(r, cx - (hx + 1 - step), ry, cz + dz, style.roofStair, BlockFace.EAST);
                placeStair(r, cx + (hx + 1 - step), ry, cz + dz, style.roofStair, BlockFace.WEST);
                if (snow && rnd.nextDouble() < 0.72) {
                    setSnow(r, cx - (hx + 1 - step), ry + 1, cz + dz);
                    setSnow(r, cx + (hx + 1 - step), ry + 1, cz + dz);
                }
            }
        }
        for (int dz = -hz - 1; dz <= hz + 1; dz++) {
            setType(r, cx, y + 4 + hx + 1, cz + dz, style.roofCap);
            if (snow) setSnow(r, cx, y + 4 + hx + 2, cz + dz);
        }

        // Stone chimney with cozy campfire
        for (int dy = 1; dy <= 8; dy++) {
            setType(r, cx - hx + 1, y + dy, cz - hz + 1, Material.COBBLESTONE);
        }
        setType(r, cx - hx + 1, y + 9, cz - hz + 1, Material.CAMPFIRE);

        // Real two-part bed, workstation (POI), lantern & chest
        placeBed(r, cx - 1, y + 1, cz - 2, Material.RED_BED, BlockFace.NORTH);
        setType(r, cx + 2, y + 1, cz - 2, workstation);
        placeLantern(r, cx, y + 4, cz, true);
        placeChest(r, cx + 1, y + 1, cz - 2, StructureType.VILLAGE_HOUSE, cfg, rnd);
    }

    private void buildBlacksmith(LimitedRegion r, int cx, int y, int cz, Style style,
                                 boolean snow, PluginConfig cfg, Random rnd) {
        fillFoundation(r, cx, y, cz, 4, 4, Material.COBBLESTONE, Material.DEEPSLATE, rnd);
        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                    boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    if (corner) setType(r, cx + dx, y + dy, cz + dz, Material.DEEPSLATE_BRICKS);
                    else if (wall && dz < 3) setType(r, cx + dx, y + dy, cz + dz, dy == 2 && dx == 0 ? Material.IRON_BARS : Material.COBBLESTONE);
                    else setType(r, cx + dx, y + dy, cz + dz, Material.AIR);
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                setType(r, cx + dx, y + 5, cz + dz, Material.DEEPSLATE_TILE_SLAB);
                if (snow && rnd.nextDouble() < 0.72) setSnow(r, cx + dx, y + 6, cz + dz);
            }
        }
        // Forge props & POIs
        setType(r, cx - 2, y + 1, cz - 2, Material.BLAST_FURNACE);
        setType(r, cx - 1, y + 1, cz - 2, Material.SMITHING_TABLE);
        setType(r, cx + 1, y + 1, cz - 2, Material.ANVIL);
        setType(r, cx + 2, y + 1, cz - 2, Material.LAVA_CAULDRON);
        setType(r, cx + 2, y + 1, cz + 1, Material.GRINDSTONE);
        placeChest(r, cx - 2, y + 1, cz + 1, StructureType.VILLAGE_BLACKSMITH, cfg, rnd);
    }

    private void buildBarn(LimitedRegion r, int cx, int y, int cz, Style style,
                           boolean snow, PluginConfig cfg, Random rnd) {
        fillFoundation(r, cx, y, cz, 4, 5, Material.COBBLESTONE, style.foundation, rnd);
        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 4;
                    boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 4;
                    if (corner) setType(r, cx + dx, y + dy, cz + dz, style.beam);
                    else if (wall) setType(r, cx + dx, y + dy, cz + dz, Material.SPRUCE_PLANKS);
                    else setType(r, cx + dx, y + dy, cz + dz, Material.AIR);
                }
            }
        }
        setType(r, cx, y + 1, cz + 4, Material.AIR);
        setType(r, cx, y + 2, cz + 4, Material.AIR);
        for (int step = 0; step <= 4; step++) {
            for (int dz = -5; dz <= 5; dz++) {
                placeStair(r, cx - (4 - step), y + 4 + step, cz + dz, style.roofStair, BlockFace.EAST);
                placeStair(r, cx + (4 - step), y + 4 + step, cz + dz, style.roofStair, BlockFace.WEST);
                if (snow && rnd.nextDouble() < 0.72) {
                    setSnow(r, cx - (4 - step), y + 5 + step, cz + dz);
                    setSnow(r, cx + (4 - step), y + 5 + step, cz + dz);
                }
            }
        }
        // Food storage inside barn
        setType(r, cx - 2, y + 1, cz - 2, Material.HAY_BLOCK);
        setType(r, cx - 2, y + 2, cz - 2, Material.HAY_BLOCK);
        setType(r, cx + 2, y + 1, cz - 2, Material.BARREL);
        setType(r, cx + 2, y + 1, cz - 1, Material.COMPOSTER);
        placeChest(r, cx, y + 1, cz - 3, StructureType.VILLAGE_BARN, cfg, rnd);
    }

    private void buildMarketStall(LimitedRegion r, int cx, int y, int cz, Style style,
                                  boolean snow, PluginConfig cfg, Random rnd) {
        for (int dx = -2; dx <= 2; dx++) {
            setType(r, cx + dx, y, cz, Material.SPRUCE_PLANKS);
        }
        for (int dy = 1; dy <= 3; dy++) {
            setType(r, cx - 2, y + dy, cz - 1, Material.SPRUCE_FENCE);
            setType(r, cx + 2, y + dy, cz - 1, Material.SPRUCE_FENCE);
            setType(r, cx - 2, y + dy, cz + 1, Material.SPRUCE_FENCE);
            setType(r, cx + 2, y + dy, cz + 1, Material.SPRUCE_FENCE);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setType(r, cx + dx, y + 3, cz + dz, (dx % 2 == 0) ? Material.RED_WOOL : Material.WHITE_WOOL);
                if (snow && rnd.nextDouble() < 0.7) setSnow(r, cx + dx, y + 4, cz + dz);
            }
        }
        setType(r, cx - 1, y + 1, cz, Material.BARREL);
        setType(r, cx + 1, y + 1, cz, Material.LECTERN);
        placeChest(r, cx, y + 1, cz - 1, StructureType.VILLAGE_MARKET, cfg, rnd);
    }

    private void buildTerracedField(LimitedRegion r, int cx, int cz, int rx, int rz, TerrainMath math, PluginConfig cfg) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                int x = cx + dx, z = cz + dz;
                int y = math.sampleHeight(x, z, cfg);
                if (!r.isInRegion(x, y, z) || y <= cfg.getSeaLevel()) continue;
                boolean edge = Math.abs(dx) == rx || Math.abs(dz) == rz;
                if (edge) {
                    setType(r, x, y, z, Material.COBBLESTONE_WALL);
                } else if (dx == 0 && dz == 0) {
                    setType(r, x, y - 1, z, Material.WATER);
                } else {
                    setType(r, x, y - 1, z, Material.FARMLAND);
                    Material crop = (dx + dz) % 3 == 0 ? Material.CARROTS : ((dx + dz) % 3 == 1 ? Material.POTATOES : Material.WHEAT);
                    setType(r, x, y, z, crop);
                }
            }
        }
        int cy = math.sampleHeight(cx + rx, cz, cfg);
        setType(r, cx + rx, cy, cz, Material.COMPOSTER);
    }

    private void carvePath(LimitedRegion r, int x0, int z0, int x1, int z1, TerrainMath math, PluginConfig cfg, Random rnd) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int px = (int) Math.round(x0 + (x1 - x0) * t + Math.sin(t * Math.PI * 2.0) * 1.2);
            int pz = (int) Math.round(z0 + (z1 - z0) * t);
            for (int dx = -1; dx <= 1; dx++) {
                int x = px + dx, z = pz;
                int y = math.sampleHeight(x, z, cfg);
                if (r.isInRegion(x, y - 1, z) && y > cfg.getSeaLevel()) {
                    setType(r, x, y - 1, z, rnd.nextDouble() < 0.7 ? Material.DIRT_PATH : Material.GRAVEL);
                    if (r.getType(x, y, z) == Material.SNOW) {
                        setType(r, x, y, z, Material.AIR);
                    }
                }
            }
        }
    }

    private void buildLampPost(LimitedRegion r, int x, int y, int z) {
        setType(r, x, y, z, Material.COBBLESTONE_WALL);
        setType(r, x, y + 1, z, Material.SPRUCE_FENCE);
        setType(r, x, y + 2, z, Material.SPRUCE_FENCE);
        setType(r, x, y + 3, z, Material.SPRUCE_FENCE);
        placeLantern(r, x, y + 4, z, false);
    }

    private void fillFoundation(LimitedRegion r, int cx, int baseY, int cz, int hx, int hz, Material a, Material b, Random rnd) {
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                for (int y = baseY - 1; y >= baseY - 7; y--) {
                    if (!r.isInRegion(cx + dx, y, cz + dz)) break;
                    if (r.getType(cx + dx, y, cz + dz).isSolid()) break;
                    r.setType(cx + dx, y, cz + dz, rnd.nextBoolean() ? a : b);
                }
            }
        }
    }

    private void placeBed(LimitedRegion r, int x, int y, int z, Material bedMat, BlockFace facing) {
        int hx = x + facing.getModX();
        int hz = z + facing.getModZ();
        if (!r.isInRegion(x, y, z) || !r.isInRegion(hx, y, hz)) return;

        BlockData foot = Bukkit.createBlockData(bedMat);
        if (foot instanceof Bed b) {
            b.setPart(Bed.Part.FOOT);
            b.setFacing(facing);
        }
        BlockData head = Bukkit.createBlockData(bedMat);
        if (head instanceof Bed b) {
            b.setPart(Bed.Part.HEAD);
            b.setFacing(facing);
        }
        r.setBlockData(x, y, z, foot);
        r.setBlockData(hx, y, hz, head);
    }

    private void placeChest(LimitedRegion r, int x, int y, int z, StructureType type, PluginConfig cfg, Random rnd) {
        if (!r.isInRegion(x, y, z)) return;
        r.setType(x, y, z, Material.CHEST);
        BlockState st = r.getBlockState(x, y, z);
        if (st instanceof Chest chest) {
            lootManager.fillInventory(chest.getBlockInventory(), type, cfg, rnd);
            chest.update(true, false);
        }
    }

    private void placeStair(LimitedRegion r, int x, int y, int z, Material stairMat, BlockFace facing) {
        if (!r.isInRegion(x, y, z)) return;
        BlockData data = Bukkit.createBlockData(stairMat);
        if (data instanceof Stairs s) {
            s.setFacing(facing);
            s.setHalf(Stairs.Half.BOTTOM);
        }
        r.setBlockData(x, y, z, data);
    }

    private void placeShutter(LimitedRegion r, int x, int y, int z, Material trapMat, BlockFace facing) {
        if (!r.isInRegion(x, y, z)) return;
        BlockData data = Bukkit.createBlockData(trapMat);
        if (data instanceof TrapDoor td) {
            td.setFacing(facing);
            td.setOpen(true);
        }
        r.setBlockData(x, y, z, data);
    }

    private void placeLantern(LimitedRegion r, int x, int y, int z, boolean hanging) {
        if (!r.isInRegion(x, y, z)) return;
        BlockData data = Bukkit.createBlockData(Material.LANTERN);
        if (data instanceof Lantern l) l.setHanging(hanging);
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

    private void setType(LimitedRegion r, int x, int y, int z, Material m) {
        if (!r.isInRegion(x, y, z)) return;
        r.setType(x, y, z, m);
    }

    private static Material pickWorkstation(int index) {
        return switch (index % 6) {
            case 0 -> Material.CARTOGRAPHY_TABLE;
            case 1 -> Material.FLETCHING_TABLE;
            case 2 -> Material.LOOM;
            case 3 -> Material.BARREL;
            case 4 -> Material.COMPOSTER;
            default -> Material.LECTERN;
        };
    }
}
