package com.customworldgen.noise;

import com.customworldgen.config.PluginConfig;
import com.customworldgen.world.WorldThemeBiome;

/**
 * Computes terrain height, slope, rivers, rocky coasts, plateaus, dramatic ridges, and
 * WorldThemeBiome deterministically from world seed and (x, z) coordinates.
 */
public final class TerrainMath {

    private final FastNoise continentNoise;
    private final FastNoise ridgeNoise;
    private final FastNoise detailNoise;
    private final FastNoise riverNoise;
    private final FastNoise biomeTempNoise;
    private final FastNoise biomeHumidNoise;
    private final FastNoise warpNoise;
    private final FastNoise caveNoise;

    public TerrainMath(long seed) {
        this.continentNoise = new FastNoise(seed ^ 0x1A2B3C4DL);
        this.ridgeNoise = new FastNoise(seed ^ 0x5E6F7A8BL);
        this.detailNoise = new FastNoise(seed ^ 0x9C8D7E6FL);
        this.riverNoise = new FastNoise(seed ^ 0x33445566L);
        this.biomeTempNoise = new FastNoise(seed ^ 0x778899AAL);
        this.biomeHumidNoise = new FastNoise(seed ^ 0xBBCDEEFFL);
        this.warpNoise = new FastNoise(seed ^ 0x13579BDFL);
        this.caveNoise = new FastNoise(seed ^ 0x2468ACE0L);
    }

    public record ColumnSample(int height, WorldThemeBiome biome, double continentalness, double ridge, double riverMask, boolean rockyCoast) {}

    public ColumnSample sample(int x, int z, PluginConfig cfg) {
        double cScale = cfg.getContinentScale();
        double rScale = cfg.getRidgeScale();

        // Subtle domain warp for organic sweeping valleys and ridges
        double wx = x + warpNoise.fbm2D(x * 0.0022, z * 0.0022, 3, 2.0, 0.5) * 48.0;
        double wz = z + warpNoise.fbm2D((x + 1371) * 0.0022, (z - 913) * 0.0022, 3, 2.0, 0.5) * 48.0;

        double cont = continentNoise.fbm2D(wx * cScale, wz * cScale, 4, 2.05, 0.52);
        double detail = detailNoise.fbm2D(wx * 0.009, wz * 0.009, 4, 2.0, 0.48);
        double micro = detailNoise.noise2D(x * 0.035, z * 0.035);

        // Ridge & alpine mountain shape
        double ridgeRaw = ridgeNoise.ridged2D(wx * rScale, wz * rScale, 5, 2.12, 0.52);
        double sharpRidge = Math.pow(FastNoise.clamp(ridgeRaw, 0.0, 1.0), 1.65 + (1.4 - FastNoise.clamp(cfg.getCliffSharpness(), 0.2, 1.4)) * 0.5);

        // Secondary peak spires (inspired by dramatic pointed mountain silhouettes)
        double spireRaw = ridgeNoise.ridged2D((wx + 5000) * (rScale * 1.45), (wz - 3200) * (rScale * 1.45), 3, 2.2, 0.5);
        double spires = Math.pow(FastNoise.clamp(spireRaw, 0.0, 1.0), 2.4);

        // Plateau / terrace modulation
        double plateauMask = FastNoise.smoothstep(0.18, 0.55, continentNoise.fbm2D((wx - 2200) * 0.0014, (wz + 1900) * 0.0014, 3, 2.0, 0.5));
        double humidity = biomeHumidNoise.fbm2D(wx * 0.0011, wz * 0.0011, 3, 2.0, 0.5);
        double temp = biomeTempNoise.fbm2D((wx + 4100) * 0.0011, (wz - 2700) * 0.0011, 3, 2.0, 0.5);

        // River network
        double riverMask = 0.0;
        if (cfg.isRiversAndIslands()) {
            double rVal = Math.abs(riverNoise.fbm2D(wx * 0.00135, wz * 0.00135, 3, 2.0, 0.5));
            riverMask = 1.0 - FastNoise.smoothstep(0.018, 0.072, rVal);
        }

        int sea = cfg.getSeaLevel();
        int base = cfg.getBaseHeight();
        double landHeight = base;

        // Ocean, islands & coastline
        boolean rockyCoast = false;
        if (cont < -0.18) {
            double depth = FastNoise.smoothstep(-0.18, -0.58, cont);
            double islandBump = 0.0;
            if (cfg.isRiversAndIslands()) {
                double islandNoise = detailNoise.ridged2D((wx + 9123) * 0.006, (wz + 4411) * 0.006, 3, 2.0, 0.5);
                if (islandNoise > 0.72) {
                    islandBump = (islandNoise - 0.72) * 85.0;
                }
            }
            landHeight = sea - 18.0 * depth + detail * 5.0 + islandBump;
        } else {
            double landFactor = FastNoise.smoothstep(-0.18, 0.25, cont);

            // Rolling hills and valleys
            double hills = detail * 14.0 + micro * 2.2;

            // Scale mountains up dramatically as continentalness rises
            double mountainMask = FastNoise.smoothstep(-0.02, 0.52, cont) * FastNoise.smoothstep(0.28, 0.78, ridgeRaw);
            double mountainAmp = (68.0 * sharpRidge + 34.0 * spires) * cfg.getMountainScale() * mountainMask;

            // Stepped plateaus in mid elevations
            double plateauLift = plateauMask * FastNoise.smoothstep(0.05, 0.35, cont) * (1.0 - mountainMask) * 16.0;
            if (plateauLift > 4.0) {
                double steps = 6.0;
                plateauLift = Math.floor(plateauLift / steps) * steps + (plateauLift % steps) * 0.28;
            }

            // Sharp coastal cliffs on high-ridge shorelines
            double coastBoost = 0.0;
            if (cfg.isRockyCoastlines() && cont < 0.08 && ridgeRaw > 0.50) {
                rockyCoast = true;
                coastBoost = FastNoise.smoothstep(-0.12, 0.08, cont) * 28.0 * FastNoise.smoothstep(0.45, 0.85, ridgeRaw);
            }

            double target = sea + (base - sea + hills + plateauLift + mountainAmp + coastBoost) * landFactor;
            landHeight = FastNoise.lerp(sea - 1.5, target, FastNoise.smoothstep(-0.18, -0.02, cont));

            // Carve winding river valleys (never under ocean)
            if (riverMask > 0.01 && cont > -0.05) {
                double riverFloor = sea - 3.5 + micro * 0.8;
                landHeight = FastNoise.lerp(landHeight, riverFloor, riverMask * 0.92);
            }
        }

        // Canyon/gorge carving in mountain zones
        if (landHeight > base + 12 && cfg.getCliffSharpness() > 0.3) {
            double gorge = Math.abs(detailNoise.noise2D((wx - 8000) * 0.0045, (wz + 6000) * 0.0045));
            if (gorge < 0.065) {
                double carve = (1.0 - gorge / 0.065) * 18.0 * cfg.getCliffSharpness();
                landHeight -= carve;
            }
        }

        int finalY = (int) Math.round(FastNoise.clamp(landHeight, 12.0, cfg.getMaxHeight()));
        WorldThemeBiome biome = resolveBiome(finalY, sea, cont, ridgeRaw, riverMask, temp, humidity, rockyCoast);

        return new ColumnSample(finalY, biome, cont, ridgeRaw, riverMask, rockyCoast);
    }

