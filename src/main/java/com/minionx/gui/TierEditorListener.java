package com.minionx.gui;

import com.minionx.MinionX;
import com.minionx.api.MinionTier;
import com.minionx.api.UpgradeRequirement;
import com.minionx.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Listens for interactions in the in-game Tier Studio, Tier Editor, and Multi-Item Requirements Editor GUIs.
 */
@SuppressWarnings("deprecation")
public class TierEditorListener implements Listener {

    public static class OverviewSession {
        public final String minionId;
        public int page;

        public OverviewSession(String minionId, int page) {
            this.minionId = minionId;
            this.page = Math.max(0, page);
        }
    }

    public static class TierEditSession {
        public final String minionId;
        public final int tier;
        public double delay;
        public int slots;
        public int cost;
        public final List<UpgradeRequirement> requirements;

        public TierEditSession(String minionId, int tier, double delay, int slots, int cost) {
            this(minionId, tier, delay, slots, cost, null);
        }

        public TierEditSession(String minionId, int tier, double delay, int slots, int cost,
                               List<UpgradeRequirement> requirements) {
            this.minionId = minionId;
            this.tier = tier;
            this.delay = delay;
            this.slots = slots;
            this.cost = cost;
            this.requirements = requirements != null ? new ArrayList<>(requirements) : new ArrayList<>();
        }
    }

    private static class PromptSession {
        final Consumer<String> action;
        final long createdAt = System.currentTimeMillis();

        PromptSession(Consumer<String> action) {
            this.action = action;
        }

        boolean isExpired(long timeoutMs) {
            return (System.currentTimeMillis() - createdAt) > timeoutMs;
        }
    }

    private static final Map<UUID, TierEditSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, OverviewSession> OVERVIEW_SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, PromptSession> PENDING_PROMPTS = new ConcurrentHashMap<>();
    private static final Set<UUID> TRANSITIONING_PLAYERS = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> clickDebounce = new ConcurrentHashMap<>();

    public static void setOverviewSession(UUID uuid, String minionId) {
        setOverviewSession(uuid, minionId, 0);
    }

    public static void setOverviewSession(UUID uuid, String minionId, int page) {
        if (uuid == null) return;
        OVERVIEW_SESSIONS.put(uuid, new OverviewSession(minionId, page));
    }

    public static String getOverviewSession(UUID uuid) {
        OverviewSession session = uuid != null ? OVERVIEW_SESSIONS.get(uuid) : null;
        return session != null ? session.minionId : null;
    }

    public static int getOverviewPage(UUID uuid) {
        OverviewSession session = uuid != null ? OVERVIEW_SESSIONS.get(uuid) : null;
        return session != null ? session.page : 0;
    }

    public static void startEdit(Player player, int tier) {
        startEdit(player, null, tier);
    }

