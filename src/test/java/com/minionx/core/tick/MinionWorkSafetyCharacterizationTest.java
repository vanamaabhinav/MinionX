package com.minionx.core.tick;

import com.minionx.api.MinionRegistry;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.core.MinionTickTask;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MinionWorkSafetyCharacterizationTest {

    @BeforeAll
    public static void warmup() {
        MinionRegistry.load();
    }

    @Test
    public void testTreeSpacingAndStaticSoilHelpersBehaviorPinned() {
        Map<String, Material> grid = new HashMap<>();
        World world = worldProxy(grid);
        Block origin = blockProxy(world, grid, 0, 64, 0);
        Block adjacent = blockProxy(world, grid, 1, 64, 1);
        Block twoAway = blockProxy(world, grid, 2, 64, 0);

        assertTrue(MinionTickTask.isAdjacentToTreeOrSapling(origin, List.of(adjacent), List.of()));
        assertFalse(MinionTickTask.isAdjacentToTreeOrSapling(origin, List.of(twoAway), List.of()));
        assertTrue(MinionTickTask.isWithinTreeSpacing(origin, List.of(), List.of(twoAway), 2));

        assertTrue(MinionTickTask.isSoilStatic(Material.DIRT));
        assertTrue(MinionTickTask.isSoilStatic(Material.GRASS_BLOCK));
        assertTrue(MinionTickTask.isSoilStatic(Material.COARSE_DIRT));
        assertTrue(MinionTickTask.isSoilStatic(Material.PODZOL));
        assertTrue(MinionTickTask.isSoilStatic(Material.ROOTED_DIRT));
        assertTrue(MinionTickTask.isSoilStatic(Material.MOSS_BLOCK));
        assertFalse(MinionTickTask.isSoilStatic(Material.FARMLAND));
        assertFalse(MinionTickTask.isSoilStatic(Material.SAND));
    }

    @Test
    public void testSoilCropRejectsMossBlockWhileStemAcceptsMossBlockPinned() {
        Map<String, Material> wheatGrid = new HashMap<>();
        World wheatWorld = worldProxy(wheatGrid);
        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, () -> 1_000_000L, () -> 99);

        Minion wheat = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, new Location(wheatWorld, 0, 64, 0));
        wheat.setCustomDefinitionId("wheat");
        wheat.setLastActionTime(0L);
        manager.register(wheat);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                wheatGrid.put(dx + ":63:" + dz, Material.MOSS_BLOCK);
            }
        }
        task.tickMinion(wheat);
        assertEquals(0, wheat.getInventory().size());
        assertEquals(Material.MOSS_BLOCK, wheatGrid.get("1:63:0"),
                "Soil crops must NOT till MOSS_BLOCK");

        Map<String, Material> caneGrid = new HashMap<>();
        World caneWorld = worldProxy(caneGrid);
        Minion cane = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, new Location(caneWorld, 0, 64, 0));
        cane.setCustomDefinitionId("sugar_cane");
        cane.setLastActionTime(0L);
        manager.register(cane);

        caneGrid.put("1:63:0", Material.WATER);
        caneGrid.put("2:63:0", Material.PODZOL);
        caneGrid.put("0:63:1", Material.WATER);
        caneGrid.put("1:63:1", Material.DIRT);
        task.tickMinion(cane);
        assertEquals(Material.SUGAR_CANE, caneGrid.get("1:64:1"),
                "Sugar cane accepts DIRT adjacent to water");
        assertEquals(Material.AIR, caneGrid.getOrDefault("2:64:0", Material.AIR),
                "Sugar cane rejects PODZOL even when adjacent to water");
    }

    @Test
    public void testBarrelAllowsTopOverlapWhileChestsBlockLidClearancePinned() {
        Map<String, Material> grid = new HashMap<>();
        World world = worldProxy(grid);
        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, () -> 1_000_000L, () -> 99);

        Minion oak = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, new Location(world, 0, 64, 0));
        oak.setCustomDefinitionId("oak");
        oak.linkStorage(new Location(world, 1, 64, 0), "small_storage");
        oak.setLastActionTime(0L);
        manager.register(oak);

        grid.put("1:64:0", Material.BARREL);
        grid.put("-1:64:0", Material.CHEST);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                grid.put(dx + ":63:" + dz, Material.DIRT);
            }
        }
        // Compact tree at (1,64,-1) would touch (-1,65,0)? Place at (1,64,0) barrel lid vs (-1,64,0) chest lid
        Block overBarrel = blockProxy(world, grid, 1, 65, 0);
        Block overChest = blockProxy(world, grid, -1, 65, 0);
        assertFalse(task.growCompactSameSpeciesTree(oak, overChest, Material.OAK_LOG, Material.OAK_LEAVES, new java.util.ArrayList<>()),
                "Trunk/leaf cannot block chest lid clearance at Y+1");
        assertTrue(task.growCompactSameSpeciesTree(oak, overBarrel, Material.OAK_LOG, Material.OAK_LEAVES, new java.util.ArrayList<>()),
                "Linked BARREL permits solid block at Y+1");
    }

    private static World worldProxy(Map<String, Material> blocks) {
        UUID worldId = UUID.randomUUID();
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUID" -> worldId;
                    case "getName" -> "char_world";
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
