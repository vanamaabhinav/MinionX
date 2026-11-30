package com.minionx.util;

import com.minionx.MinionX;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * High-performance, centralized toggle manager for all modular MinionX features.
 * Caches configuration flags for hot tick-loop paths and reloads cleanly on /minion reload.
 */
public class FeatureToggle {

    private static boolean animationsEnabled = true;
    private static boolean soundsEnabled = true;
    private static boolean particlesEnabled = true;
    private static boolean geyserTouchFriendly = true;
    private static boolean dialoguesEnabled = true;
    private static boolean offlineCatchupEnabled = true;
    private static boolean fuelsEnabled = true;
    private static boolean upgradesEnabled = true;
    private static boolean shippingEnabled = true;
    private static boolean skinsEnabled = true;
    private static boolean storageChestsEnabled = true;
    private static boolean customStorageLayoutsEnabled = false;
    private static String nametagMode = "ALWAYS";
    private static int maxWorkingRadius = 4;

    static {
        reload();
    }

    public static void reload() {
        MinionX plugin = MinionX.getInstance();
        FileConfiguration config = plugin != null ? plugin.getConfig() : null;
        FileConfiguration msgConfig = plugin != null ? plugin.getMessagesConfig() : null;
        FileConfiguration storagesConfig = plugin != null ? plugin.getStoragesConfig() : null;
        reload(config, msgConfig, storagesConfig);
    }

    public static void reload(FileConfiguration config) {
        reload(config, null, null);
    }

    public static void reload(FileConfiguration config, FileConfiguration msgConfig) {
        reload(config, msgConfig, null);
    }

    /**
     * Reloads feature toggles from config.yml, messages.yml, and storages.yml.
     */
    public static void reload(FileConfiguration config, FileConfiguration msgConfig, FileConfiguration storagesConfig) {
        // 1. Visual & Audio Toggles (prefers config.yml 'settings.*', falls back to legacy 'features.*')
        animationsEnabled = getBooleanWithFallback(config, "settings.enable-animations", "features.enable-animations", true);
        soundsEnabled = getBooleanWithFallback(config, "settings.enable-sounds", "features.enable-sounds", true);
        particlesEnabled = getBooleanWithFallback(config, "settings.enable-particles", "features.enable-particles", true);
        geyserTouchFriendly = getBooleanWithFallback(config, "settings.geyser-touch-friendly", "features.geyser-touch-friendly", true);

        // 2. Dialogues (checked in messages.yml first, then config.yml)
        if (msgConfig != null && msgConfig.contains("dialogues.enabled")) {
            dialoguesEnabled = msgConfig.getBoolean("dialogues.enabled", true);
        } else if (config != null && config.contains("features.dialogues")) {
            dialoguesEnabled = config.getBoolean("features.dialogues", true);
        } else if (config != null && config.contains("dialogues.enabled")) {
            dialoguesEnabled = config.getBoolean("dialogues.enabled", true);
        } else {
            dialoguesEnabled = true;
        }

        // 3. Offline Catch-Up & Working Radius
        boolean offlineFlag = getBooleanWithFallback(config, "features.offline-catchup", "settings.offline-catchup", true);
        int maxOfflineHours = config != null ? config.getInt("settings.max-offline-hours", 168) : 168;
        offlineCatchupEnabled = offlineFlag && (maxOfflineHours > 0);
        int configuredMaxRadius = config != null ? config.getInt("settings.max-working-radius", 4) : 4;
        maxWorkingRadius = Math.max(2, Math.min(4, configuredMaxRadius));

        // 4. Subsystem Master Toggles
        fuelsEnabled = config == null || config.getBoolean("features.fuels", true);
        upgradesEnabled = config == null || config.getBoolean("features.upgrades", true);
        shippingEnabled = config == null || config.getBoolean("features.automated-shipping", true);
        skinsEnabled = config == null || config.getBoolean("features.skins", true);
        storageChestsEnabled = config == null || config.getBoolean("features.storage-chests", true);

        // 5. Storage Custom Layouts (configured in storages.yml)
        customStorageLayoutsEnabled = storagesConfig != null && storagesConfig.getBoolean("storage-layouts.use-custom-layouts", false);

        // 6. Nametags Mode (valid modes: ALWAYS, TARGETED, DISABLED)
        if (config != null && config.contains("nametags.mode")) {
            String modeStr = config.getString("nametags.mode", "ALWAYS").trim().toUpperCase();
            if ("TARGETED".equals(modeStr) || "DISABLED".equals(modeStr)) {
                nametagMode = modeStr;
            } else {
                nametagMode = "ALWAYS";
            }
        } else {
            nametagMode = "ALWAYS";
        }
    }

    private static boolean getBooleanWithFallback(FileConfiguration config, String primaryPath, String legacyPath, boolean def) {
        if (config == null) return def;
        if (config.contains(primaryPath)) {
            return config.getBoolean(primaryPath, def);
        }
        if (config.contains(legacyPath)) {
            return config.getBoolean(legacyPath, def);
        }
        return def;
    }

    public static boolean isAnimationsEnabled() {
        return animationsEnabled;
    }

    public static boolean isSoundsEnabled() {
        return soundsEnabled;
    }

    public static boolean isParticlesEnabled() {
        return particlesEnabled;
    }

    public static boolean isGeyserTouchFriendly() {
        return geyserTouchFriendly;
    }

    public static boolean isDialoguesEnabled() {
        return dialoguesEnabled;
    }

    public static boolean isOfflineCatchupEnabled() {
        return offlineCatchupEnabled;
    }

    public static boolean isFuelsEnabled() {
        return fuelsEnabled;
    }

    public static boolean isUpgradesEnabled() {
        return upgradesEnabled;
    }

    public static boolean isShippingEnabled() {
        return shippingEnabled;
    }

    public static boolean isSkinsEnabled() {
        return skinsEnabled;
    }

    public static boolean isStorageChestsEnabled() {
        return storageChestsEnabled;
    }

    public static boolean isCustomStorageLayoutsEnabled() {
        return customStorageLayoutsEnabled;
    }

    public static String getNametagMode() {
        return nametagMode;
    }

    public static int getMaxWorkingRadius() {
        return maxWorkingRadius;
    }
}
