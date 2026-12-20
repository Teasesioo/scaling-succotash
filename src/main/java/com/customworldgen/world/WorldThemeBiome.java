package com.customworldgen.world;

import org.bukkit.block.Biome;

/**
 * Internal themed biome zones. Every zone maps to a cold/snowy vanilla Biome so Minecraft
 * renders authentic snowfall instead of rain everywhere, while preserving distinct visual palettes.
 */
public enum WorldThemeBiome {
    OCEAN_ISLANDS(Biome.FROZEN_OCEAN, "Островной океан"),
    FROZEN_BEACH(Biome.SNOWY_BEACH, "Снежный берег"),
    COASTAL_CLIFFS(Biome.SNOWY_SLOPES, "Скалистое побережье"),
    RIVER_VALLEY(Biome.FROZEN_RIVER, "Речная долина"),
    MEADOW_VALLEY(Biome.SNOWY_PLAINS, "Зимняя долина"),
    SNOWY_TAIGA(Biome.SNOWY_TAIGA, "Еловая тайга"),
    BIRCH_WINTER(Biome.GROVE, "Зимний березняк"),
    SAKURA_HIGHLANDS(Biome.SNOWY_SLOPES, "Сакуровое нагорье"),
    AUTUMN_PEAKS(Biome.SNOWY_SLOPES, "Осенние пики"),
    ALPINE_MOUNTAINS(Biome.JAGGED_PEAKS, "Альпийские хребты"),
    GLACIAL_SPIRES(Biome.FROZEN_PEAKS, "Ледяные вершины");

    private final Biome bukkitBiome;
    private final String displayName;

    WorldThemeBiome(Biome bukkitBiome, String displayName) {
        this.bukkitBiome = bukkitBiome;
        this.displayName = displayName;
    }

    public Biome getBukkitBiome() {
        return bukkitBiome;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isWater() {
        return this == OCEAN_ISLANDS || this == RIVER_VALLEY;
    }

    public boolean isMountain() {
        return this == ALPINE_MOUNTAINS || this == GLACIAL_SPIRES || this == AUTUMN_PEAKS || this == COASTAL_CLIFFS;
    }
}
