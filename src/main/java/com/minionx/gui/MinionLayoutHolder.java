package com.minionx.gui;

import com.minionx.core.Minion;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Inventory holder for the top-down Visual Ideal Layout Showcase GUI.
 * Tracks which minion is being previewed and the active N/C/S viewport slice
 * when viewing expanded 7x7 or 9x9 grids inside the 5-row top-down canvas.
 */
public class MinionLayoutHolder implements InventoryHolder {

    public enum ViewportSlice {
        NORTH,
        CENTER,
        SOUTH
    }

    private final Minion minion;
    private final ViewportSlice slice;
    private Inventory inventory;

    public MinionLayoutHolder(Minion minion, ViewportSlice slice) {
        this.minion = minion;
        this.slice = slice != null ? slice : ViewportSlice.CENTER;
    }

    public Minion getMinion() {
        return minion;
    }

    public ViewportSlice getSlice() {
        return slice;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        if (inventory == null) {
            return Bukkit.createInventory(this, 54);
        }
        return inventory;
    }
}
