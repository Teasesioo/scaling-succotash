package com.customworldgen.tree;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.Snow;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

/**
 * Procedural builder for organic, asymmetric, multi-textured trees inspired by the reference pack.
 *
 * BUGFIXES:
 * - Always anchors roots solidly into the ground (y - 1) so trees never float on slopes.
 * - Sets Leaves.setPersistent(true) on every placed leaf block so foliage never decays on reload.
 * - Removes unstable floating plants/carpets placed on top of leaves.
 */
public final class TreeGenerator {

    private static final BlockFace[] CARDINALS = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private TreeGenerator() {}

    public static void generate(LimitedRegion region, int x, int y, int z, TreeStyle style, Random random, boolean snowOnLeaves) {
        if (!canSupportTree(region, x, y - 1, z)) {
            return;
        }
        // Solid anchor block directly beneath trunk base so roots never float
        anchorDown(region, x, y - 1, z, Material.DIRT);

        switch (style) {
            case TALL_NARROW_SPRUCE -> buildTallNarrowSpruce(region, x, y, z, random, snowOnLeaves);
            case WIDE_LOW_SPRUCE -> buildWideLowSpruce(region, x, y, z, random, snowOnLeaves);
            case GNARLED_SPRUCE -> buildGnarledSpruce(region, x, y, z, random, snowOnLeaves);
            case SPARSE_ASYMMETRIC_SPRUCE -> buildSparseAsymmetricSpruce(region, x, y, z, random, snowOnLeaves);
            case SLENDER_MOTTLED_SPRUCE -> buildSlenderMottledSpruce(region, x, y, z, random, snowOnLeaves);
            case DETAILED_BIRCH -> buildDetailedBirch(region, x, y, z, random, snowOnLeaves);
            case CURVED_BRANCHING_BIRCH -> buildCurvedBranchingBirch(region, x, y, z, random, snowOnLeaves);
            case BROAD_CANOPY_BIRCH -> buildBroadCanopyBirch(region, x, y, z, random, snowOnLeaves);
            case SAKURA_COMPACT -> buildSakuraCompact(region, x, y, z, random, snowOnLeaves);
            case SAKURA_CURVED -> buildSakuraCurved(region, x, y, z, random, snowOnLeaves);
            case SAKURA_TALL_TIERED -> buildSakuraTallTiered(region, x, y, z, random, snowOnLeaves);
            case AUTUMN_SWEEPING -> buildAutumnSweeping(region, x, y, z, random, snowOnLeaves);
            case DECORATIVE_ORGANIC -> buildDecorativeOrganic(region, x, y, z, random, snowOnLeaves);
            case TWIN_TRUNK_ORGANIC -> buildTwinTrunkOrganic(region, x, y, z, random, snowOnLeaves);
        }
    }

