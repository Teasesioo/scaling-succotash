package com.customworldgen.tree;

/**
 * Custom tree silhouettes inspired directly by the visual reference pack.
 */
public enum TreeStyle {
    TALL_NARROW_SPRUCE("tall-narrow-spruce"),
    WIDE_LOW_SPRUCE("wide-low-spruce"),
    GNARLED_SPRUCE("gnarled-spruce"),
    SPARSE_ASYMMETRIC_SPRUCE("sparse-asymmetric-spruce"),
    SLENDER_MOTTLED_SPRUCE("slender-mottled-spruce"),
    DETAILED_BIRCH("detailed-birch"),
    CURVED_BRANCHING_BIRCH("curved-branching-birch"),
    BROAD_CANOPY_BIRCH("broad-canopy-birch"),
    SAKURA_COMPACT("sakura-compact"),
    SAKURA_CURVED("sakura-curved"),
    SAKURA_TALL_TIERED("sakura-tall-tiered"),
    AUTUMN_SWEEPING("autumn-sweeping"),
    DECORATIVE_ORGANIC("decorative-organic"),
    TWIN_TRUNK_ORGANIC("twin-trunk-organic");

    private final String configKey;

    TreeStyle(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigKey() {
        return configKey;
    }
}
