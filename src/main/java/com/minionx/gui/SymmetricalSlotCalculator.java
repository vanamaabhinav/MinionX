package com.minionx.gui;

import com.minionx.MinionX;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;

/**
 * Calculates symmetrical 0-indexed slot layouts in a 27-slot chest (3 rows x 9
 * columns) centered at Slot 13 (row 1, column 4).
 * Overridable from storages.yml under 'storage-layouts'.
 */
public class SymmetricalSlotCalculator {

    private static final Map<Integer, List<Integer>> BUILTIN_LAYOUTS = new HashMap<>();

    static {
        // Pre-defined symmetrical progressions centered around Slot 13 (indices 0 to
        // 26)
        BUILTIN_LAYOUTS.put(1, List.of(13));
        BUILTIN_LAYOUTS.put(2, List.of(12, 14));
        BUILTIN_LAYOUTS.put(3, List.of(12, 13, 14)); // MinionX Small Storage standard
        BUILTIN_LAYOUTS.put(4, List.of(11, 12, 14, 15));
        BUILTIN_LAYOUTS.put(5, List.of(11, 12, 13, 14, 15));
        BUILTIN_LAYOUTS.put(6, List.of(10, 11, 12, 14, 15, 16));
        BUILTIN_LAYOUTS.put(7, List.of(10, 11, 12, 13, 14, 15, 16));
        BUILTIN_LAYOUTS.put(8, List.of(3, 5, 11, 12, 14, 15, 21, 23));
        BUILTIN_LAYOUTS.put(9, List.of(3, 4, 5, 12, 13, 14, 21, 22, 23)); // MinionX Medium Storage 3x3 square
        BUILTIN_LAYOUTS.put(10, List.of(3, 4, 5, 11, 12, 13, 14, 15, 21, 22, 23));
        BUILTIN_LAYOUTS.put(11, List.of(2, 3, 4, 5, 6, 12, 13, 14, 20, 21, 22, 23, 24));
        BUILTIN_LAYOUTS.put(12, List.of(3, 4, 5, 10, 11, 12, 14, 15, 16, 21, 22, 23));
        BUILTIN_LAYOUTS.put(13, List.of(3, 4, 5, 10, 11, 12, 13, 14, 15, 16, 21, 22, 23));
        BUILTIN_LAYOUTS.put(14, List.of(2, 3, 4, 5, 6, 11, 12, 14, 15, 20, 21, 22, 23, 24));
        BUILTIN_LAYOUTS.put(15, List.of(2, 3, 4, 5, 6, 11, 12, 13, 14, 15, 20, 21, 22, 23, 24)); // MinionX Large
                                                                                                 // Storage 3x5 grid
        BUILTIN_LAYOUTS.put(16, List.of(2, 3, 4, 5, 6, 10, 11, 12, 14, 15, 16, 20, 21, 22, 23, 24));
        BUILTIN_LAYOUTS.put(17, List.of(2, 3, 4, 5, 6, 10, 11, 12, 13, 14, 15, 16, 20, 21, 22, 23, 24));
        BUILTIN_LAYOUTS.put(18, List.of(1, 2, 3, 4, 5, 6, 7, 11, 12, 14, 15, 19, 20, 21, 22, 23, 24, 25));
        BUILTIN_LAYOUTS.put(19, List.of(1, 2, 3, 4, 5, 6, 7, 11, 12, 13, 14, 15, 19, 20, 21, 22, 23, 24, 25));
        BUILTIN_LAYOUTS.put(20, List.of(1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25));
        BUILTIN_LAYOUTS.put(21, List.of(1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25));
        BUILTIN_LAYOUTS.put(22, List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 11, 12, 14, 15, 18, 19, 20, 21, 22, 23, 24, 25, 26));
        BUILTIN_LAYOUTS.put(23,
                List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 11, 12, 13, 14, 15, 18, 19, 20, 21, 22, 23, 24, 25, 26));
        BUILTIN_LAYOUTS.put(24,
                List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 11, 12, 14, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25, 26));
        BUILTIN_LAYOUTS.put(25,
                List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 11, 12, 13, 14, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25, 26));
        BUILTIN_LAYOUTS.put(26,
                List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26));
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 27; i++)
            all.add(i);
        BUILTIN_LAYOUTS.put(27, Collections.unmodifiableList(all));
    }

    public static List<Integer> getSlots(int capacity) {
        FileConfiguration storagesCfg = null;
        try {
            if (MinionX.getInstance() != null) {
                storagesCfg = MinionX.getInstance().getStoragesConfig();
            }
        } catch (Throwable ignored) {
        }
        return getSlots(capacity, storagesCfg);
    }

    /**
     * Resolves unlocked slot indices (0-26) for the given capacity using custom
     * layouts from storages.yml when enabled, falling back to built-in layouts.
     */
    public static List<Integer> getSlots(int capacity, FileConfiguration storagesCfg) {
        int clamped = Math.max(1, Math.min(27, capacity));

        if (com.minionx.util.FeatureToggle.isCustomStorageLayoutsEnabled() && storagesCfg != null) {
            List<Integer> custom = null;
            if (storagesCfg.isList("storage-layouts.layouts." + clamped)) {
                custom = storagesCfg.getIntegerList("storage-layouts.layouts." + clamped);
            } else if (storagesCfg.isList("storage-layouts." + clamped)) {
                custom = storagesCfg.getIntegerList("storage-layouts." + clamped);
            }
            if (isValidCustomLayout(custom, clamped)) {
                return custom;
            }
        }

        List<Integer> builtin = BUILTIN_LAYOUTS.get(clamped);
        if (builtin != null) {
            return builtin;
        }

        // Fallback default
        List<Integer> fallback = new ArrayList<>();
        for (int i = 0; i < clamped; i++)
            fallback.add(i);
        return fallback;
    }

    private static boolean isValidCustomLayout(List<Integer> slots, int expectedSize) {
        if (slots == null || slots.size() != expectedSize) {
            return false;
        }
        Set<Integer> unique = new HashSet<>(expectedSize);
        for (Integer slot : slots) {
            if (slot == null || slot < 0 || slot > 26 || !unique.add(slot)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isSlotUnlocked(int slotIndex, int capacity) {
        return getSlots(capacity).contains(slotIndex);
    }
}
