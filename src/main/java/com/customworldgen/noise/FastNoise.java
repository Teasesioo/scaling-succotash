package com.customworldgen.noise;

/**
 * Deterministic, thread-safe value/gradient noise implementation with fractal Brownian motion,
 * ridged multifractal noise, and domain warping for realistic terrain generation.
 */
public final class FastNoise {

    private final long seed;

    public FastNoise(long seed) {
        this.seed = seed;
    }

    public long getSeed() {
        return seed;
    }

    public double noise2D(double x, double z) {
        int ix = fastFloor(x);
        int iz = fastFloor(z);
        double fx = x - ix;
        double fz = z - iz;

        double ux = fade(fx);
        double uz = fade(fz);

        double n00 = grad2(hash(ix, iz), fx, fz);
        double n10 = grad2(hash(ix + 1, iz), fx - 1.0, fz);
        double n01 = grad2(hash(ix, iz + 1), fx, fz - 1.0);
        double n11 = grad2(hash(ix + 1, iz + 1), fx - 1.0, fz - 1.0);

        double nx0 = lerp(n00, n10, ux);
        double nx1 = lerp(n01, n11, ux);
        return lerp(nx0, nx1, uz);
    }

    public double noise3D(double x, double y, double z) {
        int ix = fastFloor(x);
        int iy = fastFloor(y);
        int iz = fastFloor(z);
        double fx = x - ix;
        double fy = y - iy;
        double fz = z - iz;

        double ux = fade(fx);
        double uy = fade(fy);
        double uz = fade(fz);

        double n000 = grad3(hash3(ix, iy, iz), fx, fy, fz);
        double n100 = grad3(hash3(ix + 1, iy, iz), fx - 1.0, fy, fz);
        double n010 = grad3(hash3(ix, iy + 1, iz), fx, fy - 1.0, fz);
        double n110 = grad3(hash3(ix + 1, iy + 1, iz), fx - 1.0, fy - 1.0, fz);
        double n001 = grad3(hash3(ix, iy, iz + 1), fx, fy, fz - 1.0);
        double n101 = grad3(hash3(ix + 1, iy, iz + 1), fx - 1.0, fy, fz - 1.0);
        double n011 = grad3(hash3(ix, iy + 1, iz + 1), fx, fy - 1.0, fz - 1.0);
        double n111 = grad3(hash3(ix + 1, iy + 1, iz + 1), fx - 1.0, fy - 1.0, fz - 1.0);

        double nx00 = lerp(n000, n100, ux);
        double nx10 = lerp(n010, n110, ux);
        double nx01 = lerp(n001, n101, ux);
        double nx11 = lerp(n011, n111, ux);

        double nxy0 = lerp(nx00, nx10, uy);
        double nxy1 = lerp(nx01, nx11, uy);
        return lerp(nxy0, nxy1, uz);
    }

    public double fbm2D(double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 1.0;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            sum += noise2D(x * freq, z * freq) * amp;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return norm == 0.0 ? 0.0 : sum / norm;
    }

    public double ridged2D(double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 1.0;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            double n = noise2D(x * freq, z * freq);
            double ridge = 1.0 - Math.abs(n);
            ridge *= ridge;
            sum += ridge * amp;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return norm == 0.0 ? 0.0 : sum / norm;
    }

    public double billow2D(double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 1.0;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            double n = Math.abs(noise2D(x * freq, z * freq)) * 2.0 - 1.0;
            sum += n * amp;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return norm == 0.0 ? 0.0 : sum / norm;
    }

    private int hash(int x, int z) {
        long h = seed ^ (x * 374761393L) ^ (z * 668265263L);
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= (h >>> 16);
        return (int) h;
    }

    private int hash3(int x, int y, int z) {
        long h = seed ^ (x * 374761393L) ^ (y * 1442695041L) ^ (z * 668265263L);
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= (h >>> 16);
        return (int) h;
    }

    private static double grad2(int hash, double x, double z) {
        int h = hash & 7;
        double u = h < 4 ? x : z;
        double v = h < 4 ? z : x;
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v) * 0.7;
    }

    private static double grad3(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    public static int fastFloor(double value) {
        int i = (int) value;
        return value < i ? i - 1 : i;
    }

    public static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    public static double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static double smoothstep(double edge0, double edge1, double x) {
        double t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    public static long mixSeed(long seed, int x, int z, long salt) {
        long h = seed ^ salt;
        h ^= x * 0x9E3779B97F4A7C15L;
        h ^= z * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
