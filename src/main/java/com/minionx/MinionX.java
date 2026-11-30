package com.minionx;

import com.minionx.api.FuelRegistry;
import com.minionx.api.MinionRegistry;
import com.minionx.api.MinionSkinRegistry;
import com.minionx.api.MinionStorageRegistry;
import com.minionx.api.MinionTier;
import com.minionx.api.PriceRegistry;
import com.minionx.api.UpgradeRegistry;
import com.minionx.command.MinionCommand;
import com.minionx.command.OperatorCommand;
import com.minionx.core.CompressionManager;
import com.minionx.core.MinionManager;
import com.minionx.core.MinionTickTask;
import com.minionx.core.PlayerLimitManager;
import com.minionx.gui.MinionCreatorListener;
import com.minionx.gui.MinionGUIListener;
import com.minionx.gui.OperatorGUIListener;
import com.minionx.hook.EconomyHook;
import com.minionx.hook.ProtectionHookManager;
import com.minionx.hook.SkillHook;
import com.minionx.listener.ChunkLifecycleListener;
import com.minionx.listener.CropGrowListener;
import com.minionx.listener.CustomItemProtectionListener;
import com.minionx.listener.MinionInteractListener;
import com.minionx.listener.MinionPlaceListener;
import com.minionx.listener.MinionStorageListener;

