package com.minionx.gui;

import com.minionx.MinionX;
import com.minionx.api.MinionArchetype;
import com.minionx.api.MinionDefinition;
import com.minionx.api.MinionRegistry;
import com.minionx.item.MinionItemFactory;
import com.minionx.util.ColorUtil;
import com.minionx.util.SkullUtil;
import com.minionx.api.BonusDropEntry;
import com.minionx.api.CustomFuel;
import com.minionx.api.FuelRegistry;
import com.minionx.api.CustomMinionStorage;
import com.minionx.api.CustomUpgrade;
import com.minionx.api.MinionSkin;
import com.minionx.api.MinionSkinRegistry;
import com.minionx.api.MinionStorageRegistry;
import com.minionx.api.UpgradeRegistry;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SpawnEggMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Handles interactions in the Minion Creator Studio GUI and captures chat input
 * prompts.
 */
@SuppressWarnings("deprecation")
public class MinionCreatorListener implements Listener {

    public static class PromptSession {
        private final Consumer<String> action;
        private final long createdAt;

        public PromptSession(Consumer<String> action) {
            this.action = action;
            this.createdAt = System.currentTimeMillis();
        }

        public boolean isExpired(long timeoutMillis) {
            return (System.currentTimeMillis() - createdAt) > timeoutMillis;
        }

        public Consumer<String> getAction() {
            return action;
        }
    }

    public static final Map<UUID, PromptSession> PENDING_PROMPTS = new ConcurrentHashMap<>();
    private final Map<UUID, Long> clickDebounce = new ConcurrentHashMap<>();

    private static final Material[] ARMOR_PRESETS = {
            Material.LEATHER_CHESTPLATE,
            Material.IRON_CHESTPLATE,
            Material.DIAMOND_CHESTPLATE,
            Material.NETHERITE_CHESTPLATE,
            Material.GOLDEN_CHESTPLATE,
            Material.CHAINMAIL_CHESTPLATE
    };

    private static final Color[] COLOR_PRESETS = {
            Color.fromRGB(120, 120, 120), // Gray
            Color.fromRGB(80, 220, 230), // Diamond Cyan
            Color.fromRGB(50, 200, 50), // Emerald Green
            Color.fromRGB(220, 50, 50), // Crimson Red
            Color.fromRGB(240, 180, 40), // Gold Yellow
            Color.fromRGB(160, 50, 220), // Amethyst Purple
            Color.fromRGB(230, 230, 230) // Iron White
    };

    private static final Material[] MINER_ORES = {
            Material.COBBLESTONE,
            Material.COAL_ORE,
            Material.IRON_ORE,
            Material.GOLD_ORE,
            Material.DIAMOND_ORE,
            Material.EMERALD_ORE,
            Material.REDSTONE_ORE,
            Material.LAPIS_ORE,
            Material.NETHER_QUARTZ_ORE,
            Material.ANCIENT_DEBRIS,
            Material.OBSIDIAN,
            Material.GLOWSTONE
    };

    private static final String[] COMBAT_MOBS = {
            "ZOMBIE",
            "SKELETON",
            "SPIDER",
            "CAVE_SPIDER",
            "CREEPER",
            "ENDERMAN",
            "BLAZE",
            "SLIME",
            "MAGMA_CUBE",
            "GHAST",
            "WITCH",
            "WITHER_SKELETON"
    };

    private static final Material[] FORAGING_LOGS = {
            Material.OAK_LOG,
            Material.BIRCH_LOG,
            Material.SPRUCE_LOG,
            Material.DARK_OAK_LOG,
            Material.ACACIA_LOG,
            Material.JUNGLE_LOG,
            Material.MANGROVE_LOG,
            Material.CHERRY_LOG
    };

    private static final Material[] FARMING_CROPS = {
            Material.WHEAT,
            Material.CARROT,
            Material.POTATO,
            Material.PUMPKIN,
            Material.MELON,
            Material.SUGAR_CANE,
            Material.CACTUS,
            Material.NETHER_WART,
            Material.RED_MUSHROOM,
            Material.BROWN_MUSHROOM,
            Material.COCOA
    };

    private static final String[] FARMING_ANIMALS = {
            "COW",
            "PIG",
            "CHICKEN",
            "SHEEP",
            "RABBIT"
    };

    static final String[] SKULL_PRESETS = {
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMmY5MzI4OWE4MmJkMmEwNmNiYmU2MWI3MzNjZmRjMWYxYmQ5M2M0MzQwZjdhOTBhYmQ5YmRkYTc3NDEwOTA3MSJ9fX0=", // Cobble
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjM1NGJiZTYwNGRmZTU4YmY5MmU3NzI5NzMwZDBjOGUzNzg0NGU4MzFlZTM4MTZkN2U4NDI3YzI3YTE4MjRhMiJ9fX0=", // Diamond
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYWY0MzUwMjJjYjM4MDlhNjhkYjBmY2NmYTg5OTNmYzE5NTRkYzY5N2E3MTgxNDk0OTA1YjAzZmRkYTAzNWU0YSJ9fX0=", // Iron
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTk2MDYzYTg4NGQzOTAxYzQxZjM1YjY5YThjOWY0MDFjNjFhYzlmNjMzMGY5NjRmODBjMzUzNTJjM2U4YmZiMCJ9fX0=", // Zombie
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNTdlNGEzMGYzNjEyMDRlYTljZGVkM2ZiZmY4NTAxNjA3MzFhMDA4MWNjNDUyY2ZlMjZhZWQ0OGU5N2Y2MzY0YiJ9fX0=", // Oak
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYmJjNTcxYzU1MjczMzYzNTJlMmZlZTJiNDBhOWVkZmEyZTgwOWY2NDIzMDc3OWFhMDEyNTNjNmFhNTM1ODgxYiJ9fX0=" // Wheat
    };

    private static final double[] CHANCE_PRESETS = { 0.05, 0.10, 0.25, 0.50, 1.00 };

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        long now = System.currentTimeMillis();
        Long lastClick = clickDebounce.get(player.getUniqueId());
        if (lastClick != null && (now - lastClick) < 75L) {
            event.setCancelled(true);
            return;
        }
        clickDebounce.put(player.getUniqueId(), now);

