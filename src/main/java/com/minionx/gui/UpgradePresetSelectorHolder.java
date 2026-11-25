package com.minionx.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class UpgradePresetSelectorHolder implements InventoryHolder {

    private final UpgradeCreatorSession session;

    public UpgradePresetSelectorHolder(UpgradeCreatorSession session) {
        this.session = session;
    }

    public UpgradeCreatorSession getSession() {
        return session;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