    private static void buildTallNarrowSpruce(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 20 + rnd.nextInt(9);
        Material[] trunkPalette = {Material.SPRUCE_LOG, Material.DARK_OAK_LOG, Material.STRIPPED_SPRUCE_LOG};

        for (int dy = 0; dy < 4; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    if (Math.abs(dx) + Math.abs(dz) == 1 && rnd.nextDouble() < (0.85 - dy * 0.2)) {
                        setLog(r, x + dx, y + dy, z + dz, pick(rnd, trunkPalette));
                        if (dy == 0) anchorDown(r, x + dx, y - 1, z + dz, Material.DIRT);
                    }
                }
            }
        }
        for (int dy = 0; dy < height; dy++) {
            setLog(r, x, y + dy, z, dy < height / 2 ? pick(rnd, trunkPalette) : Material.SPRUCE_LOG);
        }
        int bareStart = 5 + rnd.nextInt(3);
        int crownStart = height - (9 + rnd.nextInt(4));
        for (int dy = bareStart; dy < crownStart; dy += 2 + rnd.nextInt(2)) {
            int count = 1 + rnd.nextInt(3);
            for (int i = 0; i < count; i++) {
                BlockFace face = CARDINALS[rnd.nextInt(4)];
                int len = 1 + rnd.nextInt(3);
                for (int s = 1; s <= len; s++) {
                    int bx = x + face.getModX() * s;
                    int bz = z + face.getModZ() * s;
                    setIfAir(r, bx, y + dy, bz, s == len && rnd.nextBoolean() ? Material.SPRUCE_SLAB : Material.SPRUCE_FENCE);
                }
            }
        }
        Material[] leaves = {Material.SPRUCE_LEAVES, Material.DARK_OAK_LEAVES, Material.AZALEA_LEAVES};
        for (int dy = crownStart; dy <= height + 2; dy++) {
            double progress = (double) (dy - crownStart) / (height + 2 - crownStart);
            int radius = Math.max(1, (int) Math.round((1.0 - progress) * 3.6 + (rnd.nextDouble() - 0.35)));
            if (dy == crownStart + 1 || dy == crownStart + 4) {
                radius = Math.min(4, radius + 1);
            }
            placeOrganicDisk(r, x, y + dy, z, radius, 0.75, leaves, rnd, snow && progress > 0.35);
        }
        setLeaf(r, x, y + height + 3, z, Material.SPRUCE_LEAVES, snow);
    }

    private static void buildWideLowSpruce(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 10 + rnd.nextInt(5);
        for (int dy = 0; dy < height; dy++) {
            setLog(r, x, y + dy, z, Material.SPRUCE_LOG);
        }
        Material[] leaves = {Material.SPRUCE_LEAVES, Material.DARK_OAK_LEAVES};
        for (int dy = 2; dy <= height + 1; dy++) {
            double progress = (double) (dy - 2) / (height - 1);
            int radius = (int) Math.ceil((1.0 - progress) * 4.0);
            if (dy % 2 == 1 && radius > 1) radius--;
            placeOrganicDisk(r, x, y + dy, z, Math.max(0, radius), 0.78, leaves, rnd, snow);
        }
        setLeaf(r, x, y + height + 2, z, Material.SPRUCE_LEAVES, snow);
    }

    private static void buildGnarledSpruce(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 14 + rnd.nextInt(5);
        int dirX = rnd.nextBoolean() ? 1 : -1;
        int dirZ = rnd.nextInt(3) - 1;
        int cx = x, cz = z;
        Material[] leaves = {Material.SPRUCE_LEAVES, Material.AZALEA_LEAVES};
        for (int dy = 0; dy < height; dy++) {
            setLog(r, cx, y + dy, cz, rnd.nextInt(4) == 0 ? Material.DARK_OAK_LOG : Material.SPRUCE_LOG);
            if (dy > 3 && rnd.nextDouble() < 0.24) {
                cx = clampOffset(x, cx + dirX, 3);
                if (rnd.nextBoolean()) cz = clampOffset(z, cz + dirZ, 3);
            }
            if (dy >= 5 && dy % 2 == 0) {
                int rad = Math.max(1, (int) Math.round((1.0 - (double) dy / height) * 3.2));
                placeOrganicDisk(r, cx, y + dy, cz, rad, 0.70, leaves, rnd, snow);
            }
        }
        setLeaf(r, cx, y + height, cz, Material.SPRUCE_LEAVES, snow);
    }

    private static void buildSparseAsymmetricSpruce(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 16 + rnd.nextInt(6);
        for (int dy = 0; dy < height; dy++) {
            setLog(r, x, y + dy, z, Material.SPRUCE_LOG);
            if (dy >= 6 && dy < height - 1 && dy % 2 == 1) {
                BlockFace face = CARDINALS[rnd.nextInt(4)];
                int len = 1 + rnd.nextInt(Math.max(1, (height - dy) / 4));
                for (int s = 1; s <= len; s++) {
                    int bx = x + face.getModX() * s;
                    int bz = z + face.getModZ() * s;
                    setLeaf(r, bx, y + dy, bz, Material.SPRUCE_LEAVES, snow);
                    if (s == len && rnd.nextDouble() < 0.40) {
                        placeHanging(r, bx, y + dy - 1, bz, 1 + rnd.nextInt(2), Material.PALE_HANGING_MOSS);
                    }
                }
            }
        }
        placeOrganicDisk(r, x, y + height, z, 1, 0.88, new Material[]{Material.SPRUCE_LEAVES, Material.AZALEA_LEAVES}, rnd, snow);
    }

    private static void buildSlenderMottledSpruce(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 18 + rnd.nextInt(7);
        Material[] mottled = {Material.ACACIA_LOG, Material.TUFF, Material.SPRUCE_LOG};
        for (int dy = 0; dy < height; dy++) {
            setLog(r, x, y + dy, z, dy < 6 ? pick(rnd, mottled) : Material.SPRUCE_LOG);
        }
        for (BlockFace f : CARDINALS) {
            if (rnd.nextBoolean()) {
                setLog(r, x + f.getModX(), y, z + f.getModZ(), Material.COBBLESTONE_WALL);
                anchorDown(r, x + f.getModX(), y - 1, z + f.getModZ(), Material.STONE);
            }
        }
        Material[] leaves = {Material.SPRUCE_LEAVES, Material.OAK_LEAVES, Material.AZALEA_LEAVES};
        for (int dy = 6; dy < height; dy += 2) {
            double progress = (double) (dy - 6) / (height - 6);
            int maxLen = Math.max(1, (int) Math.round((1.0 - progress) * 3.2));
            int branches = 2 + rnd.nextInt(2);
            for (int i = 0; i < branches; i++) {
                BlockFace f = CARDINALS[rnd.nextInt(4)];
                for (int s = 1; s <= maxLen; s++) {
                    int bx = x + f.getModX() * s;
                    int bz = z + f.getModZ() * s;
                    if (s == 1) setIfAir(r, bx, y + dy, bz, Material.SPRUCE_FENCE);
                    setLeaf(r, bx, y + dy, bz, pick(rnd, leaves), snow);
                    if (rnd.nextDouble() < 0.30) {
                        setLeaf(r, bx + f.getModZ(), y + dy, bz + f.getModX(), pick(rnd, leaves), snow);
                    }
                    if (s == maxLen && rnd.nextDouble() < 0.42) {
                        placeHanging(r, bx, y + dy - 1, bz, 1 + rnd.nextInt(2), Material.PALE_HANGING_MOSS);
                    }
                }
            }
        }
        setLeaf(r, x, y + height, z, Material.AZALEA_LEAVES, snow);
    }

    private static void buildDetailedBirch(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 11 + rnd.nextInt(4);
        Material[] baseMat = {Material.BIRCH_LOG, Material.DIORITE, Material.CALCITE};

        for (BlockFace f : CARDINALS) {
            setLog(r, x + f.getModX(), y, z + f.getModZ(), pick(rnd, baseMat));
            anchorDown(r, x + f.getModX(), y - 1, z + f.getModZ(), Material.DIRT);
        }
        int cx = x, cz = z;
        for (int dy = 0; dy < height; dy++) {
            Material m = dy < 3 ? pick(rnd, baseMat) : Material.BIRCH_LOG;
            setLog(r, cx, y + dy, cz, m);
            if (dy == 4 && rnd.nextDouble() < 0.55) {
                cx = clampOffset(x, cx + rnd.nextInt(3) - 1, 2);
                cz = clampOffset(z, cz + rnd.nextInt(3) - 1, 2);
            }
        }
        int branchCount = 3 + rnd.nextInt(2);
        Material[] leaves = {Material.BIRCH_LEAVES, Material.OAK_LEAVES, Material.AZALEA_LEAVES};
        for (int i = 0; i < branchCount; i++) {
            double angle = (Math.PI * 2.0 / branchCount) * i + (rnd.nextDouble() - 0.5) * 0.6;
            int startY = 5 + rnd.nextInt(Math.max(1, height - 6));
            int len = 2 + rnd.nextInt(2);
            int bx = cx, bz = cz, by = y + startY;
            for (int s = 1; s <= len; s++) {
                bx = cx + (int) Math.round(Math.cos(angle) * s);
                bz = cz + (int) Math.round(Math.sin(angle) * s);
                if (s % 2 == 1) by++;
                setLog(r, bx, by, bz, Material.BIRCH_LOG);
            }
            placeFlatPad(r, bx, by + 1, bz, 2 + rnd.nextInt(2), leaves, rnd, snow);
        }
        placeFlatPad(r, cx, y + height, cz, 3, leaves, rnd, snow);
    }

    private static void buildCurvedBranchingBirch(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 10 + rnd.nextInt(4);
        int leanX = rnd.nextBoolean() ? 1 : -1;
        int leanZ = rnd.nextInt(3) - 1;
        int cx = x, cz = z;
        for (int dy = 0; dy < height; dy++) {
            setLog(r, cx, y + dy, cz, dy < 2 ? Material.DIORITE : Material.BIRCH_LOG);
            if (dy >= 2 && rnd.nextDouble() < 0.30) {
                cx = clampOffset(x, cx + leanX, 3);
                cz = clampOffset(z, cz + leanZ, 2);
            }
        }
        Material[] leaves = {Material.BIRCH_LEAVES, Material.PALE_OAK_LEAVES};
        placeFlatPad(r, cx, y + height, cz, 3, leaves, rnd, snow);
        placeFlatPad(r, clampOffset(x, cx - leanX * 2, 3), y + height - 2, cz, 2, leaves, rnd, snow);
    }

    private static void buildBroadCanopyBirch(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 9 + rnd.nextInt(4);
        for (int dy = 0; dy < height; dy++) {
            setLog(r, x, y + dy, z, dy < 2 ? Material.CALCITE : Material.BIRCH_LOG);
        }
        Material[] leaves = {Material.BIRCH_LEAVES, Material.OAK_LEAVES};
        for (int dy = height - 2; dy <= height + 2; dy++) {
            int rad = dy == height ? 4 : (dy == height + 2 ? 2 : 3);
            placeOrganicDisk(r, x, y + dy, z, rad, 0.80, leaves, rnd, snow && dy >= height);
        }
    }

    private static void buildSakuraCompact(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 6 + rnd.nextInt(3);
        for (int dy = 0; dy < height; dy++) {
            setLog(r, x, y + dy, z, Material.CHERRY_LOG);
        }
        Material[] petals = {Material.CHERRY_LEAVES};
        for (int dy = height - 2; dy <= height + 1; dy++) {
            placeOrganicDisk(r, x, y + dy, z, dy == height + 1 ? 1 : 2 + rnd.nextInt(2), 0.82, petals, rnd, snow && dy >= height);
        }
    }

    private static void buildSakuraCurved(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 8 + rnd.nextInt(3);
        int dirX = rnd.nextBoolean() ? 1 : -1;
        int cx = x, cz = z;
        for (int dy = 0; dy < height; dy++) {
            setLog(r, cx, y + dy, cz, Material.CHERRY_LOG);
            if (dy == 2 || dy == 4 || dy == 6) cx = clampOffset(x, cx + dirX, 3);
        }
        Material[] petals = {Material.CHERRY_LEAVES};
        placeFlatPad(r, cx, y + height, cz, 3, petals, rnd, snow);
        placeFlatPad(r, clampOffset(x, cx - dirX * 2, 3), y + height - 1, cz + (rnd.nextBoolean() ? 1 : -1), 2, petals, rnd, snow);
    }

    private static void buildSakuraTallTiered(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 13 + rnd.nextInt(4);
        for (int dy = 0; dy < height; dy++) {
            setLog(r, x, y + dy, z, Material.CHERRY_LOG);
        }
        Material[] petals = {Material.CHERRY_LEAVES};
        for (int dy = 5; dy <= height + 1; dy += 3) {
            int ox = rnd.nextInt(3) - 1;
            int oz = rnd.nextInt(3) - 1;
            int rad = dy >= height ? 2 : 3;
            placeFlatPad(r, x + ox, y + dy, z + oz, rad, petals, rnd, snow);
        }
    }

    private static void buildAutumnSweeping(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 9 + rnd.nextInt(4);
        int dirX = rnd.nextBoolean() ? 1 : -1;
        int dirZ = rnd.nextInt(3) - 1;
        int cx = x, cz = z;
        for (int dy = 0; dy < height; dy++) {
            setLog(r, cx, y + dy, cz, rnd.nextInt(3) == 0 ? Material.TUFF : Material.ACACIA_LOG);
            if (dy >= 2 && dy % 2 == 0) {
                cx = clampOffset(x, cx + dirX, 3);
                if (rnd.nextBoolean()) cz = clampOffset(z, cz + dirZ, 2);
            }
        }
        Material[] autumnLeaves = {Material.ORANGE_TERRACOTTA, Material.ORANGE_WOOL, Material.ACACIA_LEAVES, Material.OAK_LEAVES};
        placeFlatPad(r, cx, y + height, cz, 3, autumnLeaves, rnd, snow);
        placeFlatPad(r, clampOffset(x, cx - dirX * 2, 3), y + height - 2, cz, 2, autumnLeaves, rnd, snow);
        for (int i = 0; i < 3; i++) {
            int vx = cx + rnd.nextInt(5) - 2;
            int vz = cz + rnd.nextInt(5) - 2;
            placeHanging(r, vx, y + height - 1, vz, 2 + rnd.nextInt(3), Material.VINE);
        }
    }

    private static void buildDecorativeOrganic(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        int height = 13 + rnd.nextInt(5);
        Material[] trunk = {Material.SPRUCE_LOG, Material.GRANITE, Material.DARK_OAK_LOG};
        int cx = x, cz = z;
        for (int dy = 0; dy < height; dy++) {
            setLog(r, cx, y + dy, cz, pick(rnd, trunk));
            if (dy > 4 && rnd.nextDouble() < 0.25) {
                cx = clampOffset(x, cx + rnd.nextInt(3) - 1, 2);
            }
        }
        Material[] foliage = {Material.AZALEA_LEAVES, Material.OAK_LEAVES};
        for (int i = 0; i < 3; i++) {
            int py = y + 5 + i * 3 + rnd.nextInt(2);
            int ox = cx + rnd.nextInt(3) - 1;
            int oz = cz + rnd.nextInt(3) - 1;
            placeOrganicDisk(r, ox, py, oz, 2, 0.65, foliage, rnd, snow && i >= 1);
            placeHanging(r, ox, py - 1, oz, 1 + rnd.nextInt(2), Material.VINE);
        }
    }

    private static void buildTwinTrunkOrganic(LimitedRegion r, int x, int y, int z, Random rnd, boolean snow) {
        Material[] trunk = {Material.DARK_OAK_LOG, Material.SPRUCE_LOG, Material.GRANITE};
        Material[] foliage = {Material.OAK_LEAVES, Material.AZALEA_LEAVES};
        int[] offsets = {-1, 1};
        for (int off : offsets) {
            int cx = x + off;
            int cz = z + rnd.nextInt(2);
            anchorDown(r, cx, y - 1, cz, Material.DIRT);
            int h = 8 + rnd.nextInt(4);
            for (int dy = 0; dy < h; dy++) {
                setLog(r, cx, y + dy, cz, pick(rnd, trunk));
                if (dy == 3) cx += off;
                if (dy == 6 && rnd.nextBoolean()) cx -= off;
            }
            placeOrganicDisk(r, cx, y + h, cz, 2 + rnd.nextInt(2), 0.68, foliage, rnd, snow);
            placeOrganicDisk(r, cx, y + h - 3, cz, 2, 0.58, foliage, rnd, false);
        }
    }

    private static void placeOrganicDisk(LimitedRegion r, int cx, int y, int cz, int radius, double fillChance,
                                         Material[] palette, Random rnd, boolean snow) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= radius + 0.35 && (dist < radius - 0.2 || rnd.nextDouble() < fillChance)) {
                    setLeaf(r, cx + dx, y, cz + dz, pick(rnd, palette), snow && rnd.nextDouble() < 0.72);
                }
            }
        }
    }

    private static void placeFlatPad(LimitedRegion r, int cx, int y, int cz, int radius,
                                     Material[] palette, Random rnd, boolean snow) {
        placeOrganicDisk(r, cx, y, cz, radius, 0.78, palette, rnd, snow);
        if (radius >= 2) {
            placeOrganicDisk(r, cx, y + 1, cz, Math.max(1, radius - 1), 0.58, palette, rnd, snow);
        }
    }

    private static void placeHanging(LimitedRegion r, int x, int startY, int z, int length, Material mat) {
        for (int i = 0; i < length; i++) {
            int y = startY - i;
            if (!r.isInRegion(x, y, z)) return;
            if (r.getType(x, y, z).isAir()) {
                r.setType(x, y, z, mat);
            } else {
                return;
            }
        }
    }

    private static void anchorDown(LimitedRegion r, int x, int startY, int z, Material mat) {
        for (int i = 0; i < 4; i++) {
            int y = startY - i;
            if (!r.isInRegion(x, y, z)) return;
            Material m = r.getType(x, y, z);
            if (m.isAir() || m == Material.SNOW || m == Material.SHORT_GRASS) {
                r.setType(x, y, z, mat);
            } else {
                return;
            }
        }
    }

    private static boolean canSupportTree(LimitedRegion r, int x, int y, int z) {
        if (!r.isInRegion(x, y, z)) return false;
        Material m = r.getType(x, y, z);
        return m == Material.GRASS_BLOCK || m == Material.SNOW_BLOCK || m == Material.DIRT
                || m == Material.COARSE_DIRT || m == Material.PODZOL || m == Material.MOSS_BLOCK
                || m == Material.TERRACOTTA || m == Material.ORANGE_TERRACOTTA
                || m == Material.STONE || m == Material.TUFF || m == Material.ANDESITE;
    }

    private static void setLog(LimitedRegion r, int x, int y, int z, Material m) {
        if (!r.isInRegion(x, y, z)) return;
        Material cur = r.getType(x, y, z);
        if (cur.isAir() || cur == Material.SNOW || cur == Material.SHORT_GRASS || cur == Material.FERN || isLeaf(cur)) {
            r.setType(x, y, z, m);
        }
    }

    private static void setIfAir(LimitedRegion r, int x, int y, int z, Material m) {
        if (!r.isInRegion(x, y, z)) return;
        if (r.getType(x, y, z).isAir()) {
            r.setType(x, y, z, m);
        }
    }

    private static void setLeaf(LimitedRegion r, int x, int y, int z, Material m, boolean snowCap) {
        if (!r.isInRegion(x, y, z)) return;
        Material cur = r.getType(x, y, z);
        if (cur.isAir() || cur == Material.SNOW || cur == Material.SHORT_GRASS) {
            BlockData data = Bukkit.createBlockData(m);
            if (data instanceof Leaves leaves) {
                leaves.setPersistent(true);
            }
            r.setBlockData(x, y, z, data);
            if (snowCap && r.isInRegion(x, y + 1, z) && r.getType(x, y + 1, z).isAir()) {
                BlockData snowData = Bukkit.createBlockData(Material.SNOW);
                if (snowData instanceof Snow snow) {
                    snow.setLayers(1);
                }
                r.setBlockData(x, y + 1, z, snowData);
            }
        }
    }

    private static int clampOffset(int origin, int val, int maxOffset) {
        return Math.max(origin - maxOffset, Math.min(origin + maxOffset, val));
    }

    private static boolean isLeaf(Material m) {
        return m.name().endsWith("_LEAVES");
    }

    private static Material pick(Random rnd, Material[] arr) {
        return arr[rnd.nextInt(arr.length)];
    }
}
