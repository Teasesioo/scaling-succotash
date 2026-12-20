package com.customworldgen.integration;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.populator.StructurePopulator;
import com.customworldgen.populator.TreePopulator;
import com.customworldgen.populator.WinterSurfacePopulator;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.plugin.Plugin;

/**
 * Coordinates safe coexistence and integration with TerraformGenerator (Hex_27).
 *
 * TerraformGenerator is a standalone ChunkGenerator plugin configured via bukkit.yml.
 * Assigning two ChunkGenerators to the same world causes conflicts, so this bridge supports:
 *  - REPLACE (default): CustomWorldGeneration replaces TerraformGenerator as primary generator.
 *  - HYBRID_POPULATOR: Leaves TerraformGenerator's base terrain active and attaches CWG populators.
 *  - AUTO: Selects HYBRID_POPULATOR only when a world is explicitly using TerraformGenerator.
 */
public final class TerraformIntegration implements Listener {

    private final CustomWorldGenerationPlugin plugin;
    private final StructurePopulator structurePopulator;
    private final TreePopulator treePopulator;
    private final WinterSurfacePopulator winterSurfacePopulator;

    public TerraformIntegration(CustomWorldGenerationPlugin plugin,
                                StructurePopulator structurePopulator,
                                TreePopulator treePopulator,
                                WinterSurfacePopulator winterSurfacePopulator) {
        this.plugin = plugin;
        this.structurePopulator = structurePopulator;
        this.treePopulator = treePopulator;
        this.winterSurfacePopulator = winterSurfacePopulator;
    }

    public boolean isTerraformInstalled() {
        Plugin tf = Bukkit.getPluginManager().getPlugin("TerraformGenerator");
        return tf != null && tf.isEnabled();
    }

    public void inspectExistingWorlds() {
        for (World world : Bukkit.getWorlds()) {
            attachIfHybrid(world);
        }
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        attachIfHybrid(event.getWorld());
    }

    private void attachIfHybrid(World world) {
        if (world.getEnvironment() != World.Environment.NORMAL) return;
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isManagedWorld(world.getName())) return;

        boolean usesTerraform = world.getGenerator() != null
                && world.getGenerator().getClass().getName().toLowerCase().contains("terraform");

        if (usesTerraform && cfg.getIntegrationMode() == PluginConfig.IntegrationMode.REPLACE) {
            if (cfg.isWarnIfConflict()) {
                plugin.getLogger().warning("World '" + world.getName()
                        + "' is currently configured to use TerraformGenerator in bukkit.yml!");
                plugin.getLogger().warning("To make CustomWorldGeneration the primary generator, replace "
                        + "'generator: TerraformGenerator' with 'generator: CustomWorldGeneration' in bukkit.yml "
                        + "or switch integration.terraform.mode to HYBRID_POPULATOR in config.yml.");
            }
            return;
        }

        if (cfg.getIntegrationMode() == PluginConfig.IntegrationMode.HYBRID_POPULATOR
                || (cfg.getIntegrationMode() == PluginConfig.IntegrationMode.AUTO && usesTerraform)) {
            if (!world.getPopulators().contains(structurePopulator)) {
                world.getPopulators().add(structurePopulator);
            }
            if (!world.getPopulators().contains(treePopulator)) {
                world.getPopulators().add(treePopulator);
            }
            if (!world.getPopulators().contains(winterSurfacePopulator)) {
                world.getPopulators().add(winterSurfacePopulator);
            }
            plugin.getLogger().info("Attached CustomWorldGeneration hybrid populators (trees, structures, villages, winter snow) to world '"
                    + world.getName() + "'.");
        }
    }
}
