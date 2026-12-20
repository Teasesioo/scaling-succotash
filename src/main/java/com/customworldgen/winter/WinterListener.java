package com.customworldgen.winter;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.Random;

/**
 * Ensures managed worlds maintain crisp winter weather (snowfall instead of thunderstorms/rain).
 */
public final class WinterListener implements Listener {

    private final CustomWorldGenerationPlugin plugin;
    private final Random random = new Random();
    private BukkitTask weatherTask;

    public WinterListener(CustomWorldGenerationPlugin plugin) {
        this.plugin = plugin;
    }

    public void startTask() {
        stopTask();
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isWinterWeather()) {
            return;
        }
        long periodTicks = Math.max(100L, cfg.getWeatherCheckSeconds() * 20L);
        this.weatherTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            PluginConfig current = plugin.getPluginConfig();
            if (!current.isWinterWeather()) return;
            for (World world : Bukkit.getWorlds()) {
                if (world.getEnvironment() != World.Environment.NORMAL) continue;
                if (!current.isManagedWorld(world.getName())) continue;
                // Keep thunderstorms off for calm snowy atmosphere; keep snow active based on bias
                if (world.isThundering()) {
                    world.setThundering(false);
                }
                if (!world.hasStorm() && random.nextDouble() < current.getSnowWeatherBias() * 0.25) {
                    world.setStorm(true);
                    world.setWeatherDuration(2400 + random.nextInt(3600));
                }
            }
        }, periodTicks, periodTicks);
    }

    public void stopTask() {
        if (weatherTask != null) {
            weatherTask.cancel();
            weatherTask = null;
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onThunder(ThunderChangeEvent event) {
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isWinterWeather() || !cfg.isSnowInsteadOfRain()) return;
        World w = event.getWorld();
        if (w.getEnvironment() != World.Environment.NORMAL || !cfg.isManagedWorld(w.getName())) return;
        if (event.toThunderState()) {
            event.setCancelled(true);
            w.setStorm(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onWeatherChange(WeatherChangeEvent event) {
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isWinterWeather() || !cfg.isSnowInsteadOfRain()) return;
        World w = event.getWorld();
        if (w.getEnvironment() != World.Environment.NORMAL || !cfg.isManagedWorld(w.getName())) return;
        // Gently bias weather transitions toward gentle snowfall
        if (!event.toWeatherState() && random.nextDouble() < cfg.getSnowWeatherBias() * 0.35) {
            event.setCancelled(true);
            w.setWeatherDuration(1800 + random.nextInt(2400));
        }
    }
}
