package com.minionx.util;

import com.minionx.MinionX;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SingleLineChart;

/**
 * Non-blocking official bStats metrics integration for MinionX (Plugin ID: 35617).
 * Sends anonymous usage statistics to bStats.org when metrics.enabled is true.
 */
public class MinionXMetrics {

    public static final int BSTATS_PLUGIN_ID = 35617;

    /**
     * Initializes official bStats metrics reporting if enabled in config.yml.
     *
     * @param plugin active MinionX plugin instance
     */
    public static void init(MinionX plugin) {
        if (plugin == null || !plugin.getConfig().getBoolean("metrics.enabled", true)) {
            return;
        }

        try {
            Metrics metrics = new Metrics(plugin, BSTATS_PLUGIN_ID);
            metrics.addCustomChart(new SingleLineChart("active_minions", () ->
                    plugin.getMinionManager() != null ? plugin.getMinionManager().getAllMinions().size() : 0
            ));
        } catch (Throwable ignored) {
            // Non-blocking fail-safe in offline or headless test environments
        }
    }
}
