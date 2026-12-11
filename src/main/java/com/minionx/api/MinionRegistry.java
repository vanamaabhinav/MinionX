package com.minionx.api;

import com.minionx.MinionX;
import com.minionx.item.CustomItemSpec;
import com.minionx.util.ColorUtil;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Registry holding all built-in and user-created Minion definitions.
 * Serializes custom minions directly to/from minions.yml.
 */
public class MinionRegistry {

    private static final Map<String, MinionDefinition> DEFINITIONS = new ConcurrentHashMap<>();
    private static final Set<String> DEFAULT_IDS = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final Map<String, String> DEFAULT_DISPLAY_NAMES = new ConcurrentHashMap<>();

    public static boolean isCustom(String id) {
        if (id == null)
            return false;
        return !DEFAULT_IDS.contains(id.toLowerCase());
    }

    public static boolean hasCustomDisplayNameOverride(String id) {
        if (id == null)
            return false;
        MinionDefinition def = DEFINITIONS.get(id.toLowerCase());
        if (def == null || def.getDisplayName() == null)
            return false;
        String orig = DEFAULT_DISPLAY_NAMES.get(id.toLowerCase());
        return orig == null || !def.getDisplayName().equals(orig);
    }

    public static void register(MinionDefinition def) {
        if (def == null)
            return;
        DEFINITIONS.put(def.getId().toLowerCase(), def);
    }

    public static void unregister(String id) {
        if (id == null)
            return;
        DEFINITIONS.remove(id.toLowerCase());
    }

    static {
        registerDefaults();
    }

    public static void load() {
        if (MinionX.getInstance() == null)
            return;
        File file = new File(MinionX.getInstance().getDataFolder(), "minions.yml");
        if (!file.exists())
            return;
        load(YamlConfiguration.loadConfiguration(file));
    }