import com.minionx.storage.MinionStorage;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class MinionX extends JavaPlugin {

    private static MinionX instance;
    private MinionManager minionManager;
    private MinionStorage minionStorage;
    private MinionTickTask minionTickTask;
    private PlayerLimitManager playerLimitManager;

    @Override
    public void onEnable() {
        instance = this;

        // Save default config
        saveDefaultConfig();
        com.minionx.util.ServerCompatibilityUtil.init();

        // Check external hooks
        ProtectionHookManager.checkHooks();
        EconomyHook.setupEconomy();
        SkillHook.checkHooks();
        com.minionx.hook.CollectionsHook.checkHooks();
        com.minionx.hook.CustomItemHook.checkHooks();
        com.minionx.hook.GeyserHook.checkHooks();
        com.minionx.hook.MythicMobsHook.checkHooks();
        com.minionx.core.PlaceholderUtil.init(this);

        // Load dynamic custom tiers, fuels, upgrades, compression recipes, and custom minions
        loadRegistries();
        com.minionx.quarantine.QuarantineManager.init(this);

        // Initialize Managers
        this.minionManager = new MinionManager();
        this.minionStorage = new MinionStorage(this);
        if (!this.minionStorage.init()) {
            getLogger().severe("MinionStorage failed to initialize. Aborting startup and disabling MinionX.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        this.playerLimitManager = new PlayerLimitManager(this);

        // Load all saved minions from disk / database
        this.minionStorage.loadAll(this.minionManager);

        // Register Listeners
        getServer().getPluginManager().registerEvents(new MinionPlaceListener(), this);
        getServer().getPluginManager().registerEvents(new MinionStorageListener(), this);
        getServer().getPluginManager().registerEvents(new MinionInteractListener(), this);
        getServer().getPluginManager().registerEvents(new MinionGUIListener(), this);
        getServer().getPluginManager().registerEvents(new MinionCreatorListener(), this);
        getServer().getPluginManager().registerEvents(new OperatorGUIListener(), this);
        getServer().getPluginManager().registerEvents(new com.minionx.gui.TierEditorListener(), this);
        getServer().getPluginManager().registerEvents(new ChunkLifecycleListener(), this);
        getServer().getPluginManager().registerEvents(new CustomItemProtectionListener(), this);
        getServer().getPluginManager().registerEvents(new CropGrowListener(), this);

        // Register Commands
        MinionCommand minionCommand = new MinionCommand(this);
        PluginCommand cmd = getCommand("minion");
        if (cmd != null) {
            cmd.setExecutor(minionCommand);
            cmd.setTabCompleter(minionCommand);
        }

        // Register Operator Command (/minionx, /minionsx, and /mxop)
        OperatorCommand operatorCommand = new OperatorCommand();
        PluginCommand opCmd = getCommand("minionx");
        if (opCmd != null) {
            opCmd.setExecutor(operatorCommand);
            opCmd.setTabCompleter(operatorCommand);
        }

        // Start repeating tick task (1-tick scheduler dispatch with sub-millisecond spread)
        int tickInterval = getConfig().getInt("settings.tick-interval", 1);
        this.minionTickTask = new MinionTickTask(this.minionManager);
        this.minionTickTask.runTaskTimer(this, 1L, tickInterval);

        // Start periodic auto-save task (every 5 minutes) asynchronously
        int autoSaveInterval = getConfig().getInt("settings.auto-save-interval", 6000);
        getServer().getScheduler().runTaskTimer(this, () -> {
            minionStorage.saveAllAsync(minionManager);
        }, autoSaveInterval, autoSaveInterval);

        // Initialize UpdateChecker & bStats Metrics
        com.minionx.util.UpdateChecker.init(this);
        com.minionx.util.MinionXMetrics.init(this);

        // Post-startup delayed task (1 tick later) to cleanly initialize/verify visual entities in loaded chunks
        getServer().getScheduler().runTask(this, () -> {
            for (com.minionx.core.Minion minion : minionManager.getAllMinions()) {
                if (minion.getLocation() != null && minion.getLocation().getWorld() != null) {
                    if (minion.getLocation().isChunkLoaded()) {
                        com.minionx.core.OfflineCoordinator.catchUpIfNeeded(minion);
                        com.minionx.visual.MinionVisual.spawnOrUpdate(minion);
                        com.minionx.visual.MinionHologram.updateHologram(minion);
                    }
                }
            }
        });

        getLogger().info("MinionX has been enabled successfully!");
    }

    @Override
    public void onDisable() {
        // Unregister PlaceholderAPI expansion if present
        com.minionx.core.PlaceholderUtil.shutdown();

        // Cancel quarantine auto-recovery
        com.minionx.quarantine.QuarantineManager.stopAutoRecovery();

        com.minionx.gui.MinionCreatorListener.clearPrompts();

        // Cancel tasks
        if (minionTickTask != null) {
            minionTickTask.cancel();
        }

        // Save player limits
        if (playerLimitManager != null) {
            playerLimitManager.save();
        }

        // Save all minion states to disk / database
        if (minionStorage != null && minionManager != null) {
            minionStorage.saveAll(minionManager);
            minionStorage.close();
            // Cleanly despawn all visual entities to prevent duplicates on restart
            minionManager.removeAllVisuals();
        }

        getLogger().info("MinionX has been disabled.");
    }

    public static MinionX getInstance() {
        return instance;
    }

    public static void setInstance(MinionX inst) {
        instance = inst;
    }

    public MinionManager getMinionManager() {
        return minionManager;
    }

    public void setMinionManager(MinionManager minionManager) {
        this.minionManager = minionManager;
    }

    public MinionStorage getMinionStorage() {
        return minionStorage;
    }

    public MinionStorage getStorage() {
        return minionStorage;
    }

    public void setMinionStorage(MinionStorage minionStorage) {
        this.minionStorage = minionStorage;
    }

    public PlayerLimitManager getPlayerLimitManager() {
        return playerLimitManager;
    }

    public MinionTickTask getMinionTickTask() {
        return minionTickTask;
    }

    private org.bukkit.configuration.file.FileConfiguration tiersConfig;
    private org.bukkit.configuration.file.FileConfiguration fuelsConfig;
    private org.bukkit.configuration.file.FileConfiguration upgradesConfig;
    private org.bukkit.configuration.file.FileConfiguration recipesConfig;
    private org.bukkit.configuration.file.FileConfiguration messagesConfig;
    private org.bukkit.configuration.file.FileConfiguration minionsConfig;
    private org.bukkit.configuration.file.FileConfiguration skinsConfig;
    private org.bukkit.configuration.file.FileConfiguration storagesConfig;

    public org.bukkit.configuration.file.FileConfiguration loadSubConfig(String fileName, boolean shouldSaveDefault) {
        java.io.File file = new java.io.File(getDataFolder(), fileName);
        if (!file.exists()) {
            if (shouldSaveDefault) {
                saveResource(fileName, false);
            } else {
                return new org.bukkit.configuration.file.YamlConfiguration();
            }
        }
        return org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
    }

    public org.bukkit.configuration.file.FileConfiguration loadSubConfig(String fileName) {
        return loadSubConfig(fileName, true);
    }

    public void reloadAllConfigs() {
        reloadConfig();
        loadRegistries();
    }

    public void loadRegistries() {
        com.minionx.util.FeatureToggle.reload();

        this.tiersConfig = loadSubConfig("tiers.yml", true);
        this.recipesConfig = loadSubConfig("recipes.yml", true);
        this.messagesConfig = loadSubConfig("messages.yml", true);
        this.minionsConfig = loadSubConfig("minions.yml", true);

        boolean fuelsEnabled = com.minionx.util.FeatureToggle.isFuelsEnabled();
        this.fuelsConfig = loadSubConfig("fuels.yml", fuelsEnabled);

        boolean upgradesEnabled = com.minionx.util.FeatureToggle.isUpgradesEnabled();
        this.upgradesConfig = loadSubConfig("upgrades.yml", upgradesEnabled);

        boolean skinsEnabled = com.minionx.util.FeatureToggle.isSkinsEnabled();
        this.skinsConfig = loadSubConfig("skins.yml", skinsEnabled);

        boolean storageEnabled = com.minionx.util.FeatureToggle.isStorageChestsEnabled();
        this.storagesConfig = loadSubConfig("storages.yml", storageEnabled);
        com.minionx.util.FeatureToggle.reload(getConfig(), this.messagesConfig, this.storagesConfig);

        org.bukkit.configuration.ConfigurationSection tiersSec = tiersConfig.contains("tiers")
                ? tiersConfig.getConfigurationSection("tiers")
                : getConfig().getConfigurationSection("tiers");
        MinionTier.load(tiersSec);

        if (fuelsEnabled) {
            org.bukkit.configuration.ConfigurationSection fuelsSec = fuelsConfig.contains("fuels")
                    ? fuelsConfig.getConfigurationSection("fuels")
                    : getConfig().getConfigurationSection("fuels");
            FuelRegistry.load(fuelsSec);
        } else {
            FuelRegistry.load(null);
        }

        if (upgradesEnabled) {
            org.bukkit.configuration.ConfigurationSection upgradesSec = upgradesConfig.contains("upgrades")
                    ? upgradesConfig.getConfigurationSection("upgrades")
                    : getConfig().getConfigurationSection("upgrades");
            UpgradeRegistry.load(upgradesSec);
        } else {
            UpgradeRegistry.load(null);
        }

        org.bukkit.configuration.ConfigurationSection recipesSec = recipesConfig.contains("compression-recipes")
                ? recipesConfig.getConfigurationSection("compression-recipes")
                : getConfig().getConfigurationSection("compression-recipes");
        CompressionManager.loadRecipes(recipesSec);

        org.bukkit.configuration.ConfigurationSection compSec = recipesConfig.contains("compactor-recipes")
                ? recipesConfig.getConfigurationSection("compactor-recipes")
                : getConfig().getConfigurationSection("compactor-recipes");
        CompressionManager.loadCompactorRecipes(compSec);

        MinionRegistry.load(minionsConfig);

        if (skinsEnabled) {
            org.bukkit.configuration.ConfigurationSection skinsSec = (skinsConfig != null && skinsConfig.contains("skins"))
                    ? skinsConfig.getConfigurationSection("skins")
                    : skinsConfig;
            MinionSkinRegistry.load(skinsSec);
        } else {
            MinionSkinRegistry.load((org.bukkit.configuration.ConfigurationSection) null);
        }

        if (storageEnabled) {
            org.bukkit.configuration.ConfigurationSection storagesSec = (storagesConfig != null && storagesConfig.contains("storages"))
                    ? storagesConfig.getConfigurationSection("storages")
                    : storagesConfig;
            MinionStorageRegistry.load(storagesSec);
        } else {
            MinionStorageRegistry.load((org.bukkit.configuration.ConfigurationSection) null);
        }

        PriceRegistry.load();
        getLogger().info("Loaded " + MinionTier.getMaxTier() + " tiers, " + FuelRegistry.getKeys().size() + " fuels, " +
                UpgradeRegistry.getKeys().size() + " upgrades, " + MinionSkinRegistry.getAll().size() + " skins, " +
                MinionStorageRegistry.getAll().size() + " storages, and " + MinionRegistry.getAll().size() + " minion definitions.");
    }

    public String getMessage(String path, String defaultValue) {
        return resolveMessage(this.messagesConfig, getConfig(), path, defaultValue);
    }

    /**
     * Resolves a localized message key from {@code messages.yml} first, falling back to
     * {@code config.yml} for legacy setups, before returning {@code defaultValue}.
     */
    public static String resolveMessage(org.bukkit.configuration.file.FileConfiguration messagesCfg,
                                        org.bukkit.configuration.file.FileConfiguration mainCfg,
                                        String path,
                                        String defaultValue) {
        String resolved = resolveConfigString(messagesCfg, mainCfg, "messages." + path, path);
        if (resolved != null) {
            return resolved;
        }
        if ("not-enough-items".equals(path)) {
            resolved = resolveConfigString(messagesCfg, mainCfg, "messages.not-enough-resources", "not-enough-resources");
            if (resolved != null) {
                return resolved;
            }
        } else if ("not-enough-resources".equals(path)) {
            resolved = resolveConfigString(messagesCfg, mainCfg, "messages.not-enough-items", "not-enough-items");
            if (resolved != null) {
                return resolved;
            }
        }
        return defaultValue;
    }

    public String getDialogueString(String key, String defaultValue) {
        return resolveDialogueString(this.messagesConfig, getConfig(), key, defaultValue);
    }

    public static String resolveDialogueString(org.bukkit.configuration.file.FileConfiguration messagesCfg,
                                               org.bukkit.configuration.file.FileConfiguration mainCfg,
                                               String key,
                                               String defaultValue) {
        String resolved = resolveConfigString(messagesCfg, mainCfg, "dialogues." + key, null);
        return resolved != null ? resolved : defaultValue;
    }

    public long getDialogueLong(String key, long defaultValue) {
        return resolveDialogueLong(this.messagesConfig, getConfig(), key, defaultValue);
    }

    public static long resolveDialogueLong(org.bukkit.configuration.file.FileConfiguration messagesCfg,
                                           org.bukkit.configuration.file.FileConfiguration mainCfg,
                                           String key,
                                           long defaultValue) {
        String path = "dialogues." + key;
        if (messagesCfg != null && messagesCfg.contains(path)) {
            return messagesCfg.getLong(path, defaultValue);
        }
        if (mainCfg != null && mainCfg.contains(path)) {
            return mainCfg.getLong(path, defaultValue);
        }
        return defaultValue;
    }

    private static String resolveConfigString(org.bukkit.configuration.file.FileConfiguration primaryCfg,
                                              org.bukkit.configuration.file.FileConfiguration fallbackCfg,
                                              String namespacedPath,
                                              String barePath) {
        if (primaryCfg != null) {
            if (primaryCfg.contains(namespacedPath)) {
                return primaryCfg.getString(namespacedPath);
            }
            if (barePath != null && primaryCfg.contains(barePath)) {
                return primaryCfg.getString(barePath);
            }
        }
        if (fallbackCfg != null) {
            if (fallbackCfg.contains(namespacedPath)) {
                return fallbackCfg.getString(namespacedPath);
            }
            if (barePath != null && fallbackCfg.contains(barePath)) {
                return fallbackCfg.getString(barePath);
            }
        }
        return null;
    }

    public java.util.List<String> getDialogues(String archetype) {
        if (messagesConfig != null && messagesConfig.contains("dialogues.messages." + archetype)) {
            return messagesConfig.getStringList("dialogues.messages." + archetype);
        }
        if (getConfig() != null && getConfig().contains("dialogues.messages." + archetype)) {
            return getConfig().getStringList("dialogues.messages." + archetype);
        }
        return java.util.List.of();
    }

    public org.bukkit.configuration.file.FileConfiguration getTiersConfig() { return tiersConfig; }
    public org.bukkit.configuration.file.FileConfiguration getFuelsConfig() { return fuelsConfig; }
    public org.bukkit.configuration.file.FileConfiguration getUpgradesConfig() { return upgradesConfig; }
    public org.bukkit.configuration.file.FileConfiguration getRecipesConfig() { return recipesConfig; }
    public org.bukkit.configuration.file.FileConfiguration getMessagesConfig() { return messagesConfig; }
    public org.bukkit.configuration.file.FileConfiguration getMinionsConfig() { return minionsConfig; }
    public org.bukkit.configuration.file.FileConfiguration getSkinsConfig() { return skinsConfig; }
    public org.bukkit.configuration.file.FileConfiguration getStoragesConfig() { return storagesConfig; }
}
