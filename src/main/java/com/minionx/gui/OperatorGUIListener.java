package com.minionx.gui;

import com.minionx.api.MinionStorageRegistry;
import com.minionx.api.CustomMinionStorage;
import com.minionx.quarantine.QuarantineManager;

import com.minionx.MinionX;
import com.minionx.api.*;
import com.minionx.item.MinionItemFactory;
import com.minionx.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;

/**
 * Handles interactions inside the categorized MinionX Operator GUI.
 */
@SuppressWarnings("deprecation")
public class OperatorGUIListener implements Listener {

    private final java.util.Map<java.util.UUID, Long> clickDebounce = new java.util.concurrent.ConcurrentHashMap<>();

    @EventHandler
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof OperatorHolder) {
            clickDebounce.remove(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof OperatorHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        long now = System.currentTimeMillis();
        Long lastClick = clickDebounce.get(player.getUniqueId());
        if (lastClick != null && (now - lastClick) < 75L) {
            return;
        }
        clickDebounce.put(player.getUniqueId(), now);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || clicked.getType() == Material.BLACK_STAINED_GLASS_PANE || clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) {
            return;
        }

        int slot = event.getRawSlot();

        // 1. Main Hub View
        if (holder.getViewType() == OperatorHolder.ViewType.MAIN) {
            handleMainClick(player, slot, clicked, event.isShiftClick());
            return;
        }

        // 2. Minions Catalog View
        if (holder.getViewType() == OperatorHolder.ViewType.MINIONS_CATALOG) {
            handleMinionsCatalogClick(player, slot, clicked, event);
            return;
        }

        // 3. Minion Tiers View
        if (holder.getViewType() == OperatorHolder.ViewType.MINION_TIERS) {
            handleTierClick(player, slot, clicked, event);
            return;
        }

        // 4. Fuels Catalog View
        if (holder.getViewType() == OperatorHolder.ViewType.FUELS_CATALOG) {
            handleFuelsCatalogClick(player, slot, clicked, event);
            return;
        }

        // 5. Upgrades Catalog View
        if (holder.getViewType() == OperatorHolder.ViewType.UPGRADES_CATALOG) {
            handleUpgradesCatalogClick(player, slot, clicked, event);
            return;
        }

        // 6. Storages Catalog View
        if (holder.getViewType() == OperatorHolder.ViewType.STORAGES_CATALOG) {
            handleStoragesCatalogClick(player, slot, clicked, event);
            return;
        }

        // 6. Kits Catalog View
        if (holder.getViewType() == OperatorHolder.ViewType.KITS_CATALOG) {
            handleKitsCatalogClick(player, slot, clicked);
            return;
        }

        // 7. Skins Catalog View
        if (holder.getViewType() == OperatorHolder.ViewType.SKINS_CATALOG) {
            handleSkinsCatalogClick(player, slot, clicked, holder, event);
        }
    }

    private void handleMainClick(Player player, int slot, ItemStack clicked, boolean isShiftClick) {
        if (slot == 10) {
            OperatorGUI.openMinionsCatalog(player);
        } else if (slot == 11) {
            OperatorGUI.openFuelsCatalog(player);
        } else if (slot == 13) {
            OperatorGUI.openUpgradesCatalog(player);
        } else if (slot == 15) {
            OperatorGUI.openStoragesCatalog(player);
        } else if (slot == 16) {
            OperatorGUI.openSkinsCatalog(player, 0);
        } else if (slot == 19) {
            MinionCreatorGUI.open(player, null);
        } else if (slot == 21 && clicked.getType() == Material.BEACON) {
            TierEditorGUI.openOverview(player);
        } else if (slot == 22) {
            MinionSkinCreatorGUI.open(player, null);
        } else if (slot == 23) {
            FuelCreatorGUI.open(player, null);
        } else if (slot == 25) {
            UpgradeCreatorGUI.open(player, null);
        } else if (slot == 30) {
            player.closeInventory();
            MinionStorageCreatorGUI.open(player, null);
        } else if (slot == 32) {
            OperatorGUI.openKitsCatalog(player);
        } else if (slot == 45 && clicked.getType() == Material.BARRIER) {
            player.closeInventory();
        } else if (slot == 47 && clicked.getType() == Material.REPEATER) {
            MinionX.getInstance().reloadConfig();
            MinionX.getInstance().loadRegistries();
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aConfiguration and registries reloaded successfully."));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            OperatorGUI.openMain(player);
        } else if (slot == 49) {
            boolean newState = !QuarantineManager.isQuarantined();
            QuarantineManager.setQuarantined(newState);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(newState ? "&cEmergency Quarantine Mode is now &lACTIVE&c!" : "&aEmergency Quarantine Mode is now &lINACTIVE&a!"));
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.0f);
            OperatorGUI.openMain(player);
        } else if (slot == 53 && clicked.getType() == Material.TNT) {
            if (!isShiftClick) {
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&cShift-Click TNT to purge all active minions!"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }
            int count = MinionX.getInstance().getMinionManager().killAndPurgeAll();
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSuccessfully killed and purged " + count + " active minions, holograms, and tasks!"));
            player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.7f, 1.2f);
            OperatorGUI.openMain(player);
        }
    }

    private void handleMinionsCatalogClick(Player player, int slot, ItemStack clicked, InventoryClickEvent event) {
        OperatorHolder holder = (OperatorHolder) event.getInventory().getHolder();
        String currentFilter = null;
        int currentPage = 0;
        if (holder != null && holder.getContext() instanceof OperatorHolder.MinionsCatalogContext ctx) {
            currentFilter = ctx.getFilter();
            currentPage = ctx.getPage();
        }

        if (slot == 45 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMinionsCatalog(player, currentFilter, currentPage - 1);
            return;
        }

        if (slot == 49 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMain(player);
            return;
        }

        if (slot == 53 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMinionsCatalog(player, currentFilter, currentPage + 1);
            return;
        }

        // Category tabs
        if (slot == 1) { OperatorGUI.openMinionsCatalog(player, null, 0); return; }
        if (slot == 2) { OperatorGUI.openMinionsCatalog(player, "MINER", 0); return; }
        if (slot == 3) { OperatorGUI.openMinionsCatalog(player, "FORAGING", 0); return; }
        if (slot == 4) { OperatorGUI.openMinionsCatalog(player, "FARMING", 0); return; }
        if (slot == 5) { OperatorGUI.openMinionsCatalog(player, "COMBAT", 0); return; }
        if (slot == 6) { OperatorGUI.openMinionsCatalog(player, "CUSTOM", 0); return; }

        String customId = MinionItemFactory.getCustomMinionId(clicked);
        MinionDefinition def = customId != null ? MinionRegistry.get(customId) : null;
        if (def == null && clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
            String name = clicked.getItemMeta().getDisplayName();
            for (MinionDefinition d : MinionRegistry.getAll()) {
                if (name.contains(d.getDisplayName()) || name.toLowerCase().contains(d.getId().toLowerCase())) {
                    def = d;
                    break;
                }
            }
        }

        if (def != null) {
            if (event.getClick() == org.bukkit.event.inventory.ClickType.MIDDLE ||
                    event.getClick() == org.bukkit.event.inventory.ClickType.DROP ||
                    event.getClick() == org.bukkit.event.inventory.ClickType.CONTROL_DROP ||
                    (event.isShiftClick() && event.isRightClick())) {
                MinionCreatorGUI.open(player, MinionCreatorSession.fromDefinition(def));
                return;
            }

            if ((com.minionx.util.FeatureToggle.isGeyserTouchFriendly() && com.minionx.hook.GeyserHook.isBedrockPlayer(player)) || event.isRightClick()) {
                OperatorGUI.openTierBrowser(player, def);
            } else {
                int tier = event.isShiftClick() ? 1 : def.getMaxTier();
                giveItem(player, MinionItemFactory.createCustomMinionItem(def, tier, 0), 1);
            }
        }
    }

    private void handleTierClick(Player player, int slot, ItemStack clicked, InventoryClickEvent event) {
        if (slot == 49 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMinionsCatalog(player);
            return;
        }

        if (slot == 50 && clicked.getType() == Material.ANVIL) {
            OperatorHolder holder = (OperatorHolder) event.getInventory().getHolder();
            if (holder != null) {
                Object ctx = holder.getContext();
                MinionDefinition d = null;
                if (ctx instanceof MinionDefinition md) {
                    d = md;
                } else if (ctx instanceof com.minionx.api.MinionType mt) {
                    d = MinionRegistry.get(mt.name().toLowerCase());
                }
                if (d != null) {
                    MinionCreatorGUI.open(player, MinionCreatorSession.fromDefinition(d));
                    return;
                }
            }
        }

        if (clicked.getType() == Material.CHEST || clicked.getType() == Material.BLACK_STAINED_GLASS_PANE) {
            return;
        }

        int amount = event.isShiftClick() ? 16 : 1;
        giveItem(player, clicked, amount);
    }

    private void handleFuelsCatalogClick(Player player, int slot, ItemStack clicked, InventoryClickEvent event) {
        OperatorHolder holder = (OperatorHolder) event.getInventory().getHolder();
        int page = (holder != null && holder.getContext() instanceof Integer p) ? p : 0;

        if (slot == 45 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openFuelsCatalog(player, page - 1);
            return;
        }

        if (slot == 49 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMain(player);
            return;
        }

        if (slot == 53 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openFuelsCatalog(player, page + 1);
            return;
        }

        if (slot == 50 && clicked.getType() == Material.BLAST_FURNACE) {
            FuelCreatorGUI.open(player, null);
            return;
        }

        if (clicked.getType() == Material.LAVA_BUCKET && slot == 4) {
            return;
        }

        if (event.isRightClick()) {
            CustomFuel fuel = FuelRegistry.fromItemStack(clicked);
            if (fuel != null) {
                FuelCreatorSession session = new FuelCreatorSession(fuel);
                FuelCreatorGUI.open(player, session);
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aLoaded fuel &e" + fuel.getDisplayName() + " &ainto Fuel Studio!"));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                return;
            }
        }

        int amount = event.isShiftClick() ? 64 : 1;
        giveItem(player, clicked, amount);
    }

    private void handleUpgradesCatalogClick(Player player, int slot, ItemStack clicked, InventoryClickEvent event) {
        OperatorHolder holder = (OperatorHolder) event.getInventory().getHolder();
        int page = (holder != null && holder.getContext() instanceof Integer p) ? p : 0;

        if (slot == 45 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openUpgradesCatalog(player, page - 1);
            return;
        }

        if (slot == 49 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMain(player);
            return;
        }

        if (slot == 53 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openUpgradesCatalog(player, page + 1);
            return;
        }

        if (slot == 50 && clicked.getType() == Material.ANVIL) {
            UpgradeCreatorGUI.open(player, null);
            return;
        }

        if (clicked.getType() == Material.NETHER_STAR && slot == 4) {
            return;
        }

        int amount = event.isShiftClick() ? 64 : 1;
        giveItem(player, clicked, amount);
    }

    private void handleKitsCatalogClick(Player player, int slot, ItemStack clicked) {
        if (slot == 49 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMain(player);
            return;
        }

        if (slot == 20) {
            giveItem(player, MinionItemFactory.createMinionItem(MinionType.COBBLESTONE, 1, 0), 1);
            giveItem(player, MinionItemFactory.createFuelItem(FuelRegistry.get("coal")), 1);
            giveItem(player, MinionItemFactory.createUpgradeItem(UpgradeRegistry.get("auto_smelter")), 1);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aReceived Cobblestone Starter Kit!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
        } else if (slot == 22) {
            giveItem(player, MinionItemFactory.createMinionItem(MinionType.IRON, 5, 0), 1);
            giveItem(player, MinionItemFactory.createFuelItem(FuelRegistry.get("enchanted_charcoal")), 1);
            giveItem(player, MinionItemFactory.createUpgradeItem(UpgradeRegistry.get("auto_smelter")), 1);
            giveItem(player, MinionItemFactory.createUpgradeItem(UpgradeRegistry.get("compactor")), 1);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aReceived Iron Automaton Kit!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
        } else if (slot == 24) {
            giveItem(player, MinionItemFactory.createMinionItem(MinionType.DIAMOND, 11, 0), 1);
            giveItem(player, MinionItemFactory.createFuelItem(FuelRegistry.get("enchanted_lava_bucket")), 1);
            giveItem(player, MinionItemFactory.createUpgradeItem(UpgradeRegistry.get("auto_smelter")), 1);
            giveItem(player, MinionItemFactory.createUpgradeItem(UpgradeRegistry.get("diamond_spreading")), 1);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aReceived Diamond Maxed Producer Kit!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
        }
    }

    private void handleSkinsCatalogClick(Player player, int slot, ItemStack clicked, OperatorHolder holder, InventoryClickEvent event) {
        int page = 0;
        if (holder.getContext() instanceof Integer p) {
            page = p;
        }

        if (slot == 45 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openSkinsCatalog(player, page - 1);
            return;
        }

        if (slot == 49 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMain(player);
            return;
        }

        if (slot == 53 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openSkinsCatalog(player, page + 1);
            return;
        }

        if (clicked.getType() == Material.LEATHER_CHESTPLATE && slot == 4) {
            return;
        }

        String skinId = MinionItemFactory.getSkinId(clicked);
        if (skinId != null) {
            int amount = event.isShiftClick() ? 16 : 1;
            giveItem(player, clicked, amount);
        }
    }

        private void giveItem(Player player, ItemStack item, int amount) {
        if (item == null || item.getType() == Material.AIR) return;
        ItemStack toGive = item.clone();
        toGive.setAmount(amount);

        HashMap<Integer, ItemStack> overflow = player.getInventory().addItem(toGive);
        if (!overflow.isEmpty()) {
            overflow.values().forEach(drop -> player.getWorld().dropItemNaturally(player.getLocation(), drop));
        }

        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.2f);
    }

    private void handleStoragesCatalogClick(Player player, int slot, ItemStack clicked, InventoryClickEvent event) {
        OperatorHolder holder = (OperatorHolder) event.getInventory().getHolder();
        int page = (holder != null && holder.getContext() instanceof Integer p) ? p : 0;

        if (slot == 45 && clicked.getType() == Material.ARROW) {
            if (page > 0) {
                OperatorGUI.openStoragesCatalog(player, page - 1);
            } else {
                OperatorGUI.openMain(player);
            }
            return;
        }

        if ((slot == 48 || slot == 49) && clicked.getType() == Material.ARROW) {
            OperatorGUI.openMain(player);
            return;
        }

        if ((slot == 49 || slot == 50) && clicked.getType() == Material.ANVIL) {
            player.closeInventory();
            MinionStorageCreatorGUI.open(player, null);
            return;
        }

        if (slot == 53 && clicked.getType() == Material.ARROW) {
            OperatorGUI.openStoragesCatalog(player, page + 1);
            return;
        }

        if (clicked.getType() == Material.BARREL && slot == 4) {
            return;
        }

        String stId = MinionItemFactory.getStorageId(clicked);
        if (stId != null) {
            CustomMinionStorage def = MinionStorageRegistry.get(stId);
            if (def != null) {
                int amount = event.isShiftClick() ? 64 : 1;
                giveItem(player, MinionItemFactory.createStorageItem(def, 1), amount);
                player.sendMessage(ColorUtil.color("&aGiven &f" + amount + "x " + def.getDisplayName() + "&a!"));
            }
        }
    }

}