    public static void startEdit(Player player, String minionId, int tier) {
        com.minionx.api.MinionDefinition def = minionId != null ? com.minionx.api.MinionRegistry.get(minionId) : null;
        double delay = def != null ? def.getActionDelay(tier) : MinionTier.getActionDelay(tier);
        int slots = def != null ? def.getStorageSlots(tier) : MinionTier.getStorageSlots(tier);
        int cost = def != null ? def.getUpgradeCost(tier) : MinionTier.getUpgradeCost(tier);
        MinionTier.TierData tierData = def != null ? def.getTierData(tier) : MinionTier.getTierData(tier);
        List<UpgradeRequirement> existingReqs = tierData != null ? tierData.getRequirements() : List.of();

        TierEditSession session = new TierEditSession(minionId, tier, delay, slots, cost, existingReqs);
        SESSIONS.put(player.getUniqueId(), session);
        TierEditorGUI.openEditor(player, session);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player))
            return;

        long now = System.currentTimeMillis();
        Long lastClick = clickDebounce.get(player.getUniqueId());
        if (lastClick != null && (now - lastClick) < 75L) {
            event.setCancelled(true);
            return;
        }
        clickDebounce.put(player.getUniqueId(), now);

        String title = event.getView().getTitle();
        if (title.equals(TierEditorGUI.OVERVIEW_TITLE) || title.startsWith(TierEditorGUI.MINION_OVERVIEW_PREFIX)) {
            handleOverviewClick(event, player);
            return;
        }

        if (title.startsWith(TierEditorGUI.EDITOR_TITLE_PREFIX)
                || title.startsWith(TierEditorGUI.MINION_EDITOR_PREFIX)) {
            handleEditorClick(event, player);
            return;
        }

        if (title.startsWith(TierEditorGUI.REQUIREMENTS_TITLE_PREFIX)) {
            handleRequirementsClick(event, player);
        }
    }

    private void handleOverviewClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54)
            return;

        OverviewSession overview = OVERVIEW_SESSIONS.get(player.getUniqueId());
        String minionId = overview != null ? overview.minionId : null;
        int page = overview != null ? overview.page : 0;

        com.minionx.api.MinionDefinition def = minionId != null ? com.minionx.api.MinionRegistry.get(minionId) : null;
        int maxTier = def != null ? def.getMaxTier() : MinionTier.getMaxTier();
        int totalPages = TierEditorGUI.getTotalOverviewPages(maxTier);

        if (slot == 45) {
            OVERVIEW_SESSIONS.remove(player.getUniqueId());
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            if (minionId != null) {
                com.minionx.api.MinionDefinition currentDef = com.minionx.api.MinionRegistry.get(minionId);
                MinionCreatorSession backSession = currentDef != null
                        ? MinionCreatorSession.fromDefinition(currentDef)
                        : new MinionCreatorSession(minionId);
                MinionCreatorGUI.open(player, backSession);
            } else {
                OperatorGUI.openMain(player);
            }
            return;
        }

        if (slot == 48 && page > 0) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            TierEditorGUI.openOverview(player, minionId, page - 1);
            return;
        }

        if (slot == 50 && page + 1 < totalPages) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            TierEditorGUI.openOverview(player, minionId, page + 1);
            return;
        }

        if (slot == 49) {
            if (def != null) {
                int currentMax = def.getMaxTier();
                if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
                    def.setMaxTier(Math.max(1, currentMax - 1));
                } else {
                    def.setMaxTier(Math.min(54, currentMax + 1));
                }
                com.minionx.api.MinionRegistry.saveCustomMinion(def);
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
                player.sendMessage(
                        ColorUtil.getPrefix() + ColorUtil.color("&aUpdated max tier for &e" + def.getDisplayName() +
                                " &ato &eTier " + MinionTier.toRoman(def.getMaxTier()) + " &7(" + def.getMaxTier()
                                + ")&a!"));
                TierEditorGUI.openOverview(player, minionId, page);
                return;
            }

            int newTier = MinionTier.getMaxTier() + 1;
            MinionTier.TierData prev = MinionTier.getTierData(newTier - 1);
            double newDelay = prev != null ? Math.max(1.0, prev.getActionDelay() - 0.5) : 5.0;
            int newSlots = prev != null ? prev.getStorageSlots() : 15;
            int newCost = prev != null ? prev.getUpgradeCost() * 2 : 100000;

            MinionTier.saveTier(newTier, new MinionTier.TierData(newDelay, newSlots, newCost));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil
                    .color("&aCreated custom Tier &e" + newTier + " &a(&e" + MinionTier.toRoman(newTier) + "&a)!"));
            int newTotalPages = TierEditorGUI.getTotalOverviewPages(MinionTier.getMaxTier());
            TierEditorGUI.openOverview(player, null, newTotalPages - 1);
            return;
        }

        if (slot < TierEditorGUI.TIERS_PER_PAGE) {
            int tier = (page * TierEditorGUI.TIERS_PER_PAGE) + slot + 1;
            if (tier <= maxTier) {
                if (def == null && event.isShiftClick() && event.isRightClick() && tier > 12) {
                    MinionTier.removeTier(tier);
                    player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_BREAK, 1.0f, 1.0f);
                    player.sendMessage(ColorUtil.getPrefix()
                            + ColorUtil.color("&cRemoved custom Tier &e" + tier + " &cfrom tiers.yml."));
                    TierEditorGUI.openOverview(player, null, page);
                    return;
                }

                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                startEdit(player, minionId, tier);
            }
        }
    }

    private void handleEditorClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        TierEditSession session = SESSIONS.get(player.getUniqueId());
        if (session == null) {
            TierEditorGUI.openOverview(player, getOverviewSession(player.getUniqueId()),
                    getOverviewPage(player.getUniqueId()));
            return;
        }

        int slot = event.getRawSlot();
        ClickType click = event.getClick();
        int returnPage = getOverviewPage(player.getUniqueId());

        if (slot == 18) { // Back to overview
            SESSIONS.remove(player.getUniqueId());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            TierEditorGUI.openOverview(player, session.minionId, returnPage);
            return;
        }

        if (slot == 22) { // Save & Apply
            MinionTier.TierData newData = new MinionTier.TierData(session.delay, session.slots, session.cost,
                    session.requirements);
            String reqNote = session.requirements.isEmpty()
                    ? (session.cost + " items")
                    : (session.requirements.size() + " custom items");
            if (session.minionId != null) {
                com.minionx.api.MinionRegistry.saveMinionTier(session.minionId, session.tier, newData);
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSuccessfully saved Tier &e"
                        + MinionTier.toRoman(session.tier) +
                        " &afor &e" + session.minionId + " &a(&e" + String.format("%.1f", session.delay) + "s&a, &e"
                        + session.slots + " slots&a, &e" + reqNote + "&a) to &fminions.yml&a!"));
            } else {
                MinionTier.saveTier(session.tier, newData);
                player.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&aSuccessfully saved Tier &e" + MinionTier.toRoman(session.tier) +
                                " &a(&e" + String.format("%.1f", session.delay) + "s&a, &e" + session.slots
                                + " slots&a, &e" + reqNote + "&a) to &ftiers.yml&a!"));
            }
            SESSIONS.remove(player.getUniqueId());
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            TierEditorGUI.openOverview(player, session.minionId, returnPage);
            return;
        }

        if (slot == 10) { // Action Delay
            double delta = 0.0;
            if (click == ClickType.LEFT)
                delta = -0.5;
            else if (click == ClickType.RIGHT)
                delta = 0.5;
            else if (click == ClickType.SHIFT_LEFT)
                delta = -0.1;
            else if (click == ClickType.SHIFT_RIGHT)
                delta = 0.1;

            session.delay = Math.max(0.5, Math.round((session.delay + delta) * 10.0) / 10.0);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            reopenEditorPreservingSession(player, session);
            return;
        }

        if (slot == 12) { // Storage Slots
            int delta = 0;
            if (click == ClickType.LEFT)
                delta = 1;
            else if (click == ClickType.RIGHT)
                delta = -1;
            else if (click == ClickType.SHIFT_LEFT)
                delta = 3;
            else if (click == ClickType.SHIFT_RIGHT)
                delta = -3;

            session.slots = Math.max(1, Math.min(27, session.slots + delta));
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            reopenEditorPreservingSession(player, session);
            return;
        }

        if (slot == 14) { // Upgrade Cost
            int delta = 0;
            if (click == ClickType.LEFT)
                delta = 64;
            else if (click == ClickType.RIGHT)
                delta = -64;
            else if (click == ClickType.SHIFT_LEFT)
                delta = 512;
            else if (click == ClickType.SHIFT_RIGHT)
                delta = -512;

            session.cost = Math.max(0, session.cost + delta);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            reopenEditorPreservingSession(player, session);
            return;
        }

        if (slot == 16) { // Multi-Item Requirements Sub-GUI
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            TRANSITIONING_PLAYERS.add(player.getUniqueId());
            TierEditorGUI.openRequirementsEditor(player, session);
        }
    }

    private void handleRequirementsClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        if (slot >= 54) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);
        if (slot < 0) return;

        TierEditSession session = SESSIONS.get(player.getUniqueId());
        if (session == null) {
            TierEditorGUI.openOverview(player, getOverviewSession(player.getUniqueId()),
                    getOverviewPage(player.getUniqueId()));
            return;
        }

        if (slot == 45) { // Back to Tier Editor (preserve session edits)
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            reopenEditorPreservingSession(player, session);
            return;
        }

        if (slot == 49) { // Clear all requirements
            clearRequirements(session);
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&eCleared all custom requirements. Reverted to single-cost fallback."));
            player.playSound(player.getLocation(), Sound.BLOCK_DISPENSER_DISPENSE, 1.0f, 1.0f);
            reopenRequirementsPreservingSession(player, session);
            return;
        }

        ItemStack inputItem = resolveInputItem(event, player);
        if (slot == 50) {
            if (inputItem != null && inputItem.getType() != Material.AIR) {
                addItemToRequirementsAndNotify(player, session, inputItem);
            } else {
                player.sendMessage(ColorUtil.getPrefix()
                        + ColorUtil.color("&eHold an item on your cursor (or press 1-9 / F) on this hopper to add it!"));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            }
            return;
        }

        int reqIndex = mapSlotToRequirementIndex(slot);
        if (reqIndex < 0) {
            return;
        }

        if (reqIndex >= session.requirements.size()) {
            if (inputItem != null && inputItem.getType() != Material.AIR) {
                addItemToRequirementsAndNotify(player, session, inputItem);
            }
            return;
        }

        // Clicking an occupied requirement slot with an item on cursor also adds/merges it
        if (event.getCursor() != null && event.getCursor().getType() != Material.AIR) {
            addItemToRequirementsAndNotify(player, session, event.getCursor());
            return;
        }

        ClickType click = event.getClick();
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            UpgradeRequirement removed = session.requirements.get(reqIndex);
            removeRequirementAt(session, reqIndex);
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&cRemoved requirement: &f" + removed.getDisplayName() + "&c."));
            player.playSound(player.getLocation(), Sound.BLOCK_DISPENSER_DISPENSE, 1.0f, 1.2f);
            reopenRequirementsPreservingSession(player, session);
            return;
        }

        if (click == ClickType.MIDDLE) {
            UpgradeRequirement target = session.requirements.get(reqIndex);
            promptExactAmount(player, session, reqIndex, target);
            return;
        }

        int delta = 0;
        if (click == ClickType.LEFT) delta = 1;
        else if (click == ClickType.SHIFT_LEFT) delta = 64;
        else if (click == ClickType.RIGHT) delta = -1;
        else if (click == ClickType.SHIFT_RIGHT) delta = -64;

        if (delta != 0) {
            adjustRequirementAmount(session, reqIndex, delta);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, delta > 0 ? 1.3f : 0.9f);
            reopenRequirementsPreservingSession(player, session);
        }
    }

    private void addItemToRequirementsAndNotify(Player player, TierEditSession session, ItemStack item) {
        if (!addRequirementItem(session, item)) {
            player.sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&cRequirements shelf is full (max " + TierEditorGUI.REQUIREMENT_SLOTS.length + " items)."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        player.sendMessage(ColorUtil.getPrefix()
                + ColorUtil.color("&aAdded/merged &e" + Math.max(1, item.getAmount()) + "x " + item.getType().name()
                + " &ain Tier " + MinionTier.toRoman(session.tier) + " requirements!"));
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.3f);
        reopenRequirementsPreservingSession(player, session);
    }

    private void promptExactAmount(Player player, TierEditSession session, int reqIndex, UpgradeRequirement target) {
        TRANSITIONING_PLAYERS.add(player.getUniqueId());
        player.closeInventory();
        player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&eEnter exact required amount for &f"
                + target.getDisplayName() + " &e(e.g. '2560') or type 'cancel':"));
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);

        PENDING_PROMPTS.put(player.getUniqueId(), new PromptSession(input -> {
            try {
                int parsed = Integer.parseInt(input.trim());
                if (parsed <= 0) {
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&cAmount must be at least 1."));
                } else if (setRequirementAmount(session, reqIndex, parsed)) {
                    player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&aSet &f"
                            + target.getDisplayName() + " &arequired amount to &e" + parsed + "&a!"));
                }
            } catch (NumberFormatException e) {
                player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&cInvalid number '" + input + "'."));
            }
            Bukkit.getScheduler().runTask(MinionX.getInstance(), () -> {
                if (player.isOnline()) {
                    TierEditorGUI.openRequirementsEditor(player, session);
                }
            });
        }));
    }

    private void reopenEditorPreservingSession(Player player, TierEditSession session) {
        TRANSITIONING_PLAYERS.add(player.getUniqueId());
        TierEditorGUI.openEditor(player, session);
    }

    private void reopenRequirementsPreservingSession(Player player, TierEditSession session) {
        TRANSITIONING_PLAYERS.add(player.getUniqueId());
        TierEditorGUI.openRequirementsEditor(player, session);
    }

    public static int mapSlotToRequirementIndex(int rawSlot) {
        for (int i = 0; i < TierEditorGUI.REQUIREMENT_SLOTS.length; i++) {
            if (TierEditorGUI.REQUIREMENT_SLOTS[i] == rawSlot) {
                return i;
            }
        }
        return -1;
    }

    public static boolean addRequirementItem(TierEditSession session, ItemStack stack) {
        if (session == null || stack == null || stack.getType() == Material.AIR) {
            return false;
        }
        UpgradeRequirement added = UpgradeRequirement.fromItemStack(stack);
        if (added == null) {
            return false;
        }
        for (int i = 0; i < session.requirements.size(); i++) {
            UpgradeRequirement existing = session.requirements.get(i);
            if (existing.isSameItemSpec(added)) {
                int merged = Math.min(1_000_000, existing.getAmount() + added.getAmount());
                session.requirements.set(i, existing.withAmount(merged));
                return true;
            }
        }
        if (session.requirements.size() >= TierEditorGUI.REQUIREMENT_SLOTS.length) {
            return false;
        }
        session.requirements.add(added);
        return true;
    }

    public static boolean adjustRequirementAmount(TierEditSession session, int index, int delta) {
        if (session == null || index < 0 || index >= session.requirements.size()) {
            return false;
        }
        UpgradeRequirement current = session.requirements.get(index);
        int updated = Math.max(1, Math.min(1_000_000, current.getAmount() + delta));
        session.requirements.set(index, current.withAmount(updated));
        return true;
    }

    public static boolean setRequirementAmount(TierEditSession session, int index, int exactAmount) {
        if (session == null || index < 0 || index >= session.requirements.size() || exactAmount <= 0) {
            return false;
        }
        UpgradeRequirement current = session.requirements.get(index);
        session.requirements.set(index, current.withAmount(Math.min(1_000_000, exactAmount)));
        return true;
    }

    public static boolean removeRequirementAt(TierEditSession session, int index) {
        if (session == null || index < 0 || index >= session.requirements.size()) {
            return false;
        }
        session.requirements.remove(index);
        return true;
    }

    public static void clearRequirements(TierEditSession session) {
        if (session != null) {
            session.requirements.clear();
        }
    }

    private static ItemStack resolveInputItem(InventoryClickEvent event, Player player) {
        if (event.getClick() == ClickType.NUMBER_KEY && event.getHotbarButton() >= 0) {
            return player.getInventory().getItem(event.getHotbarButton());
        }
        if (event.getClick() == ClickType.SWAP_OFFHAND) {
            return player.getInventory().getItemInOffHand();
        }
        ItemStack cursor = event.getCursor();
        return (cursor != null && cursor.getType() != Material.AIR) ? cursor : null;
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PromptSession prompt = PENDING_PROMPTS.remove(player.getUniqueId());
        if (prompt == null) {
            return;
        }
        event.setCancelled(true);
        if (prompt.isExpired(60_000L)) {
            SESSIONS.remove(player.getUniqueId());
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&cInput prompt timed out (60s)."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        String message = event.getMessage().trim();
        if ("cancel".equalsIgnoreCase(message)) {
            player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color("&eCancelled."));
            TierEditSession session = SESSIONS.get(player.getUniqueId());
            if (session != null) {
                Bukkit.getScheduler().runTask(MinionX.getInstance(), () -> {
                    if (player.isOnline()) {
                        TierEditorGUI.openRequirementsEditor(player, session);
                    }
                });
            }
            return;
        }
        prompt.action.accept(message);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (PENDING_PROMPTS.remove(uuid) != null) {
            SESSIONS.remove(uuid);
            event.getPlayer().sendMessage(ColorUtil.getPrefix()
                    + ColorUtil.color("&eAmount prompt cancelled due to command execution."));
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        clickDebounce.remove(uuid);
        if (TRANSITIONING_PLAYERS.remove(uuid)) {
            return;
        }
        if (PENDING_PROMPTS.containsKey(uuid)) {
            return;
        }
        String title = event.getView().getTitle();
        if (title.startsWith(TierEditorGUI.EDITOR_TITLE_PREFIX)
                || title.startsWith(TierEditorGUI.MINION_EDITOR_PREFIX)
                || title.startsWith(TierEditorGUI.REQUIREMENTS_TITLE_PREFIX)) {
            SESSIONS.remove(uuid);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        clickDebounce.remove(uuid);
        TRANSITIONING_PLAYERS.remove(uuid);
        PENDING_PROMPTS.remove(uuid);
        SESSIONS.remove(uuid);
        OVERVIEW_SESSIONS.remove(uuid);
    }
}
