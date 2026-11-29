package com.minionx.command;

import com.minionx.quarantine.QuarantineManager;
import com.minionx.api.MinionStorageRegistry;
import com.minionx.api.CustomMinionStorage;
import com.minionx.gui.MinionSkinCreatorGUI;
import com.minionx.gui.MinionStorageCreatorGUI;
import com.minionx.gui.FuelCreatorGUI;

import com.minionx.MinionX;
import com.minionx.api.*;
import com.minionx.core.Minion;
import com.minionx.core.PlayerLimitManager;
import com.minionx.gui.MinionCreatorGUI;
import com.minionx.item.MinionItemFactory;
import com.minionx.util.ColorUtil;
import com.minionx.util.FeatureToggle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handles /minion subcommands and tab-completions.
 */
public class MinionCommand implements CommandExecutor, TabCompleter {

    private final MinionX plugin;
    private final java.util.Set<java.util.UUID> activeClaimPlayers = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public MinionCommand(MinionX plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!hasAdminPermission(sender)) {
            if (args.length >= 1 && args[0].equalsIgnoreCase("list")) {
                handleList(sender);
                return true;
            }
            if (args.length >= 2 && args[0].equalsIgnoreCase("limit") && args[1].equalsIgnoreCase("check")) {
                handleLimit(sender, args);
                return true;
            }
            if (args.length >= 1 && args[0].equalsIgnoreCase("claim")) {
                handleClaim(sender);
                return true;
            }
            sender.sendMessage(ColorUtil.color(MinionX.getInstance().getMessage("no-permission",
                    "&cYou do not have permission to use this command.")));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "create" -> handleCreate(sender, args);
            case "tier" -> handleTier(sender, args);
            case "quarantine" -> handleQuarantine(sender, args);
            case "give" -> handleGive(sender, args);
            case "list" -> handleList(sender);
            case "limit" -> handleLimit(sender, args);
            case "killall", "purge" -> handleKillAll(sender);
            case "claim" -> handleClaim(sender);
            case "recover" -> handleRecover(sender, args);
            case "migrate" -> handleMigrate(sender, args);
            case "backup" -> handleBackup(sender);
            case "reload" -> handleReload(sender);
            case "op", "operator", "hub" -> handleOperator(sender);
            default -> sendHelp(sender);
        }

