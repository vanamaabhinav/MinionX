package com.minionx;

import com.minionx.api.MinionType;
import com.minionx.gui.OperatorHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class OperatorGUITest {

    @Test
    @DisplayName("Should initialize OperatorHolder with correct view types and context")
    void testOperatorHolder() {
        OperatorHolder mainHolder = new OperatorHolder(OperatorHolder.ViewType.MAIN);
        assertEquals(OperatorHolder.ViewType.MAIN, mainHolder.getViewType());
        assertNull(mainHolder.getContext());

        OperatorHolder tierHolder = new OperatorHolder(OperatorHolder.ViewType.MINION_TIERS, MinionType.DIAMOND);
        assertEquals(OperatorHolder.ViewType.MINION_TIERS, tierHolder.getViewType());
        assertEquals(MinionType.DIAMOND, tierHolder.getContext());
    }

    @Test
    @DisplayName("Should verify OperatorCommand implements TabCompleter and returns empty completions")
    void testOperatorCommandTabCompletion() {
        com.minionx.command.OperatorCommand cmd = new com.minionx.command.OperatorCommand();
        assertNotNull(cmd.onTabComplete(null, null, "minionx", new String[]{}));
        assertTrue(cmd.onTabComplete(null, null, "minionx", new String[]{}).isEmpty());
    }

    @Test
    @DisplayName("Should initialize OperatorHolder with MinionDefinition context")
    void testOperatorHolderWithCustomDefinition() {
        com.minionx.gui.MinionCreatorSession session = new com.minionx.gui.MinionCreatorSession("ruby_minion");
        com.minionx.api.MinionDefinition def = session.buildDefinition();
        OperatorHolder defHolder = new OperatorHolder(OperatorHolder.ViewType.MINION_TIERS, def);
        assertEquals(OperatorHolder.ViewType.MINION_TIERS, defHolder.getViewType());
        assertEquals(def, defHolder.getContext());
    }

    @Test
    @DisplayName("Should use gold-cyan MINIONX prefix branding across all MinionX menu titles")
    void testMenuTitlesUseGoldCyanBranding() {
        String expectedBrand = com.minionx.util.ColorUtil.color(com.minionx.util.ColorUtil.RAW_NAME);
        String[] brandedTitles = {
                com.minionx.gui.OperatorGUI.MAIN_TITLE,
                com.minionx.gui.OperatorGUI.MINIONS_TITLE,
                com.minionx.gui.OperatorGUI.FUELS_TITLE,
                com.minionx.gui.OperatorGUI.UPGRADES_TITLE,
                com.minionx.gui.OperatorGUI.KITS_TITLE,
                com.minionx.gui.OperatorGUI.STORAGES_TITLE,
                com.minionx.gui.OperatorGUI.SKINS_TITLE,
                com.minionx.gui.FuelCreatorGUI.TITLE,
                com.minionx.gui.UpgradeCreatorGUI.TITLE,
                com.minionx.gui.TierEditorGUI.OVERVIEW_TITLE
        };
        for (String title : brandedTitles) {
            assertTrue(title.startsWith(expectedBrand),
                    "Menu title should start with gold-cyan MINIONX branding: " + title);
            assertFalse(title.contains("§8§lMinion§c§lX"),
                    "Menu title must not use legacy gray-red branding: " + title);
        }
    }
}
