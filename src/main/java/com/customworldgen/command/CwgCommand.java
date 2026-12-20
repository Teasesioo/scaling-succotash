package com.customworldgen.command;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.noise.TerrainMath;
import com.customworldgen.populator.StructurePopulator;
import com.customworldgen.structure.StructureType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Administrative command (/cwg reload|info|biome|weather|locate) using Paper's Adventure API.
 */
public final class CwgCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("reload", "info", "biome", "weather", "locate");
    private final CustomWorldGenerationPlugin plugin;

    public CwgCommand(CustomWorldGenerationPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("customworldgen.admin")) {
            sender.sendMessage(Component.text("Недостаточно прав для использования этой команды.", NamedTextColor.RED));
            return true;
        }
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                plugin.reloadPluginConfig();
                sender.sendMessage(Component.text("[CustomWorldGeneration] Конфигурация перезагружена. ", NamedTextColor.GREEN)
                        .append(Component.text("Параметры деревьев, структур, деревень, лута и погоды применены.", NamedTextColor.GRAY)));
            }
            case "info" -> {
                PluginConfig cfg = plugin.getPluginConfig();
                sender.sendMessage(Component.text("=== CustomWorldGeneration 1.1.0 ===", NamedTextColor.AQUA));
                sender.sendMessage(Component.text("Режим TerraformGenerator: ", NamedTextColor.GRAY)
                        .append(Component.text(cfg.getIntegrationMode().name(), NamedTextColor.WHITE)));
                sender.sendMessage(Component.text("Ванильные руды/данжи: ", NamedTextColor.GRAY)
                        .append(Component.text(cfg.isVanillaDecorations() ? "ВКЛ" : "ВЫКЛ", cfg.isVanillaDecorations() ? NamedTextColor.GREEN : NamedTextColor.RED))
                        .append(Component.text(" | Ванильные структуры: ", NamedTextColor.GRAY))
                        .append(Component.text(cfg.isVanillaStructures() ? "ВКЛ" : "ВЫКЛ", cfg.isVanillaStructures() ? NamedTextColor.GREEN : NamedTextColor.RED)));
                sender.sendMessage(Component.text("Масштаб гор: ", NamedTextColor.GRAY)
                        .append(Component.text(String.valueOf(cfg.getMountainScale()), NamedTextColor.WHITE))
                        .append(Component.text(" | Линия снега: Y=", NamedTextColor.GRAY))
                        .append(Component.text(String.valueOf(cfg.getSnowlineHeight()), NamedTextColor.WHITE)));
                sender.sendMessage(Component.text("Деревни: ", NamedTextColor.GRAY)
                        .append(Component.text(cfg.isVillagesEnabled() ? "сетка " + cfg.getVillageGridChunks() + " чанков" : "ВЫКЛ", NamedTextColor.WHITE))
                        .append(Component.text(" | Структуры: ", NamedTextColor.GRAY))
                        .append(Component.text(cfg.isStructuresEnabled() ? "18 типов" : "ВЫКЛ", NamedTextColor.WHITE)));
            }
            case "biome" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(Component.text("Команда доступна только игроку.", NamedTextColor.YELLOW));
                    return true;
                }
                Location loc = p.getLocation();
                TerrainMath math = plugin.getChunkGenerator().getTerrainMath(p.getWorld().getSeed());
                TerrainMath.ColumnSample col = math.sample(loc.getBlockX(), loc.getBlockZ(), plugin.getPluginConfig());
                sender.sendMessage(Component.text("Зона: ", NamedTextColor.AQUA)
                        .append(Component.text(col.biome().getDisplayName(), NamedTextColor.WHITE))
                        .append(Component.text(" | Ванильный биом: ", NamedTextColor.GRAY))
                        .append(Component.text(col.biome().getBukkitBiome().name(), NamedTextColor.WHITE))
                        .append(Component.text(" | Высота: ", NamedTextColor.GRAY))
                        .append(Component.text(String.valueOf(col.height()), NamedTextColor.WHITE)));
            }
            case "weather" -> {
                if (sender instanceof Player p) {
                    World w = p.getWorld();
                    w.setThundering(false);
                    w.setStorm(true);
                    w.setWeatherDuration(6000);
                    sender.sendMessage(Component.text("Снегопад активирован в мире '" + w.getName() + "'.", NamedTextColor.AQUA));
                } else {
                    sender.sendMessage(Component.text("Выполните команду из игры.", NamedTextColor.YELLOW));
                }
            }
            case "locate" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(Component.text("Команда /cwg locate доступна только игроку.", NamedTextColor.YELLOW));
                    return true;
                }
                String targetArg = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "village";
                Location loc = p.getLocation();
                long seed = p.getWorld().getSeed();
                PluginConfig cfg = plugin.getPluginConfig();
                StructurePopulator sp = plugin.getStructurePopulator();

                StructurePopulator.LocateResult res;
                if (targetArg.equals("village")) {
                    res = sp.locateNearestVillage(seed, loc.getBlockX(), loc.getBlockZ(), 10, cfg);
                } else if (targetArg.equals("any")) {
                    res = sp.locateNearestStructure(seed, loc.getBlockX(), loc.getBlockZ(), null, 12, cfg);
                } else {
                    StructureType st = StructureType.fromConfigKey(targetArg);
                    if (st == null) {
                        sender.sendMessage(Component.text("Неизвестная структура. Используй: village, any или имя из Tab.", NamedTextColor.RED));
                        return true;
                    }
                    res = sp.locateNearestStructure(seed, loc.getBlockX(), loc.getBlockZ(), st, 16, cfg);
                }

                if (res == null) {
                    sender.sendMessage(Component.text("Не удалось найти '" + targetArg + "' в ближайшей области.", NamedTextColor.YELLOW));
                    return true;
                }
                int dist = (int) Math.round(Math.hypot(res.x() - loc.getBlockX(), res.z() - loc.getBlockZ()));
                String tpCmd = "/tp " + res.x() + " " + (res.y() + 2) + " " + res.z();
                sender.sendMessage(Component.text("Ближайший объект [" + res.label() + "]: ", NamedTextColor.GREEN)
                        .append(Component.text(res.x() + " " + res.y() + " " + res.z(), NamedTextColor.AQUA)
                                .hoverEvent(HoverEvent.showText(Component.text("Нажми для телепорта: " + tpCmd)))
                                .clickEvent(ClickEvent.runCommand(tpCmd)))
                        .append(Component.text(" (" + dist + " бл.)", NamedTextColor.GRAY)));
            }
            default -> sender.sendMessage(Component.text("Использование: /cwg <reload|info|biome|weather|locate> [тип]", NamedTextColor.YELLOW));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBS.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("locate")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>();
            options.add("village");
            options.add("any");
            for (StructureType st : StructureType.values()) {
                if (st.isWorldSpawnable()) {
                    options.add(st.getConfigKey());
                }
            }
            return options.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return List.of();
    }
}
