package com.minionx.core.tick;

import com.minionx.api.*;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.core.MinionTickTask;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MinionDropPipelineCharacterizationTest {

    @BeforeAll
    public static void warmup() {
        MinionRegistry.load();
    }

    @Test
    public void testAutoSmelterAndSpreadingBonusDropsAndXpPinned() {
        Map<String, Material> grid = new HashMap<>();
        World world = worldProxy(grid);
        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, () -> 1_000_000L, () -> 99);

        Minion iron = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.IRON, 3, new Location(world, 0, 64, 0));
        iron.setUpgrade1(MinionUpgradeType.AUTO_SMELTER);

        CustomUpgrade diamondSpread = new CustomUpgrade(
                "audit_diamond_spread",
                "Audit Spreading",
                Material.DIAMOND,
                Set.of(CustomUpgrade.UpgradeBehavior.ITEM_SPREADING),
                0.0,
                0.0,
                0.0,
                0,
                List.of(new BonusDropEntry(Material.DIAMOND, 1, 1.0)),
                List.of(),
                false,
                0);
        UpgradeRegistry.register(diamondSpread);
        iron.setUpgrade2(diamondSpread);
        iron.setLastActionTime(0L);
        manager.register(iron);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                grid.put(dx + ":63:" + dz, Material.IRON_ORE);
            }
        }

        assertTrue(task.tickMinion(iron));
        assertEquals(1, iron.getTotalHarvested());
        assertTrue(iron.getStoredXp() > 0, "Stored XP must be awarded on harvest");
        assertTrue(iron.getInventory().stream().anyMatch(i -> i.getType() == Material.IRON_INGOT),
                "AUTO_SMELTER must convert harvested IRON_ORE into IRON_INGOT");
        assertTrue(iron.getInventory().stream().anyMatch(i -> i.getType() == Material.DIAMOND),
                "Guaranteed spreading upgrade must add bonus DIAMOND drop");
    }

    @Test
    public void testDetermineDropItemTransitionsToFullWhenSmeltedCapacityReachedPinned() {
        Map<String, Material> grid = new HashMap<>();
        World world = worldProxy(grid);
        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, () -> 1_000_000L, () -> 99);

        Minion iron = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.IRON, 1, new Location(world, 0, 64, 0));
        iron.setUpgrade1(MinionUpgradeType.AUTO_SMELTER);
        // Tier 1 has 1 internal slot; fill it completely with 64 IRON_INGOT
        assertTrue(iron.addItem(new ItemStack(Material.IRON_INGOT, 64)));
        iron.setLastActionTime(0L);
        manager.register(iron);

        assertFalse(task.tickMinion(iron), "Full iron minion must refuse tick when canAccept(smeltedDrop) is false");
        assertEquals(MinionState.FULL, iron.getState());
    }

    private static World worldProxy(Map<String, Material> blocks) {
        UUID worldId = UUID.randomUUID();
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUID" -> worldId;
                    case "getName" -> "drop_char_world";
                    case "isChunkLoaded" -> true;
                    case "getBlockAt" -> {
                        if (args != null && args.length == 1 && args[0] instanceof Location l) {
                            yield blockProxy((World) proxy, blocks, l.getBlockX(), l.getBlockY(), l.getBlockZ());
                        }
                        if (args != null && args.length == 3) {
                            yield blockProxy((World) proxy, blocks, (int) args[0], (int) args[1], (int) args[2]);
                        }
                        yield blockProxy((World) proxy, blocks, 0, 64, 0);
                    }
                    case "getNearbyEntities", "getPlayers" -> List.of();
                    case "equals" -> args != null && args.length == 1 && args[0] == proxy;
                    case "hashCode" -> worldId.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Block blockProxy(World world, Map<String, Material> blocks, int x, int y, int z) {
        String key = x + ":" + y + ":" + z;
        return (Block) Proxy.newProxyInstance(
                Block.class.getClassLoader(),
                new Class<?>[] { Block.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getX" -> x;
                    case "getY" -> y;
                    case "getZ" -> z;
                    case "getType" -> blocks.getOrDefault(key, Material.AIR);
                    case "setType" -> {
                        blocks.put(key, (Material) args[0]);
                        yield null;
                    }
                    case "getWorld" -> world;
                    case "getRelative" -> {
                        if (args != null && args.length == 1 && args[0] instanceof BlockFace f) {
                            yield blockProxy(world, blocks, x + f.getModX(), y + f.getModY(), z + f.getModZ());
                        }
                        if (args != null && args.length == 3) {
                            yield blockProxy(world, blocks, x + (int) args[0], y + (int) args[1], z + (int) args[2]);
                        }
                        yield proxy;
                    }
                    case "getLocation" -> new Location(world, x, y, z);
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0d;
        if (type == float.class) return 0f;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == char.class) return '\0';
        return null;
    }
}