        return true;
    }

    private boolean hasAdminPermission(CommandSender sender) {
        return sender.isOp() || sender.hasPermission("minionx.admin");
    }

    private void handleCreate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtil.color("&cOnly players can open Creator Studios."));
            return;
        }

        if (!hasAdminPermission(player)) {
            player.sendMessage(ColorUtil.color("&cYou do not have permission to use creator studios."));
            return;
        }

        if (args.length >= 2) {
            if ("skin".equalsIgnoreCase(args[1])) {
                if (!FeatureToggle.isSkinsEnabled()) {
                    player.sendMessage(ColorUtil.color("&cMinion Skins feature is currently disabled in config.yml."));
                    return;
                }
                MinionSkinCreatorGUI.open(player, null);
                return;
            } else if ("storage".equalsIgnoreCase(args[1])) {
                if (!FeatureToggle.isStorageChestsEnabled()) {
                    player.sendMessage(
                            ColorUtil.color("&cMinion Storage chests feature is currently disabled in config.yml."));
                    return;
                }
                MinionStorageCreatorGUI.open(player, null);
                return;
            } else if ("fuel".equalsIgnoreCase(args[1])) {
                if (!FeatureToggle.isFuelsEnabled()) {
                    player.sendMessage(ColorUtil.color("&cMinion Fuels feature is currently disabled in config.yml."));
                    return;
                }
                FuelCreatorGUI.open(player, null);
                return;
            } else if ("upgrade".equalsIgnoreCase(args[1]) || "hopper".equalsIgnoreCase(args[1])) {
                if (!FeatureToggle.isUpgradesEnabled()) {
                    player.sendMessage(
                            ColorUtil.color("&cMinion Upgrades feature is currently disabled in config.yml."));
                    return;
                }
                com.minionx.gui.UpgradeCreatorGUI.open(player, null);
                return;
            }
        }

        MinionCreatorGUI.open(player, null);
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color(MinionX.getInstance().getMessage("no-permission",
                    "&cYou do not have permission to use this command.")));
            return;
        }

        if (args.length < 3) {
            sender.sendMessage(ColorUtil.color("&cUsage: /minion give <player> <type|custom_id|fuel|upgrade> [tier]"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(ColorUtil.color("&cPlayer '" + args[1] + "' not found."));
            return;
        }

        String itemArg = args[2].toLowerCase();

        // Check Minion Storage item (/minion give <player> storage <storage_id>
        // [amount])
        if (itemArg.equalsIgnoreCase("storage") && args.length >= 4) {
            if (!FeatureToggle.isStorageChestsEnabled()) {
                sender.sendMessage(
                        ColorUtil.color("&cMinion Storage chests feature is currently disabled in config.yml."));
                return;
            }
            String storageId = args[3].toLowerCase();
            CustomMinionStorage st = MinionStorageRegistry.get(storageId);
            if (st != null) {
                int amount = 1;
                if (args.length >= 5) {
                    try {
                        amount = Math.max(1, Integer.parseInt(args[4]));
                    } catch (NumberFormatException ignored) {
                    }
                }
                giveItemSafely(target, MinionItemFactory.createStorageItem(st, amount));
                sender.sendMessage(ColorUtil
                        .color("&aGave " + amount + "x " + st.getDisplayName() + " &ato " + target.getName() + "."));
                target.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aYou received " + amount + "x " + st.getDisplayName() + "!"));
                return;
            } else {
                sender.sendMessage(ColorUtil.color("&cUnknown minion storage: " + args[3]));
                return;
            }
        }

        CustomMinionStorage directStorage = MinionStorageRegistry.get(itemArg);
        if (directStorage != null) {
            int amount = 1;
            if (args.length >= 4) {
                try {
                    amount = Math.max(1, Integer.parseInt(args[3]));
                } catch (NumberFormatException ignored) {
                }
            }
            giveItemSafely(target, MinionItemFactory.createStorageItem(directStorage, amount));
            sender.sendMessage(ColorUtil.color(
                    "&aGave " + amount + "x " + directStorage.getDisplayName() + " &ato " + target.getName() + "."));
            target.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&aYou received " + amount + "x " + directStorage.getDisplayName() + "!"));
            return;
        }

        // 0. Check skin item (/minion give <player> skin <skin_id> or /minion give
        // <player> <skin_id>)
        if (itemArg.equalsIgnoreCase("skin") && args.length >= 4) {
            if (!FeatureToggle.isSkinsEnabled()) {
                sender.sendMessage(ColorUtil.color("&cMinion Skins feature is currently disabled in config.yml."));
                return;
            }
            String skinId = args[3].toLowerCase();
            com.minionx.api.MinionSkin skin = com.minionx.api.MinionSkinRegistry.get(skinId);
            if (skin != null) {
                giveItemSafely(target, MinionItemFactory.createSkinItem(skin));
                sender.sendMessage(ColorUtil
                        .color("&aGave " + skin.getDisplayName() + " &aminion skin to " + target.getName() + "."));
                target.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aYou received a " + skin.getDisplayName() + " &aminion skin!"));
                return;
            } else {
                sender.sendMessage(ColorUtil.color("&cUnknown minion skin: " + args[3]));
                return;
            }
        }

        com.minionx.api.MinionSkin directSkin = com.minionx.api.MinionSkinRegistry.get(itemArg);
        if (directSkin != null) {
            giveItemSafely(target, MinionItemFactory.createSkinItem(directSkin));
            sender.sendMessage(ColorUtil
                    .color("&aGave " + directSkin.getDisplayName() + " &aminion skin to " + target.getName() + "."));
            target.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&aYou received a " + directSkin.getDisplayName() + " &aminion skin!"));
            return;
        }

        // 1. Check custom minion definitions (from Minion Creator Studio or
        // minions.yml)
        MinionDefinition customDef = MinionRegistry.get(itemArg);
        if (customDef != null) {
            int tier = 1;
            if (args.length >= 4) {
                try {
                    tier = Math.max(1, Math.min(customDef.getMaxTier(), Integer.parseInt(args[3])));
                } catch (NumberFormatException ignored) {
                }
            }
            ItemStack customItem = MinionItemFactory.createCustomMinionItem(customDef, tier, 0);
            giveItemSafely(target, customItem);
            String formattedTitle = ColorUtil.formatMinionTitle(customDef.getDisplayName());
            sender.sendMessage(ColorUtil.color("&aGave " + formattedTitle + " "
                    + MinionTier.toRoman(tier) + " to " + target.getName() + "."));
            target.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                    "&aYou received a " + formattedTitle + " " + MinionTier.toRoman(tier) + "!"));
            return;
        }

        // 2. Check dynamic custom fuels from config
        CustomFuel customFuel = FuelRegistry.get(itemArg);
        if (customFuel != null) {
            giveItemSafely(target, MinionItemFactory.createFuelItem(customFuel));
            sender.sendMessage(
                    ColorUtil.color("&aGave " + customFuel.getDisplayName() + " fuel to " + target.getName() + "."));
            return;
        }

        // 3. Check dynamic custom upgrades from config
        CustomUpgrade customUpgrade = UpgradeRegistry.get(itemArg);
        if (customUpgrade != null) {
            giveItemSafely(target, MinionItemFactory.createUpgradeItem(customUpgrade));
            sender.sendMessage(ColorUtil
                    .color("&aGave " + customUpgrade.getDisplayName() + " upgrade to " + target.getName() + "."));
            return;
        }

        // 4. Check built-in MinionType
        MinionType type = MinionType.fromString(itemArg);
        if (type == null) {
            sender.sendMessage(ColorUtil.color("&cUnknown minion or item type: " + itemArg));
            return;
        }

        MinionDefinition builtInDef = MinionRegistry.get(type.name().toLowerCase());
        int maxTier = builtInDef != null ? builtInDef.getMaxTier() : type.getMaxTier();
        int tier = 1;
        if (args.length >= 4) {
            try {
                tier = Math.max(1, Math.min(maxTier, Integer.parseInt(args[3])));
            } catch (NumberFormatException ignored) {
            }
        }

        ItemStack minionItem = MinionItemFactory.createMinionItem(type, tier, 0);
        giveItemSafely(target, minionItem);

        String formattedType = ColorUtil.formatMinionTitle(type.getDisplayName());
        sender.sendMessage(ColorUtil.color("&aGave " + formattedType + " " + MinionTier.toRoman(tier)
                + " to " + target.getName() + "."));
        target.sendMessage(ColorUtil.getPrefix() + ColorUtil
                .color("&aYou received a " + formattedType + " " + MinionTier.toRoman(tier) + "!"));
    }

    private void giveItemSafely(Player target, ItemStack item) {
        if (target == null || item == null || item.getType() == Material.AIR)
            return;
        java.util.HashMap<Integer, ItemStack> left = target.getInventory().addItem(item);
        if (!left.isEmpty() && target.getWorld() != null) {
            for (ItemStack drop : left.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), drop);
            }
        }
    }

    private void handleLimit(CommandSender sender, String[] args) {
        PlayerLimitManager limitManager = plugin.getPlayerLimitManager();
        if (limitManager == null) {
            sender.sendMessage(ColorUtil.color("&cPlayer limit manager is not loaded."));
            return;
        }

        if (args.length == 1 || args[1].equalsIgnoreCase("check")) {
            Player target = (args.length >= 3) ? Bukkit.getPlayer(args[2]) : (sender instanceof Player p ? p : null);
            if (target == null) {
                sender.sendMessage(ColorUtil.color("&cUsage: /minion limit check [player]"));
                return;
            }

            int limit = limitManager.getEffectiveLimit(target);
            int placed = limitManager.getPlacedCount(target.getUniqueId());
            int available = limitManager.getAvailableSlots(target);
            int bonus = limitManager.getBonusSlots(target.getUniqueId());

            String limitStr = limit < 0 ? "&aUnlimited" : "&e" + limit;
            String availStr = available < 0 ? "&aUnlimited" : "&b" + available;

            sender.sendMessage(ColorUtil.color("&6=== Minion Limit: &e" + target.getName() + " &6==="));
            sender.sendMessage(ColorUtil.color("&7Placed Minions: &f" + placed));
            sender.sendMessage(ColorUtil.color("&7Max Limit: " + limitStr));
            sender.sendMessage(ColorUtil.color("&7Available Slots: " + availStr));
            sender.sendMessage(ColorUtil.color("&7Bonus Purchased Slots: &d+" + bonus));
            return;
        }

        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to modify player limits."));
            return;
        }

        if (args.length < 4) {
            sender.sendMessage(ColorUtil.color("&cUsage: /minion limit <add|remove|set> <player> <amount>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            sender.sendMessage(ColorUtil.color("&cPlayer '" + args[2] + "' not found."));
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ColorUtil.color("&cInvalid number: " + args[3]));
            return;
        }

        String action = args[1].toLowerCase();
        switch (action) {
            case "add" -> {
                limitManager.addBonusSlots(target.getUniqueId(), amount);
                sender.sendMessage(ColorUtil.color("&aAdded &e+" + amount + " &abonus minion slots to &f"
                        + target.getName() + "&a. Total bonus: &e" + limitManager.getBonusSlots(target.getUniqueId())));
                target.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aYou received &e+" + amount + " &abonus minion slots!"));
            }
            case "remove" -> {
                limitManager.removeBonusSlots(target.getUniqueId(), amount);
                sender.sendMessage(ColorUtil.color("&cRemoved &e" + amount + " &cbonus minion slots from &f"
                        + target.getName() + "&c. Total bonus: &e" + limitManager.getBonusSlots(target.getUniqueId())));
            }
            case "set" -> {
                limitManager.setBonusSlots(target.getUniqueId(), amount);
                sender.sendMessage(ColorUtil
                        .color("&aSet bonus minion slots for &f" + target.getName() + " &ato &e" + amount + "&a."));
            }
            default ->
                sender.sendMessage(ColorUtil.color("&cUsage: /minion limit <add|remove|set|check> <player> <amount>"));
        }
    }

    private void handleList(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtil.color("&cOnly players can list their minions."));
            return;
        }

        List<Minion> playerMinions = plugin.getMinionManager().getMinionsByOwner(player.getUniqueId());
        if (playerMinions.isEmpty()) {
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&7You currently have no placed minions."));
            return;
        }

        player.sendMessage(ColorUtil.color("&6=== Your Active Minions (" + playerMinions.size() + ") ==="));
        for (Minion m : playerMinions) {
            Location loc = m.getLocation();
            String coords = loc != null ? String.format("%d, %d, %d", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ())
                    : "Unknown";
            player.sendMessage(
                    ColorUtil.color("&e- &a" + ColorUtil.formatMinionTitle(m.getDisplayName()) + " " + MinionTier.toRoman(m.getTier()) +
                            " &7at &f[" + coords + "] &7- " + m.getState().getDisplayStatus()));
        }
    }

    private void handleKillAll(CommandSender sender) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to kill all minions."));
            return;
        }

        int count = plugin.getMinionManager().killAndPurgeAll();
        sender.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                "&aSuccessfully killed and purged &e" + count + " &aactive minions, holograms, and ticking tasks!"));
    }

    private void handleReload(CommandSender sender) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to reload the plugin."));
            return;
        }

        plugin.reloadConfig();
        com.minionx.hook.ProtectionHookManager.checkHooks();
        com.minionx.hook.EconomyHook.setupEconomy();
        com.minionx.hook.SkillHook.checkHooks();
        com.minionx.hook.CollectionsHook.checkHooks();
        com.minionx.hook.CustomItemHook.checkHooks();
        com.minionx.hook.GeyserHook.checkHooks();
        com.minionx.hook.MythicMobsHook.checkHooks();
        com.minionx.core.PlaceholderUtil.init(plugin);
        plugin.loadRegistries();
        com.minionx.quarantine.QuarantineManager.init(plugin);
        if (Bukkit.getServer() != null && plugin.getMinionManager() != null) {
            for (Minion m : plugin.getMinionManager().getActiveLoadedMinions()) {
                com.minionx.visual.MinionVisual.spawnOrUpdate(m);
                com.minionx.visual.MinionHologram.updateHologram(m);
            }
        }
        sender.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aConfiguration reloaded successfully (" +
                FuelRegistry.getKeys().size() + " fuels, " + UpgradeRegistry.getKeys().size() + " upgrades, " +
                MinionRegistry.getAll().size() + " minion definitions)."));
    }

    private void handleTier(CommandSender sender, String[] args) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to manage minion tiers."));
            return;
        }

        if (args.length >= 2 && "list".equalsIgnoreCase(args[1])) {
            sender.sendMessage(
                    ColorUtil.color("&6=== MinionX Tier Configuration (" + MinionTier.getMaxTier() + " Tiers) ==="));
            for (int t = 1; t <= MinionTier.getMaxTier(); t++) {
                MinionTier.TierData data = MinionTier.getTierData(t);
                double delay = data != null ? data.getActionDelay() : MinionTier.getActionDelay(t);
                int slots = data != null ? data.getStorageSlots() : MinionTier.getStorageSlots(t);
                int cost = data != null ? data.getUpgradeCost() : MinionTier.getUpgradeCost(t);
                sender.sendMessage(ColorUtil.color("&eTier " + MinionTier.toRoman(t) + " &7(Lv." + t + "): &fSpeed=" +
                        String.format("%.1f", delay) + "s, Slots=" + slots + ", UpgradeCost=" + cost));
            }
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtil
                    .color("&cOnly players can open the Tier Studio GUI. Use /minion tier list from console."));
            return;
        }

        if (args.length >= 2) {
            String target = args[1].toLowerCase();
            com.minionx.api.MinionDefinition def = com.minionx.api.MinionRegistry.get(target);
            if (def != null) {
                com.minionx.gui.TierEditorGUI.openOverview(player, def.getId());
                return;
            }
        }

        if (args.length >= 3 && "edit".equalsIgnoreCase(args[1])) {
            try {
                int tier = Integer.parseInt(args[2]);
                if (tier >= 1 && tier <= MinionTier.getMaxTier()) {
                    com.minionx.gui.TierEditorListener.startEdit(player, tier);
                    return;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        com.minionx.gui.TierEditorGUI.openOverview(player);
    }

    private void sendHelp(CommandSender sender) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color(MinionX.getInstance().getMessage("no-permission",
                    "&cYou do not have permission to use this command.")));
            return;
        }

        sender.sendMessage(ColorUtil.color("&6=== MinionX Commands ==="));
        sender.sendMessage(ColorUtil.color("&e/minion create &7- Open In-Game Minion Creator Studio"));
        sender.sendMessage(ColorUtil.color("&e/minion tier [list|edit|<minion_id>] &7- Open Tier Studio GUI"));
        sender.sendMessage(ColorUtil.color(
                "&e/minion give <player> <type|fuel|upgrade|skin> [tier|skin_id] &7- Give a minion, item, or skin"));
        sender.sendMessage(
                ColorUtil.color("&e/minion limit <check|add|remove|set> <player> [amount] &7- Manage player limits"));
        sender.sendMessage(ColorUtil.color("&e/minion list &7- View your placed minions"));
        sender.sendMessage(ColorUtil.color("&e/minion claim &7- Claim pending or quarantined escrow items"));
        sender.sendMessage(ColorUtil.color("&e/minion recover [list|resolve] &7- Audit and resolve escrow operations"));
        sender.sendMessage(
                ColorUtil.color("&e/minion quarantine [on|off|status|toggle] &7- Manage anti-dupe quarantine mode"));
        sender.sendMessage(ColorUtil.color("&e/minion killall &7- Kill and purge all active minions and holograms"));
        sender.sendMessage(ColorUtil.color("&e/minion migrate <yaml|sqlite|mysql> confirm &7- Migrate data to another backend"));
        sender.sendMessage(ColorUtil.color("&e/minion backup &7- Create an online storage backup (SQLite / YAML)"));
        sender.sendMessage(ColorUtil.color("&e/minion reload &7- Reload configuration"));
        sender.sendMessage(ColorUtil.color("&e/minion op &7(or &e/minionx&7) - Open Operator Control Center"));
    }

    private void handleOperator(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtil.color("&cOnly players can open the MinionX operator interface."));
            return;
        }
        com.minionx.gui.OperatorGUI.openMain(player);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!hasAdminPermission(sender)) {
            if (args.length == 1) {
                return filter(List.of("list", "claim"), args[0]);
            }
            return Collections.emptyList();
        }

        if (args.length == 1) {
            return filter(List.of("create", "tier", "give", "limit", "list", "claim", "recover", "quarantine",
                    "killall", "purge", "migrate", "backup", "reload", "op", "hub"), args[0]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("create")) {
            List<String> sub = new ArrayList<>();
            sub.add("minion");
            if (FeatureToggle.isSkinsEnabled())
                sub.add("skin");
            if (FeatureToggle.isStorageChestsEnabled())
                sub.add("storage");
            if (FeatureToggle.isFuelsEnabled())
                sub.add("fuel");
            if (FeatureToggle.isUpgradesEnabled()) {
                sub.add("upgrade");
                if (FeatureToggle.isShippingEnabled())
                    sub.add("hopper");
            }
            return filter(sub, args[1]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("tier")) {
            List<String> options = new ArrayList<>(List.of("list", "edit"));
            options.addAll(MinionRegistry.getKeys());
            return filter(options, args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("tier") && args[1].equalsIgnoreCase("edit")) {
            List<String> tiers = new ArrayList<>();
            for (int i = 1; i <= MinionTier.getMaxTier(); i++) {
                tiers.add(String.valueOf(i));
            }
            return filter(tiers, args[2]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return filter(names, args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            List<String> items = new ArrayList<>();
            for (MinionType t : MinionType.values()) {
                items.add(t.name().toLowerCase());
            }
            items.addAll(MinionRegistry.getKeys());
            if (FeatureToggle.isSkinsEnabled()) {
                items.add("skin");
                items.addAll(com.minionx.api.MinionSkinRegistry.getKeys());
            }
            if (FeatureToggle.isStorageChestsEnabled()) {
                items.add("storage");
                items.addAll(MinionStorageRegistry.getKeys());
            }
            if (FeatureToggle.isFuelsEnabled()) {
                items.addAll(FuelRegistry.getKeys());
            }
            if (FeatureToggle.isUpgradesEnabled()) {
                items.addAll(UpgradeRegistry.getKeys());
            }
            return filter(items, args[2]);
        }

        if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
            if (args[2].equalsIgnoreCase("skin")) {
                return filter(new ArrayList<>(com.minionx.api.MinionSkinRegistry.getKeys()), args[3]);
            }
            List<String> tiers = new ArrayList<>();
            for (int i = 1; i <= MinionTier.getMaxTier(); i++) {
                tiers.add(String.valueOf(i));
            }
            return filter(tiers, args[3]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("limit")) {
            return filter(List.of("check", "add", "remove", "set"), args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("limit")) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return filter(names, args[2]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("recover")) {
            return filter(List.of("list", "resolve"), args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("recover") && args[1].equalsIgnoreCase("resolve")) {
            com.minionx.storage.MinionStorage storage = plugin != null ? plugin.getMinionStorage() : null;
            if (storage != null) {
                List<String> opIds = new ArrayList<>();
                for (com.minionx.storage.PendingOperation op : storage.getPendingOperations()) {
                    opIds.add(op.operationId());
                }
                return filter(opIds, args[2]);
            }
        }

        if (args.length == 4 && args[0].equalsIgnoreCase("recover") && args[1].equalsIgnoreCase("resolve")) {
            return filter(List.of("deliver", "complete"), args[3]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("migrate")) {
            return filter(List.of("yaml", "sqlite", "mysql"), args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("migrate")) {
            return filter(List.of("confirm"), args[2]);
        }

        return Collections.emptyList();
    }

    private List<String> filter(List<String> options, String prefix) {
        List<String> matches = new ArrayList<>();
        for (String opt : options) {
            if (opt.toLowerCase().startsWith(prefix.toLowerCase())) {
                matches.add(opt);
            }
        }
        return matches;
    }

    private void handleQuarantine(CommandSender sender, String[] args) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to manage quarantine mode."));
            return;
        }

        if (args.length == 1 || "status".equalsIgnoreCase(args[1])) {
            boolean active = QuarantineManager.isQuarantined();
            sender.sendMessage(ColorUtil.color("&6&l[Minion&c&lX&6&l Quarantine] &7Status: "
                    + (active ? "&c&lACTIVE (Anti-Dupe Lockdown)" : "&a&lINACTIVE (Normal Operation)")));
            sender.sendMessage(
                    ColorUtil.color("&7Use &e/minion quarantine on &7or &e/minion quarantine off &7to toggle."));
            return;
        }

        String action = args[1].toLowerCase();
        if ("on".equals(action) || "enable".equals(action)) {
            QuarantineManager.setQuarantined(true);
            sender.sendMessage(
                    ColorUtil.color("&c&l[Minion&c&lX&c&l Quarantine] &lQuarantine mode has been ACTIVATED globally!"));
        } else if ("off".equals(action) || "disable".equals(action)) {
            QuarantineManager.setQuarantined(false);
            sender.sendMessage(ColorUtil.color(
                    "&a&l[Minion&c&lX&a&l Quarantine] &lQuarantine mode has been DEACTIVATED. Normal operation restored."));
        } else if ("toggle".equals(action)) {
            boolean newState = !QuarantineManager.isQuarantined();
            QuarantineManager.setQuarantined(newState);
            sender.sendMessage(ColorUtil.color("&6&l[Minion&c&lX&6&l Quarantine] &7Toggled quarantine mode to: "
                    + (newState ? "&c&lACTIVE" : "&a&lINACTIVE")));
        } else {
            sender.sendMessage(ColorUtil.color("&cUsage: /minion quarantine [on|off|status|toggle]"));
        }
    }

    private void handleClaim(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtil.color("&cOnly players can claim pending escrow items."));
            return;
        }

        com.minionx.storage.MinionStorage storage = plugin != null ? plugin.getMinionStorage() : null;
        if (storage == null) {
            player.sendMessage(ColorUtil.color("&cPersistence storage is not available."));
            return;
        }

        if (!activeClaimPlayers.add(player.getUniqueId())) {
            player.sendMessage(ColorUtil.color("&cYour escrow claim is already being processed. Please wait..."));
            return;
        }

        Runnable loadAndProcess = () -> {
            List<com.minionx.storage.PendingOperation> playerOps = new ArrayList<>();
            try {
                for (com.minionx.storage.PendingOperation op : storage.getPendingOperations()) {
                    if (player.getUniqueId().equals(op.playerUuid())) {
                        playerOps.add(op);
                    }
                }
            } catch (Throwable t) {
                if (plugin != null) {
                    plugin.getLogger().warning("Failed to query pending operations for /minion claim: " + t.getMessage());
                }
            }
            Runnable syncTask = () -> {
                try {
                    if (!player.isOnline()) {
                        return;
                    }
                    processClaimOperations(player, storage, playerOps);
                } finally {
                    activeClaimPlayers.remove(player.getUniqueId());
                }
            };
            if (Bukkit.getServer() != null && plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, syncTask);
            } else {
                syncTask.run();
            }
        };

        if (Bukkit.getServer() != null && plugin.isEnabled()) {
            storage.getPersistenceExecutor().submit(loadAndProcess);
        } else {
            loadAndProcess.run();
        }
    }

    private void processClaimOperations(Player player, com.minionx.storage.MinionStorage storage,
            List<com.minionx.storage.PendingOperation> playerOps) {
        if (playerOps.isEmpty()) {
            player.sendMessage(ColorUtil.color("&7You have no unclaimed escrow items or pending operations."));
            return;
        }

        int claimedOps = 0;
        int totalItemsRestored = 0;

        for (com.minionx.storage.PendingOperation op : playerOps) {
            String state = op.state();
            // 1. Strict Ambiguous Delivery Protection:
            // Prohibit automatic player claim for ANY ambiguous or unresolved state
            boolean isAmbiguous = "DELIVERY_ATTEMPTED".equalsIgnoreCase(state)
                    || "UNKNOWN".equalsIgnoreCase(state)
                    || "AMBIGUOUS_PARTIAL_DELIVERY".equalsIgnoreCase(state)
                    || "COMPLETION_UNCONFIRMED".equalsIgnoreCase(state);
            if (isAmbiguous) {
                player.sendMessage(ColorUtil.color("&cOperation " + op.operationId()
                        + " requires administrator audit due to an ambiguous delivery outcome (" + state
                        + "). Automatic claim is prohibited to prevent item/XP duplication."));
                continue;
            }
            if (!"MINION_REMOVED".equalsIgnoreCase(state) && !"QUARANTINED_LEFTOVERS".equalsIgnoreCase(state)
                    && !"DELIVERY_FAILED_OFFLINE".equalsIgnoreCase(state) && !"PREPARED".equalsIgnoreCase(state)
                    && !"DELIVERY_CLAIM_FAILED".equalsIgnoreCase(state)) {
                continue;
            }

            String payload = op.payload();
            if (payload == null || payload.isBlank())
                continue;

            int xpToGrant = 0;
            boolean xpAlreadyDelivered = false;
            boolean xpAmbiguous = false;
            boolean xpParseFailed = false;
            String rawXpToken = null;

            if (payload != null) {
                boolean hasXpPrefix = false;
                int prefixLen = 0;
                boolean isDeliveredPrefix = false;
                boolean isAmbiguousPrefix = false;

                if (payload.startsWith("XP_DELIVERED:")) {
                    hasXpPrefix = true;
                    prefixLen = 13;
                    isDeliveredPrefix = true;
                } else if (payload.startsWith("XP_GRANTED:")) {
                    hasXpPrefix = true;
                    prefixLen = 11;
                    isDeliveredPrefix = true;
                } else if (payload.startsWith("XP_AMBIGUOUS:")) {
                    hasXpPrefix = true;
                    prefixLen = 13;
                    isAmbiguousPrefix = true;
                } else if (payload.startsWith("XP_PENDING:")) {
                    hasXpPrefix = true;
                    prefixLen = 11;
                } else if (payload.startsWith("XP:")) {
                    hasXpPrefix = true;
                    prefixLen = 3;
                }

                if (hasXpPrefix) {
                    if (isDeliveredPrefix) {
                        xpAlreadyDelivered = true;
                    }
                    if (isAmbiguousPrefix) {
                        xpAmbiguous = true;
                    }
                    int sep = payload.indexOf(";;;PAYLOAD:::");
                    if (sep < prefixLen) {
                        // Missing or invalid delimiter (e.g. "XP_AMBIGUOUS:100" without
                        // ";;;PAYLOAD:::")
                        xpParseFailed = true;
                        rawXpToken = payload.substring(prefixLen);
                    } else {
                        rawXpToken = payload.substring(prefixLen, sep);
                        try {
                            int parsed = Integer.parseInt(rawXpToken);
                            if (parsed < 0) {
                                // Negative XP values are invalid and malformed
                                xpParseFailed = true;
                                xpToGrant = 0;
                            } else {
                                xpToGrant = parsed;
                            }
                        } catch (Exception ignored) {
                            xpParseFailed = true;
                            xpToGrant = 0;
                        }
                        payload = payload.substring(sep + 13);
                    }
                }
            }

            String[] rawItems = payload.split(";;;ITEM;;;");
            List<ItemStack> toDeliver = new ArrayList<>();
            for (String raw : rawItems) {
                if (raw == null || raw.isBlank())
                    continue;
                try {
                    String unescaped = com.minionx.util.MinionPayloadUtil.unescapeItemPayload(raw);
                    org.bukkit.configuration.file.YamlConfiguration yc = new org.bukkit.configuration.file.YamlConfiguration();
                    yc.loadFromString(unescaped);
                    ItemStack stack = yc.getItemStack("item");
                    if (stack != null)
                        toDeliver.add(stack);
                } catch (Exception ignored) {
                }
            }

            if (toDeliver.isEmpty()) {
                if (xpToGrant > 0 && !xpAlreadyDelivered && !xpAmbiguous && !xpParseFailed) {
                    player.giveExp(xpToGrant);
                    player.sendMessage(
                            ColorUtil.color("&aClaimed &b" + xpToGrant + " XP &afrom preserved minion state!"));
                }
                if (xpAmbiguous || xpParseFailed) {
                    String displayToken = xpParseFailed ? rawXpToken : String.valueOf(xpToGrant);
                    player.sendMessage(
                            ColorUtil.color("&cOperation " + op.operationId() + " contains ambiguous/malformed XP ("
                                    + displayToken + ") requiring administrator audit. Claim is withheld."));
                    continue;
                }
                try {
                    storage.removePendingOperation(op.operationId());
                } catch (Exception ignored) {
                }
                continue;
            }

            // 2. Crash-Safety Boundary: Transition operation to DELIVERY_ATTEMPTED before
            // modifying player inventory or granting XP!
            // If the server stops or crashes at any point during delivery or before
            // completion acknowledgment,
            // the operation remains in DELIVERY_ATTEMPTED on reboot, preventing automatic
            // re-claims and duplicate XP!
            boolean claimAttemptPersisted = false;
            try {
                claimAttemptPersisted = storage.updatePendingOperationState(op.operationId(), "DELIVERY_ATTEMPTED",
                        op.payload());
            } catch (Throwable t) {
                claimAttemptPersisted = false;
            }
            if (!claimAttemptPersisted) {
                player.sendMessage(ColorUtil.color("&cFailed to confirm durable claim transaction for operation "
                        + op.operationId() + ". Transaction aborted safely to prevent item/XP loss."));
                continue;
            }

            List<ItemStack> leftovers = new ArrayList<>();
            for (ItemStack item : toDeliver) {
                int origAmount = item.getAmount();
                ItemStack itemClone = item.clone();
                java.util.HashMap<Integer, ItemStack> left = player.getInventory().addItem(itemClone);
                if (!left.isEmpty()) {
                    leftovers.addAll(left.values());
                    int leftoverAmount = 0;
                    for (ItemStack stack : left.values()) {
                        if (stack != null) {
                            leftoverAmount += stack.getAmount();
                        }
                    }
                    totalItemsRestored += (origAmount - leftoverAmount);
                } else {
                    totalItemsRestored += origAmount;
                }
            }

            if (leftovers.isEmpty()) {
                if (xpToGrant > 0 && !xpAlreadyDelivered && !xpAmbiguous && !xpParseFailed) {
                    player.giveExp(xpToGrant);
                    player.sendMessage(
                            ColorUtil.color("&aClaimed &b" + xpToGrant + " XP &afrom preserved minion state!"));
                }
                boolean xpRemainsUnresolved = xpParseFailed
                        || (xpToGrant > 0 && !xpAlreadyDelivered && xpAmbiguous);
                if (xpRemainsUnresolved || xpAmbiguous) {
                    String xpToken = xpParseFailed ? ((rawXpToken != null) ? rawXpToken : "INVALID")
                            : String.valueOf(xpToGrant);
                    boolean xpPersisted = false;
                    try {
                        xpPersisted = storage.updatePendingOperationState(op.operationId(), "DELIVERY_ATTEMPTED",
                                "XP_AMBIGUOUS:" + xpToken + ";;;PAYLOAD:::");
                    } catch (Throwable t) {
                        xpPersisted = false;
                    }

                    if (!xpPersisted) {
                        boolean fallbackPersisted = false;
                        try {
                            String fencePayload = "XP_AMBIGUOUS:" + xpToken
                                    + ";;;PAYLOAD:::XP_PERSIST_FAILED;;;DELIVERED_COUNT:" + totalItemsRestored
                                    + ";;;LEFTOVER:::";
                            fallbackPersisted = storage.updatePendingOperationState(op.operationId(),
                                    "AMBIGUOUS_PARTIAL_DELIVERY", fencePayload);
                        } catch (Exception ignored) {
                        }
                        if (!fallbackPersisted) {
                            player.sendMessage(ColorUtil.color("&cCRITICAL: Items were claimed (" + totalItemsRestored
                                    + "), but persisting unresolved XP and emergency fence write both failed! Operation "
                                    + op.operationId()
                                    + " remains in unconfirmed ambiguous state with delivery blocked."));
                            if (plugin != null) {
                                plugin.getLogger()
                                        .severe("[MinionX Escrow Audit] CRITICAL: /minion claim delivered items for op "
                                                + op.operationId()
                                                + " but XP persistence and emergency fence write both failed.");
                            }
                        } else {
                            player.sendMessage(ColorUtil.color("&cCRITICAL: Items were claimed (" + totalItemsRestored
                                    + "), but persisting unresolved XP ledger (" + xpToken + ") failed! Operation "
                                    + op.operationId() + " is fenced to prevent duplicate item replay."));
                            if (plugin != null) {
                                plugin.getLogger()
                                        .severe("[MinionX Escrow Audit] CRITICAL: /minion claim delivered items for op "
                                                + op.operationId()
                                                + " but XP-only persistence failed. Fenced to AMBIGUOUS_PARTIAL_DELIVERY.");
                            }
                        }
                    } else {
                        player.sendMessage(ColorUtil.color("&eItems were claimed, but stored " + xpToken
                                + " XP requires administrator audit and remains withheld."));
                    }
                    continue;
                }
                try {
                    storage.removePendingOperation(op.operationId());
                    claimedOps++;
                } catch (Exception ignored) {
                }
            } else {
                List<String> remSerialized = new ArrayList<>();
                for (ItemStack rem : leftovers) {
                    org.bukkit.configuration.file.YamlConfiguration yc = new org.bukkit.configuration.file.YamlConfiguration();
                    yc.set("item", rem);
                    remSerialized.add(com.minionx.util.MinionPayloadUtil.escapeItemPayload(yc.saveToString()));
                }
                String pureLeftoversStr = String.join(";;;ITEM;;;", remSerialized);
                String xpToken = xpParseFailed ? ((rawXpToken != null) ? rawXpToken : "INVALID")
                        : String.valueOf(xpToGrant);
                String remPayloadStr;
                if (xpAmbiguous || xpParseFailed) {
                    remPayloadStr = "XP_AMBIGUOUS:" + xpToken + ";;;PAYLOAD:::" + pureLeftoversStr;
                } else {
                    remPayloadStr = (xpToGrant > 0 && !xpAlreadyDelivered)
                            ? "XP:" + xpToGrant + ";;;PAYLOAD:::" + pureLeftoversStr
                            : pureLeftoversStr;
                }

                String targetState = (xpAmbiguous || xpParseFailed) ? "DELIVERY_ATTEMPTED" : "QUARANTINED_LEFTOVERS";
                boolean leftoverPersisted = false;
                try {
                    leftoverPersisted = storage.updatePendingOperationState(op.operationId(), targetState,
                            remPayloadStr);
                } catch (Throwable t) {
                    leftoverPersisted = false;
                }

                if (!leftoverPersisted) {
                    boolean fallbackPersisted = false;
                    try {
                        String xpPrefix = (xpAmbiguous || xpParseFailed) ? "XP_AMBIGUOUS:" + xpToken + ";;;PAYLOAD:::"
                                : (xpToGrant > 0 && !xpAlreadyDelivered ? "XP:" + xpToGrant + ";;;PAYLOAD:::" : "");
                        String fencePayload = xpPrefix
                                + "PARTIAL_DELIVERY_UNCONFIRMED;;;DELIVERED_COUNT:" + totalItemsRestored
                                + ";;;LEFTOVER:::" + pureLeftoversStr;
                        fallbackPersisted = storage.updatePendingOperationState(op.operationId(),
                                "AMBIGUOUS_PARTIAL_DELIVERY", fencePayload);
                    } catch (Exception ignored) {
                    }
                    if (!fallbackPersisted) {
                        player.sendMessage(ColorUtil.color(
                                "&cCRITICAL: Your inventory was full and saving remaining items AND emergency fallback write both failed! Operation "
                                        + op.operationId()
                                        + " remains in unconfirmed ambiguous state with delivery blocked."));
                        if (plugin != null) {
                            plugin.getLogger().severe(
                                    "[MinionX Escrow Audit] CRITICAL: /minion claim leftover persistence and emergency fallback write BOTH failed for op "
                                            + op.operationId() + ".");
                        }
                    } else {
                        player.sendMessage(ColorUtil.color(
                                "&cCRITICAL: Your inventory was full and saving remaining items failed! Operation "
                                        + op.operationId()
                                        + " is fenced to prevent duplicate items. Please contact an administrator."));
                        if (plugin != null) {
                            plugin.getLogger().severe(
                                    "[MinionX Escrow Audit] CRITICAL: /minion claim failed to persist leftovers for op "
                                            + op.operationId() + ". Operation fenced to prevent replay.");
                        }
                    }
                } else {
                    player.sendMessage(ColorUtil.color(
                            "&eYour inventory became full! Some items remain in your escrow claim. Make space and run /minion claim again."));
                }
                break;
            }
        }

        if (totalItemsRestored > 0) {
            player.sendMessage(ColorUtil.color("&aSuccessfully claimed &e" + totalItemsRestored + " &aescrow items!"));
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
        } else if (claimedOps > 0) {
            player.sendMessage(ColorUtil.color("&aEscrow operations resolved."));
        }
    }

    private void handleRecover(CommandSender sender, String[] args) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to access escrow recovery."));
            return;
        }

        com.minionx.storage.MinionStorage storage = plugin != null ? plugin.getMinionStorage() : null;
        if (storage == null) {
            sender.sendMessage(ColorUtil.color("&cPersistence storage is not available."));
            return;
        }

        if (args.length <= 1 || args[1].equalsIgnoreCase("list")) {
            Runnable listTask = () -> {
                List<com.minionx.storage.PendingOperation> pending = storage.getPendingOperations();
                Runnable deliverMsg = () -> {
                    if (pending.isEmpty()) {
                        sender.sendMessage(ColorUtil.color("&aNo pending or quarantined operations in escrow ledger."));
                        return;
                    }
                    sender.sendMessage(ColorUtil.color("&6=== Pending Escrow Operations (" + pending.size() + ") ==="));
                    for (com.minionx.storage.PendingOperation op : pending) {
                        sender.sendMessage(ColorUtil.color("&e• &f" + op.operationId() + " &7[" + op.state() + "] Minion: &b"
                                + op.minionId() + " &7Player: &a" + op.playerUuid()));
                    }
                    sender.sendMessage(ColorUtil.color(
                            "&7Use &e/minion recover resolve <opId> <deliver|complete> [reason] &7to audit and resolve."));
                };
                if (Bukkit.getServer() != null && plugin.isEnabled()) {
                    Bukkit.getScheduler().runTask(plugin, deliverMsg);
                } else {
                    deliverMsg.run();
                }
            };
            if (Bukkit.getServer() != null && plugin.isEnabled()) {
                storage.getPersistenceExecutor().submit(listTask);
            } else {
                listTask.run();
            }
            return;
        }

        if (args[1].equalsIgnoreCase("resolve")) {
            if (args.length < 4) {
                sender.sendMessage(
                        ColorUtil.color("&cUsage: /minion recover resolve <opId> <deliver|complete> [reason]"));
                return;
            }
            String opId = args[2];
            String action = args[3].toLowerCase();
            String reason = args.length >= 5 ? String.join(" ", java.util.Arrays.copyOfRange(args, 4, args.length))
                    : "Operator audit resolution";

            com.minionx.storage.PendingOperation targetOp = null;
            for (com.minionx.storage.PendingOperation op : storage.getPendingOperations()) {
                if (op.operationId().equalsIgnoreCase(opId)) {
                    targetOp = op;
                    break;
                }
            }

            if (targetOp == null) {
                sender.sendMessage(ColorUtil.color("&cOperation '" + opId + "' not found in escrow ledger."));
                return;
            }

            String operatorId = (sender instanceof Player p) ? p.getUniqueId().toString() : "CONSOLE";
            long now = System.currentTimeMillis();

            if ("deliver".equals(action) || "deliver-force-all".equals(action)
                    || "deliver-force-all-with-xp".equals(action)) {
                // 1. Whitelist safe unambiguous states for ordinary recovery ('deliver')
                boolean isKnownSafeState = "QUARANTINED_LEFTOVERS".equalsIgnoreCase(targetOp.state())
                        || "MINION_REMOVED".equalsIgnoreCase(targetOp.state())
                        || "PREPARED".equalsIgnoreCase(targetOp.state())
                        || "DELIVERY_FAILED_OFFLINE".equalsIgnoreCase(targetOp.state())
                        || "DELIVERY_CLAIM_FAILED".equalsIgnoreCase(targetOp.state());

                boolean isAmbiguousDelivery = "UNKNOWN".equalsIgnoreCase(targetOp.state())
                        || "DELIVERY_ATTEMPTED".equalsIgnoreCase(targetOp.state())
                        || "AMBIGUOUS_PARTIAL_DELIVERY".equalsIgnoreCase(targetOp.state())
                        || "COMPLETION_UNCONFIRMED".equalsIgnoreCase(targetOp.state());

                if ("deliver".equals(action) && (!isKnownSafeState || isAmbiguousDelivery)) {
                    sender.sendMessage(ColorUtil.color("&cCRITICAL: Operation " + opId
                            + " has ambiguous or unverified state '" + targetOp.state()
                            + "'. Delivery may have partially succeeded before interruption! Plain 'deliver' is prohibited to prevent duplicate items."));
                    sender.sendMessage(ColorUtil.color(
                            "&cIf you have verified from logs that the player received 0 items, use: /minion recover resolve "
                                    + opId
                                    + " deliver-force-all [reason] (items only) or deliver-force-all-with-xp [reason]"));
                    sender.sendMessage(ColorUtil.color(
                            "&cOtherwise, use /minion recover resolve " + opId + " complete <reason> to clear."));
                    return;
                }

                Player targetPlayer = Bukkit.getPlayer(targetOp.playerUuid());
                if (targetPlayer == null || !targetPlayer.isOnline()) {
                    sender.sendMessage(ColorUtil.color("&cCannot deliver: player " + targetOp.playerUuid()
                            + " is offline. Operation retained in escrow ledger."));
                    return;
                }

                String payload = targetOp.payload();

                // 2. Extract XP if present (must occur BEFORE leftover extraction to avoid
                // stripping prefix)
                int xpToGrant = 0;
                boolean xpAlreadyDelivered = false;
                boolean xpAmbiguous = false;
                boolean xpParseFailed = false;
                String rawXpToken = null;

                if (payload != null) {
                    boolean hasXpPrefix = false;
                    int prefixLen = 0;
                    boolean isDeliveredPrefix = false;
                    boolean isAmbiguousPrefix = false;

                    if (payload.startsWith("XP_DELIVERED:")) {
                        hasXpPrefix = true;
                        prefixLen = 13;
                        isDeliveredPrefix = true;
                    } else if (payload.startsWith("XP_GRANTED:")) {
                        hasXpPrefix = true;
                        prefixLen = 11;
                        isDeliveredPrefix = true;
                    } else if (payload.startsWith("XP_AMBIGUOUS:")) {
                        hasXpPrefix = true;
                        prefixLen = 13;
                        isAmbiguousPrefix = true;
                    } else if (payload.startsWith("XP_PENDING:")) {
                        hasXpPrefix = true;
                        prefixLen = 11;
                    } else if (payload.startsWith("XP:")) {
                        hasXpPrefix = true;
                        prefixLen = 3;
                    }

                    if (hasXpPrefix) {
                        if (isDeliveredPrefix) {
                            xpAlreadyDelivered = true;
                        }
                        if (isAmbiguousPrefix) {
                            xpAmbiguous = true;
                        }
                        int sep = payload.indexOf(";;;PAYLOAD:::");
                        if (sep < prefixLen) {
                            // Missing or invalid delimiter (e.g. "XP_AMBIGUOUS:100" without
                            // ";;;PAYLOAD:::")
                            xpParseFailed = true;
                            rawXpToken = payload.substring(prefixLen);
                        } else {
                            rawXpToken = payload.substring(prefixLen, sep);
                            try {
                                int parsed = Integer.parseInt(rawXpToken);
                                if (parsed < 0) {
                                    // Negative XP values are invalid and malformed
                                    xpParseFailed = true;
                                    xpToGrant = 0;
                                } else {
                                    xpToGrant = parsed;
                                }
                            } catch (Exception ignored) {
                                xpParseFailed = true;
                                xpToGrant = 0;
                            }
                            payload = payload.substring(sep + 13);
                        }
                    }
                }

                if (xpAmbiguous || xpParseFailed) {
                    isAmbiguousDelivery = true;
                }

                // 3. Extract leftover items only if AMBIGUOUS_PARTIAL_DELIVERY
                if ("AMBIGUOUS_PARTIAL_DELIVERY".equalsIgnoreCase(targetOp.state())) {
                    if (payload != null && payload.contains(";;;LEFTOVER:::")) {
                        int leftoverIndex = payload.indexOf(";;;LEFTOVER:::");
                        payload = payload.substring(leftoverIndex + 14);
                    } else {
                        sender.sendMessage(ColorUtil.color("&cCRITICAL: Operation " + opId
                                + " is AMBIGUOUS_PARTIAL_DELIVERY but leftover section is missing. Cannot deliver safely."));
                        return;
                    }
                }

                // 4. Delivery logic & Zero-Leftover XP Invariant
                boolean isForceOverrideWithXp = "deliver-force-all-with-xp".equals(action);
                boolean allowXpGrant = isForceOverrideWithXp
                        ? (!xpParseFailed && xpToGrant > 0)
                        : (!isAmbiguousDelivery && !xpAmbiguous && !xpParseFailed && !xpAlreadyDelivered);

                int itemsDelivered = 0;
                int actualXpGranted = 0;
                boolean operationResolved = false;

                List<ItemStack> toDeliver = new ArrayList<>();
                if (payload != null && !payload.isBlank()) {
                    String[] rawItems = payload.split(";;;ITEM;;;");
                    for (String raw : rawItems) {
                        try {
                            String unescaped = com.minionx.util.MinionPayloadUtil.unescapeItemPayload(raw);
                            org.bukkit.configuration.file.YamlConfiguration yc = new org.bukkit.configuration.file.YamlConfiguration();
                            yc.loadFromString(unescaped);
                            ItemStack stack = yc.getItemStack("item");
                            if (stack != null)
                                toDeliver.add(stack);
                        } catch (Exception ignored) {
                        }
                    }
                }

                // 4. Crash-Safety Boundary: Transition operation to DELIVERY_ATTEMPTED before
                // modifying player inventory or granting XP!
                boolean recoveryAttemptPersisted = false;
                try {
                    recoveryAttemptPersisted = storage.updatePendingOperationState(targetOp.operationId(),
                            "DELIVERY_ATTEMPTED", targetOp.payload());
                } catch (Throwable t) {
                    recoveryAttemptPersisted = false;
                }
                if (!recoveryAttemptPersisted) {
                    sender.sendMessage(
                            ColorUtil.color("&cCRITICAL: Failed to confirm durable state transition for operation "
                                    + opId + ". Recovery aborted safely to prevent duplicate items."));
                    return;
                }

                if (isForceOverrideWithXp) {
                    // Explicit administrative override: force-deliver all items (drop overflow) and
                    // force-grant XP
                    if (xpToGrant > 0 && !xpParseFailed) {
                        targetPlayer.giveExp(xpToGrant);
                        actualXpGranted = xpToGrant;
                    }
                    for (ItemStack stack : toDeliver) {
                        int origAmount = stack.getAmount();
                        ItemStack clone = stack.clone();
                        java.util.HashMap<Integer, ItemStack> left = targetPlayer.getInventory().addItem(clone);
                        for (ItemStack rem : left.values()) {
                            targetPlayer.getWorld().dropItemNaturally(targetPlayer.getLocation(), rem);
                        }
                        itemsDelivered += origAmount;
                    }
                    if (xpParseFailed) {
                        String xpToken = (rawXpToken != null) ? rawXpToken : "INVALID";
                        String xpOnlyPayload = "XP_AMBIGUOUS:" + xpToken + ";;;PAYLOAD:::";
                        try {
                            storage.updatePendingOperationState(targetOp.operationId(), "DELIVERY_ATTEMPTED",
                                    xpOnlyPayload);
                        } catch (Exception ignored) {
                        }
                        operationResolved = false;
                        sender.sendMessage(ColorUtil
                                .color("&c[Warning] Items delivered, but operation " + opId + " has malformed XP ('"
                                        + xpToken + "'). Retained in escrow ledger under DELIVERY_ATTEMPTED."));
                    } else {
                        try {
                            storage.removePendingOperation(targetOp.operationId());
                            operationResolved = true;
                        } catch (Exception ignored) {
                        }
                    }
                } else {
                    // Ordinary recovery (deliver or deliver-force-all):
                    // Enforce the Zero-Leftover XP Invariant!
                    List<ItemStack> leftoverItems = new ArrayList<>();
                    for (ItemStack stack : toDeliver) {
                        int origAmount = stack.getAmount();
                        ItemStack clone = stack.clone();
                        java.util.HashMap<Integer, ItemStack> left = targetPlayer.getInventory().addItem(clone);
                        if (!left.isEmpty()) {
                            leftoverItems.addAll(left.values());
                            int leftoverAmount = 0;
                            for (ItemStack rem : left.values()) {
                                if (rem != null) {
                                    leftoverAmount += rem.getAmount();
                                }
                            }
                            itemsDelivered += (origAmount - leftoverAmount);
                        } else {
                            itemsDelivered += origAmount;
                        }
                    }

                    if (leftoverItems.isEmpty()) {
                        // All items fit: zero leftovers! Now grant XP safely
                        if (xpToGrant > 0 && !xpParseFailed && allowXpGrant) {
                            targetPlayer.giveExp(xpToGrant);
                            actualXpGranted = xpToGrant;
                        } else if (xpParseFailed) {
                            sender.sendMessage(ColorUtil
                                    .color("&c[Warning] Operation " + opId + " has malformed XP data ('" + rawXpToken
                                            + "'). XP withheld and operation quarantined in escrow ledger."));
                        } else if (xpToGrant > 0) {
                            if (xpAlreadyDelivered) {
                                sender.sendMessage(
                                        ColorUtil.color("&e[Notice] Operation " + opId + " was marked as XP_GRANTED ("
                                                + xpToGrant + " XP). Stored XP was already delivered previously."));
                            } else {
                                sender.sendMessage(ColorUtil.color("&e[Notice] Operation " + opId
                                        + " has ambiguous delivery state (" + targetOp.state() + "). Stored "
                                        + xpToGrant + " XP withheld to prevent duplicate granting."));
                            }
                        }

                        boolean xpRemainsUnresolved = xpParseFailed
                                || (xpToGrant > 0 && !allowXpGrant && !xpAlreadyDelivered);
                        if (xpRemainsUnresolved) {
                            // Items were delivered, but XP was withheld due to ambiguous delivery state or
                            // malformed XP!
                            // DO NOT delete the operation! Retain pending XP and recovery record until
                            // delivery outcome is established.
                            String xpToken = xpParseFailed ? ((rawXpToken != null) ? rawXpToken : "INVALID")
                                    : String.valueOf(xpToGrant);
                            String xpOnlyPayload = "XP_AMBIGUOUS:" + xpToken + ";;;PAYLOAD:::";
                            boolean xpPersisted = false;
                            try {
                                xpPersisted = storage.updatePendingOperationState(targetOp.operationId(),
                                        "DELIVERY_ATTEMPTED", xpOnlyPayload);
                            } catch (Throwable t) {
                                xpPersisted = false;
                            }

                            if (!xpPersisted) {
                                boolean fallbackPersisted = false;
                                try {
                                    String fencePayload = "XP_AMBIGUOUS:" + xpToken
                                            + ";;;PAYLOAD:::XP_PERSIST_FAILED;;;DELIVERED_COUNT:" + itemsDelivered
                                            + ";;;LEFTOVER:::";
                                    fallbackPersisted = storage.updatePendingOperationState(targetOp.operationId(),
                                            "AMBIGUOUS_PARTIAL_DELIVERY", fencePayload);
                                } catch (Exception ignored) {
                                }
                                if (!fallbackPersisted) {
                                    sender.sendMessage(ColorUtil.color("&cCRITICAL: All " + itemsDelivered
                                            + " items were delivered, but persisting unresolved XP and emergency fence write both failed! Operation "
                                            + opId + " remains in unconfirmed ambiguous state (" + targetOp.state()
                                            + ") with delivery blocked."));
                                    if (plugin != null) {
                                        plugin.getLogger()
                                                .severe("[MinionX Escrow Audit] CRITICAL: Items delivered for op "
                                                        + opId
                                                        + " but both XP persistence and emergency fence write failed! Durable record in unconfirmed ambiguous state.");
                                    }
                                } else {
                                    sender.sendMessage(ColorUtil.color("&cCRITICAL: All " + itemsDelivered
                                            + " items were delivered, but persisting unresolved XP (" + xpToken
                                            + ") failed! Operation " + opId
                                            + " is fenced to prevent duplicate item replay."));
                                    if (plugin != null) {
                                        plugin.getLogger()
                                                .severe("[MinionX Escrow Audit] CRITICAL: Items delivered for op "
                                                        + opId
                                                        + " but XP-only persistence failed. Fenced to prevent item replay.");
                                    }
                                }
                            } else {
                                if (xpParseFailed) {
                                    sender.sendMessage(ColorUtil.color("&e[Notice] Items were delivered ("
                                            + itemsDelivered + "), but malformed XP data ('" + xpToken
                                            + "') remains unresolved. Operation " + opId
                                            + " is retained in escrow ledger."));
                                } else {
                                    sender.sendMessage(ColorUtil.color("&e[Notice] Items were delivered ("
                                            + itemsDelivered + "), but " + xpToGrant
                                            + " XP remains unresolved and withheld. Operation " + opId
                                            + " is retained in escrow ledger until administrator audits XP delivery."));
                                }
                            }
                            operationResolved = false;
                        } else {
                            try {
                                storage.removePendingOperation(targetOp.operationId());
                                operationResolved = true;
                            } catch (Exception ignored) {
                            }
                        }
                    } else {
                        // Inventory became full: items remain in leftovers!
                        // Zero-leftover invariant: DO NOT grant pending XP!
                        List<String> remSerialized = new ArrayList<>();
                        for (ItemStack rem : leftoverItems) {
                            org.bukkit.configuration.file.YamlConfiguration yc = new org.bukkit.configuration.file.YamlConfiguration();
                            yc.set("item", rem);
                            remSerialized.add(com.minionx.util.MinionPayloadUtil.escapeItemPayload(yc.saveToString()));
                        }
                        String pureLeftoversStr = String.join(";;;ITEM;;;", remSerialized);
                        boolean operationRemainsAmbiguous = (isAmbiguousDelivery || xpAmbiguous || xpParseFailed);
                        boolean xpRemainsAmbiguous = ((xpToGrant > 0 || xpParseFailed) && !xpAlreadyDelivered
                                && operationRemainsAmbiguous && !isForceOverrideWithXp);
                        String xpToken = xpParseFailed ? ((rawXpToken != null) ? rawXpToken : "INVALID")
                                : String.valueOf(xpToGrant);
                        String remPayloadStr;
                        if (xpRemainsAmbiguous) {
                            remPayloadStr = "XP_AMBIGUOUS:" + xpToken + ";;;PAYLOAD:::" + pureLeftoversStr;
                        } else if (xpToGrant > 0 && !xpAlreadyDelivered) {
                            remPayloadStr = "XP:" + xpToGrant + ";;;PAYLOAD:::" + pureLeftoversStr;
                        } else if (xpToGrant > 0 && xpAlreadyDelivered) {
                            remPayloadStr = "XP_GRANTED:" + xpToGrant + ";;;PAYLOAD:::" + pureLeftoversStr;
                        } else {
                            remPayloadStr = pureLeftoversStr;
                        }

                        String targetLeftoverState = operationRemainsAmbiguous ? "DELIVERY_ATTEMPTED"
                                : "QUARANTINED_LEFTOVERS";
                        boolean leftoverPersisted = false;
                        try {
                            leftoverPersisted = storage.updatePendingOperationState(targetOp.operationId(),
                                    targetLeftoverState, remPayloadStr);
                        } catch (Throwable t) {
                            leftoverPersisted = false;
                        }

                        if (!leftoverPersisted) {
                            boolean fallbackPersisted = false;
                            try {
                                String xpPrefix = xpRemainsAmbiguous
                                        ? "XP_AMBIGUOUS:" + xpToken + ";;;PAYLOAD:::"
                                        : (xpToGrant > 0 && !xpAlreadyDelivered ? "XP:" + xpToGrant + ";;;PAYLOAD:::"
                                                : (xpToGrant > 0 && xpAlreadyDelivered
                                                        ? "XP_GRANTED:" + xpToGrant + ";;;PAYLOAD:::"
                                                        : ""));
                                String fencePayload = xpPrefix
                                        + "PARTIAL_DELIVERY_UNCONFIRMED;;;DELIVERED_COUNT:" + itemsDelivered
                                        + ";;;LEFTOVER:::" + pureLeftoversStr;
                                fallbackPersisted = storage.updatePendingOperationState(targetOp.operationId(),
                                        "AMBIGUOUS_PARTIAL_DELIVERY", fencePayload);
                            } catch (Exception ignored) {
                            }
                            if (!fallbackPersisted) {
                                sender.sendMessage(ColorUtil.color(
                                        "&cCRITICAL: Failed to confirm durable persistence of leftover items AND emergency fallback write failed for operation "
                                                + opId + "! Operation remains in unconfirmed ambiguous state ("
                                                + targetOp.state() + ") with delivery blocked."));
                                if (plugin != null) {
                                    plugin.getLogger().severe(
                                            "[MinionX Escrow Audit] CRITICAL: Leftover persistence and emergency fallback write BOTH failed for op "
                                                    + opId + ". Retained in unconfirmed state with delivery blocked.");
                                }
                            } else {
                                sender.sendMessage(ColorUtil.color(
                                        "&cCRITICAL: Failed to confirm durable persistence of leftover items for operation "
                                                + opId
                                                + "! Operation has been fenced as AMBIGUOUS_PARTIAL_DELIVERY to prevent duplicate replay."));
                                if (plugin != null) {
                                    plugin.getLogger().severe(
                                            "[MinionX Escrow Audit] CRITICAL: Failed to persist leftovers for op "
                                                    + opId + " (" + itemsDelivered + " items delivered, "
                                                    + leftoverItems.size()
                                                    + " leftover stacks). Fenced to AMBIGUOUS_PARTIAL_DELIVERY.");
                                }
                            }
                        } else {
                            if (operationRemainsAmbiguous) {
                                sender.sendMessage(ColorUtil.color("&e[Warning] Target player's inventory became full ("
                                        + leftoverItems.size()
                                        + " leftover stacks). Remaining items and ambiguous delivery state ("
                                        + targetLeftoverState + ") preserved in ledger (ordinary claim prohibited)."));
                            } else {
                                sender.sendMessage(ColorUtil.color("&e[Warning] Target player's inventory became full ("
                                        + leftoverItems.size() + " leftover stacks). Remaining items and ungranted XP ("
                                        + xpToGrant + " XP) preserved in QUARANTINED_LEFTOVERS."));
                            }
                        }
                    }
                }

                if (itemsDelivered > 0 || actualXpGranted > 0) {
                    targetPlayer.sendMessage(ColorUtil
                            .color("&aAn administrator resolved and delivered your quarantined minion items!"));
                }

                if (plugin != null) {
                    plugin.getLogger()
                            .info("[MinionX Escrow Audit] Operator " + operatorId + " at " + now
                                    + " resolved operation " + opId + " as " + action.toUpperCase() + " ("
                                    + itemsDelivered + " items, " + actualXpGranted + " XP). Reason: " + reason);
                }
                if (operationResolved) {
                    sender.sendMessage(ColorUtil.color("&aOperation &e" + opId + " &aresolved and delivered ("
                            + itemsDelivered + " items, " + actualXpGranted + " XP). Audit logged."));
                } else {
                    sender.sendMessage(ColorUtil.color("&eOperation &e" + opId + " &apartially delivered ("
                            + itemsDelivered + " items, " + actualXpGranted
                            + " XP granted). Unresolved state retained in ledger. Audit logged."));
                }
            } else if ("complete".equals(action)) {
                try {
                    storage.removePendingOperation(targetOp.operationId());
                } catch (Exception ignored) {
                }
                if (plugin != null) {
                    plugin.getLogger().info("[MinionX Escrow Audit] Operator " + operatorId + " at " + now
                            + " resolved operation " + opId + " as COMPLETE (cleared). Reason: " + reason);
                }
                sender.sendMessage(ColorUtil.color(
                        "&aOperation &e" + opId + " &amarked as COMPLETE and removed from ledger. Audit logged."));
            } else {
                sender.sendMessage(ColorUtil.color(
                        "&cUnknown action '" + action + "'. Valid actions: deliver, deliver-force-all, complete"));
            }
            return;
        }

        sender.sendMessage(ColorUtil
                .color("&cUsage: /minion recover [list|resolve <opId> <deliver|deliver-force-all|complete> [reason]]"));
    }

    private void handleBackup(CommandSender sender) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to create storage backups."));
            return;
        }
        com.minionx.storage.MinionStorage storage = plugin != null ? plugin.getMinionStorage() : null;
        if (storage == null) {
            sender.sendMessage(ColorUtil.color("&cPersistence storage is not available."));
            return;
        }

        String backend = storage.getBackendType();
        if ("MYSQL".equalsIgnoreCase(backend)) {
            sender.sendMessage(ColorUtil.color("&e[Backup] &fOnline SQLite &eVACUUM INTO &fbackups do not apply to &bMYSQL&f. Use &emysqldump&f for external MySQL snapshots."));
            return;
        }

        sender.sendMessage(ColorUtil.color("&7[MinionX] Creating online backup for &e" + backend + "&7 storage..."));
        String timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        java.io.File backupRoot = new java.io.File(storage.getDataFolder(), "data/backups");

        Runnable backupTask = () -> {
            storage.flushPendingMutationsSync();
            boolean ok;
            String targetPath;
            if ("SQLITE".equalsIgnoreCase(backend) && storage.getDatabaseStorage() != null) {
                java.io.File outFile = new java.io.File(backupRoot, "minions-" + timestamp + ".db");
                ok = storage.getDatabaseStorage().createBackup(outFile);
                targetPath = outFile.getPath();
            } else {
                java.io.File outDir = new java.io.File(backupRoot, "yaml-" + timestamp);
                ok = storage.createYamlBackupDirectory(outDir);
                targetPath = outDir.getPath();
            }

            Runnable notify = () -> {
                if (ok) {
                    sender.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aBackup created at &f" + targetPath));
                } else {
                    sender.sendMessage(ColorUtil.color("&cBackup failed. Check server console logs for details."));
                }
            };
            if (Bukkit.getServer() != null && plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, notify);
            } else {
                notify.run();
            }
        };

        if (Bukkit.getServer() != null && plugin.isEnabled()) {
            storage.getPersistenceExecutor().submit(backupTask);
        } else {
            backupTask.run();
        }
    }

    private void handleMigrate(CommandSender sender, String[] args) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(ColorUtil.color("&cYou do not have permission to migrate storage backends."));
            return;
        }
        com.minionx.storage.MinionStorage storage = plugin != null ? plugin.getMinionStorage() : null;
        if (storage == null) {
            sender.sendMessage(ColorUtil.color("&cPersistence storage is not available."));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ColorUtil.color("&cUsage: /minion migrate <yaml|sqlite|mysql> confirm"));
            return;
        }

        String target = args[1].toUpperCase();
        if (!"YAML".equals(target) && !"SQLITE".equals(target) && !"MYSQL".equals(target)) {
            sender.sendMessage(ColorUtil.color("&cUnknown storage backend '" + args[1] + "'. Valid targets: yaml, sqlite, mysql"));
            return;
        }

        String current = storage.getBackendType();
        if (current.equalsIgnoreCase(target)) {
            sender.sendMessage(ColorUtil.color("&eYour active storage backend is already &f" + current + "&e."));
            return;
        }

        if (args.length < 3 || !"confirm".equalsIgnoreCase(args[2])) {
            sender.sendMessage(ColorUtil.color("&6=== MinionX Storage Migration Preview ==="));
            sender.sendMessage(ColorUtil.color("&7Source: &e" + current + " &8-> &7Target: &b" + target));
            sender.sendMessage(ColorUtil.color("&7This copies active minions, tombstones, pending escrow operations, player bonus limits, and queued purges."));
            sender.sendMessage(ColorUtil.color("&7Confirm by running: &e/minion migrate " + target.toLowerCase() + " confirm"));
            return;
        }

        // Snapshot live main-thread state before dispatching async migration
        List<com.minionx.storage.DatabaseStorage.MinionSnapshot> liveSnapshots = new ArrayList<>();
        if (plugin.getMinionManager() != null) {
            for (Minion m : plugin.getMinionManager().getAllMinions()) {
                liveSnapshots.add(com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(m));
            }
        }
        java.util.Map<java.util.UUID, Integer> liveLimits = plugin.getPlayerLimitManager() != null
                ? plugin.getPlayerLimitManager().getAllBonusSlots()
                : Collections.emptyMap();
        List<String> livePurges = plugin.getMinionManager() != null
                ? plugin.getMinionManager().getPendingStoragePurgeLocations()
                : Collections.emptyList();

        sender.sendMessage(ColorUtil.color("&7[MinionX] Migrating data from &e" + current + " &7to &b" + target + "&7..."));

        Runnable migrateTask = () -> {
            com.minionx.storage.MinionStorage.MigrationResult res =
                    storage.migrateToBackend(target, liveSnapshots, liveLimits, livePurges);
            Runnable notify = () -> {
                if (res.success()) {
                    sender.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(
                            "&aMigration complete (&e" + current + " &7-> &b" + target + "&a): &f"
                                    + res.minions() + " minions, " + res.tombstones() + " tombstones, "
                                    + res.pendingOps() + " escrow ops, " + res.playerLimits() + " player limits, "
                                    + res.pendingPurges() + " pending purges."));
                    sender.sendMessage(ColorUtil.color(
                            "&eNext step: &7Update &fstorage.type: " + target + " &7in &fconfig.yml &7and restart the server cleanly."));
                } else {
                    sender.sendMessage(ColorUtil.color("&cMigration failed: &f" + res.message()));
                }
            };
            if (Bukkit.getServer() != null && plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, notify);
            } else {
                notify.run();
            }
        };

        if (Bukkit.getServer() != null && plugin.isEnabled()) {
            storage.getPersistenceExecutor().submit(migrateTask);
        } else {
            migrateTask.run();
        }
    }

}
