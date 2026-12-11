package com.minionx.gui;

import com.minionx.api.MinionArchetype;
import com.minionx.api.MinionDefinition;
import com.minionx.api.MinionRegistry;
import com.minionx.core.Minion;
import com.minionx.core.MinionTickTask;
import com.minionx.gui.MinionLayoutHolder.ViewportSlice;
import com.minionx.util.ColorUtil;
import com.minionx.util.FeatureToggle;
import com.minionx.util.SkullUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 54-slot top-down Ideal Layout Blueprint Showcase GUI.
 * Dynamically derives every tile and structure note from {@link MinionDefinition}
 * (archetype, target block, target mob, and drops) so both built-in minions and
 * custom minions created in Creator Studio automatically render matching layouts.
 *
 * <p>Canvas (Rows 0-4, Slots 0-44):
 * - 5x5 (radius 2): Cols 2-6
 * - 7x7 (radius 3): Cols 1-7 with North/Center/South panning
 * - 9x9 (radius 4): Cols 0-8 with North/Center/South panning (Minion Head remains visible in every slice)
 * Row 5 (Slots 45-53): Navigation, pan controls, structure guide, chest clearance tips, and legend.</p>
 */
@SuppressWarnings("deprecation")
public class MinionLayoutGUI {

    public static final int SLOT_BACK = 45;
    public static final int SLOT_EXPANDER_INFO = 46;
    public static final int SLOT_PAN_NORTH = 47;
    public static final int SLOT_PAN_CENTER = 48;
    public static final int SLOT_STRUCTURE_GUIDE = 49;
    public static final int SLOT_PAN_SOUTH = 50;
    public static final int SLOT_CHEST_RULE = 51;
    public static final int SLOT_LEGEND = 52;
    public static final int SLOT_VIEWPORT_INFO = 53;

    public static void open(Player player, Minion minion) {
        open(player, minion, ViewportSlice.CENTER);
    }

    public static void open(Player player, Minion minion, ViewportSlice slice) {
        if (player == null || minion == null) return;
        Inventory inv = buildInventory(minion, slice);
        player.openInventory(inv);
    }