    public static void load(ConfigurationSection config) {
        DEFINITIONS.clear();
        registerDefaults();

        if (config == null)
            return;

        ConfigurationSection section = config.getConfigurationSection("custom-minions");
        if (section == null) {
            section = config.getConfigurationSection("minions");
        }
        if (section == null) {
            section = config;
        }

        for (String id : section.getKeys(false)) {
            if ("custom-minions".equalsIgnoreCase(id) || "minions".equalsIgnoreCase(id))
                continue;
            ConfigurationSection sec = section.getConfigurationSection(id);
            if (sec == null)
                continue;

            MinionDefinition existing = DEFINITIONS.get(id.toLowerCase());

            String name = sec.contains("display-name")
                    ? ColorUtil.color(sec.getString("display-name", id))
                    : (existing != null ? existing.getDisplayName() : ColorUtil.color(id));
            String archStr = sec.getString("archetype",
                    existing != null ? existing.getArchetype().name() : "MINER").toUpperCase();
            MinionArchetype archetype;
            try {
                archetype = MinionArchetype.valueOf(archStr);
            } catch (IllegalArgumentException e) {
                archetype = existing != null ? existing.getArchetype() : MinionArchetype.MINER;
            }

            String skull = sec.getString("skull-texture",
                    existing != null ? existing.getDefaultSkullTexture() : null);
            String armorMatName = sec.getString("armor-material",
                    existing != null && existing.getDefaultArmorMaterial() != null
                            ? existing.getDefaultArmorMaterial().name()
                            : "LEATHER_CHESTPLATE");
            Material armorMat = Material.matchMaterial(armorMatName);
            if (armorMat == null && existing != null) {
                armorMat = existing.getDefaultArmorMaterial();
            }

            Color armorColor = resolveConfigColor(sec, "armor-color",
                    existing != null ? existing.getDefaultArmorColor() : Color.fromRGB(120, 120, 120));

            ItemStack handItem = resolveConfigHandItem(sec,
                    existing != null ? existing.getDefaultHandItem() : new ItemStack(Material.STONE_PICKAXE));

            String targetBlockName = sec.getString("target-block");
            if (targetBlockName == null) {
                targetBlockName = sec.getString("target-crop",
                        sec.getString("target-log", sec.getString("target-sapling")));
            }
            Material targetBlock = targetBlockName != null
                    ? Material.matchMaterial(targetBlockName)
                    : (existing != null ? existing.getTargetBlock() : null);
            String targetMob = sec.contains("target-mob") || sec.contains("target-entity")
                    ? sec.getString("target-mob", sec.getString("target-entity"))
                    : (existing != null ? existing.getTargetMob() : null);

            List<MinionDefinition.DropEntry> drops = new ArrayList<>();
            if (sec.isList("drops")) {
                List<Map<?, ?>> dropMaps = sec.getMapList("drops");
                for (Map<?, ?> map : dropMaps) {
                    CustomItemSpec spec = CustomItemSpec.fromMap(map);
                    drops.add(new MinionDefinition.DropEntry(spec));
                }
            }

            if (drops.isEmpty()) {
                if (sec.contains("drop-item")) {
                    ItemStack dropItem = sec.getItemStack("drop-item");
                    if (dropItem == null) {
                        String dMat = sec.getString("drop-item", "COBBLESTONE");
                        Material dm = Material.matchMaterial(dMat);
                        int dAmount = sec.getInt("drop-amount", 1);
                        dropItem = new ItemStack(dm != null ? dm : Material.COBBLESTONE, dAmount);
                    }
                    drops.add(new MinionDefinition.DropEntry(dropItem, dropItem.getAmount(), 1.0));

                    ItemStack secDrop = sec.getItemStack("secondary-drop");
                    double secChance = sec.getDouble("secondary-chance", 0.0);
                    if (secDrop != null && secChance > 0) {
                        drops.add(new MinionDefinition.DropEntry(secDrop, secDrop.getAmount(), secChance));
                    }
                } else if (existing != null && !existing.getDrops().isEmpty()) {
                    drops.addAll(existing.getDrops());
                } else {
                    drops.add(new MinionDefinition.DropEntry(new ItemStack(Material.COBBLESTONE), 1, 1.0));
                }
            }

            int xp = sec.getInt("xp-per-harvest", existing != null ? existing.getXpPerHarvest() : 0);
            double delay = sec.getDouble("action-delay", existing != null ? existing.getDefaultActionDelay() : 14.0);
            int slots = sec.getInt("storage-slots", existing != null ? existing.getDefaultStorageSlots() : 1);
            int maxTier = sec.getInt("max-tier", existing != null ? existing.getMaxTier() : 12);

            MinionDefinition def = new MinionDefinition(id, name, archetype, skull, armorMat, armorColor, handItem,
                    targetBlock, targetMob, drops, xp, delay, slots);
            def.setMaxTier(maxTier);

            if (existing != null && !existing.getTierStyles().isEmpty()) {
                for (Map.Entry<Integer, MinionDefinition.TierStyle> tsEntry : existing.getTierStyles().entrySet()) {
                    def.addTierStyle(tsEntry.getKey(), tsEntry.getValue());
                }
            }

            // Load optional per-tier styles
            ConfigurationSection tierSec = sec.getConfigurationSection("tier-styles");
            if (tierSec != null) {
                for (String tKey : tierSec.getKeys(false)) {
                    try {
                        int tier = Integer.parseInt(tKey);
                        ConfigurationSection ts = tierSec.getConfigurationSection(tKey);
                        if (ts != null) {
                            MinionDefinition.TierStyle prevStyle = def.getTierStyles().get(tier);
                            String tSkull = ts.getString("skull-texture",
                                    prevStyle != null ? prevStyle.getSkullTexture() : null);
                            String aMatStr = ts.getString("armor-material");
                            Material tArmor = aMatStr != null ? Material.matchMaterial(aMatStr)
                                    : (prevStyle != null ? prevStyle.getArmorMaterial() : null);

                            Color tCol = ts.contains("armor-color")
                                    ? resolveConfigColor(ts, "armor-color", armorColor)
                                    : (prevStyle != null ? prevStyle.getArmorColor() : null);

                            ItemStack tHand = (ts.contains("hand-item") || ts.contains("held-tool"))
                                    ? resolveConfigHandItem(ts, handItem)
                                    : (prevStyle != null ? prevStyle.getHandItem() : null);

                            def.addTierStyle(tier, new MinionDefinition.TierStyle(tSkull, tArmor, tCol, tHand));
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            // Load optional per-minion tier overrides (action-delay, storage-slots,
            // upgrade-cost)
            ConfigurationSection tiersSec = sec.getConfigurationSection("tiers");
            if (tiersSec != null) {
                for (String tKey : tiersSec.getKeys(false)) {
                    try {
                        int t = Integer.parseInt(tKey);
                        ConfigurationSection tDataSec = tiersSec.getConfigurationSection(tKey);
                        if (tDataSec != null) {
                            double tDelay = tDataSec.getDouble("action-delay", MinionTier.getActionDelay(t));
                            int tSlots = tDataSec.getInt("storage-slots", MinionTier.getStorageSlots(t));
                            int tCost = tDataSec.getInt("upgrade-cost", MinionTier.getUpgradeCost(t));
                            List<UpgradeRequirement> reqs = new ArrayList<>();
                            if (tDataSec.isList("upgrade-requirements")) {
                                for (Map<?, ?> rMap : tDataSec.getMapList("upgrade-requirements")) {
                                    UpgradeRequirement r = UpgradeRequirement.fromConfig(rMap);
                                    if (r != null)
                                        reqs.add(r);
                                }
                            }
                            def.setTierData(t, new MinionTier.TierData(tDelay, tSlots, tCost, reqs));
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            DEFINITIONS.put(id.toLowerCase(), def);
        }
        // Populate missing default/tier heads (e.g. amethyst on upgraded servers with older minions.yml)
        loadMinionHeads(true);
    }

    public static void saveCustomMinion(MinionDefinition def) {
        DEFINITIONS.put(def.getId().toLowerCase(), def);

        if (MinionX.getInstance() == null)
            return;
        File file = new File(MinionX.getInstance().getDataFolder(), "minions.yml");
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }
        YamlConfiguration config = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();

        String path = "custom-minions." + def.getId().toLowerCase();
        config.set(path + ".display-name", def.getDisplayName());
        config.set(path + ".archetype", def.getArchetype().name());
        config.set(path + ".skull-texture", def.getSkullTexture(1));
        config.set(path + ".armor-material", def.getArmorMaterial(1).name());
        config.set(path + ".armor-color.red", def.getArmorColor(1).getRed());
        config.set(path + ".armor-color.green", def.getArmorColor(1).getGreen());
        config.set(path + ".armor-color.blue", def.getArmorColor(1).getBlue());
        config.set(path + ".hand-item", serializeHandItem(def.getHandItem(1)));
        config.set(path + ".target-block", def.getTargetBlock() != null ? def.getTargetBlock().name() : null);
        config.set(path + ".target-mob", def.getTargetMob());

        List<Map<String, Object>> dropList = new ArrayList<>();
        for (MinionDefinition.DropEntry entry : def.getDrops()) {
            dropList.add(entry.toConfigMap());
        }
        config.set(path + ".drops", dropList);

        config.set(path + ".xp-per-harvest", def.getXpPerHarvest());
        config.set(path + ".action-delay", def.getDefaultActionDelay());
        config.set(path + ".storage-slots", def.getDefaultStorageSlots());
        config.set(path + ".max-tier", def.getMaxTier());

        if (!def.getCustomTiers().isEmpty()) {
            for (Map.Entry<Integer, MinionTier.TierData> entry : def.getCustomTiers().entrySet()) {
                String tPath = path + ".tiers." + entry.getKey();
                config.set(tPath + ".action-delay", entry.getValue().getActionDelay());
                config.set(tPath + ".storage-slots", entry.getValue().getStorageSlots());
                config.set(tPath + ".upgrade-cost", entry.getValue().getUpgradeCost());
                if (entry.getValue().hasCustomRequirements()) {
                    List<Map<String, Object>> rList = new ArrayList<>();
                    for (UpgradeRequirement r : entry.getValue().getRequirements()) {
                        rList.add(r.toConfigMap());
                    }
                    config.set(tPath + ".upgrade-requirements", rList);
                } else {
                    config.set(tPath + ".upgrade-requirements", null);
                }
            }
        }

        if (def.getTierStyles() != null && !def.getTierStyles().isEmpty()) {
            for (Map.Entry<Integer, MinionDefinition.TierStyle> entry : def.getTierStyles().entrySet()) {
                String tsPath = path + ".tier-styles." + entry.getKey();
                MinionDefinition.TierStyle style = entry.getValue();
                if (style != null) {
                    if (style.getSkullTexture() != null) {
                        config.set(tsPath + ".skull-texture", style.getSkullTexture());
                    }
                    if (style.getArmorMaterial() != null) {
                        config.set(tsPath + ".armor-material", style.getArmorMaterial().name());
                    }
                    if (style.getArmorColor() != null) {
                        config.set(tsPath + ".armor-color.red", style.getArmorColor().getRed());
                        config.set(tsPath + ".armor-color.green", style.getArmorColor().getGreen());
                        config.set(tsPath + ".armor-color.blue", style.getArmorColor().getBlue());
                    }
                    if (style.getHandItem() != null) {
                        config.set(tsPath + ".hand-item", serializeHandItem(style.getHandItem()));
                    }
                }
            }
        }

        try {
            config.save(file);
        } catch (IOException e) {
            MinionX.getInstance().getLogger().log(Level.SEVERE, "Failed to save custom minion to minions.yml", e);
        }
    }

    private static Color resolveConfigColor(ConfigurationSection sec, String path, Color fallback) {
        if (sec.contains(path) && !sec.isConfigurationSection(path)) {
            Color parsed = ColorUtil.parseColor(sec.get(path));
            if (parsed != null)
                return parsed;
        }
        if (sec.isConfigurationSection(path)) {
            int defR = fallback != null ? fallback.getRed() : 120;
            int defG = fallback != null ? fallback.getGreen() : 120;
            int defB = fallback != null ? fallback.getBlue() : 120;
            int r = sec.getInt(path + ".red", defR);
            int g = sec.getInt(path + ".green", defG);
            int b = sec.getInt(path + ".blue", defB);
            return Color.fromRGB(r, g, b);
        }
        return fallback != null ? fallback : Color.fromRGB(120, 120, 120);
    }

    private static ItemStack resolveConfigHandItem(ConfigurationSection sec, ItemStack fallback) {
        ItemStack handItem = sec.getItemStack("hand-item");
        if (handItem == null) {
            String toolStr = sec.getString("hand-item", sec.getString("held-tool"));
            if (toolStr != null) {
                Material hMat = Material.matchMaterial(toolStr);
                if (hMat != null)
                    handItem = new ItemStack(hMat);
            }
        }
        return handItem != null ? handItem
                : (fallback != null ? fallback.clone() : new ItemStack(Material.STONE_PICKAXE));
    }

    private static Object serializeHandItem(ItemStack item) {
        if (item == null)
            return null;
        try {
            if (!item.hasItemMeta() && item.getAmount() == 1) {
                return item.getType().name();
            }
        } catch (Throwable ignored) {
            if (item.getAmount() == 1) {
                return item.getType().name();
            }
        }
        return item;
    }

    public static void saveMinionTier(String minionId, int tier, MinionTier.TierData data) {
        if (minionId == null)
            return;
        MinionDefinition def = DEFINITIONS.get(minionId.toLowerCase());
        if (def != null) {
            def.setTierData(tier, data);
            saveCustomMinion(def);
        }
    }

    private static void registerDefaults() {
        DEFAULT_IDS.clear();
        // --- 1. MINING MINIONS ---
        DEFINITIONS.put("cobblestone", new MinionDefinition("cobblestone", ColorUtil.color("&aCobblestone"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMmY5MzI4OWE4MmJkMmEwNmNiYmU2MWI3MzNjZmRjMWYxYmQ5M2M0MzQwZjdhOTBhYmQ5YmRkYTc3NDEwOTA3MSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(120, 120, 120), new ItemStack(Material.STONE_PICKAXE),
                Material.COBBLESTONE, null, new ItemStack(Material.COBBLESTONE), 0, 14.0, 1));

        DEFINITIONS.put("iron", new MinionDefinition("iron", ColorUtil.color("&fIron"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYWY0MzUwMjJjYjM4MDlhNjhkYjBmY2NmYTg5OTNmYzE5NTRkYzY5N2E3MTgxNDk0OTA1YjAzZmRkYTAzNWU0YSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(220, 220, 220), new ItemStack(Material.IRON_PICKAXE),
                Material.IRON_ORE, null, new ItemStack(Material.RAW_IRON), 1, 14.0, 1));

        DEFINITIONS.put("diamond", new MinionDefinition("diamond", ColorUtil.color("&bDiamond"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjM1NGJiZTYwNGRmZTU4YmY5MmU3NzI5NzMwZDBjOGUzNzg0NGU4MzFlZTM4MTZkN2U4NDI3YzI3YTE4MjRhMiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(80, 220, 230), new ItemStack(Material.DIAMOND_PICKAXE),
                Material.DIAMOND_ORE, null, new ItemStack(Material.DIAMOND), 5, 14.0, 1));

        DEFINITIONS.put("coal", new MinionDefinition("coal", ColorUtil.color("&8Coal"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDI1YjhkMmVhOTY1Yzc4MDY1MmQyOWMyNmIxNTcyNjg2ZmQ3NGY2ZmU2NDAzYjVhMzgwMDk1OWZlYjJhZDkzNSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(40, 40, 40), new ItemStack(Material.STONE_PICKAXE),
                Material.COAL_ORE, null, new ItemStack(Material.COAL), 1, 15.0, 1));

        DEFINITIONS.put("gold", new MinionDefinition("gold", ColorUtil.color("&6Gold"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjZkYTA0ZWQ4YzgxMGJlMjliYmE1M2M2MmU3MTJkNjVjZmIyNTIzODExN2I5NGQ3ZTg1YTQ2MTU3NzViZjE0ZiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(255, 215, 0), new ItemStack(Material.IRON_PICKAXE),
                Material.GOLD_ORE, null, new ItemStack(Material.RAW_GOLD), 3, 14.0, 1));

        DEFINITIONS.put("emerald", new MinionDefinition("emerald", ColorUtil.color("&aEmerald"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWJmNTdmMzQwMWIxMzBjNmI1MzgwOGYyYjFlMTE5Y2M3Yjk4NDYyMmRhYzcwNzdiYmQ1MzQ1NGUxZjY1YmJmMCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(50, 205, 50), new ItemStack(Material.IRON_PICKAXE),
                Material.EMERALD_ORE, null, new ItemStack(Material.EMERALD), 5, 14.0, 1));

        DEFINITIONS.put("redstone", new MinionDefinition("redstone", ColorUtil.color("&cRedstone"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWVkZWZjZjFhODlkNjg3YTBhNGVjZjE1ODk5NzdhZjFlNTIwZmM2NzNjNDhhMDQzNGJlNDI2NjEyZThmYWE2NyJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(220, 20, 60), new ItemStack(Material.IRON_PICKAXE),
                Material.REDSTONE_ORE, null, new ItemStack(Material.REDSTONE, 4), 2, 14.0, 1));

        DEFINITIONS.put("lapis", new MinionDefinition("lapis", ColorUtil.color("&9Lapis"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNjRmZDk3YjkzNDZjMTIwOGMxZGIzOTU3NTMwY2RmYzU3ODllM2U2NTk0Mzc4NmIwMDcxY2YyYjI5MDRhNmI1YyJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(30, 60, 180), new ItemStack(Material.IRON_PICKAXE),
                Material.LAPIS_ORE, null, new ItemStack(Material.LAPIS_LAZULI, 4), 2, 14.0, 1));

        DEFINITIONS.put("obsidian", new MinionDefinition("obsidian", ColorUtil.color("&5Obsidian"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzIwYzI5YWI5NjY2MzdjYjlhZWNjMzRlZTc2ZDVhMDEzMDQ2MWUwYzRmZGIwOGNkYWY4MDkzOWZhMTIwOTEwMiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(30, 20, 45), new ItemStack(Material.DIAMOND_PICKAXE),
                Material.OBSIDIAN, null, new ItemStack(Material.OBSIDIAN), 8, 24.0, 1));

        DEFINITIONS.put("quartz", new MinionDefinition("quartz", ColorUtil.color("&fNether Quartz"),
                MinionArchetype.MINER,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZDI3MDA5M2JlNjJkZmQzMDE5ZjkwODA0M2RiNTcwYjVkZmQzNjZmZDUzNDVmY2NmOWRhMzQwZTc1YzcwMWE2MCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(240, 235, 230), new ItemStack(Material.IRON_PICKAXE),
                Material.NETHER_QUARTZ_ORE, null, new ItemStack(Material.QUARTZ), 3, 14.0, 1));

        // --- 2. FORAGING MINIONS ---
        DEFINITIONS.put("oak", new MinionDefinition("oak", ColorUtil.color("&aOak Wood"),
                MinionArchetype.FORAGING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNTdlNGEzMGYzNjEyMDRlYTljZGVkM2ZiZmY4NTAxNjA3MzFhMDA4MWNjNDUyY2ZlMjZhZWQ0OGU5N2Y2MzY0YiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(140, 100, 60), new ItemStack(Material.STONE_AXE),
                Material.OAK_LOG, null, new ItemStack(Material.OAK_LOG), new ItemStack(Material.APPLE), 0.05, 1, 14.0,
                1));

        DEFINITIONS.put("birch", new MinionDefinition("birch", ColorUtil.color("&fBirch Wood"),
                MinionArchetype.FORAGING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWI3NDEwOWRiYjg4MTc4YWZiN2E5ODc0YWZjNjgyOTA0Y2VkYjNkZjc1OTc4YTUxZjdiZWViMjhmOTI0MjUxIn19fQ==",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(220, 215, 190), new ItemStack(Material.STONE_AXE),
                Material.BIRCH_LOG, null, new ItemStack(Material.BIRCH_LOG), new ItemStack(Material.BIRCH_SAPLING),
                0.05, 1, 14.0, 1));

        DEFINITIONS.put("spruce", new MinionDefinition("spruce", ColorUtil.color("&2Spruce Wood"),
                MinionArchetype.FORAGING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvN2JhMDRiZmU1MTY5NTVmZDQzOTMyZGNiMzNiZDVlYWMyMGIzOGEyMzFkOWZhODQxNWIzZmIzMDFmNjBmNzM2MyJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(80, 50, 30), new ItemStack(Material.STONE_AXE),
                Material.SPRUCE_LOG, null, new ItemStack(Material.SPRUCE_LOG), null, 0.0, 1, 14.0, 1));

        DEFINITIONS.put("dark_oak", new MinionDefinition("dark_oak", ColorUtil.color("&8Dark Oak Wood"),
                MinionArchetype.FORAGING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNWVjZGM4ZDZiMmI3ZTA4MWVkOWMzNjYwOTA1MmM5MTg3OWI4OTczMGI5OTUzYWRiYzk4N2UyNWJmMTZjNTU4MSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(60, 40, 25), new ItemStack(Material.STONE_AXE),
                Material.DARK_OAK_LOG, null, new ItemStack(Material.DARK_OAK_LOG), new ItemStack(Material.APPLE), 0.05,
                1, 14.0, 1));

        DEFINITIONS.put("acacia", new MinionDefinition("acacia", ColorUtil.color("&6Acacia Wood"),
                MinionArchetype.FORAGING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDIxODNlYWY1YjEzM2I4MzhkYjEzZDE0NTI0N2UzODlhYjRiNGYzM2M2Nzg0NjM2Mzc5MmRjM2Q4MmI1MjRjMCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(190, 95, 45), new ItemStack(Material.STONE_AXE),
                Material.ACACIA_LOG, null, new ItemStack(Material.ACACIA_LOG), null, 0.0, 1, 14.0, 1));

        DEFINITIONS.put("jungle", new MinionDefinition("jungle", ColorUtil.color("&eJungle Wood"),
                MinionArchetype.FORAGING,
                "eyJ0aW1lc3RhbXAiOjE1NTc5MTk4MTgzOTYsInByb2ZpbGVJZCI6IjVkMjRiYTBiMjg4YzQyOTM4YmExMGVjOTkwNjRkMjU5IiwicHJvZmlsZU5hbWUiOiIxbnYzbnQxdjN0NGwzbnQiLCJzaWduYXR1cmVSZXF1aXJlZCI6dHJ1ZSwidGV4dHVyZXMiOnsiU0tJTiI6eyJ1cmwiOiJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzJmZTczZDk4MTY5MGMxYmUzNDZhMTYzMzE4MTljNGU4ODAwODU5ZmNkYzNlNTE1MzcxOGM2YWQ0NTg2MTkyNGMifX19",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(150, 110, 70), new ItemStack(Material.STONE_AXE),
                Material.JUNGLE_LOG, null, new ItemStack(Material.JUNGLE_LOG), null, 0.0, 1, 14.0, 1));

        // --- 3. FARMING MINIONS ---
        // Wheat: 1x Wheat + 1x Seeds (low-confidence third-party blog source)
        DEFINITIONS.put("wheat", new MinionDefinition("wheat", ColorUtil.color("&eWheat"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYmJjNTcxYzU1MjczMzYzNTJlMmZlZTJiNDBhOWVkZmEyZTgwOWY2NDIzMDc3OWFhMDEyNTNjNmFhNTM1ODgxYiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(220, 190, 80), new ItemStack(Material.IRON_HOE),
                Material.WHEAT, null, new ItemStack(Material.WHEAT), new ItemStack(Material.WHEAT_SEEDS), 1.0, 1, 12.0,
                1));

        // Carrot: 3x per harvest (unverified design choice)
        DEFINITIONS.put("carrot", new MinionDefinition("carrot", ColorUtil.color("&6Carrot"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNGJhZWE5OTBiNDVkMzMwOTk4Y2IwYzFmODUxNWMyN2IyNGY5M2JmZjFkZjBkYjA1NmU2NDdmODIwMGQwM2I5ZCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(230, 130, 30), new ItemStack(Material.IRON_HOE),
                Material.CARROTS, null, new ItemStack(Material.CARROT, 3), null, 0.0, 1, 12.0, 1));

        // Potato: 3x per harvest + 2% Poisonous Potato (unverified design choice)
        DEFINITIONS.put("potato", new MinionDefinition("potato", ColorUtil.color("&ePotato"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvN2RkYTM1YTA0NGNiMDM3NGI1MTYwMTVkOTkxYTBmNjViZjdkMGZiNjU2NmUzNTA0OTY2NDJjZjIwNTlmZjFkOSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(200, 160, 90), new ItemStack(Material.IRON_HOE),
                Material.POTATOES, null, new ItemStack(Material.POTATO, 3), new ItemStack(Material.POISONOUS_POTATO), 0.02,
                1, 12.0, 1));

        // Pumpkin: 1x per harvest (confirmed)
        DEFINITIONS.put("pumpkin", new MinionDefinition("pumpkin", ColorUtil.color("&6Pumpkin"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjNmYjY2M2U4NDNhN2RhNzg3ZTI5MGYyM2M4YWYyZjk3ZjdiNmY1NzJmYTU5YTBkNGQwMjE4NmRiNmVhYWJiNyJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(220, 120, 20), new ItemStack(Material.IRON_AXE),
                Material.PUMPKIN, null, new ItemStack(Material.PUMPKIN), null, 0.0, 1, 16.0, 1));

        // Melon: 5 slices per harvest (confirmed)
        DEFINITIONS.put("melon", new MinionDefinition("melon", ColorUtil.color("&aMelon"),
                MinionArchetype.FARMING,
                "eyJ0aW1lc3RhbXAiOjE1NTc5MjA1Mjg4MzQsInByb2ZpbGVJZCI6ImRkZWQ1NmUxZWY4YjQwZmU4YWQxNjI5MjBmN2FlY2RhIiwicHJvZmlsZU5hbWUiOiJEaXNjb3JkQXBwIiwic2lnbmF0dXJlUmVxdWlyZWQiOnRydWUsInRleHR1cmVzIjp7IlNLSU4iOnsidXJsIjoiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS85NWQ1NDUzOWFjOGQzZmJhOTY5NmM5MWY0ZGNjN2YxNWMzMjBhYjg2MDI5ZDVjOTJmMTIzNTlhYmQ0ZGY4MTFlIn19fQ==",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(120, 180, 50), new ItemStack(Material.IRON_AXE),
                Material.MELON, null, new ItemStack(Material.MELON_SLICE, 5), null, 0.0, 1, 14.0, 1));

        // Sugar Cane: 3x per harvest (confirmed)
        DEFINITIONS.put("sugar_cane", new MinionDefinition("sugar_cane", ColorUtil.color("&aSugar Cane"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMmZjZWQwZTgwZjBkN2E1ZDFmNDVhMWE3MjE3ZTZhOTllYTk3MjAxNTZjNjNmNmVmYzg0OTE2ZDQ4MzdmYWJkZSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(140, 210, 100), new ItemStack(Material.DIAMOND_HOE),
                Material.SUGAR_CANE, null, new ItemStack(Material.SUGAR_CANE, 3), null, 0.0, 1, 14.0, 1));

        // Cactus: 3x per harvest (confirmed)
        DEFINITIONS.put("cactus", new MinionDefinition("cactus", ColorUtil.color("&2Cactus"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWY5M2VjNmU2N2E2Y2QyNzJjOWE5Njg0YjY3ZGY2MjU4NGNiMDg0YTI2NWVlZTNjZGUxNDFkMjBlNzBkN2Q3MiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(50, 140, 50), new ItemStack(Material.IRON_SWORD),
                Material.CACTUS, null, new ItemStack(Material.CACTUS, 3), null, 0.0, 1, 16.0, 1));

        // Nether Wart: 2.5 average per harvest (confirmed: 2 @ 100% + 1 @ 50%)
        DEFINITIONS.put("nether_wart", new MinionDefinition("nether_wart", ColorUtil.color("&4Nether Wart"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNzFhNDYyMGJiMzQ1OWMxYzJmYTc0YjIxMGIxYzA3YjRhMDIyNTQzNTFmNzUxNzNlNjQzYTBlMDA5YTYzZjU1OCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(150, 20, 30), new ItemStack(Material.IRON_HOE),
                Material.NETHER_WART, null,
                java.util.List.of(
                        new MinionDefinition.DropEntry(new ItemStack(Material.NETHER_WART), 2, 1.0),
                        new MinionDefinition.DropEntry(new ItemStack(Material.NETHER_WART), 1, 0.5)),
                1, 16.0, 1));

        // Unified Mushroom: 1x per harvest (confirmed: 50% Red Mushroom / 50% Brown Mushroom)
        DEFINITIONS.put("mushroom", new MinionDefinition("mushroom", ColorUtil.color("&cMushroom"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNGEzYjU4MzQxZDE5NmE5ODQxZWYxNTI2YjM2NzIwOWNiYzlmOTY3NjdjMjRmNWY1ODdjZjQxM2Q0MmI3NGE5MyJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(180, 40, 40), new ItemStack(Material.IRON_HOE),
                Material.RED_MUSHROOM, null,
                java.util.List.of(
                        new MinionDefinition.DropEntry(new ItemStack(Material.RED_MUSHROOM), 1, 0.5),
                        new MinionDefinition.DropEntry(new ItemStack(Material.BROWN_MUSHROOM), 1, 0.5)),
                1, 16.0, 1));

        // Cocoa Beans: 3x per harvest
        DEFINITIONS.put("cocoa_beans", new MinionDefinition("cocoa_beans", ColorUtil.color("&6Cocoa Beans"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzM5ODJjYjRhMjM4ZTExODlmZGIxODI5NDMzYTcxNDNjZmExOThhMjc2YzhhOWMzNDIyMTdjZmNiMmUzZDM4In19fQ==",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(115, 70, 35), new ItemStack(Material.IRON_AXE),
                Material.COCOA, null, new ItemStack(Material.COCOA_BEANS, 3), null, 0.0, 1, 15.0, 1));

        // --- 4. COMBAT & HUSBANDRY MINIONS ---
        DEFINITIONS.put("zombie", new MinionDefinition("zombie", ColorUtil.color("&cZombie"),
                MinionArchetype.COMBAT,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTk2MDYzYTg4NGQzOTAxYzQxZjM1YjY5YThjOWY0MDFjNjFhYzlmNjMzMGY5NjRmODBjMzUzNTJjM2U4YmZiMCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(50, 120, 50), new ItemStack(Material.IRON_SWORD),
                null, "ZOMBIE", new ItemStack(Material.ROTTEN_FLESH), 5, 12.0, 1));

        DEFINITIONS.put("skeleton", new MinionDefinition("skeleton", ColorUtil.color("&fSkeleton"),
                MinionArchetype.COMBAT,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMmZlMDA5YzVjZmE0NGMwNWM4OGU1ZGYwNzBhZTI1MzNiZDY4MmE3MjhlMGIzM2JmYzkzZmQ5MmE2ZTVmM2Y2NCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(200, 200, 200), new ItemStack(Material.BOW),
                null, "SKELETON", new ItemStack(Material.BONE), 5, 12.0, 1));

        DEFINITIONS.put("spider", new MinionDefinition("spider", ColorUtil.color("&8Spider"),
                MinionArchetype.COMBAT,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTc3YzRjMjg0ZTEwZGVhMDM4ZjAwNGQ3ZWI0M2FjNDkzZGU2OWYzNDhkNDZiNWMxZjhlZjgxNTRlYzJhZmRkMCJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(50, 40, 40), new ItemStack(Material.IRON_SWORD),
                null, "SPIDER", new ItemStack(Material.STRING), new ItemStack(Material.SPIDER_EYE), 0.5, 4, 13.0, 1));

        DEFINITIONS.put("creeper", new MinionDefinition("creeper", ColorUtil.color("&aCreeper"),
                MinionArchetype.COMBAT,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNTRhOTJjMmY4YzFiMzc3NGU4MDQ5MjIwMGQwYjIyMThkN2IwMTkzMTRhNzNjOWNiNWI5ZjA0Y2ZjYWNlYzQ3MSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(50, 180, 50), new ItemStack(Material.IRON_SWORD),
                null, "CREEPER", new ItemStack(Material.GUNPOWDER), 5, 14.0, 1));

        DEFINITIONS.put("enderman", new MinionDefinition("enderman", ColorUtil.color("&5Enderman"),
                MinionArchetype.COMBAT,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTQ2MGQyMGJhMWU5Y2QxZDRjZmQ2ZDVmYjAxNzlmZjQxNTk3YWM2ZDI0NjFiZDdjY2RiNThiMjAyOTFlYzQ2ZSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(20, 20, 25), new ItemStack(Material.DIAMOND_SWORD),
                null, "ENDERMAN", new ItemStack(Material.ENDER_PEARL), 6, 16.0, 1));

        DEFINITIONS.put("blaze", new MinionDefinition("blaze", ColorUtil.color("&6Blaze"),
                MinionArchetype.COMBAT,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDNmMzJlYmRjMDQ2Njc1YTkzNmYyMTQxNjRkYmQzYzJmYmQyZTg0YjRiZGU3Mzc0ODNhZWNkOWJiYmNiMDNmMSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(255, 140, 0), new ItemStack(Material.DIAMOND_SWORD),
                null, "BLAZE", new ItemStack(Material.BLAZE_ROD), 6, 16.0, 1));

        DEFINITIONS.put("cow", new MinionDefinition("cow", ColorUtil.color("&fCow"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYzJmZDg5NzZlMWI2NGFlYmZkMzhhZmJlNjJhYTE0Mjk5MTQyNTNkZjM0MTdhY2UxZjU4OWU1Y2Y0NWZiZDcxNyJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(90, 60, 40), new ItemStack(Material.IRON_SWORD),
                null, "COW", new ItemStack(Material.BEEF), new ItemStack(Material.LEATHER), 0.5, 3, 15.0, 1));

        DEFINITIONS.put("pig", new MinionDefinition("pig", ColorUtil.color("&dPig"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYTliYjVmMGM1NjQwOGM3M2NmYTQxMjM0NWM4ZmM1MWY3NWI2YzczMTFhZTYwZTcwOTljNDc4MWM0ODc2MDU2MiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(240, 150, 160), new ItemStack(Material.IRON_SWORD),
                null, "PIG", new ItemStack(Material.PORKCHOP), null, 0.0, 3, 15.0, 1));

        DEFINITIONS.put("chicken", new MinionDefinition("chicken", ColorUtil.color("&fChicken"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYTA0YjdkYTEzYjBhOTc4Mzk4NDZhYTU2NDhmNWFjNjczNmJhMGNhOWZiZjM4Y2QzNjY5MTZlNDE3MTUzZmQ3ZiJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(230, 230, 230), new ItemStack(Material.IRON_SWORD),
                null, "CHICKEN", new ItemStack(Material.CHICKEN), new ItemStack(Material.FEATHER), 0.5, 2, 14.0, 1));

        DEFINITIONS.put("sheep", new MinionDefinition("sheep", ColorUtil.color("&fSheep"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZmQxNWQ0YjhiY2U3MDhmNzdmOTYzZjFiNGU4N2IxYjk2OWZlZjE3NjZhM2U5YjY3YjI0OWM1OWQ1ZTgwZThjNSJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(220, 220, 220), new ItemStack(Material.SHEARS),
                null, "SHEEP", new ItemStack(Material.MUTTON), new ItemStack(Material.WHITE_WOOL), 1.0, 3, 14.0, 1));

        DEFINITIONS.put("rabbit", new MinionDefinition("rabbit", ColorUtil.color("&6Rabbit"),
                MinionArchetype.FARMING,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWY1OWMwNTJkMzM5YmI2MzA1Y2FkMzcwZmQ4YzUyZjU4MjY5YTk1N2RmYWY0MzNhMjU1NTk3ZDk1ZTY4YTM3MyJ9fX0=",
                Material.LEATHER_CHESTPLATE, Color.fromRGB(180, 130, 90), new ItemStack(Material.IRON_SWORD),
                null, "RABBIT", new ItemStack(Material.RABBIT), new ItemStack(Material.RABBIT_HIDE), 0.5, 3, 14.0, 1));
        DEFAULT_IDS.addAll(DEFINITIONS.keySet());
        DEFAULT_DISPLAY_NAMES.clear();
        DEFINITIONS.forEach((k, v) -> DEFAULT_DISPLAY_NAMES.put(k, v.getDisplayName()));
        loadMinionHeads(false);
    }

    private static void loadMinionHeads(boolean fillMissingOnly) {
        InputStream in = MinionRegistry.class.getClassLoader().getResourceAsStream("minion_heads.yml");
        if (in == null)
            return;
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(reader);
            ConfigurationSection headsSec = config.getConfigurationSection("heads");
            if (headsSec == null)
                return;

            for (String minionKey : headsSec.getKeys(false)) {
                String minionId = minionKey.toLowerCase();
                MinionDefinition def = DEFINITIONS.get(minionId);
                ConfigurationSection tiersSec = headsSec.getConfigurationSection(minionKey);
                if (def == null || tiersSec == null)
                    continue;

                String tier1Texture = null;
                for (int tier = 1; tier <= 12; tier++) {
                    String tierStr = String.valueOf(tier);
                    String texture = tiersSec.getString(tierStr);
                    if (texture != null && !texture.isEmpty()) {
                        if (tier == 1) {
                            tier1Texture = texture;
                        }
                        if (fillMissingOnly) {
                            MinionDefinition.TierStyle existingStyle = def.getTierStyles().get(tier);
                            if (existingStyle != null && existingStyle.getSkullTexture() != null
                                    && !existingStyle.getSkullTexture().isEmpty()) {
                                continue;
                            }
                            if (existingStyle != null) {
                                def.addTierStyle(tier, new MinionDefinition.TierStyle(
                                        texture,
                                        existingStyle.getArmorMaterial(),
                                        existingStyle.getArmorColor(),
                                        existingStyle.getHandItem()));
                                continue;
                            }
                        }
                        def.addTierStyle(tier, new MinionDefinition.TierStyle(
                                texture,
                                null,
                                null,
                                null));
                    }
                }
                if (tier1Texture != null && (!fillMissingOnly || def.getDefaultSkullTexture() == null
                        || def.getDefaultSkullTexture().isEmpty())) {
                    def.setDefaultSkullTexture(tier1Texture);
                }
            }
        } catch (Exception e) {
            if (MinionX.getInstance() != null) {
                MinionX.getInstance().getLogger().log(Level.WARNING, "Failed to load minion_heads.yml", e);
            }
        }
    }

    public static MinionDefinition get(String id) {
        if (id == null)
            return null;
        return DEFINITIONS.get(id.toLowerCase());
    }

    public static Collection<MinionDefinition> getAll() {
        return DEFINITIONS.values();
    }

    public static Set<String> getKeys() {
        return DEFINITIONS.keySet();
    }
}
