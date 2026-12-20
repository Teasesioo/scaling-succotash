package com.customworldgen;

import com.customworldgen.command.CwgCommand;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.integration.TerraformIntegration;
import com.customworldgen.loot.LootManager;
import com.customworldgen.populator.StructurePopulator;
import com.customworldgen.populator.TreePopulator;
import com.customworldgen.populator.WinterSurfacePopulator;
import com.customworldgen.structure.StructureGenerator;
import com.customworldgen.structure.VillageGenerator;
import com.customworldgen.winter.WinterListener;
import com.customworldgen.world.CustomBiomeProvider;
import com.customworldgen.world.CustomChunkGenerator;
import com.customworldgen.world.SpatialRegistry;
import org.bukkit.command.PluginCommand;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Main plugin entry point for CustomWorldGeneration (Paper 1.21.11).
 */
public final class CustomWorldGenerationPlugin extends JavaPlugin {

    private volatile PluginConfig pluginConfig;
    private SpatialRegistry spatialRegistry;
    private LootManager lootManager;
    private CustomBiomeProvider biomeProvider;
    private StructurePopulator structurePopulator;
    private TreePopulator treePopulator;
    private WinterSurfacePopulator winterSurfacePopulator;
    private CustomChunkGenerator chunkGenerator;
    private TerraformIntegration terraformIntegration;
    private WinterListener winterListener;

    @Override
    public void onLoad() {
        saveDefaultConfig();
        this.pluginConfig = new PluginConfig(getConfig());
        this.spatialRegistry = new SpatialRegistry();
        this.lootManager = new LootManager();
        this.biomeProvider = new CustomBiomeProvider(this);

        StructureGenerator structureGenerator = new StructureGenerator(lootManager);
        VillageGenerator villageGenerator = new VillageGenerator(lootManager, structureGenerator);
        this.structurePopulator = new StructurePopulator(this, structureGenerator, villageGenerator);
        this.treePopulator = new TreePopulator(this);
        this.winterSurfacePopulator = new WinterSurfacePopulator(this);

        this.chunkGenerator = new CustomChunkGenerator(
                this,
                biomeProvider,
                structurePopulator,
                treePopulator,
                winterSurfacePopulator
        );
    }

    @Override
    public void onEnable() {
        this.terraformIntegration = new TerraformIntegration(
                this, structurePopulator, treePopulator, winterSurfacePopulator
        );
        this.winterListener = new WinterListener(this);

        getServer().getPluginManager().registerEvents(terraformIntegration, this);
        getServer().getPluginManager().registerEvents(winterListener, this);

        CwgCommand cmd = new CwgCommand(this);
        PluginCommand pluginCommand = getCommand("cwg");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(cmd);
            pluginCommand.setTabCompleter(cmd);
        }

        terraformIntegration.inspectExistingWorlds();
        winterListener.startTask();

        getLogger().info("CustomWorldGeneration enabled (mode: " + pluginConfig.getIntegrationMode()
                + ", TerraformGenerator detected: " + terraformIntegration.isTerraformInstalled() + ").");
    }

    @Override
    public void onDisable() {
        if (winterListener != null) {
            winterListener.stopTask();
        }
        if (chunkGenerator != null) chunkGenerator.clearCache();
        if (biomeProvider != null) biomeProvider.clearCache();
        if (structurePopulator != null) structurePopulator.clearCache();
        if (treePopulator != null) treePopulator.clearCache();
        if (spatialRegistry != null) spatialRegistry.clearAll();
        getLogger().info("CustomWorldGeneration disabled and caches cleared.");
    }

    @Override
    public @Nullable ChunkGenerator getDefaultWorldGenerator(@NotNull String worldName, @Nullable String id) {
        return chunkGenerator;
    }

    @Override
    public @Nullable BiomeProvider getDefaultBiomeProvider(@NotNull String worldName, @Nullable String id) {
        return biomeProvider;
    }

    public void reloadPluginConfig() {
        reloadConfig();
        this.pluginConfig = new PluginConfig(getConfig());
        if (winterListener != null) {
            winterListener.startTask();
        }
        if (chunkGenerator != null) chunkGenerator.clearCache();
        if (biomeProvider != null) biomeProvider.clearCache();
        if (structurePopulator != null) structurePopulator.clearCache();
        if (treePopulator != null) treePopulator.clearCache();
    }

    public @NotNull PluginConfig getPluginConfig() {
        return Objects.requireNonNull(pluginConfig, "PluginConfig not initialized");
    }

    public @NotNull SpatialRegistry getSpatialRegistry() {
        return spatialRegistry;
    }

    public @NotNull CustomChunkGenerator getChunkGenerator() {
        return chunkGenerator;
    }

    public @NotNull StructurePopulator getStructurePopulator() {
        return structurePopulator;
    }

    public @NotNull TerraformIntegration getTerraformIntegration() {
        return terraformIntegration;
    }
}