    public int sampleHeight(int x, int z, PluginConfig cfg) {
        return sample(x, z, cfg).height();
    }

    public int sampleSlope(int x, int z, PluginConfig cfg) {
        int h0 = sampleHeight(x, z, cfg);
        int h1 = sampleHeight(x + 2, z, cfg);
        int h2 = sampleHeight(x - 2, z, cfg);
        int h3 = sampleHeight(x, z + 2, cfg);
        int h4 = sampleHeight(x, z - 2, cfg);
        int maxDiff = Math.max(Math.abs(h0 - h1), Math.abs(h0 - h2));
        maxDiff = Math.max(maxDiff, Math.abs(h0 - h3));
        maxDiff = Math.max(maxDiff, Math.abs(h0 - h4));
        return maxDiff;
    }

    public boolean isCave(int x, int y, int z, int surfaceHeight) {
        if (y <= -54 || y >= surfaceHeight - 6) {
            return false;
        }
        double n1 = caveNoise.noise3D(x * 0.032, y * 0.045, z * 0.032);
        double n2 = caveNoise.noise3D((x + 311) * 0.032, (y - 117) * 0.045, (z - 223) * 0.032);
        double spaghetti = n1 * n1 + n2 * n2;
        if (spaghetti < 0.0085) {
            return true;
        }
        // Occasional deeper caverns
        if (y < 28 && y > -46) {
            double cheese = caveNoise.noise3D(x * 0.018, y * 0.025, z * 0.018);
            return cheese > 0.56;
        }
        return false;
    }

    public double sampleSurfaceNoise(double x, double z, double scale) {
        return detailNoise.fbm2D(x * scale, z * scale, 2, 2.0, 0.5);
    }

    private WorldThemeBiome resolveBiome(int y, int sea, double cont, double ridge, double riverMask,
                                         double temp, double humidity, boolean rockyCoast) {
        if (cont < -0.15 && y <= sea + 2) {
            return WorldThemeBiome.OCEAN_ISLANDS;
        }
        if (riverMask > 0.52 && y <= sea + 2) {
            return WorldThemeBiome.RIVER_VALLEY;
        }
        if (rockyCoast && y >= sea && y <= sea + 36) {
            return WorldThemeBiome.COASTAL_CLIFFS;
        }
        if (y <= sea + 3) {
            return WorldThemeBiome.FROZEN_BEACH;
        }
        if (y >= 158) {
            return WorldThemeBiome.GLACIAL_SPIRES;
        }
        if (y >= 116 || (y >= 98 && ridge > 0.62)) {
            if (temp > 0.14 && ridge > 0.50) {
                return WorldThemeBiome.AUTUMN_PEAKS;
            }
            return WorldThemeBiome.ALPINE_MOUNTAINS;
        }
        if (y >= 88 && temp > 0.18 && humidity > 0.05) {
            return WorldThemeBiome.SAKURA_HIGHLANDS;
        }
        if (temp > 0.24 && humidity < -0.05) {
            return WorldThemeBiome.AUTUMN_PEAKS;
        }
        if (humidity > 0.12) {
            return WorldThemeBiome.SNOWY_TAIGA;
        }
        if (humidity < -0.10) {
            return WorldThemeBiome.BIRCH_WINTER;
        }
        return WorldThemeBiome.MEADOW_VALLEY;
    }
}
