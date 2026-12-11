package com.minionx.core.tick;

import com.minionx.api.MinionRegistry;
import com.minionx.api.MinionState;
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

public class TallCropCharacterizationTest {

    @BeforeAll
    public static void warmup() {
        MinionRegistry.load();
    }

    @Test
    public void testSugarCaneWaterRequirementHeight3SetupHarvestAndNoSpacePinned() {
        Map<String, Material> grid = new HashMap<>();
        World world = worldProxy(grid);
        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, () -> 1_000_000L, () -> 99);

        Minion cane = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, new Location(world, 0, 64, 0));
        cane.setCustomDefinitionId("sugar_cane");
        cane.setLastActionTime(0L);
        manager.register(cane);

        // No water yet -> NO_SPACE (requires adjacent WATER)
        grid.put("1:63:0", Material.SAND);
        task.tickMinion(cane);
        assertEquals(MinionState.NO_SPACE, cane.getState(), "Dry sand must trigger NO_SPACE for sugar cane");

        // Add adjacent WATER -> completes height-3 setup before harvesting top2 first
        grid.put("2:63:0", Material.WATER);
        cane.setLastActionTime(0L);
        task.tickMinion(cane);
        assertEquals(Material.SUGAR_CANE, grid.get("1:64:0"), "Hydrated sand base must be planted");

        cane.setLastActionTime(0L);
        task.tickMinion(cane);
        assertEquals(Material.SUGAR_CANE, grid.get("1:65:0"), "Height-2 segment must grow before harvest");

        cane.setLastActionTime(0L);
        task.tickMinion(cane);
        assertEquals(Material.SUGAR_CANE, grid.get("1:66:0"), "Height-3 segment must grow before harvest");
        assertEquals(0, cane.getTotalHarvested());

        cane.setLastActionTime(0L);
        task.tickMinion(cane);
        assertEquals(1, cane.getTotalHarvested());
        assertEquals(Material.AIR, grid.get("1:66:0"), "Height-3 top2 block must be harvested first");
        assertEquals(Material.SUGAR_CANE, grid.get("1:65:0"));
        assertEquals(Material.SUGAR_CANE, grid.get("1:64:0"));
    }

    @Test
    public void testCactusCheckerboardOrthogonalObstructionAndSetupOrderPinned() {
        Map<String, Material> grid = new HashMap<>();
        World world = worldProxy(grid);
        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, () -> 1_000_000L, () -> 99);

        Minion cactus = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, new Location(world, 0, 64, 0));
        cactus.setCustomDefinitionId("cactus");
        cactus.setLastActionTime(0L);
        manager.register(cactus);

        // Two checkerboard sand tiles: (2,63,0) clear, (0,63,2) has stone orthogonally at (1,64,2)
        // Also odd tile (1,63,0) must NEVER be planted
        grid.put("1:63:0", Material.SAND);
        grid.put("2:63:0", Material.SAND);
        grid.put("0:63:2", Material.RED_SAND);
        grid.put("1:64:2", Material.STONE);

        // Tick 1: plants base at (2,64,0) only (1:64:0 fails parity, 0:64:2 fails orthogonal obstruction)
        task.tickMinion(cactus);
        assertEquals(Material.CACTUS, grid.get("2:64:0"));
        assertEquals(Material.AIR, grid.getOrDefault("1:64:0", Material.AIR));
        assertEquals(Material.AIR, grid.getOrDefault("0:64:2", Material.AIR));
        assertEquals(0, cactus.getTotalHarvested());

        // Block Y+1 neighbor next to (2,65,0) -> cannot grow top1 -> NO_SPACE
        grid.put("2:65:1", Material.COBBLESTONE);
        cactus.setLastActionTime(0L);
        task.tickMinion(cactus);
        assertEquals(Material.AIR, grid.getOrDefault("2:65:0", Material.AIR),
                "Cactus top1 must respect orthogonal obstruction");
        assertEquals(MinionState.NO_SPACE, cactus.getState());

        // Clear obstruction -> Tick 3 grows top1 -> Tick 4 grows top2 (height 3) -> Tick 5 harvests top2
        grid.remove("2:65:1");
        cactus.setLastActionTime(0L);
        task.tickMinion(cactus);
        assertEquals(Material.CACTUS, grid.get("2:65:0"));

        cactus.setLastActionTime(0L);
        task.tickMinion(cactus);
        assertEquals(Material.CACTUS, grid.get("2:66:0"));
        assertEquals(0, cactus.getTotalHarvested());

        cactus.setLastActionTime(0L);
        task.tickMinion(cactus);
        assertEquals(1, cactus.getTotalHarvested());
        assertEquals(Material.AIR, grid.get("2:66:0"));
    }

    private static World worldProxy(Map<String, Material> blocks) {
        UUID worldId = UUID.randomUUID();
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUID" -> worldId;
                    case "getName" -> "tall_crop_world";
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
