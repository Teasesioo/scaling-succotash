package com.customworldgen.loot;

import com.customworldgen.config.PluginConfig;
import com.customworldgen.structure.StructureType;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Unique, balanced loot tables for all 18 world structures and 4 village building types.
 * Keeps valuable items (diamonds, emeralds, golden apples, enchanted books) strictly capped.
 */
public final class LootManager {

    private record LootEntry(Material material, int min, int max, int weight, boolean valuable) {}

    private final Map<StructureType, List<LootEntry>> tables = new EnumMap<>(StructureType.class);

    public LootManager() {
        registerDefaults();
    }

    private void registerDefaults() {
        tables.put(StructureType.STONE_TOWER, List.of(
                new LootEntry(Material.BREAD, 2, 5, 22, false),
                new LootEntry(Material.TORCH, 6, 16, 20, false),
                new LootEntry(Material.ARROW, 5, 16, 18, false),
                new LootEntry(Material.STONE_BRICKS, 8, 24, 16, false),
                new LootEntry(Material.IRON_INGOT, 1, 4, 12, false),
                new LootEntry(Material.SPYGLASS, 1, 1, 6, false),
                new LootEntry(Material.EMERALD, 1, 3, 5, true),
                new LootEntry(Material.ENCHANTED_BOOK, 1, 1, 3, true)
        ));

        tables.put(StructureType.ABANDONED_WATCHTOWER, List.of(
                new LootEntry(Material.COBWEB, 2, 6, 16, false),
                new LootEntry(Material.ARROW, 6, 18, 20, false),
                new LootEntry(Material.BOW, 1, 1, 9, false),
                new LootEntry(Material.COAL, 3, 9, 18, false),
                new LootEntry(Material.IRON_NUGGET, 5, 14, 18, false),
                new LootEntry(Material.CHAINMAIL_HELMET, 1, 1, 6, false),
                new LootEntry(Material.GOLDEN_APPLE, 1, 1, 3, true),
                new LootEntry(Material.DIAMOND, 1, 1, 1, true)
        ));

        tables.put(StructureType.ABANDONED_HOUSE, List.of(
                new LootEntry(Material.BREAD, 1, 4, 20, false),
                new LootEntry(Material.SPRUCE_PLANKS, 6, 18, 20, false),
                new LootEntry(Material.CANDLE, 2, 6, 16, false),
                new LootEntry(Material.BOOK, 1, 4, 16, false),
                new LootEntry(Material.IRON_NUGGET, 3, 10, 14, false),
                new LootEntry(Material.COAL, 2, 7, 16, false),
                new LootEntry(Material.GOLD_INGOT, 1, 2, 5, true),
                new LootEntry(Material.EMERALD, 1, 2, 4, true)
        ));

        tables.put(StructureType.FOREST_CABIN, List.of(
                new LootEntry(Material.COOKED_SALMON, 2, 5, 22, false),
                new LootEntry(Material.SPRUCE_LOG, 4, 14, 20, false),
                new LootEntry(Material.SWEET_BERRIES, 3, 9, 18, false),
                new LootEntry(Material.LEATHER, 2, 5, 16, false),
                new LootEntry(Material.COAL, 3, 9, 18, false),
                new LootEntry(Material.IRON_AXE, 1, 1, 6, false),
                new LootEntry(Material.MAP, 1, 1, 8, false),
                new LootEntry(Material.EMERALD, 1, 2, 4, true)
        ));

        tables.put(StructureType.SMALL_HUT, List.of(
                new LootEntry(Material.POTATO, 2, 6, 24, false),
                new LootEntry(Material.BREAD, 1, 4, 22, false),
                new LootEntry(Material.STRING, 2, 6, 18, false),
                new LootEntry(Material.OAK_PLANKS, 4, 12, 18, false),
                new LootEntry(Material.TORCH, 3, 10, 16, false),
                new LootEntry(Material.COPPER_INGOT, 2, 6, 12, false),
                new LootEntry(Material.IRON_INGOT, 1, 2, 6, false),
                new LootEntry(Material.NAME_TAG, 1, 1, 2, true)
        ));

        tables.put(StructureType.HUNTING_LODGE, List.of(
                new LootEntry(Material.COOKED_BEEF, 2, 5, 22, false),
                new LootEntry(Material.LEATHER, 2, 6, 20, false),
                new LootEntry(Material.ARROW, 6, 18, 20, false),
                new LootEntry(Material.BOW, 1, 1, 8, false),
                new LootEntry(Material.FLINT, 3, 9, 16, false),
                new LootEntry(Material.RABBIT_FOOT, 1, 2, 8, false),
                new LootEntry(Material.IRON_INGOT, 1, 3, 10, false),
                new LootEntry(Material.EMERALD, 1, 2, 4, true)
        ));

        tables.put(StructureType.WATCHPOST, List.of(
                new LootEntry(Material.TORCH, 4, 12, 22, false),
                new LootEntry(Material.COOKED_MUTTON, 2, 5, 18, false),
                new LootEntry(Material.SHIELD, 1, 1, 8, false),
                new LootEntry(Material.IRON_SWORD, 1, 1, 6, false),
                new LootEntry(Material.ARROW, 6, 14, 18, false),
                new LootEntry(Material.COAL, 3, 8, 16, false),
                new LootEntry(Material.GOLD_INGOT, 1, 2, 5, true)
        ));

        tables.put(StructureType.OLD_WINDMILL, List.of(
                new LootEntry(Material.WHEAT, 6, 18, 26, false),
                new LootEntry(Material.BREAD, 2, 6, 22, false),
                new LootEntry(Material.HAY_BLOCK, 1, 4, 18, false),
                new LootEntry(Material.PUMPKIN_PIE, 1, 2, 12, false),
                new LootEntry(Material.OAK_LOG, 4, 10, 14, false),
                new LootEntry(Material.EMERALD, 1, 3, 6, true),
                new LootEntry(Material.GOLDEN_CARROT, 1, 2, 4, true)
        ));

        tables.put(StructureType.RUINED_CASTLE, List.of(
                new LootEntry(Material.IRON_INGOT, 2, 6, 18, false),
                new LootEntry(Material.GOLD_INGOT, 1, 4, 12, false),
                new LootEntry(Material.STONE_BRICKS, 8, 24, 18, false),
                new LootEntry(Material.ARROW, 8, 20, 16, false),
                new LootEntry(Material.CHAINMAIL_CHESTPLATE, 1, 1, 6, false),
                new LootEntry(Material.EMERALD, 1, 3, 7, true),
                new LootEntry(Material.ENCHANTED_BOOK, 1, 1, 4, true),
                new LootEntry(Material.DIAMOND, 1, 2, 2, true)
        ));

        tables.put(StructureType.COASTAL_RUIN, List.of(
                new LootEntry(Material.PRISMARINE_SHARD, 1, 5, 16, false),
                new LootEntry(Material.COOKED_COD, 2, 6, 20, false),
                new LootEntry(Material.COAL, 3, 8, 18, false),
                new LootEntry(Material.GOLD_NUGGET, 4, 12, 16, false),
                new LootEntry(Material.NAUTILUS_SHELL, 1, 1, 4, true),
                new LootEntry(Material.HEART_OF_THE_SEA, 1, 1, 1, true),
                new LootEntry(Material.DIAMOND, 1, 1, 2, true)
        ));

        tables.put(StructureType.SMALL_RUINS, List.of(
                new LootEntry(Material.MOSSY_COBBLESTONE, 4, 12, 20, false),
                new LootEntry(Material.BONE, 2, 6, 18, false),
                new LootEntry(Material.IRON_NUGGET, 3, 10, 18, false),
                new LootEntry(Material.BOOK, 1, 3, 14, false),
                new LootEntry(Material.EXPERIENCE_BOTTLE, 1, 3, 6, false),
                new LootEntry(Material.EMERALD, 1, 2, 5, true)
        ));

        tables.put(StructureType.ABANDONED_CAMP, List.of(
                new LootEntry(Material.COOKED_BEEF, 1, 4, 22, false),
                new LootEntry(Material.COAL, 2, 8, 20, false),
                new LootEntry(Material.STICK, 4, 12, 18, false),
                new LootEntry(Material.WHITE_WOOL, 1, 4, 14, false),
                new LootEntry(Material.LEATHER_BOOTS, 1, 1, 10, false),
                new LootEntry(Material.COMPASS, 1, 1, 8, false),
                new LootEntry(Material.IRON_INGOT, 1, 3, 8, false),
                new LootEntry(Material.GOLDEN_APPLE, 1, 1, 2, true)
        ));

        tables.put(StructureType.ABANDONED_MINING_CAMP, List.of(
                new LootEntry(Material.COAL, 5, 16, 24, false),
                new LootEntry(Material.RAW_IRON, 2, 7, 20, false),
                new LootEntry(Material.RAW_COPPER, 4, 12, 18, false),
                new LootEntry(Material.TORCH, 6, 20, 20, false),
                new LootEntry(Material.RAIL, 4, 14, 16, false),
                new LootEntry(Material.IRON_PICKAXE, 1, 1, 7, false),
                new LootEntry(Material.RAW_GOLD, 1, 4, 9, false),
                new LootEntry(Material.DIAMOND, 1, 1, 2, true)
        ));

        tables.put(StructureType.UNDERGROUND_CHAMBER, List.of(
                new LootEntry(Material.AMETHYST_SHARD, 2, 7, 18, false),
                new LootEntry(Material.CALCITE, 6, 16, 16, false),
                new LootEntry(Material.LAPIS_LAZULI, 3, 9, 16, false),
                new LootEntry(Material.IRON_INGOT, 2, 5, 14, false),
                new LootEntry(Material.REDSTONE, 4, 12, 16, false),
                new LootEntry(Material.EXPERIENCE_BOTTLE, 1, 4, 8, false),
                new LootEntry(Material.ENCHANTED_BOOK, 1, 1, 4, true),
                new LootEntry(Material.DIAMOND, 1, 1, 2, true)
        ));

        tables.put(StructureType.SECRET_STASH, List.of(
                new LootEntry(Material.GOLD_INGOT, 2, 5, 18, false),
                new LootEntry(Material.IRON_INGOT, 2, 6, 18, false),
                new LootEntry(Material.EMERALD, 1, 4, 10, true),
                new LootEntry(Material.GOLDEN_APPLE, 1, 2, 5, true),
                new LootEntry(Material.ENDER_PEARL, 1, 3, 8, false),
                new LootEntry(Material.DIAMOND, 1, 2, 4, true),
                new LootEntry(Material.ENCHANTED_BOOK, 1, 1, 4, true)
        ));

        tables.put(StructureType.UNUSUAL_MONOLITH, List.of(
                new LootEntry(Material.AMETHYST_BLOCK, 1, 3, 16, false),
                new LootEntry(Material.CRYING_OBSIDIAN, 1, 3, 14, false),
                new LootEntry(Material.DEEPSLATE_BRICKS, 6, 18, 18, false),
                new LootEntry(Material.LAPIS_LAZULI, 3, 10, 16, false),
                new LootEntry(Material.EXPERIENCE_BOTTLE, 2, 5, 10, false),
                new LootEntry(Material.NAME_TAG, 1, 1, 4, true),
                new LootEntry(Material.ENCHANTED_BOOK, 1, 1, 4, true)
        ));

        tables.put(StructureType.FOREST_STONE_SHRINE, List.of(
                new LootEntry(Material.LAPIS_LAZULI, 2, 6, 18, false),
                new LootEntry(Material.AMETHYST_SHARD, 1, 4, 16, false),
                new LootEntry(Material.CANDLE, 2, 6, 16, false),
                new LootEntry(Material.MOSS_BLOCK, 3, 8, 16, false),
                new LootEntry(Material.GLOW_BERRIES, 2, 5, 16, false),
                new LootEntry(Material.EXPERIENCE_BOTTLE, 1, 4, 8, false),
                new LootEntry(Material.ENCHANTED_BOOK, 1, 1, 3, true)
        ));

        tables.put(StructureType.ABANDONED_SETTLEMENT, List.of(
                new LootEntry(Material.BREAD, 2, 6, 20, false),
                new LootEntry(Material.COOKED_PORKCHOP, 1, 4, 18, false),
                new LootEntry(Material.SPRUCE_PLANKS, 6, 18, 18, false),
                new LootEntry(Material.COBBLESTONE, 6, 18, 16, false),
                new LootEntry(Material.IRON_INGOT, 1, 4, 12, false),
                new LootEntry(Material.LANTERN, 1, 3, 10, false),
                new LootEntry(Material.GOLD_INGOT, 1, 2, 5, true),
                new LootEntry(Material.DIAMOND, 1, 1, 2, true)
        ));

        // Village-specific loot tables
        tables.put(StructureType.VILLAGE_BLACKSMITH, List.of(
                new LootEntry(Material.IRON_INGOT, 2, 6, 22, false),
                new LootEntry(Material.COAL, 4, 12, 20, false),
                new LootEntry(Material.IRON_PICKAXE, 1, 1, 8, false),
                new LootEntry(Material.IRON_SWORD, 1, 1, 7, false),
                new LootEntry(Material.IRON_CHESTPLATE, 1, 1, 5, false),
                new LootEntry(Material.GOLD_INGOT, 1, 3, 10, false),
                new LootEntry(Material.OBSIDIAN, 2, 5, 8, false),
                new LootEntry(Material.DIAMOND, 1, 1, 2, true)
        ));

        tables.put(StructureType.VILLAGE_BARN, List.of(
                new LootEntry(Material.WHEAT, 6, 18, 26, false),
                new LootEntry(Material.CARROT, 4, 12, 22, false),
                new LootEntry(Material.POTATO, 4, 12, 22, false),
                new LootEntry(Material.HAY_BLOCK, 1, 4, 16, false),
                new LootEntry(Material.BREAD, 2, 6, 18, false),
                new LootEntry(Material.LEATHER, 2, 5, 14, false),
                new LootEntry(Material.EMERALD, 1, 2, 5, true)
        ));

        tables.put(StructureType.VILLAGE_HOUSE, List.of(
                new LootEntry(Material.BREAD, 2, 5, 24, false),
                new LootEntry(Material.APPLE, 2, 6, 20, false),
                new LootEntry(Material.WHITE_WOOL, 2, 5, 16, false),
                new LootEntry(Material.BOOK, 1, 3, 14, false),
                new LootEntry(Material.TORCH, 3, 8, 16, false),
                new LootEntry(Material.EMERALD, 1, 2, 6, true),
                new LootEntry(Material.COPPER_INGOT, 2, 6, 12, false)
        ));

        tables.put(StructureType.VILLAGE_MARKET, List.of(
                new LootEntry(Material.SWEET_BERRIES, 3, 8, 20, false),
                new LootEntry(Material.PUMPKIN_PIE, 1, 3, 16, false),
                new LootEntry(Material.LANTERN, 1, 3, 14, false),
                new LootEntry(Material.EMERALD, 1, 3, 12, true),
                new LootEntry(Material.SPYGLASS, 1, 1, 5, false),
                new LootEntry(Material.COMPASS, 1, 1, 6, false),
                new LootEntry(Material.GOLDEN_CARROT, 1, 3, 5, true)
        ));
    }

