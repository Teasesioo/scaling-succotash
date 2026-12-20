package com.customworldgen.structure;

/**
 * 18 distinct world structures and abandoned buildings plus dedicated village building loot categories.
 */
public enum StructureType {
    STONE_TOWER("stone-tower", false, 6, true),
    ABANDONED_WATCHTOWER("abandoned-watchtower", true, 6, true),
    ABANDONED_HOUSE("abandoned-house", true, 7, true),
    FOREST_CABIN("forest-cabin", false, 7, true),
    SMALL_HUT("small-hut", false, 5, true),
    HUNTING_LODGE("hunting-lodge", false, 7, true),
    WATCHPOST("watchpost", false, 6, true),
    OLD_WINDMILL("old-windmill", false, 7, true),
    RUINED_CASTLE("ruined-castle", true, 10, true),
    COASTAL_RUIN("coastal-ruin", true, 9, true),
    SMALL_RUINS("small-ruins", true, 6, true),
    ABANDONED_CAMP("abandoned-camp", true, 6, true),
    ABANDONED_MINING_CAMP("abandoned-mining-camp", true, 8, true),
    UNDERGROUND_CHAMBER("underground-chamber", true, 6, true),
    SECRET_STASH("secret-stash", false, 4, true),
    UNUSUAL_MONOLITH("unusual-monolith", false, 6, true),
    FOREST_STONE_SHRINE("forest-stone-shrine", false, 5, true),
    ABANDONED_SETTLEMENT("abandoned-settlement", true, 15, true),

    // Internal loot-table categories for village buildings (never spawned standalone)
    VILLAGE_BLACKSMITH("village-blacksmith", false, 0, false),
    VILLAGE_BARN("village-barn", false, 0, false),
    VILLAGE_HOUSE("village-house", false, 0, false),
    VILLAGE_MARKET("village-market", false, 0, false);

    private final String configKey;
    private final boolean abandoned;
    private final int radius;
    private final boolean worldSpawnable;

    StructureType(String configKey, boolean abandoned, int radius, boolean worldSpawnable) {
        this.configKey = configKey;
        this.abandoned = abandoned;
        this.radius = radius;
        this.worldSpawnable = worldSpawnable;
    }

    public String getConfigKey() {
        return configKey;
    }

    public boolean isAbandoned() {
        return abandoned;
    }

    public int getRadius() {
        return radius;
    }

    public boolean isWorldSpawnable() {
        return worldSpawnable;
    }

    public static StructureType fromConfigKey(String key) {
        for (StructureType st : values()) {
            if (st.worldSpawnable && st.configKey.equalsIgnoreCase(key)) {
                return st;
            }
        }
        return null;
    }
}
