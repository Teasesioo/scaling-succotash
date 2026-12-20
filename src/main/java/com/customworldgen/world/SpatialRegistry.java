package com.customworldgen.world;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe spatial registry storing reserved footprints (villages, structures, huts) so trees
 * never spawn inside buildings and structures never collide with one another.
 */
public final class SpatialRegistry {

    public record Footprint(int minX, int minZ, int maxX, int maxZ, String kind) {
        public boolean contains(int x, int z, int padding) {
            return x >= minX - padding && x <= maxX + padding
                    && z >= minZ - padding && z <= maxZ + padding;
        }

        public boolean intersects(int oMinX, int oMinZ, int oMaxX, int oMaxZ, int padding) {
            return !(oMaxX + padding < minX || oMinX - padding > maxX
                    || oMaxZ + padding < minZ || oMinZ - padding > maxZ);
        }
    }

    private static final int CELL_SHIFT = 6; // 64x64 block spatial bucket
    private final ConcurrentHashMap<Long, ConcurrentHashMap<Long, Set<Footprint>>> worldBuckets = new ConcurrentHashMap<>();

    public void register(long worldSeed, Footprint fp) {
        ConcurrentHashMap<Long, Set<Footprint>> buckets = worldBuckets.computeIfAbsent(worldSeed, k -> new ConcurrentHashMap<>());
        int cMinX = fp.minX() >> CELL_SHIFT;
        int cMaxX = fp.maxX() >> CELL_SHIFT;
        int cMinZ = fp.minZ() >> CELL_SHIFT;
        int cMaxZ = fp.maxZ() >> CELL_SHIFT;

        for (int cx = cMinX; cx <= cMaxX; cx++) {
            for (int cz = cMinZ; cz <= cMaxZ; cz++) {
                long key = pack(cx, cz);
                buckets.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet()).add(fp);
            }
        }
    }

    public boolean isBlocked(long worldSeed, int x, int z, int padding) {
        ConcurrentHashMap<Long, Set<Footprint>> buckets = worldBuckets.get(worldSeed);
        if (buckets == null) {
            return false;
        }
        int cx = x >> CELL_SHIFT;
        int cz = z >> CELL_SHIFT;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Set<Footprint> set = buckets.get(pack(cx + dx, cz + dz));
                if (set == null) continue;
                for (Footprint fp : set) {
                    if (fp.contains(x, z, padding)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean intersectsAny(long worldSeed, int minX, int minZ, int maxX, int maxZ, int padding) {
        ConcurrentHashMap<Long, Set<Footprint>> buckets = worldBuckets.get(worldSeed);
        if (buckets == null) {
            return false;
        }
        int cMinX = (minX - padding) >> CELL_SHIFT;
        int cMaxX = (maxX + padding) >> CELL_SHIFT;
        int cMinZ = (minZ - padding) >> CELL_SHIFT;
        int cMaxZ = (maxZ + padding) >> CELL_SHIFT;
        for (int cx = cMinX; cx <= cMaxX; cx++) {
            for (int cz = cMinZ; cz <= cMaxZ; cz++) {
                Set<Footprint> set = buckets.get(pack(cx, cz));
                if (set == null) continue;
                for (Footprint fp : set) {
                    if (fp.intersects(minX, minZ, maxX, maxZ, padding)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void clear(long worldSeed) {
        worldBuckets.remove(worldSeed);
    }

    public void clearAll() {
        worldBuckets.clear();
    }

    private static long pack(int x, int z) {
        return (((long) x) << 32) ^ (z & 0xFFFFFFFFL);
    }
}