        if (event.getInventory().getHolder() instanceof MinionSkinCreatorHolder skinHolder) {
            handleSkinCreatorClick(event, (Player) event.getWhoClicked(), skinHolder.getSession());
            return;
        }
        if (event.getInventory().getHolder() instanceof MinionStorageCreatorHolder storageHolder) {
            handleStorageCreatorClick(event, (Player) event.getWhoClicked(), storageHolder.getSession());
            return;
        }
        if (event.getInventory().getHolder() instanceof FuelCreatorHolder fuelHolder) {
            handleFuelCreatorClick(event, (Player) event.getWhoClicked(), fuelHolder.getSession());
            return;
        }
        if (event.getInventory().getHolder() instanceof FuelPresetSelectorHolder presetHolder) {
            handleFuelPresetSelectorClick(event, (Player) event.getWhoClicked(), presetHolder.getSession());
            return;
        }
        if (event.getInventory().getHolder() instanceof UpgradePresetSelectorHolder upgradePresetHolder) {
            handleUpgradePresetSelectorClick(event, (Player) event.getWhoClicked(), upgradePresetHolder.getSession());
            return;
        }
        if (event.getInventory().getHolder() instanceof UpgradeCreatorHolder upgradeHolder) {
            handleUpgradeCreatorClick(event, (Player) event.getWhoClicked(), upgradeHolder.getSession());
            return;
        }
        if (event.getInventory().getHolder() instanceof MinionCreatorGUI.MobBrowserHolder mobBrowserHolder) {
            handleMobBrowserClick(event, player, mobBrowserHolder);
            return;
        }
        if (event.getInventory().getHolder() instanceof MinionCreatorGUI.HeadBrowserHolder headBrowserHolder) {
            handleHeadBrowserClick(event, player, headBrowserHolder);
            return;
        }
        if (!(event.getInventory().getHolder() instanceof MinionCreatorHolder holder)) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot >= 54) {
            // Allow player to pick up items from their own inventory onto cursor
            if (event.isShiftClick()) {
                event.setCancelled(true);
            }
            return;
        }

        event.setCancelled(true);
        if (slot < 0)
            return;

        MinionCreatorSession session = holder.getSession();
        ItemStack cursor = event.getCursor();
        if (cursor == null || cursor.getType() == Material.AIR) {
            cursor = resolveCursorOrKeybindItem(event, player);
        }

        // 1. Minion Identity (Name & ID) - Slot 2
        if (slot == 2) {
            promptChat(player, session, "Enter minion ID & Display Name format: 'minion_id &aMy Minion' (or 'cancel'):",
                    input -> {
                        String[] parts = input.trim().split(" ", 2);
                        if (parts.length > 0 && !parts[0].isEmpty()) {
                            session.setId(parts[0].toLowerCase());
                        }
                        if (parts.length > 1 && !parts[1].isEmpty()) {
                            session.setDisplayName(ColorUtil.color(parts[1]));
                        }
                    });
            return;
        }

        // 2. Archetype Cycle - Slot 6
        if (slot == 6) {
            MinionArchetype next;
            switch (session.getArchetype()) {
                case MINER -> {
                    next = MinionArchetype.COMBAT;
                    session.setHandItem(new ItemStack(Material.IRON_SWORD));
                    session.setTargetMob("ZOMBIE");
                    session.setTargetBlock(null);
                    session.setExactDropItem(new ItemStack(Material.ROTTEN_FLESH));
                    session.setSecondaryDropItem(null);
                    session.setSecondaryDropChance(0.0);
                }
                case COMBAT -> {
                    next = MinionArchetype.FORAGING;
                    session.setHandItem(new ItemStack(Material.IRON_AXE));
                    session.setTargetBlock(Material.OAK_LOG);
                    session.setTargetMob(null);
                    session.setExactDropItem(new ItemStack(Material.OAK_LOG));
                    session.setSecondaryDropItem(new ItemStack(Material.APPLE));
                    session.setSecondaryDropChance(0.05);
                }
                case FORAGING -> {
                    next = MinionArchetype.FARMING;
                    session.setHandItem(new ItemStack(Material.DIAMOND_HOE));
                    session.setTargetBlock(Material.WHEAT);
                    session.setTargetMob(null);
                    session.setExactDropItem(new ItemStack(Material.WHEAT));
                    session.setSecondaryDropItem(new ItemStack(Material.WHEAT_SEEDS));
                    session.setSecondaryDropChance(1.0);
                }
                case FARMING -> {
                    next = MinionArchetype.MINER;
                    session.setHandItem(new ItemStack(Material.STONE_PICKAXE));
                    session.setTargetBlock(Material.COBBLESTONE);
                    session.setTargetMob(null);
                    session.setExactDropItem(new ItemStack(Material.COBBLESTONE));
                    session.setSecondaryDropItem(null);
                    session.setSecondaryDropChance(0.0);
                }
                default -> next = MinionArchetype.MINER;
            }
            session.setArchetype(next);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 3. Target (Block, Mob, Wood, Crop, Animal) - Slot 10
        if (slot == 10) {
            if (session.getArchetype() == MinionArchetype.MINER) {
                if (cursor != null && cursor.getType().isBlock() && cursor.getType().isSolid()) {
                    session.setTargetBlock(cursor.getType());
                    session.setTargetMob(null);
                    session.setExactDropItem(cursor.clone());
                    player.sendMessage(ColorUtil.getPrefix()
                            + ColorUtil.color("&aSet mining target to " + cursor.getType().name() + "."));
                    player.playSound(player.getLocation(), Sound.BLOCK_STONE_PLACE, 1.0f, 1.2f);
                    MinionCreatorGUI.open(player, session);
                    return;
                }
                int cur = 0;
                for (int i = 0; i < MINER_ORES.length; i++) {
                    if (MINER_ORES[i] == session.getTargetBlock()) {
                        cur = i;
                        break;
                    }
                }
                int next = (cur + 1) % MINER_ORES.length;
                session.setTargetBlock(MINER_ORES[next]);
                session.setTargetMob(null);
                session.setExactDropItem(new ItemStack(MINER_ORES[next]));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                MinionCreatorGUI.open(player, session);
            } else if (session.getArchetype() == MinionArchetype.COMBAT) {
                if (cursor != null && cursor.getType() != Material.AIR) {
                    if (applySpawnEggTarget(player, session, cursor)) {
                        MinionCreatorGUI.open(player, session);
                    }
                    return;
                }
                if (event.isShiftClick()) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                    MinionCreatorGUI.openMobBrowser(player, session, 0);
                    return;
                }
                if (event.isRightClick()) {
                    promptChat(player, session,
                            "Enter ANY Vanilla EntityType or MythicMob ID (e.g. 'WARDEN', 'IRON_GOLEM', 'SkeletalKnight'):",
                            input -> applyTypedMobInput(player, session, input));
                } else {
                    int cur = 0;
                    for (int i = 0; i < COMBAT_MOBS.length; i++) {
                        if (COMBAT_MOBS[i].equalsIgnoreCase(session.getTargetMob())) {
                            cur = i;
                            break;
                        }
                    }
                    int next = (cur + 1) % COMBAT_MOBS.length;
                    session.setTargetMob(COMBAT_MOBS[next]);
                    session.setTargetBlock(null);
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                    MinionCreatorGUI.open(player, session);
                }
            } else if (session.getArchetype() == MinionArchetype.FORAGING) {
                if (cursor != null && cursor.getType().isBlock()) {
                    session.setTargetBlock(cursor.getType());
                    session.setTargetMob(null);
                    session.setExactDropItem(cursor.clone());
                    player.sendMessage(ColorUtil.getPrefix()
                            + ColorUtil.color("&aSet foraging wood target to " + cursor.getType().name() + "."));
                    player.playSound(player.getLocation(), Sound.BLOCK_WOOD_PLACE, 1.0f, 1.2f);
                    MinionCreatorGUI.open(player, session);
                    return;
                }
                int cur = 0;
                for (int i = 0; i < FORAGING_LOGS.length; i++) {
                    if (FORAGING_LOGS[i] == session.getTargetBlock()) {
                        cur = i;
                        break;
                    }
                }
                int next = (cur + 1) % FORAGING_LOGS.length;
                session.setTargetBlock(FORAGING_LOGS[next]);
                session.setTargetMob(null);
                session.setExactDropItem(new ItemStack(FORAGING_LOGS[next]));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                MinionCreatorGUI.open(player, session);
            } else {
                // FARMING & HUSBANDRY
                if (cursor != null && cursor.getType() != Material.AIR) {
                    if (isSpawnEgg(cursor)) {
                        if (applySpawnEggTarget(player, session, cursor)) {
                            MinionCreatorGUI.open(player, session);
                        }
                        return;
                    }
                    session.setTargetBlock(cursor.getType());
                    session.setTargetMob(null);
                    session.setExactDropItem(cursor.clone());
                    player.sendMessage(ColorUtil.getPrefix()
                            + ColorUtil.color("&aSet farming target to " + cursor.getType().name() + "."));
                    player.playSound(player.getLocation(), Sound.BLOCK_GRASS_PLACE, 1.0f, 1.2f);
                    MinionCreatorGUI.open(player, session);
                    return;
                }
                if (event.isShiftClick()) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                    MinionCreatorGUI.openMobBrowser(player, session, 0);
                    return;
                }
                if (event.isRightClick()) {
                    promptChat(player, session,
                            "Enter ANY Vanilla EntityType (e.g. 'COW', 'BEE', 'MOOSHROOM') or 'cancel':",
                            input -> applyTypedMobInput(player, session, input));
                } else {
                    // Cycle through crops, then animals
                    int totalOptions = FARMING_CROPS.length + FARMING_ANIMALS.length;
                    int curIdx = 0;
                    if (session.getTargetMob() != null) {
                        for (int i = 0; i < FARMING_ANIMALS.length; i++) {
                            if (FARMING_ANIMALS[i].equalsIgnoreCase(session.getTargetMob())) {
                                curIdx = FARMING_CROPS.length + i;
                                break;
                            }
                        }
                    } else if (session.getTargetBlock() != null) {
                        for (int i = 0; i < FARMING_CROPS.length; i++) {
                            if (FARMING_CROPS[i] == session.getTargetBlock()) {
                                curIdx = i;
                                break;
                            }
                        }
                    }
                    int nextIdx = (curIdx + 1) % totalOptions;
                    if (nextIdx < FARMING_CROPS.length) {
                        Material crop = FARMING_CROPS[nextIdx];
                        session.setTargetBlock(crop);
                        session.setTargetMob(null);
                        if (crop == Material.COCOA) {
                            session.setExactDropItem(new ItemStack(Material.COCOA_BEANS, 3));
                        } else if (crop == Material.MELON) {
                            session.setExactDropItem(new ItemStack(Material.MELON_SLICE, 5));
                        } else if (crop == Material.CARROT || crop == Material.POTATO || crop == Material.SUGAR_CANE
                                || crop == Material.CACTUS) {
                            session.setExactDropItem(new ItemStack(crop, 3));
                        } else {
                            session.setExactDropItem(new ItemStack(crop));
                        }
                        if (crop == Material.WHEAT) {
                            session.setSecondaryDropItem(new ItemStack(Material.WHEAT_SEEDS));
                            session.setSecondaryDropChance(1.0);
                        } else if (crop == Material.POTATO) {
                            session.setSecondaryDropItem(new ItemStack(Material.POISONOUS_POTATO));
                            session.setSecondaryDropChance(0.02);
                        } else {
                            session.setSecondaryDropItem(null);
                            session.setSecondaryDropChance(0.0);
                        }
                    } else {
                        String anim = FARMING_ANIMALS[nextIdx - FARMING_CROPS.length];
                        session.setTargetMob(anim);
                        session.setTargetBlock(null);
                        applyDefaultDropsForMob(session, anim);
                    }
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                    MinionCreatorGUI.open(player, session);
                }
            }
            return;
        }

        // 4. Exact Primary Drop Item - Slot 12
        if (slot == 12) {
            if (cursor != null && cursor.getType() != Material.AIR) {
                session.setExactDropItem(cursor.clone());
                player.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aSet exact primary drop item clone with all custom attributes!"));
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.4f);
                MinionCreatorGUI.open(player, session);
            }
            return;
        }

        // 5. Secondary Drop Item & Probability - Slot 13
        if (slot == 13) {
            if (cursor != null && cursor.getType() != Material.AIR) {
                session.setSecondaryDropItem(cursor.clone());
                if (session.getSecondaryDropChance() <= 0.0) {
                    session.setSecondaryDropChance(0.10);
                }
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSet secondary drop item with "
                        + (int) Math.round(session.getSecondaryDropChance() * 100) + "% chance!"));
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.4f);
                MinionCreatorGUI.open(player, session);
                return;
            }

            if (session.getSecondaryDropItem() != null) {
                if (event.isRightClick()) {
                    session.setSecondaryDropItem(null);
                    session.setSecondaryDropChance(0.0);
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&eRemoved secondary drop item."));
                    player.playSound(player.getLocation(), Sound.BLOCK_DISPENSER_DISPENSE, 1.0f, 1.2f);
                } else {
                    int curIdx = 0;
                    for (int i = 0; i < CHANCE_PRESETS.length; i++) {
                        if (Math.abs(CHANCE_PRESETS[i] - session.getSecondaryDropChance()) < 0.01) {
                            curIdx = i;
                            break;
                        }
                    }
                    int nextIdx = (curIdx + 1) % CHANCE_PRESETS.length;
                    session.setSecondaryDropChance(CHANCE_PRESETS[nextIdx]);
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
                }
                MinionCreatorGUI.open(player, session);
            }
            return;
        }

        // 6. Skull Texture - Slot 15
        if (slot == 15) {
            int targetTier = session.getSelectedTier();
            if (cursor != null && cursor.getType() == Material.PLAYER_HEAD) {
                String extracted = SkullUtil.extractTexture(cursor);
                if (extracted != null && !extracted.isEmpty()) {
                    if (session.isPerTierMode()) {
                        session.setTierSkullTexture(targetTier, extracted);
                    } else {
                        session.setSkullTexture(extracted);
                    }
                    String tierNote = session.isPerTierMode() ? " for Tier " + targetTier : "";
                    player.sendMessage(ColorUtil.getPrefix()
                            + ColorUtil.color("&aCopied skull texture from held head" + tierNote + "."));
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
                } else {
                    player.sendMessage(ColorUtil.getPrefix()
                            + ColorUtil.color("&cCould not extract skin texture from held head."));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                }
                MinionCreatorGUI.open(player, session);
                return;
            }

            if (event.isShiftClick()) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                MinionCreatorGUI.openHeadBrowser(player, session, null, 0);
                return;
            }

            if (event.isRightClick()) {
                String curTex = session.isPerTierMode() ? session.getEffectiveSkullTexture(targetTier)
                        : session.getSkullTexture();
                int current = 0;
                for (int i = 0; i < SKULL_PRESETS.length; i++) {
                    if (SKULL_PRESETS[i].equals(curTex)) {
                        current = i;
                        break;
                    }
                }
                int next = (current + 1) % SKULL_PRESETS.length;
                if (session.isPerTierMode()) {
                    session.setTierSkullTexture(targetTier, SKULL_PRESETS[next]);
                } else {
                    session.setSkullTexture(SKULL_PRESETS[next]);
                }
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                MinionCreatorGUI.open(player, session);
            } else {
                String promptMsg = session.isPerTierMode()
                        ? "Enter Minecraft Player Name or Base64 Skin Texture for Tier " + targetTier
                                + " (or 'cancel'):"
                        : "Enter Minecraft Player Name or Base64 Skin Texture (or 'cancel'):";
                promptChat(player, session, promptMsg, input -> {
                    if (session.isPerTierMode()) {
                        session.setTierSkullTexture(targetTier, input.trim());
                    } else {
                        session.setSkullTexture(input.trim());
                    }
                });
            }
            return;
        }

        // 7. Armor & Color - Slot 16
        if (slot == 16) {
            int targetTier = session.getSelectedTier();
            if (cursor != null && cursor.getType() == Material.LEATHER_CHESTPLATE
                    && cursor.getItemMeta() instanceof LeatherArmorMeta lm) {
                if (session.isPerTierMode()) {
                    session.setTierArmorMaterial(targetTier, Material.LEATHER_CHESTPLATE);
                    session.setTierArmorColor(targetTier, lm.getColor());
                } else {
                    session.setArmorMaterial(Material.LEATHER_CHESTPLATE);
                    session.setArmorColor(lm.getColor());
                }
                String tierNote = session.isPerTierMode() ? " for Tier " + targetTier : "";
                player.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aApplied custom leather color from cursor" + tierNote + "."));
                player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.0f, 1.2f);
                MinionCreatorGUI.open(player, session);
                return;
            }

            if (event.isRightClick()) {
                Color curCol = session.isPerTierMode() ? session.getEffectiveArmorColor(targetTier)
                        : session.getArmorColor();
                int cur = 0;
                for (int i = 0; i < COLOR_PRESETS.length; i++) {
                    if (COLOR_PRESETS[i].equals(curCol)) {
                        cur = i;
                        break;
                    }
                }
                int next = (cur + 1) % COLOR_PRESETS.length;
                if (session.isPerTierMode()) {
                    session.setTierArmorColor(targetTier, COLOR_PRESETS[next]);
                } else {
                    session.setArmorColor(COLOR_PRESETS[next]);
                }
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            } else {
                Material curMat = session.isPerTierMode() ? session.getEffectiveArmorMaterial(targetTier)
                        : session.getArmorMaterial();
                int cur = 0;
                for (int i = 0; i < ARMOR_PRESETS.length; i++) {
                    if (ARMOR_PRESETS[i] == curMat) {
                        cur = i;
                        break;
                    }
                }
                int next = (cur + 1) % ARMOR_PRESETS.length;
                if (session.isPerTierMode()) {
                    session.setTierArmorMaterial(targetTier, ARMOR_PRESETS[next]);
                } else {
                    session.setArmorMaterial(ARMOR_PRESETS[next]);
                }
                player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, 1.0f, 1.2f);
            }
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 8. Action Delay (Speed) - Slot 19
        if (slot == 19) {
            double current = session.getActionDelay();
            if (event.isShiftClick()) {
                double delta = event.isLeftClick() ? -0.1 : 0.1;
                session.setActionDelay(Math.max(1.0, Math.min(60.0, Math.round((current + delta) * 10.0) / 10.0)));
            } else {
                double delta = event.isLeftClick() ? -1.0 : 1.0;
                session.setActionDelay(Math.max(1.0, Math.min(60.0, Math.round((current + delta) * 10.0) / 10.0)));
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 9. Harvest XP Reward - Slot 21
        if (slot == 21) {
            int current = session.getXpPerHarvest();
            if (event.isShiftClick()) {
                int delta = event.isLeftClick() ? 5 : -5;
                session.setXpPerHarvest(Math.max(0, current + delta));
            } else {
                int delta = event.isLeftClick() ? 1 : -1;
                session.setXpPerHarvest(Math.max(0, current + delta));
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 10. Storage Capacity - Slot 22
        if (slot == 22) {
            if (event.isShiftClick()) {
                session.setStorageSlots(1);
            } else if (event.isLeftClick()) {
                session.setStorageSlots(Math.min(15, session.getStorageSlots() + 1));
            } else {
                session.setStorageSlots(Math.max(1, session.getStorageSlots() - 1));
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 11. Hand Tool / Weapon - Slot 24
        if (slot == 24) {
            int targetTier = session.getSelectedTier();
            if (cursor != null && cursor.getType() != Material.AIR) {
                ItemStack equipped = cursor.clone();
                equipped.setAmount(1);
                if (session.isPerTierMode()) {
                    session.setTierHandItem(targetTier, equipped);
                } else {
                    session.setHandItem(equipped);
                }
                String tierNote = session.isPerTierMode() ? " for Tier " + targetTier : "";
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil
                        .color("&aEquipped " + cursor.getType().name() + " in minion's hand" + tierNote + "."));
                player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 1.0f, 1.2f);
                MinionCreatorGUI.open(player, session);
            } else {
                // Empty cursor click: Cycle common weapons and tools or clear hand
                Material[] tools = {
                        Material.DIAMOND_SWORD, Material.NETHERITE_SWORD, Material.BOW, Material.TRIDENT,
                        Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE, Material.DIAMOND_AXE,
                        Material.NETHERITE_AXE, Material.DIAMOND_SHOVEL, Material.DIAMOND_HOE,
                        Material.FISHING_ROD, Material.SHEARS, Material.AIR
                };
                ItemStack currentHand = session.getEffectiveHandItem(targetTier);
                Material cur = currentHand != null ? currentHand.getType() : Material.AIR;
                int idx = tools.length - 1;
                for (int i = 0; i < tools.length; i++) {
                    if (tools[i] == cur) {
                        idx = i;
                        break;
                    }
                }
                Material nextTool = tools[(idx + 1) % tools.length];
                ItemStack nextStack = nextTool != Material.AIR ? new ItemStack(nextTool) : null;
                if (session.isPerTierMode()) {
                    session.setTierHandItem(targetTier, nextStack);
                } else {
                    session.setHandItem(nextStack);
                }
                String name = nextTool != Material.AIR ? nextTool.name() : "NONE (Empty Hand)";
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSet held tool to &e" + name
                        + (session.isPerTierMode() ? " for Tier " + targetTier : "") + "&a."));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
                MinionCreatorGUI.open(player, session);
            }
            return;
        }

        // 12. Multi-Tier Style Mode Toggle - Slot 25
        if (slot == 25) {
            session.setPerTierMode(!session.isPerTierMode());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 13. Open Per-Minion Tier Studio - Slot 31
        if (slot == 31) {
            com.minionx.api.MinionDefinition def = com.minionx.api.MinionRegistry.get(session.getId());
            if (def == null) {
                def = session.buildDefinition();
                com.minionx.api.MinionRegistry.register(def);
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            TierEditorGUI.openOverview(player, def.getId());
            return;
        }

        // 14. Selected Tier Carousel - Slot 33
        if (slot == 33) {
            int max = session.getMaxTier();
            int current = session.getSelectedTier();
            if (event.isRightClick()) {
                int prev = current - 1;
                if (prev < 1)
                    prev = max;
                session.setSelectedTier(prev);
            } else {
                int next = current + 1;
                if (next > max)
                    next = 1;
                session.setSelectedTier(next);
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 15. Max Tier Cap Tuning - Slot 34
        if (slot == 34) {
            int currentMax = session.getMaxTier();
            if (event.isLeftClick()) {
                session.setMaxTier(Math.min(com.minionx.api.MinionTier.getMaxTier(), currentMax + 1));
            } else if (event.isRightClick()) {
                int newMax = Math.max(1, currentMax - 1);
                session.setMaxTier(newMax);
                if (session.getSelectedTier() > newMax) {
                    session.setSelectedTier(newMax);
                }
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
            MinionCreatorGUI.open(player, session);
            return;
        }

        // 16. Universal Back Button - Slot 45
        if (slot == 45) {
            player.closeInventory();
            OperatorGUI.openMain(player);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        // 17. Reset Template - Slot 48
        if (slot == 48) {
            MinionCreatorSession reset = new MinionCreatorSession(session.getId());
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&eReset template settings to default values for &f" + session.getId() + "&e."));
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.0f);
            MinionCreatorGUI.open(player, reset);
            return;
        }

        // 18. Save & Deploy (Tier I) - Slot 49
        if (slot == 49) {
            saveAndDeploy(player, session, 1);
            return;
        }

        // 19. Deploy Maxed - Slot 50
        if (slot == 50) {
            saveAndDeploy(player, session, session.getMaxTier());
            return;
        }

        // 20. Studio Guide & Shortcuts - Slot 53
        if (slot == 53) {
            player.sendMessage(ColorUtil.color("&6&l=========================================="));
            player.sendMessage(ColorUtil.color("&e&lMinion Creator Studio &7- Quick Controls Guide"));
            player.sendMessage(
                    ColorUtil.color("&7• &fCursor Equip: &7Click any tool, drop, or head onto its slot to equip."));
            player.sendMessage(ColorUtil
                    .color("&7• &fMulti-Tier Styles: &7Enable Slot 25, then cycle Slot 33 to configure each tier."));
            player.sendMessage(ColorUtil
                    .color("&7• &fSpeed & XP Tuning: &7Shift-click Slot 19/21 for decimal and 5x fine-tuning."));
            player.sendMessage(
                    ColorUtil.color("&7• &fTier Studio: &7Click Slot 31 to edit upgrade costs & delays per tier."));
            player.sendMessage(ColorUtil.color("&6&l=========================================="));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.8f);
            return;
        }
    }

    private void saveAndDeploy(Player player, MinionCreatorSession session, int tier) {
        player.closeInventory();
        MinionDefinition def = session.buildDefinition();
        MinionRegistry.saveCustomMinion(def);
        if (MinionX.getInstance() != null && MinionX.getInstance().getMinionManager() != null) {
            MinionX.getInstance().getMinionManager().refreshMinionVisuals(def.getId());
        }

        ItemStack item = MinionItemFactory.createCustomMinionItem(def, tier, 0);
        giveItemSafely(player, item);

        player.sendMessage(ColorUtil.getPrefix() + ColorUtil
                .color("&aCreated custom minion &f" + def.getDisplayName() + " &aand saved to minions.yml!"));
        player.sendMessage(ColorUtil.getPrefix()
                + ColorUtil.color("&7Received Tier " + tier + " spawn item. Right-click to place!"));
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8f, 1.2f);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
    }

    private void promptChat(Player player, MinionCreatorSession session, String message, Consumer<String> action) {
        player.closeInventory();
        player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&e" + message));
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);

        PENDING_PROMPTS.put(player.getUniqueId(), new PromptSession(input -> {
            action.accept(input);
            Bukkit.getScheduler().runTask(MinionX.getInstance(), () -> {
                MinionCreatorGUI.open(player, session);
            });
        }));
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PromptSession session = PENDING_PROMPTS.remove(player.getUniqueId());
        if (session != null) {
            event.setCancelled(true);
            if (session.isExpired(60_000L)) {
                player.sendMessage(
                        ColorUtil.getPrefix() + ColorUtil.color("&cInput prompt timed out (60s). Please try again."));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }
            String message = event.getMessage().trim();
            if ("cancel".equalsIgnoreCase(message)) {
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&ePrompt cancelled."));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
                return;
            }
            session.getAction().accept(message);
        }
    }

    @EventHandler
    public void onCommand(org.bukkit.event.player.PlayerCommandPreprocessEvent event) {
        if (PENDING_PROMPTS.remove(event.getPlayer().getUniqueId()) != null) {
            event.getPlayer().sendMessage(
                    ColorUtil.getPrefix() + ColorUtil.color("&ePrompt cancelled due to command execution."));
        }
    }

    @EventHandler
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            clickDebounce.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        PENDING_PROMPTS.remove(event.getPlayer().getUniqueId());
        clickDebounce.remove(event.getPlayer().getUniqueId());
    }

    public static void clearPrompts() {
        PENDING_PROMPTS.clear();
    }

    private void handleSkinCreatorClick(InventoryClickEvent event, Player player, MinionSkinCreatorSession session) {
        int slot = event.getRawSlot();
        if (slot >= 54) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);
        if (slot < 0)
            return;
        ItemStack cursor = event.getCursor();
        if (cursor == null || cursor.getType() == Material.AIR) {
            cursor = resolveCursorOrKeybindItem(event, player);
        }

        if (slot == 2) {
            promptChat(player, () -> MinionSkinCreatorGUI.open(player, session),
                    "Enter Skin ID & Display Name: 'skin_id &6My Skin' (or 'cancel'):", input -> {
                        String[] parts = input.trim().split(" ", 2);
                        if (parts.length > 0 && !parts[0].isEmpty())
                            session.setId(parts[0].toLowerCase());
                        if (parts.length > 1 && !parts[1].isEmpty())
                            session.setDisplayName(ColorUtil.color(parts[1]));
                    });
            return;
        }

        if (slot == 10) {
            if (cursor != null && cursor.getType() == Material.PLAYER_HEAD) {
                String extracted = SkullUtil.extractTexture(cursor);
                if (extracted != null && !extracted.isEmpty()) {
                    session.setSkullTexture(extracted);
                    ColorUtil.sendMessage(player, "&aCopied skull texture from held player head!");
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
                    MinionSkinCreatorGUI.open(player, session);
                    return;
                }
            }
            promptChat(player, () -> MinionSkinCreatorGUI.open(player, session),
                    "Enter Skull Base64 texture value (or 'cancel'):", input -> {
                        session.setSkullTexture(input.trim());
                    });
            return;
        }

        if (slot == 12) {
            Material[] armors = {
                    Material.LEATHER_CHESTPLATE,
                    Material.CHAINMAIL_CHESTPLATE,
                    Material.IRON_CHESTPLATE,
                    Material.GOLDEN_CHESTPLATE,
                    Material.DIAMOND_CHESTPLATE,
                    Material.NETHERITE_CHESTPLATE
            };
            int curIdx = 0;
            for (int i = 0; i < armors.length; i++) {
                if (armors[i] == session.getArmorMaterial()) {
                    curIdx = i;
                    break;
                }
            }
            session.setArmorMaterial(armors[(curIdx + 1) % armors.length]);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            MinionSkinCreatorGUI.open(player, session);
            return;
        }

        if (slot == 14) {
            if (event.isRightClick()) {
                promptChat(player, () -> MinionSkinCreatorGUI.open(player, session),
                        "Enter RGB values 'R G B' (e.g. '255 100 50'), Hex ('#FF6432'), or Name ('RED'):", input -> {
                            try {
                                String clean = input.trim();
                                Color parsed = ColorUtil.parseColor(clean.replace(" ", ","));
                                if (parsed == null) {
                                    parsed = ColorUtil.parseColor(clean);
                                }
                                if (parsed != null) {
                                    session.setLeatherColor(parsed);
                                }
                            } catch (Exception ignored) {
                            }
                        });
                return;
            } else {
                int curIdx = 0;
                for (int i = 0; i < COLOR_PRESETS.length; i++) {
                    if (COLOR_PRESETS[i].equals(session.getLeatherColor())) {
                        curIdx = i;
                        break;
                    }
                }
                session.setLeatherColor(COLOR_PRESETS[(curIdx + 1) % COLOR_PRESETS.length]);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                MinionSkinCreatorGUI.open(player, session);
                return;
            }
        }

        if (slot == 16) {
            if (cursor != null && cursor.getType() != Material.AIR) {
                session.setHandItem(cursor.clone());
                ColorUtil.sendMessage(player, "&aSet custom held hand tool to: &e" + cursor.getType().name());
            } else {
                Material[] tools = {
                        Material.DIAMOND_SWORD,
                        Material.NETHERITE_SWORD,
                        Material.DIAMOND_PICKAXE,
                        Material.NETHERITE_PICKAXE,
                        Material.DIAMOND_AXE,
                        Material.NETHERITE_AXE,
                        Material.DIAMOND_SHOVEL,
                        Material.DIAMOND_HOE,
                        Material.BOW,
                        Material.FISHING_ROD
                };
                Material cur = session.getHandItem() != null ? session.getHandItem().getType() : Material.DIAMOND_SWORD;
                int idx = 0;
                for (int i = 0; i < tools.length; i++) {
                    if (tools[i] == cur) {
                        idx = i;
                        break;
                    }
                }
                session.setHandItem(new ItemStack(tools[(idx + 1) % tools.length]));
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            MinionSkinCreatorGUI.open(player, session);
            return;
        }

        if (slot == 45) {
            player.closeInventory();
            OperatorGUI.openMain(player);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == 49) {
            Material mat = session.getArmorMaterial();
            Color colorToSave = (mat == null || mat.name().startsWith("LEATHER_")) ? session.getLeatherColor() : null;
            MinionSkin skin = new MinionSkin(
                    session.getId(),
                    session.getDisplayName(),
                    session.getSkullTexture(),
                    colorToSave,
                    mat,
                    session.getHandItem(),
                    session.getDescription());
            MinionSkinRegistry.saveCustomSkin(skin);
            player.sendMessage(
                    ColorUtil.getPrefix() + ColorUtil.color("&aSaved custom skin: &e" + skin.getDisplayName() + "&a!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            player.closeInventory();
            return;
        }
    }

    private void handleStorageCreatorClick(InventoryClickEvent event, Player player,
            MinionStorageCreatorSession session) {
        int slot = event.getRawSlot();
        if (slot >= 54) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);
        if (slot < 0)
            return;

        if (slot == 0 || slot == 45) {
            player.closeInventory();
            OperatorGUI.openMain(player);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == 2) {
            promptChat(player, () -> MinionStorageCreatorGUI.open(player, session),
                    "Enter Storage ID & Display Name: 'storage_id &6My Storage' (or 'cancel'):", input -> {
                        String[] parts = input.trim().split(" ", 2);
                        if (parts.length > 0 && !parts[0].isEmpty())
                            session.setId(parts[0].toLowerCase());
                        if (parts.length > 1 && !parts[1].isEmpty())
                            session.setDisplayName(ColorUtil.color(parts[1]));
                    });
            return;
        }

        if (slot == 4) {
            Material[] mats = { Material.CHEST, Material.BARREL, Material.ENDER_CHEST, Material.TRAPPED_CHEST };
            int curIdx = 0;
            for (int i = 0; i < mats.length; i++) {
                if (mats[i] == session.getMaterial()) {
                    curIdx = i;
                    break;
                }
            }
            session.setMaterial(mats[(curIdx + 1) % mats.length]);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            MinionStorageCreatorGUI.open(player, session);
            return;
        }

        if (slot == 6) {
            CustomMinionStorage testDef = new CustomMinionStorage(session.getId(), session.getDisplayName(),
                    session.getCapacity(), session.getMaterial(), session.getLore());
            MinionStorageGUI.open(player, null, testDef, () -> MinionStorageCreatorGUI.open(player, session));
            return;
        }

        if (slot == 19) {
            session.setCapacity(session.getCapacity() - 5);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            MinionStorageCreatorGUI.open(player, session);
            return;
        }

        if (slot == 20) {
            session.setCapacity(session.getCapacity() - 1);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            MinionStorageCreatorGUI.open(player, session);
            return;
        }

        if (slot == 24) {
            session.setCapacity(session.getCapacity() + 1);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.4f);
            MinionStorageCreatorGUI.open(player, session);
            return;
        }

        if (slot == 25) {
            session.setCapacity(session.getCapacity() + 5);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.4f);
            MinionStorageCreatorGUI.open(player, session);
            return;
        }

        if (slot == 8 || slot == 49) {
            CustomMinionStorage storage = new CustomMinionStorage(
                    session.getId(),
                    session.getDisplayName(),
                    session.getCapacity(),
                    session.getMaterial(),
                    session.getLore());
            MinionStorageRegistry.saveCustomStorage(storage);
            ItemStack stItem = MinionItemFactory.createStorageItem(storage, 1);
            giveItemSafely(player, stItem);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil
                    .color("&aSaved custom storage: &e" + storage.getDisplayName() + " &aand gave you 1x item!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            player.closeInventory();
            return;
        }
    }

    private void handleFuelCreatorClick(InventoryClickEvent event, Player player, FuelCreatorSession session) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0)
            return;
        ItemStack cursor = event.getCursor();
        if (cursor == null || cursor.getType() == Material.AIR) {
            cursor = resolveCursorOrKeybindItem(event, player);
        }

        // Allow player clicking items in their own inventory (slots 54-89) to change
        // fuel icon
        if (slot >= 54) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked != null && clicked.getType() != Material.AIR) {
                session.applyIconFrom(clicked);
                String itemName = (clicked.hasItemMeta() && clicked.getItemMeta().hasDisplayName())
                        ? clicked.getItemMeta().getDisplayName()
                        : clicked.getType().name();
                player.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aApplied fuel icon from inventory item: &e" + itemName));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                FuelCreatorGUI.open(player, session);
            }
            return;
        }

        if (slot == 45) {
            player.closeInventory();
            OperatorGUI.openMain(player);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == 2) {
            promptChat(player, () -> FuelCreatorGUI.open(player, session),
                    "Enter Fuel ID & Display Name: 'fuel_id &eMy Fuel' (or 'cancel'):", input -> {
                        String[] parts = input.trim().split(" ", 2);
                        if (parts.length > 0 && !parts[0].isEmpty())
                            session.setId(parts[0].toLowerCase());
                        if (parts.length > 1 && !parts[1].isEmpty())
                            session.setDisplayName(ColorUtil.color(parts[1]));
                    });
            return;
        }

        // Slot 4: Universal Icon & Material Selector
        if (slot == 4) {
            // 1. Hotbar hover swap (number keys 1-9)
            if (event.getClick() == org.bukkit.event.inventory.ClickType.NUMBER_KEY && event.getHotbarButton() >= 0) {
                ItemStack hotbarItem = player.getInventory().getItem(event.getHotbarButton());
                if (hotbarItem != null && hotbarItem.getType() != Material.AIR) {
                    session.applyIconFrom(hotbarItem);
                    String itemName = (hotbarItem.hasItemMeta() && hotbarItem.getItemMeta().hasDisplayName())
                            ? hotbarItem.getItemMeta().getDisplayName()
                            : hotbarItem.getType().name();
                    player.sendMessage(
                            ColorUtil.getPrefix() + ColorUtil.color("&aApplied fuel icon from hotbar: &e" + itemName));
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                    FuelCreatorGUI.open(player, session);
                    return;
                }
            }

            // 2. Offhand swap (key F)
            if (event.getClick() == org.bukkit.event.inventory.ClickType.SWAP_OFFHAND) {
                ItemStack offhand = player.getInventory().getItemInOffHand();
                if (offhand != null && offhand.getType() != Material.AIR) {
                    session.applyIconFrom(offhand);
                    String itemName = (offhand.hasItemMeta() && offhand.getItemMeta().hasDisplayName())
                            ? offhand.getItemMeta().getDisplayName()
                            : offhand.getType().name();
                    player.sendMessage(
                            ColorUtil.getPrefix() + ColorUtil.color("&aApplied fuel icon from offhand: &e" + itemName));
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                    FuelCreatorGUI.open(player, session);
                    return;
                }
            }

            // 3. Cursor drop
            if (cursor != null && cursor.getType() != Material.AIR) {
                session.applyIconFrom(cursor);
                String itemName = (cursor.hasItemMeta() && cursor.getItemMeta().hasDisplayName())
                        ? cursor.getItemMeta().getDisplayName()
                        : cursor.getType().name();
                player.sendMessage(
                        ColorUtil.getPrefix() + ColorUtil.color("&aApplied fuel icon from cursor: &e" + itemName));
            } else {
                // 4. Left/Right-click cycle popular materials
                Material[] mats = FuelCreatorGUI.PRESET_MATERIALS;
                int curIdx = 0;
                for (int i = 0; i < mats.length; i++) {
                    if (mats[i] == session.getMaterial()) {
                        curIdx = i;
                        break;
                    }
                }
                session.setMaterial(mats[(curIdx + 1) % mats.length]);
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        // Slot 8: Browse and load existing preset fuels
        if (slot == 8 || slot == 49) {
            FuelPresetSelectorGUI.open(player, session);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            return;
        }

        if (slot == 6) {
            int cmd = session.getCustomModelData();
            if (event.isShiftClick()) {
                if (event.isLeftClick())
                    cmd += 100;
                else
                    cmd = 0;
            } else {
                if (event.isLeftClick())
                    cmd += 1;
                else
                    cmd = Math.max(0, cmd - 1);
            }
            session.setCustomModelData(cmd);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 19) {
            session.setSpeedBuff(session.getSpeedBuff() - 0.10);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 20) {
            session.setSpeedBuff(session.getSpeedBuff() - 0.05);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 24) {
            session.setSpeedBuff(session.getSpeedBuff() + 0.05);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.4f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 25) {
            session.setSpeedBuff(session.getSpeedBuff() + 0.10);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.4f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 29) {
            session.cycleDuration();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 31) {
            session.setPermanent(!session.isPermanent());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 33) {
            session.setGlow(!session.isGlow());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
            FuelCreatorGUI.open(player, session);
            return;
        }

        if (slot == 40 || slot == 53) {
            CustomFuel fuel = session.toCustomFuel();
            ItemStack fuelItem = MinionItemFactory.createFuelItem(fuel);
            giveItemSafely(player, fuelItem);
            player.sendMessage(
                    ColorUtil.getPrefix() + ColorUtil.color("&aGave you 1x test copy of: &e" + fuel.getDisplayName()));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
            return;
        }

        if (slot == 49) {
            CustomFuel fuel = session.toCustomFuel();
            FuelRegistry.saveFuel(fuel, session.getDurationString());
            ItemStack fuelItem = MinionItemFactory.createFuelItem(fuel);
            giveItemSafely(player, fuelItem);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil
                    .color("&aSaved custom fuel: &e" + fuel.getDisplayName() + " &aand added to &ffuels.yml&a!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            player.closeInventory();
            return;
        }
    }

    private void handleUpgradeCreatorClick(InventoryClickEvent event, Player player, UpgradeCreatorSession session) {
        int slot = event.getRawSlot();
        if (slot >= 54) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked != null && clicked.getType() != Material.AIR) {
                session.applyIconFrom(clicked);
                String itemName = (clicked.hasItemMeta() && clicked.getItemMeta().hasDisplayName())
                        ? clicked.getItemMeta().getDisplayName()
                        : clicked.getType().name();
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSet upgrade icon to: &e" + itemName));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                UpgradeCreatorGUI.open(player, session);
            }
            return;
        }
        event.setCancelled(true);
        if (slot < 0)
            return;
        ItemStack cursor = event.getCursor();
        if (cursor == null || cursor.getType() == Material.AIR) {
            cursor = resolveCursorOrKeybindItem(event, player);
        }

        // Slot 45 or 48: Cancel & Return
        if (slot == 45 || slot == 48) {
            OperatorGUI.openUpgradesCatalog(player);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        // Slot 2: Upgrade Identity (ID & Display Name)
        if (slot == 2) {
            promptChat(player, () -> UpgradeCreatorGUI.open(player, session),
                    "Enter Upgrade ID & Display Name: 'upgrade_id &eMy Upgrade' (or 'cancel'):", input -> {
                        String[] parts = input.trim().split(" ", 2);
                        if (parts.length > 0 && !parts[0].isEmpty())
                            session.setId(parts[0].toLowerCase());
                        if (parts.length > 1 && !parts[1].isEmpty())
                            session.setDisplayName(ColorUtil.color(parts[1]));
                    });
            return;
        }

        // Slot 4: Item Material Selector
        if (slot == 4) {
            if (cursor != null && cursor.getType() != Material.AIR) {
                session.applyIconFrom(cursor);
                String itemName = (cursor.hasItemMeta() && cursor.getItemMeta().hasDisplayName())
                        ? cursor.getItemMeta().getDisplayName()
                        : cursor.getType().name();
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSet upgrade icon to: &e" + itemName));
            } else {
                Material[] mats = UpgradeCreatorGUI.PRESET_MATERIALS;
                int curIdx = 0;
                for (int i = 0; i < mats.length; i++) {
                    if (mats[i] == session.getMaterial()) {
                        curIdx = i;
                        break;
                    }
                }
                session.setMaterial(mats[(curIdx + 1) % mats.length]);
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 6: Custom Model Data Tuner
        if (slot == 6) {
            int cmd = session.getCustomModelData();
            if (event.isShiftClick()) {
                if (event.isLeftClick())
                    cmd += 100;
                else
                    cmd = 0;
            } else {
                if (event.isLeftClick())
                    cmd += 1;
                else
                    cmd = Math.max(0, cmd - 1);
            }
            session.setCustomModelData(cmd);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 7: Glow Toggle
        if (slot == 7) {
            session.setGlowing(!session.isGlowing());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 8: Preset Upgrade Selector
        if (slot == 8) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradePresetSelectorGUI.open(player, session);
            return;
        }

        // Slot 10: Auto-Smelter Toggle
        if (slot == 10) {
            session.toggleBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SMELTER);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 11: Compactor Mode Cycle
        if (slot == 11) {
            session.cycleCompactorMode();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 12: Speed Buff Tuner
        if (slot == 12) {
            double delta = (event.isShiftClick() ? 0.10 : 0.05) * (event.isLeftClick() ? 1 : -1);
            session.setSpeedBuff(Math.max(0.0, Math.round((session.getSpeedBuff() + delta) * 100.0) / 100.0));
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 13: Area Expansion Tuner
        if (slot == 13) {
            int delta = event.isLeftClick() ? 1 : -1;
            session.setAreaExpansion(Math.max(0, session.getAreaExpansion() + delta));
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 14: Auto-Seller Ratio Tuner
        if (slot == 14) {
            double delta = (event.isShiftClick() ? 0.10 : 0.05) * (event.isLeftClick() ? 1 : -1);
            session.setSellRatio(Math.max(0.0, Math.round((session.getSellRatio() + delta) * 100.0) / 100.0));
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 16: Preview Item (Give test item)
        if (slot == 16) {
            CustomUpgrade preview = session.buildUpgrade();
            ItemStack item = MinionItemFactory.createUpgradeItem(preview);
            giveItemSafely(player, item);
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&aGave you 1x test copy of: &e" + preview.getDisplayName()));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
            return;
        }

        // Slot 18: Previous Spreading Page
        if (slot == 18) {
            if (session.getSpreadingPage() > 0) {
                session.setSpreadingPage(session.getSpreadingPage() - 1);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                UpgradeCreatorGUI.open(player, session);
            }
            return;
        }

        // Slots 20-24: Multi-Item Spreading Shelf (Current Page)
        if (slot >= 20 && slot <= 24) {
            int page = session.getSpreadingPage();
            int idx = page * 5 + (slot - 20);
            var items = session.getSpreadingItems();
            if (idx < items.size()) {
                if (event.getAction() == org.bukkit.event.inventory.InventoryAction.DROP_ONE_SLOT ||
                        event.getAction() == org.bukkit.event.inventory.InventoryAction.DROP_ALL_SLOT ||
                        event.getClick() == org.bukkit.event.inventory.ClickType.DROP ||
                        event.getClick() == org.bukkit.event.inventory.ClickType.CONTROL_DROP ||
                        event.getClick() == org.bukkit.event.inventory.ClickType.MIDDLE) {
                    session.removeSpreadingItem(idx);
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.2f);
                    UpgradeCreatorGUI.open(player, session);
                    return;
                }
                BonusDropEntry current = items.get(idx);
                BonusDropEntry updated;
                if (cursor != null && cursor.getType() != Material.AIR) {
                    updated = BonusDropEntry.fromItemStack(cursor, current.getChance());
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.7f, 1.3f);
                } else if (event.isShiftClick()) {
                    int delta = event.isLeftClick() ? 1 : -1;
                    int newAmount = Math.max(1, Math.min(64, current.getAmount() + delta));
                    updated = new BonusDropEntry(current.getMaterial(), newAmount, current.getChance(),
                            current.getDisplayName(), current.getCustomModelData(), current.getHookId());
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                } else {
                    double delta = event.isLeftClick() ? 0.05 : -0.05;
                    double newChance = Math.max(0.01,
                            Math.min(1.0, Math.round((current.getChance() + delta) * 100.0) / 100.0));
                    updated = new BonusDropEntry(current.getMaterial(), current.getAmount(), newChance,
                            current.getDisplayName(), current.getCustomModelData(), current.getHookId());
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                }
                session.setSpreadingItem(idx, updated);
                UpgradeCreatorGUI.open(player, session);
                return;
            }
        }

        // Slot 25: Add Spreading Drop
        if (slot == 25) {
            BonusDropEntry newEntry = (cursor != null && cursor.getType() != Material.AIR)
                    ? BonusDropEntry.fromItemStack(cursor, 0.10)
                    : new BonusDropEntry(UpgradeCreatorGUI.PRESET_SPREADING[session.getSpreadingItems().size()
                            % UpgradeCreatorGUI.PRESET_SPREADING.length], 1, 0.10);
            session.addSpreadingItem(newEntry);
            session.setSpreadingPage(session.getTotalSpreadingPages() - 1);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
            UpgradeCreatorGUI.open(player, session);
            return;
        }

        // Slot 26: Next Spreading Page
        if (slot == 26) {
            if (session.getSpreadingPage() < session.getTotalSpreadingPages() - 1) {
                session.setSpreadingPage(session.getSpreadingPage() + 1);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                UpgradeCreatorGUI.open(player, session);
            }
            return;
        }

        // Slot 49: Save & Deploy
        if (slot == 49) {
            CustomUpgrade upgrade = session.buildUpgrade();
            UpgradeRegistry.saveCustomUpgrade(upgrade);
            ItemStack item = MinionItemFactory.createUpgradeItem(upgrade);
            giveItemSafely(player, item);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                    "&aSaved custom upgrade: &e" + upgrade.getDisplayName() + " &aand added to &fupgrades.yml&a!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            player.closeInventory();
            return;
        }
    }

    private void handleFuelPresetSelectorClick(InventoryClickEvent event, Player player, FuelCreatorSession session) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54)
            return;

        if (slot == 49) {
            FuelCreatorGUI.open(player, session);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR)
            return;

        com.minionx.api.CustomFuel fuel = com.minionx.api.FuelRegistry.fromItemStack(clicked);
        if (fuel != null) {
            FuelCreatorSession newSession = new FuelCreatorSession(fuel);
            FuelCreatorGUI.open(player, newSession);
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&aLoaded preset fuel &e" + fuel.getDisplayName() + " &ainto Fuel Studio!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.4f);
        }
    }

    private void promptChat(Player player, Runnable reopen, String message, Consumer<String> action) {
        player.closeInventory();
        player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&e" + message));
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);

        PENDING_PROMPTS.put(player.getUniqueId(), new PromptSession(input -> {
            action.accept(input);
            if (reopen != null) {
                Bukkit.getScheduler().runTask(MinionX.getInstance(), reopen);
            }
        }));
    }

    private void giveItemSafely(Player player, ItemStack item) {
        if (player == null || item == null || item.getType() == Material.AIR)
            return;
        var leftover = player.getInventory().addItem(item);
        if (!leftover.isEmpty() && player.getWorld() != null) {
            for (ItemStack drop : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
    }

    private void handleUpgradePresetSelectorClick(InventoryClickEvent event, Player player,
            UpgradeCreatorSession session) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54)
            return;

        if (slot == 49) {
            UpgradeCreatorGUI.open(player, session);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR)
            return;

        CustomUpgrade upgrade = UpgradeRegistry.fromItemStack(clicked);
        if (upgrade == null && clicked.hasItemMeta() && clicked.getItemMeta().hasLore()) {
            for (String l : clicked.getItemMeta().getLore()) {
                if (l.contains("Identifier: ")) {
                    String id = org.bukkit.ChatColor.stripColor(l.substring(l.indexOf("Identifier: ") + 12)).trim();
                    upgrade = UpgradeRegistry.get(id);
                    break;
                }
            }
        }

        if (upgrade != null) {
            session.loadFromUpgrade(upgrade);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil
                    .color("&aLoaded preset upgrade &e" + upgrade.getDisplayName() + " &ainto Upgrade Studio!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.4f);
            UpgradeCreatorGUI.open(player, session);
        }
    }

    private static ItemStack resolveCursorOrKeybindItem(InventoryClickEvent event, Player player) {
        if (event.getClick() == org.bukkit.event.inventory.ClickType.NUMBER_KEY && event.getHotbarButton() >= 0) {
            return player.getInventory().getItem(event.getHotbarButton());
        }
        if (event.getClick() == org.bukkit.event.inventory.ClickType.SWAP_OFFHAND) {
            return player.getInventory().getItemInOffHand();
        }
        ItemStack cursor = event.getCursor();
        if (cursor != null && cursor.getType() != Material.AIR) {
            return cursor;
        }
        return null;
    }

    private record DefaultMobDrop(Material primary, Material secondary, double secondaryChance) {
    }

    private static final Map<String, DefaultMobDrop> DEFAULT_MOB_DROPS = Map.ofEntries(
            Map.entry("COW", new DefaultMobDrop(Material.BEEF, Material.LEATHER, 0.5)),
            Map.entry("MUSHROOM_COW", new DefaultMobDrop(Material.BEEF, Material.LEATHER, 0.5)),
            Map.entry("MOOSHROOM", new DefaultMobDrop(Material.BEEF, Material.LEATHER, 0.5)),
            Map.entry("PIG", new DefaultMobDrop(Material.PORKCHOP, null, 0.0)),
            Map.entry("CHICKEN", new DefaultMobDrop(Material.CHICKEN, Material.FEATHER, 0.5)),
            Map.entry("SHEEP", new DefaultMobDrop(Material.MUTTON, Material.WHITE_WOOL, 1.0)),
            Map.entry("RABBIT", new DefaultMobDrop(Material.RABBIT, Material.RABBIT_HIDE, 0.5)),
            Map.entry("ZOMBIE", new DefaultMobDrop(Material.ROTTEN_FLESH, null, 0.0)),
            Map.entry("HUSK", new DefaultMobDrop(Material.ROTTEN_FLESH, null, 0.0)),
            Map.entry("ZOMBIFIED_PIGLIN", new DefaultMobDrop(Material.ROTTEN_FLESH, Material.GOLD_NUGGET, 0.5)),
            Map.entry("DROWNED", new DefaultMobDrop(Material.ROTTEN_FLESH, Material.COPPER_INGOT, 0.11)),
            Map.entry("SKELETON", new DefaultMobDrop(Material.BONE, Material.ARROW, 0.5)),
            Map.entry("STRAY", new DefaultMobDrop(Material.BONE, Material.ARROW, 0.5)),
            Map.entry("SPIDER", new DefaultMobDrop(Material.STRING, Material.SPIDER_EYE, 0.33)),
            Map.entry("CAVE_SPIDER", new DefaultMobDrop(Material.STRING, Material.SPIDER_EYE, 0.33)),
            Map.entry("CREEPER", new DefaultMobDrop(Material.GUNPOWDER, null, 0.0)),
            Map.entry("ENDERMAN", new DefaultMobDrop(Material.ENDER_PEARL, null, 0.0)),
            Map.entry("BLAZE", new DefaultMobDrop(Material.BLAZE_ROD, null, 0.0)),
            Map.entry("SLIME", new DefaultMobDrop(Material.SLIME_BALL, null, 0.0)),
            Map.entry("MAGMA_CUBE", new DefaultMobDrop(Material.MAGMA_CREAM, null, 0.0)),
            Map.entry("GHAST", new DefaultMobDrop(Material.GHAST_TEAR, Material.GUNPOWDER, 0.5)),
            Map.entry("WITCH", new DefaultMobDrop(Material.REDSTONE, Material.GLOWSTONE_DUST, 0.5)),
            Map.entry("WITHER_SKELETON", new DefaultMobDrop(Material.COAL, Material.BONE, 0.5)),
            Map.entry("GUARDIAN", new DefaultMobDrop(Material.PRISMARINE_SHARD, Material.COD, 0.4)),
            Map.entry("ELDER_GUARDIAN", new DefaultMobDrop(Material.PRISMARINE_SHARD, Material.COD, 0.4)),
            Map.entry("PHANTOM", new DefaultMobDrop(Material.PHANTOM_MEMBRANE, null, 0.0)),
            Map.entry("IRON_GOLEM", new DefaultMobDrop(Material.IRON_INGOT, Material.POPPY, 0.5)),
            Map.entry("SHULKER", new DefaultMobDrop(Material.SHULKER_SHELL, null, 0.0)),
            Map.entry("WARDEN", new DefaultMobDrop(Material.SCULK_CATALYST, null, 0.0)),
            Map.entry("SQUID", new DefaultMobDrop(Material.INK_SAC, null, 0.0)),
            Map.entry("GLOW_SQUID", new DefaultMobDrop(Material.GLOW_INK_SAC, null, 0.0)),
            Map.entry("BEE", new DefaultMobDrop(Material.HONEYCOMB, null, 0.0)),
            Map.entry("SNOWMAN", new DefaultMobDrop(Material.SNOWBALL, null, 0.0)),
            Map.entry("SNOW_GOLEM", new DefaultMobDrop(Material.SNOWBALL, null, 0.0)));

    public static boolean isSpawnEgg(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) {
            return false;
        }
        return stack.getType().name().endsWith("_SPAWN_EGG");
    }

    /**
     * Resolves a Bukkit {@link EntityType} from a Spawn Egg item stack, supporting
     * both
     * {@link SpawnEggMeta} overrides and cross-version {@code *_SPAWN_EGG} material
     * names.
     */
    @SuppressWarnings("removal")
    public static EntityType resolveMobFromSpawnEgg(ItemStack stack) {
        if (!isSpawnEgg(stack)) {
            return null;
        }
        try {
            if (Bukkit.getServer() != null && stack.hasItemMeta()
                    && stack.getItemMeta() instanceof SpawnEggMeta eggMeta) {
                EntityType metaType = eggMeta.getSpawnedType();
                if (metaType != null) {
                    return metaType;
                }
            }
        } catch (Throwable ignored) {
        }
        String eggName = stack.getType().name();
        String baseName = eggName.substring(0, eggName.length() - "_SPAWN_EGG".length());
        if ("MOOSHROOM".equals(baseName)) {
            EntityType modern = tryMatchEntityType("MOOSHROOM");
            return modern != null ? modern : tryMatchEntityType("MUSHROOM_COW");
        }
        if ("SNOW_GOLEM".equals(baseName)) {
            EntityType modern = tryMatchEntityType("SNOW_GOLEM");
            return modern != null ? modern : tryMatchEntityType("SNOWMAN");
        }
        return tryMatchEntityType(baseName);
    }

    private static EntityType tryMatchEntityType(String name) {
        try {
            return EntityType.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * Allows spawnable living mobs (including WARDEN) while blocking world-griefing
     * bosses
     * and non-farmable utility entities.
     */
    public static boolean isAllowedMobTarget(EntityType type) {
        if (type == null || !type.isSpawnable() || !type.isAlive()) {
            return false;
        }
        return type != EntityType.ENDER_DRAGON
                && type != EntityType.WITHER
                && type != EntityType.PLAYER
                && type != EntityType.ARMOR_STAND;
    }

    /**
     * Updates session mob target from a validated Spawn Egg without leaking the egg
     * item into Slot 12.
     */
    public static boolean applyMobSpawnEgg(MinionCreatorSession session, ItemStack egg) {
        if (session == null) {
            return false;
        }
        EntityType resolved = resolveMobFromSpawnEgg(egg);
        if (!isAllowedMobTarget(resolved)) {
            return false;
        }
        session.setTargetMob(resolved.name());
        session.setTargetBlock(null);
        applyDefaultDropsForMob(session, resolved.name());
        return true;
    }

    static boolean applyDefaultDropsForMob(MinionCreatorSession session, String mobName) {
        if (session == null || mobName == null) {
            return false;
        }
        DefaultMobDrop defDrop = DEFAULT_MOB_DROPS.get(mobName.trim().toUpperCase(Locale.ROOT));
        if (defDrop == null) {
            return false;
        }
        if (!isCustomConfiguredItem(session.getExactDropItem())) {
            session.setExactDropItem(new ItemStack(defDrop.primary()));
            if (defDrop.secondary() != null && defDrop.secondaryChance() > 0.0) {
                session.setSecondaryDropItem(new ItemStack(defDrop.secondary()));
                session.setSecondaryDropChance(defDrop.secondaryChance());
            } else {
                session.setSecondaryDropItem(null);
                session.setSecondaryDropChance(0.0);
            }
        }
        return true;
    }

    private static boolean isCustomConfiguredItem(ItemStack stack) {
        if (Bukkit.getServer() == null || stack == null || stack.getType() == Material.AIR || !stack.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        return meta != null
                && (meta.hasDisplayName() || meta.hasLore() || meta.hasCustomModelData() || meta.hasEnchants());
    }

    /**
     * Applies a typed mob target (normalizing vanilla {@link EntityType} names and rejecting bosses,
     * while preserving exact casing for external MythicMobs identifiers).
     *
     * @return {@code true} if the target was applied; {@code false} if rejected as a disallowed vanilla entity
     */
    public static boolean applyTypedMobTarget(MinionCreatorSession session, String rawInput) {
        if (session == null || rawInput == null) {
            return false;
        }
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        String candidate = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_');
        EntityType vanilla = resolveVanillaEntityAlias(candidate);
        if (vanilla != null) {
            if (!isAllowedMobTarget(vanilla)) {
                return false;
            }
            applyVanillaMobSelection(session, vanilla);
            return true;
        }
        // Preserve exact case for MythicMobs IDs
        session.setTargetMob(trimmed);
        session.setTargetBlock(null);
        return true;
    }

    private static EntityType resolveVanillaEntityAlias(String candidate) {
        if ("MOOSHROOM".equals(candidate)) {
            EntityType modern = tryMatchEntityType("MOOSHROOM");
            return modern != null ? modern : tryMatchEntityType("MUSHROOM_COW");
        }
        if ("SNOW_GOLEM".equals(candidate)) {
            EntityType modern = tryMatchEntityType("SNOW_GOLEM");
            return modern != null ? modern : tryMatchEntityType("SNOWMAN");
        }
        return tryMatchEntityType(candidate);
    }

    public static void applyVanillaMobSelection(MinionCreatorSession session, EntityType type) {
        if (session == null || type == null) {
            return;
        }
        session.setTargetMob(type.name());
        session.setTargetBlock(null);
        applyDefaultDropsForMob(session, type.name());
    }

    private void applyTypedMobInput(Player player, MinionCreatorSession session, String rawInput) {
        String trimmed = rawInput != null ? rawInput.trim() : "";
        String candidate = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_');
        EntityType vanilla = resolveVanillaEntityAlias(candidate);
        if (!applyTypedMobTarget(session, rawInput)) {
            String bad = vanilla != null ? vanilla.name() : trimmed;
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&cUnsupported or boss entity: &f" + bad + "&c. Previous target kept."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        if (vanilla != null) {
            boolean hasKnownDrop = DEFAULT_MOB_DROPS.containsKey(vanilla.name());
            String tip = hasKnownDrop ? "&a." : "&a. &7(Set desired drop in Slot 12!)";
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&aSet target mob to &f" + vanilla.name() + tip));
        } else {
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&aSet custom/MythicMob target to &f" + session.getTargetMob() + "&a."));
        }
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
    }

    private void handleMobBrowserClick(InventoryClickEvent event, Player player, MinionCreatorGUI.MobBrowserHolder holder) {
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);

        MinionCreatorSession session = holder.getSession();
        int page = holder.getPage();
        List<EntityType> mobs = MinionCreatorGUI.getBrowseableVanillaMobs();
        int totalPages = Math.max(1, (int) Math.ceil(mobs.size() / (double) MinionCreatorGUI.MOBS_PER_PAGE));

        if (slot == 45) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            MinionCreatorGUI.open(player, session);
            return;
        }
        if (slot == 48 && page > 0) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            MinionCreatorGUI.openMobBrowser(player, session, page - 1);
            return;
        }
        if (slot == 50 && page + 1 < totalPages) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            MinionCreatorGUI.openMobBrowser(player, session, page + 1);
            return;
        }
        if (slot < MinionCreatorGUI.MOBS_PER_PAGE) {
            int idx = (page * MinionCreatorGUI.MOBS_PER_PAGE) + slot;
            if (idx >= 0 && idx < mobs.size()) {
                EntityType chosen = mobs.get(idx);
                applyVanillaMobSelection(session, chosen);
                boolean hasKnownDrop = DEFAULT_MOB_DROPS.containsKey(chosen.name());
                String tip = hasKnownDrop ? "&a." : "&a. &7(Set desired drop in Slot 12!)";
                player.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aSet target mob to &f" + chosen.name() + tip));
                player.playSound(player.getLocation(), Sound.ENTITY_CHICKEN_EGG, 1.0f, 1.2f);
                MinionCreatorGUI.open(player, session);
            }
        }
    }

    private boolean applySpawnEggTarget(Player player, MinionCreatorSession session, ItemStack cursor) {
        if (!isSpawnEgg(cursor)) {
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&cDrop a Spawn Egg onto this slot, or click without an item to cycle mobs."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return false;
        }
        EntityType resolved = resolveMobFromSpawnEgg(cursor);
        if (!isAllowedMobTarget(resolved)) {
            String badName = resolved != null ? resolved.name() : cursor.getType().name();
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil
                    .color("&cUnsupported or boss entity: &f" + badName + "&c. Use a farmable mob Spawn Egg."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return false;
        }
        applyMobSpawnEgg(session, cursor);
        boolean hasKnownDrop = DEFAULT_MOB_DROPS.containsKey(resolved.name());
        String tip = hasKnownDrop ? "&a." : "&a. &7(Set desired drop in Slot 12!)";
        player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSet target mob to &f" + resolved.name() + tip));
        player.playSound(player.getLocation(), Sound.ENTITY_CHICKEN_EGG, 1.0f, 1.2f);
        return true;
    }

    /**
     * Enables Per-Tier Style Mode on the session and copies every tier's head texture
     * (Tier 1 through family max tier) from the selected minion family.
     */
    public static int applyFamilyTierSkins(MinionCreatorSession session, MinionDefinition family) {
        if (session == null || family == null) {
            return 0;
        }
        String baseTex = family.getSkullTexture(1);
        if (baseTex != null && !baseTex.isEmpty()) {
            session.setSkullTexture(baseTex);
        }
        session.setPerTierMode(true);
        int limit = Math.max(1, Math.min(session.getMaxTier(), family.getMaxTier()));
        int applied = 0;
        for (int t = 1; t <= limit; t++) {
            String tex = family.getSkullTexture(t);
            if (tex != null && !tex.isEmpty()) {
                session.setTierSkullTexture(t, tex);
                applied++;
            }
        }
        return applied;
    }

    /**
     * Applies a cosmetic MinionSkin texture (and optionally armor/hand item) to the session.
     */
    public static void applyCosmeticSkinToSession(MinionCreatorSession session, MinionSkin skin, boolean copyFullLook) {
        if (session == null || skin == null) {
            return;
        }
        int targetTier = session.getSelectedTier();
        if (skin.getSkullTexture() != null && !skin.getSkullTexture().isEmpty()) {
            if (session.isPerTierMode()) {
                session.setTierSkullTexture(targetTier, skin.getSkullTexture());
            } else {
                session.setSkullTexture(skin.getSkullTexture());
            }
        }
        if (copyFullLook) {
            if (session.isPerTierMode()) {
                if (skin.hasArmorMaterial()) {
                    session.setTierArmorMaterial(targetTier, skin.getArmorMaterial());
                } else if (skin.hasArmorColor()) {
                    session.setTierArmorMaterial(targetTier, Material.LEATHER_CHESTPLATE);
                }
                if (skin.hasArmorColor()) {
                    session.setTierArmorColor(targetTier, skin.getArmorColor());
                }
                if (skin.hasHandItem()) {
                    session.setTierHandItem(targetTier, skin.getHandItem());
                }
            } else {
                if (skin.hasArmorMaterial()) {
                    session.setArmorMaterial(skin.getArmorMaterial());
                } else if (skin.hasArmorColor()) {
                    session.setArmorMaterial(Material.LEATHER_CHESTPLATE);
                }
                if (skin.hasArmorColor()) {
                    session.setArmorColor(skin.getArmorColor());
                }
                if (skin.hasHandItem()) {
                    session.setHandItem(skin.getHandItem());
                }
            }
        }
    }

    private void handleHeadBrowserClick(InventoryClickEvent event, Player player, MinionCreatorGUI.HeadBrowserHolder holder) {
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);

        MinionCreatorSession session = holder.getSession();
        String category = holder.getCategory();
        int page = holder.getPage();

        if (MinionCreatorGUI.SKIN_CATEGORY_COSMETIC.equals(category)) {
            List<MinionSkin> skins = new ArrayList<>(MinionSkinRegistry.getAll());
            skins.sort(Comparator.comparing(MinionSkin::getId));
            int totalPages = Math.max(1, (int) Math.ceil(skins.size() / (double) MinionCreatorGUI.HEADS_PER_PAGE));

            if (slot == 45) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
                MinionCreatorGUI.openHeadBrowser(player, session, null, 0);
                return;
            }
            if (slot == 48 && page > 0) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                MinionCreatorGUI.openHeadBrowser(player, session, category, page - 1);
                return;
            }
            if (slot == 50 && page + 1 < totalPages) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                MinionCreatorGUI.openHeadBrowser(player, session, category, page + 1);
                return;
            }
            if (slot < MinionCreatorGUI.HEADS_PER_PAGE) {
                int idx = (page * MinionCreatorGUI.HEADS_PER_PAGE) + slot;
                if (idx >= 0 && idx < skins.size()) {
                    MinionSkin skin = skins.get(idx);
                    boolean full = event.isShiftClick();
                    applyCosmeticSkinToSession(session, skin, full);
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                            "&aApplied cosmetic skin &f" + skin.getDisplayName() + (full ? " &a(Full Look)" : " &a(Head)") + "&a."));
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.3f);
                    MinionCreatorGUI.open(player, session);
                }
            }
            return;
        }

        if (category != null && !category.isBlank()) {
            MinionDefinition family = MinionRegistry.get(category);
            if (slot == 45 || family == null) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
                MinionCreatorGUI.openHeadBrowser(player, session, null, 0);
                return;
            }
            String famName = family.getDisplayName().replaceAll("(?i)[§&][0-9A-FK-ORX]", "");
            if (slot == 50) {
                int applied = applyFamilyTierSkins(session, family);
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                        "&aCopied all &e" + applied + " &atier skins from &f" + famName + " &a(Per-Tier Mode enabled)!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.4f);
                MinionCreatorGUI.open(player, session);
                return;
            }
            int maxT = Math.min(MinionCreatorGUI.HEADS_PER_PAGE, Math.max(1, family.getMaxTier()));
            if (slot < maxT) {
                int tier = slot + 1;
                if (event.isShiftClick()) {
                    int applied = applyFamilyTierSkins(session, family);
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                            "&aCopied all &e" + applied + " &atier skins from &f" + famName + " &a(Per-Tier Mode enabled)!"));
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.4f);
                } else {
                    String tex = family.getSkullTexture(tier);
                    if (session.isPerTierMode()) {
                        session.setTierSkullTexture(session.getSelectedTier(), tex);
                    } else {
                        session.setSkullTexture(tex);
                    }
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                            "&aApplied &f" + famName + " Tier " + com.minionx.api.MinionTier.toRoman(tier) + " &ahead skin."));
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.3f);
                }
                MinionCreatorGUI.open(player, session);
            }
            return;
        }

        // Root Categories Page
        List<MinionDefinition> families = MinionCreatorGUI.getBrowseableHeadFamilies();
        int itemsPerPage = MinionCreatorGUI.HEADS_PER_PAGE - 1;
        int totalPages = Math.max(1, (int) Math.ceil(families.size() / (double) itemsPerPage));

        if (slot == 45) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            MinionCreatorGUI.open(player, session);
            return;
        }
        if (slot == 48 && page > 0) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            MinionCreatorGUI.openHeadBrowser(player, session, null, page - 1);
            return;
        }
        if (slot == 50 && page + 1 < totalPages) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            MinionCreatorGUI.openHeadBrowser(player, session, null, page + 1);
            return;
        }
        if (page == 0 && slot == 0) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            MinionCreatorGUI.openHeadBrowser(player, session, MinionCreatorGUI.SKIN_CATEGORY_COSMETIC, 0);
            return;
        }
        if (slot < MinionCreatorGUI.HEADS_PER_PAGE) {
            int idx = page == 0 ? (slot - 1) : (page * itemsPerPage + slot);
            if (idx >= 0 && idx < families.size()) {
                MinionDefinition fam = families.get(idx);
                if (event.isShiftClick()) {
                    String famName = fam.getDisplayName().replaceAll("(?i)[§&][0-9A-FK-ORX]", "");
                    int applied = applyFamilyTierSkins(session, fam);
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                            "&aCopied all &e" + applied + " &atier skins from &f" + famName + " &a(Per-Tier Mode enabled)!"));
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.4f);
                    MinionCreatorGUI.open(player, session);
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                    MinionCreatorGUI.openHeadBrowser(player, session, fam.getId(), 0);
                }
            }
        }
    }
}
