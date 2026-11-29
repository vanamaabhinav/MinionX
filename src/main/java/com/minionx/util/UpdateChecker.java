package com.minionx.util;

import com.minionx.MinionX;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.function.Consumer;

/**
 * Update notification helper and semantic version comparator for MinionX.
 * Distribution updates are published on BuiltByBit; no external API polling is performed.
 */
@SuppressWarnings("deprecation")
public class UpdateChecker implements Listener {

    public static final String UPDATES_URL = "https://builtbybit.com/resources/minionx-a-minion-for-every-grind.133285/updates";
    private static String latestVersion = null;
    private static boolean updateAvailable = false;

    public static void init(MinionX plugin) {
        if (plugin == null || !plugin.getConfig().getBoolean("update-checker.enabled", false)) {
            return;
        }
        Bukkit.getPluginManager().registerEvents(new UpdateChecker(), plugin);
    }

    public static void checkForUpdates(String currentVersion, Consumer<String> onResult) {
        // Closed-source distribution via BuiltByBit; external repository polling disabled.
    }

    public static boolean isNewerVersion(String current, String latest) {
        if (latest == null || current == null) return false;
        String curClean = current.replace("v", "").replace("-SNAPSHOT", "").trim();
        String latClean = latest.replace("v", "").replace("-SNAPSHOT", "").trim();

        String[] curParts = curClean.split("\\.");
        String[] latParts = latClean.split("\\.");
        int len = Math.max(curParts.length, latParts.length);

        for (int i = 0; i < len; i++) {
            int c = i < curParts.length ? parseOrZero(curParts[i]) : 0;
            int l = i < latParts.length ? parseOrZero(latParts[i]) : 0;
            if (l > c) return true;
            if (l < c) return false;
        }
        return false;
    }

    private static int parseOrZero(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (updateAvailable && player.hasPermission("minionx.admin")) {
            Bukkit.getScheduler().runTaskLater(MinionX.getInstance(), () -> {
                if (player.isOnline()) {
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&eA new update of &bMinionX &eis available: &av" + latestVersion + " &e(Current: &7v" + MinionX.getInstance().getDescription().getVersion() + "&e)"));
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&7Download: &f" + UPDATES_URL));
                }
            }, 40L);
        }
    }
}