    public static Inventory buildInventory(Minion minion, ViewportSlice requestedSlice) {
        ViewportSlice slice = requestedSlice != null ? requestedSlice : ViewportSlice.CENTER;
        int actualRadius = Math.max(2, minion.getWorkingRadius());
        int displayRadius = Math.min(4, actualRadius);
        int dim = (actualRadius * 2) + 1;
        MinionDefinition def = minion.getDefinition();
        String name = resolveMinionDisplayName(minion, def);

        MinionLayoutHolder holder = new MinionLayoutHolder(minion, slice);
        Inventory inv = Bukkit.createInventory(holder, 54,
                ColorUtil.color("&8Ideal Layout: " + ColorUtil.formatMinionTitle(name) + " &8(" + dim + "x" + dim + ")"));
        holder.setInventory(inv);

        ItemStack border = createNamedItem(Material.BLACK_STAINED_GLASS_PANE, ColorUtil.color("&7"), List.of());
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, border);
        }

        int startZ = computeStartZ(displayRadius, slice);

        // Render top-down slice across Rows 0..4 and Cols (4 - displayRadius)..(4 + displayRadius)
        for (int row = 0; row < 5; row++) {
            int dz = startZ + row;
            for (int dx = -displayRadius; dx <= displayRadius; dx++) {
                int col = 4 + dx;
                int slot = (row * 9) + col;
                inv.setItem(slot, createTileItem(minion, def, dx, dz));
            }
        }

        // Row 5 Controls & Structure Guide
        inv.setItem(SLOT_BACK, createNamedItem(Material.ARROW, ColorUtil.color("&e« Back to Minion"),
                List.of(ColorUtil.color("&7Return to minion control menu"))));

        inv.setItem(SLOT_EXPANDER_INFO, createExpanderInfoItem(minion, actualRadius));

        if (displayRadius >= 3) {
            inv.setItem(SLOT_PAN_NORTH, createPanButton("&aPan North (▲)", ViewportSlice.NORTH, slice == ViewportSlice.NORTH));
            inv.setItem(SLOT_PAN_CENTER, createPanButton("&eCenter View (◆)", ViewportSlice.CENTER, slice == ViewportSlice.CENTER));
            inv.setItem(SLOT_PAN_SOUTH, createPanButton("&aPan South (▼)", ViewportSlice.SOUTH, slice == ViewportSlice.SOUTH));
        } else {
            ItemStack fullView = createNamedItem(Material.LIME_STAINED_GLASS_PANE,
                    ColorUtil.color("&aFull 5x5 Area Visible"),
                    List.of(ColorUtil.color("&7All 24 working blocks fit at once."),
                            ColorUtil.color("&7Equip Minion Expanders for 7x7 or 9x9!")));
            inv.setItem(SLOT_PAN_NORTH, border);
            inv.setItem(SLOT_PAN_CENTER, fullView);
            inv.setItem(SLOT_PAN_SOUTH, border);
        }

        inv.setItem(SLOT_STRUCTURE_GUIDE, createStructureGuideItem(minion, def, actualRadius));
        inv.setItem(SLOT_CHEST_RULE, createChestClearanceItem(def));
        inv.setItem(SLOT_LEGEND, createLegendItem(def));
        inv.setItem(SLOT_VIEWPORT_INFO, createViewportInfoItem(actualRadius, startZ));

        return inv;
    }

    /**
     * Computes the starting Z offset (-radius..+radius) for a 5-row viewport slice.
     * Guarantees Z = 0 (the Minion Head row) remains inside Rows 0-4 in every slice.
     */
    public static int computeStartZ(int displayRadius, ViewportSlice slice) {
        if (displayRadius <= 2) {
            return -2;
        }
        return switch (slice) {
            case NORTH -> -displayRadius;
            case SOUTH -> displayRadius - 4;
            case CENTER -> -2;
        };
    }

    public enum BlueprintRole {
        MINION_CENTER,
        WATER_CHANNEL,
        TRUNK_ANCHOR,
        POD_SPACE,
        EMPTY_SAFETY_GAP,
        STEM_SLOT,
        FRUIT_SLOT,
        TARGET_SPOT,
        ENCLOSURE_FLOOR
    }

    /**
     * Dynamically classifies a relative (dx, dz) tile from a {@link MinionDefinition}.
     * Used by both built-in minions and Creator Studio custom minions without hardcoded IDs.
     */
    public static BlueprintRole classifyTile(MinionDefinition def, int radius, int dx, int dz) {
        if (dx == 0 && dz == 0) {
            return BlueprintRole.MINION_CENTER;
        }
        if (def == null) {
            return BlueprintRole.TARGET_SPOT;
        }
        MinionArchetype arch = def.getArchetype();
        Material target = def.getTargetBlock();

        if (arch == MinionArchetype.COMBAT || (arch == MinionArchetype.FARMING && def.getTargetMob() != null)) {
            return BlueprintRole.ENCLOSURE_FLOOR;
        }
        if (arch == MinionArchetype.FORAGING) {
            return isForagingTrunkAnchor(radius, dx, dz) ? BlueprintRole.TRUNK_ANCHOR : BlueprintRole.EMPTY_SAFETY_GAP;
        }
        if (arch == MinionArchetype.FARMING && target != null) {
            if (target == Material.CACTUS) {
                return (Math.abs(dx + dz) % 2 == 0) ? BlueprintRole.TARGET_SPOT : BlueprintRole.EMPTY_SAFETY_GAP;
            }
            if (target == Material.SUGAR_CANE) {
                return isSugarCaneWaterTile(radius, dx, dz) ? BlueprintRole.WATER_CHANNEL : BlueprintRole.TARGET_SPOT;
            }
            if (target == Material.PUMPKIN || target == Material.MELON) {
                return (Math.abs(dx + dz) % 2 == 0) ? BlueprintRole.STEM_SLOT : BlueprintRole.FRUIT_SLOT;
            }
            if (target == Material.COCOA) {
                if (Math.abs(dx) % 2 == 1 && Math.abs(dz) % 2 == 1) {
                    return BlueprintRole.TRUNK_ANCHOR;
                }
                return BlueprintRole.POD_SPACE;
            }
            if (target == Material.WHEAT || target == Material.CARROTS || target == Material.CARROT
                    || target == Material.POTATOES || target == Material.POTATO || target == Material.BEETROOTS) {
                return BlueprintRole.TARGET_SPOT;
            }
        }
        return BlueprintRole.TARGET_SPOT;
    }

    /**
     * Optimal Sugar Cane Ideal Layout water tiles:
     * 5x5 (radius=2): 6 perimeter water blocks at (0, +-2) and (+-2, +-1) + 1 water under minion (0, 0) = 7 water / 18 cane.
     * 7x7 (radius=3): adds (+-1, +-3), (+-3, 0), (+-3, +-2) for full 100% irrigation coverage.
     * 9x9 (radius=4): adds (0, +-4), (+-3, +-4), (+-4, +-1), (+-4, +-3) for full 100% irrigation coverage.
     */
    public static boolean isSugarCaneWaterTile(int radius, int dx, int dz) {
        int adx = Math.abs(dx);
        int adz = Math.abs(dz);
        // Core 5x5 optimal water slots: (0, ±2) and (±2, ±1)
        if ((adx == 0 && adz == 2) || (adx == 2 && adz == 1)) {
            return true;
        }
        if (radius >= 3) {
            if ((adx == 1 && adz == 3) || (adx == 3 && (adz == 0 || adz == 2))) {
                return true;
            }
        }
        if (radius >= 4) {
            if ((adx == 0 && adz == 4) || (adx == 3 && adz == 4) || (adx == 4 && adz % 2 == 1)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isForagingTrunkAnchor(int radius, int dx, int dz) {
        if (dx == 0 && dz == 0) {
            return false;
        }
        if (radius == 3) {
            // 7x7 layout: 8 outer perimeter anchors + 4 inner diagonal anchors = 12 trees (min distance >= 2)
            return (Math.abs(dx) == 3 && (dz == 0 || Math.abs(dz) == 3))
                    || (Math.abs(dz) == 3 && dx == 0)
                    || (Math.abs(dx) == 1 && Math.abs(dz) == 1);
        }
        // 5x5 -> 8 trees; 9x9 -> 24 trees
        return Math.abs(dx) % 2 == 0 && Math.abs(dz) % 2 == 0;
    }

    /**
     * Concise 2-3 line structure explanation for {@link MinionGUI} Slot 3 lore,
     * keeping per-minion mechanics and corrected drop rates consistent.
     */
    public static List<String> getShortStructureLore(Minion minion) {
        MinionDefinition def = minion != null ? minion.getDefinition() : null;
        List<String> lines = new ArrayList<>();
        if (def == null) {
            lines.add(ColorUtil.color("&8• &7Flat ground inside the square"));
            return lines;
        }
        MinionArchetype arch = def.getArchetype();
        Material target = def.getTargetBlock();

        if (arch == MinionArchetype.FORAGING) {
            int spacing = MinionTickTask.getTreeExclusionRadius(target) + 1;
            lines.add(ColorUtil.color("&8• &7Soil/Grass grid (&f1x1&7 custom trees, spacing &f" + spacing + "&7 blocks)"));
            lines.add(ColorUtil.color("&8• &7Full tree & leaf cleanup; flat &a4 logs/chop"));
        } else if (arch == MinionArchetype.COMBAT || (arch == MinionArchetype.FARMING && def.getTargetMob() != null)) {
            String mobName = def.getTargetMob() != null ? def.getTargetMob() : "Mobs";
            lines.add(ColorUtil.color("&8• &7Solid floor + &e2-3 block wall enclosure"));
            lines.add(ColorUtil.color("&8• &7Contains &f" + mobName + " &7inside reach"));
        } else if (arch == MinionArchetype.FARMING && target != null) {
            if (target == Material.CACTUS) {
                lines.add(ColorUtil.color("&8• &7Checkerboard Sand (&e1 block gap &7around each)"));
                lines.add(ColorUtil.color("&8• &7Never place chests beside Cactus slots"));
            } else if (target == Material.SUGAR_CANE) {
                lines.add(ColorUtil.color("&8• &7Sand/Dirt next to Water (18 Cane / 7 Water in 5x5)"));
                lines.add(ColorUtil.color("&8• &7Place Water under Minion (0,0); grows 3-high stalks"));
            } else if (target == Material.PUMPKIN || target == Material.MELON) {
                String yield = target == Material.MELON ? "5x Melon Slices" : "1x Pumpkin";
                lines.add(ColorUtil.color("&8• &7Checkerboard Stems + Dirt fruit pads (no water)"));
                lines.add(ColorUtil.color("&8• &7Breaks fruit only (&a" + yield + "&7)"));
            } else if (target == Material.COCOA) {
                lines.add(ColorUtil.color("&8• &7Jungle Log pillars (&eY..Y+2&7) with open pod sides"));
                lines.add(ColorUtil.color("&8• &7Places missing pillars & grows all pods (&a3x Beans&7)"));
            } else if (target == Material.RED_MUSHROOM || target == Material.BROWN_MUSHROOM) {
                lines.add(ColorUtil.color("&8• &7Podzol, Mycelium, Dirt, Grass, or Coarse Dirt"));
                lines.add(ColorUtil.color("&8• &750% Red / 50% Brown Mushroom (&a1x/harvest&7)"));
            } else if (target == Material.NETHER_WART) {
                lines.add(ColorUtil.color("&8• &7Soul Sand floor (no water needed)"));
                lines.add(ColorUtil.color("&8• &7Averages &a2.5 Nether Wart &7per harvest"));
            } else {
                lines.add(ColorUtil.color("&8• &7Flat Dirt/Farmland floor (no water needed)"));
                lines.add(ColorUtil.color("&8• &7Keep soil intact at minion foot level (Y-1)"));
            }
        } else {
            lines.add(ColorUtil.color("&8• &7Open block layer around minion feet (Y-1)"));
            lines.add(ColorUtil.color("&8• &7Leave &a1 air block &7above chests"));
        }
        return lines;
    }

    private static ItemStack createTileItem(Minion minion, MinionDefinition def, int dx, int dz) {
        int radius = Math.min(4, Math.max(2, minion.getWorkingRadius()));
        BlueprintRole role = classifyTile(def, radius, dx, dz);
        Material target = def != null ? def.getTargetBlock() : Material.COBBLESTONE;

        return switch (role) {
            case MINION_CENTER -> createCenterHeadTile(minion, def);
            case WATER_CHANNEL -> createNamedItem(Material.WATER_BUCKET,
                    ColorUtil.color("&bWater Source &8(" + dx + ", " + dz + ")"),
                    List.of(ColorUtil.color("&7Hydrates surrounding soil tiles.")));
            case TRUNK_ANCHOR -> {
                if (target == Material.COCOA) {
                    yield createNamedItem(Material.JUNGLE_LOG,
                            ColorUtil.color("&6Jungle Log Pillar &8(" + dx + ", " + dz + ")"),
                            List.of(ColorUtil.color("&7Support trunk for Cocoa Pods (Y..Y+2)."),
                                    ColorUtil.color("&7Minion uses existing player logs first.")));
                }
                Material sapling = def != null && def.getSaplingMaterial() != null ? def.getSaplingMaterial() : Material.OAK_SAPLING;
                yield createNamedItem(sapling,
                        ColorUtil.color("&2Tree Planting Spot &8(" + dx + ", " + dz + ")"),
                        List.of(ColorUtil.color("&7Dirt/Grass soil at Y-1 + sky headroom."),
                                ColorUtil.color("&7Spaced to prevent canopy crowding.")));
            }
            case POD_SPACE -> createNamedItem(Material.COCOA_BEANS,
                    ColorUtil.color("&eCocoa Pod Zone &8(" + dx + ", " + dz + ")"),
                    List.of(ColorUtil.color("&7Keep air open next to Jungle Logs"),
                            ColorUtil.color("&7so Cocoa Pods can grow & harvest.")));
            case EMPTY_SAFETY_GAP -> {
                String msg = (target == Material.CACTUS)
                        ? "&7Leave empty (air) so adjacent Cactus pops nothing!"
                        : "&7Keep Dirt/Grass open for tree canopies.";
                yield createNamedItem(Material.GRAY_STAINED_GLASS_PANE,
                        ColorUtil.color("&8Spacer / Air Gap &8(" + dx + ", " + dz + ")"),
                        List.of(ColorUtil.color(msg)));
            }
            case STEM_SLOT -> {
                Material seeds = target == Material.MELON ? Material.MELON_SEEDS : Material.PUMPKIN_SEEDS;
                yield createNamedItem(seeds,
                        ColorUtil.color("&aStem Farmland &8(" + dx + ", " + dz + ")"),
                        List.of(ColorUtil.color("&7Hold mature stem; breaks only adjacent fruit.")));
            }
            case FRUIT_SLOT -> {
                Material fruitMat = target != null ? target : Material.PUMPKIN;
                yield createNamedItem(fruitMat,
                        ColorUtil.color("&6Fruit Spawn Pad &8(" + dx + ", " + dz + ")"),
                        List.of(ColorUtil.color("&7Farmland/Dirt pad for ripe fruit.")));
            }
            case ENCLOSURE_FLOOR -> createNamedItem(Material.COBBLESTONE,
                    ColorUtil.color("&eSolid Arena Floor &8(" + dx + ", " + dz + ")"),
                    List.of(ColorUtil.color("&7Place a &f2-3 block wall &7around the outer edge.")));
            case TARGET_SPOT -> {
                Material icon = resolveTargetDisplayIcon(def);
                yield createNamedItem(icon,
                        ColorUtil.color("&aWork Tile &8(" + dx + ", " + dz + ")"),
                        List.of(ColorUtil.color("&7Optimal production slot at foot level.")));
            }
        };
    }

    private static Material resolveTargetDisplayIcon(MinionDefinition def) {
        if (def == null || def.getTargetBlock() == null) {
            return Material.COBBLESTONE;
        }
        Material target = def.getTargetBlock();
        return switch (target) {
            case WHEAT -> Material.WHEAT;
            case CARROTS -> Material.CARROT;
            case POTATOES -> Material.POTATO;
            case BEETROOTS -> Material.BEETROOT;
            case COCOA -> Material.COCOA_BEANS;
            default -> target.isItem() ? target : Material.FARMLAND;
        };
    }

    private static ItemStack createCenterHeadTile(Minion minion, MinionDefinition def) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (Bukkit.getServer() != null) {
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                String tex = def != null ? def.getSkullTexture(minion.getTier()) : null;
                if (tex != null && !tex.isEmpty()) {
                    SkullUtil.applySkin(meta, tex);
                }
                meta.setDisplayName(ColorUtil.color("&e&lMINION POSITION &8(0, 0)"));
                boolean caneCenter = def != null && def.getTargetBlock() == Material.SUGAR_CANE;
                meta.setLore(caneCenter
                        ? List.of(
                                ColorUtil.color("&bIdeal Layout: &7Place &fWater &7directly under the Minion!"),
                                ColorUtil.color("&7Hydrates all 4 adjacent Sugar Cane slots around (0, 0)."),
                                ColorUtil.color("&7Radius: &f" + minion.getWorkingRadius() + " &7(" + ((minion.getWorkingRadius() * 2) + 1)
                                        + "x" + ((minion.getWorkingRadius() * 2) + 1) + ")"))
                        : List.of(
                                ColorUtil.color("&7Place the Minion on a solid block here."),
                                ColorUtil.color("&7Radius: &f" + minion.getWorkingRadius() + " &7(" + ((minion.getWorkingRadius() * 2) + 1)
                                        + "x" + ((minion.getWorkingRadius() * 2) + 1) + ")")));
                head.setItemMeta(meta);
            }
        }
        return head;
    }

    private static ItemStack createPanButton(String label, ViewportSlice target, boolean active) {
        Material mat = active ? Material.LIME_CONCRETE : Material.ARROW;
        List<String> lore = List.of(
                ColorUtil.color(active ? "&aCurrently viewing this slice" : "&eClick to shift top-down camera"),
                ColorUtil.color("&7Minion Head stays anchored in view."));
        return createNamedItem(mat, ColorUtil.color(label), lore);
    }

    private static ItemStack createExpanderInfoItem(Minion minion, int radius) {
        int dim = (radius * 2) + 1;
        int expanders = minion.getAreaExpansion();
        int maxExpanders = Math.max(0, FeatureToggle.getMaxWorkingRadius() - 2);
        return createNamedItem(Material.REDSTONE_TORCH,
                ColorUtil.color("&aGrid Size: &e" + dim + "x" + dim),
                List.of(
                        ColorUtil.color("&7Working Radius: &f" + radius + " blocks"),
                        ColorUtil.color("&7Minion Expanders: &e" + expanders + "/" + maxExpanders),
                        ColorUtil.color("&8• &7Supports 5x5 (0), 7x7 (+1), 9x9 (+2)")));
    }

    private static ItemStack createStructureGuideItem(Minion minion, MinionDefinition def, int radius) {
        List<String> lore = new ArrayList<>();
        boolean isCustom = def != null && MinionRegistry.isCustom(def.getId());
        lore.add(ColorUtil.color("&7Source: " + (isCustom ? "&dCustom Creator Blueprint (Auto-Resolved)" : "&bStandard Blueprint")));
        lore.add(ColorUtil.color("&7Archetype: &f" + (def != null ? def.getArchetype().name() : "MINER")));
        lore.add(ColorUtil.color("&7"));
        lore.addAll(getShortStructureLore(minion));
        if (def != null && def.getArchetype() == MinionArchetype.FORAGING) {
            lore.add(ColorUtil.color("&8• &7Supported species: Oak, Birch, Spruce,"));
            lore.add(ColorUtil.color("&7  Dark Oak, Acacia, Jungle"));
        }
        return createNamedItem(Material.BOOK, ColorUtil.color("&6Structure & Drop Guide"), lore);
    }

    private static ItemStack createChestClearanceItem(MinionDefinition def) {
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.color("&7Requirement: Place linked Chests or Barrels"));
        lore.add(ColorUtil.color("&7orthogonally &fadjacent to the Minion &7(N/S/E/W, Y-1..Y+1)."));
        if (def != null && def.getTargetBlock() == Material.CACTUS) {
            lore.add(ColorUtil.color("&8• &eCactus Tip: &7Adjacent slots (&f±1, 0&7 / &f0, ±1&7) are air"));
            lore.add(ColorUtil.color("&7  gaps in the checkerboard so chests never pop cacti."));
        }
        lore.add(ColorUtil.color("&eChest Safety Rules:"));
        lore.add(ColorUtil.color("&8• &7Linked Chests/Double Chests/Barrels are NEVER overwritten."));
        lore.add(ColorUtil.color("&8• &7Keep &f1 air block &7above Chests & Ender Chests so lids open."));
        lore.add(ColorUtil.color("&8• &7Barrels can safely stay adjacent to blocks."));
        return createNamedItem(Material.CHEST, ColorUtil.color("&6Storage Chest Placement"), lore);
    }

    private static ItemStack createLegendItem(MinionDefinition def) {
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.color("&ePlayer Head&7: Minion center (0, 0)"));
        lore.add(ColorUtil.color("&aTarget Block&7: Crop, Ore, or Sapling anchor"));
        if (def != null && def.getArchetype() == MinionArchetype.FARMING) {
            Material target = def.getTargetBlock();
            if (target == Material.SUGAR_CANE) {
                lore.add(ColorUtil.color("&bWater Bucket&7: Required water source (incl. under Minion)"));
            }
            lore.add(ColorUtil.color("&8Gray Pane&7: Required air gap (Cactus / Spacing)"));
        } else if (def != null && def.getArchetype() == MinionArchetype.FORAGING) {
            lore.add(ColorUtil.color("&2Sapling&7: Spaced trunk slot"));
            lore.add(ColorUtil.color("&8Gray Pane&7: Canopy / clearance buffer"));
        }
        return createNamedItem(Material.PAPER, ColorUtil.color("&bBlueprint Legend"), lore);
    }

    private static ItemStack createViewportInfoItem(int radius, int startZ) {
        int endZ = startZ + 4;
        return createNamedItem(Material.FILLED_MAP,
                ColorUtil.color("&eCamera Slice: Z " + startZ + " to +" + endZ),
                List.of(
                        ColorUtil.color("&7Top row = North (-Z), Bottom = South (+Z)"),
                        ColorUtil.color("&7Grid radius: &f" + radius + " blocks")));
    }

    private static String resolveMinionDisplayName(Minion minion, MinionDefinition def) {
        if (def != null && def.getDisplayName() != null) {
            return ColorUtil.stripColor(def.getDisplayName());
        }
        return minion.getType() != null ? minion.getType().getDisplayName() : "Minion";
    }

    private static ItemStack createNamedItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        if (Bukkit.getServer() != null) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(name);
                if (lore != null && !lore.isEmpty()) {
                    meta.setLore(lore);
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }
}