    public void fillInventory(Inventory inv, StructureType type, PluginConfig cfg, Random rnd) {
        if (!cfg.isLootEnabled()) {
            return;
        }
        List<LootEntry> pool = tables.getOrDefault(type, tables.get(StructureType.SMALL_RUINS));
        int minRolls = cfg.getLootMinRolls();
        int maxRolls = cfg.getLootMaxRolls();
        int rolls = minRolls + rnd.nextInt(Math.max(1, maxRolls - minRolls + 1));

        int totalWeight = 0;
        for (LootEntry e : pool) {
            totalWeight += e.valuable()
                    ? Math.max(1, (int) Math.round(e.weight() * cfg.getRareChanceMultiplier()))
                    : e.weight();
        }
        int valuablesPlaced = 0;
        int size = inv.getSize();

        for (int i = 0; i < rolls; i++) {
            LootEntry chosen = pickEntry(pool, totalWeight, cfg.getRareChanceMultiplier(), rnd);
            if (chosen.valuable()) {
                if (valuablesPlaced >= cfg.getMaxValuableItems()) {
                    continue;
                }
                valuablesPlaced++;
            }
            int amount = chosen.min() + rnd.nextInt(Math.max(1, chosen.max() - chosen.min() + 1));
            int slot = rnd.nextInt(size);
            if (inv.getItem(slot) == null) {
                inv.setItem(slot, new ItemStack(chosen.material(), amount));
            } else {
                inv.addItem(new ItemStack(chosen.material(), amount));
            }
        }
    }

    private LootEntry pickEntry(List<LootEntry> pool, int totalWeight, double rareMult, Random rnd) {
        int r = rnd.nextInt(Math.max(1, totalWeight));
        int acc = 0;
        for (LootEntry e : pool) {
            acc += e.valuable() ? Math.max(1, (int) Math.round(e.weight() * rareMult)) : e.weight();
            if (r < acc) {
                return e;
            }
        }
        return pool.get(0);
    }
}
