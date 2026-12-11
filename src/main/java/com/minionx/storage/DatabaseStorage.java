package com.minionx.storage;

import com.minionx.MinionX;
import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.visual.MinionHologram;
import com.minionx.visual.MinionVisual;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.*;
import java.util.logging.Level;

/**
 * Robust SQL database storage supporting SQLite and MySQL with HikariCP connection pooling,
 * versioned migrations, multi-container item persistence, and crash-resilient pending operation journaling.
 */
public class DatabaseStorage {

    public static final int CURRENT_SCHEMA_VERSION = 4;

    private final MinionX plugin;
    private final FileConfiguration configOverride;
    private final File dataFolderOverride;
    private final Set<UUID> loggedQuarantineWarnings = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final java.util.logging.Logger loggerOverride;
    private Connection connection;
    private HikariDataSource dataSource;
    private final Set<UUID> quarantinedMinions = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public DatabaseStorage(MinionX plugin) {
        this.plugin = plugin;
        this.configOverride = null;
        this.dataFolderOverride = null;
        this.loggerOverride = null;
    }

    public DatabaseStorage(FileConfiguration config, File dataFolder, java.util.logging.Logger logger) {
        this.plugin = null;
        this.configOverride = config;
        this.dataFolderOverride = dataFolder;
        this.loggerOverride = logger;
    }

    private FileConfiguration getEffectiveConfig() {
        return plugin != null ? plugin.getConfig() : configOverride;
    }

    private File getEffectiveDataFolder() {
        return plugin != null ? plugin.getDataFolder() : dataFolderOverride;
    }

    public void quarantineMinion(UUID minionId) {
        if (minionId != null) {
            quarantinedMinions.add(minionId);
            if (plugin != null && plugin.getMinionStorage() != null) {
                plugin.getMinionStorage().quarantineMinion(minionId);
            }
        }
    }

    public boolean isQuarantined(UUID minionId) {
        return minionId != null && (quarantinedMinions.contains(minionId) ||
                (plugin != null && plugin.getMinionStorage() != null && plugin.getMinionStorage().isQuarantined(minionId)));
    }

    public void unquarantineMinion(UUID minionId) {
        if (minionId != null) {
            quarantinedMinions.remove(minionId);
            if (plugin != null && plugin.getMinionStorage() != null) {
                plugin.getMinionStorage().unquarantineMinion(minionId);
            }
        }
    }

    public synchronized Connection getConnection() {
        return connection;
    }

    public synchronized void setConnection(Connection connection) {
        if (this.dataSource != null) {
            try {
                this.dataSource.close();
            } catch (Throwable ignored) {}
            this.dataSource = null;
        }
        this.connection = connection;
    }

    private Connection borrowConnection() throws SQLException {
        HikariDataSource ds = this.dataSource;
        if (ds != null && !ds.isClosed()) {
            return ds.getConnection();
        }
        synchronized (this) {
            if (this.connection != null && !this.connection.isClosed()) {
                return this.connection;
            }
            if (plugin != null) {
                init();
                ds = this.dataSource;
                if (ds != null && !ds.isClosed()) {
                    return ds.getConnection();
                }
            }
            return this.connection;
        }
    }

    private void releaseConnection(Connection conn) {
        if (conn == null) return;
        synchronized (this) {
            if (conn == this.connection) {
                return;
            }
        }
        try {
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ignored) {}
        try {
            conn.close();
        } catch (SQLException ignored) {}
    }

    public boolean isHealthy() {
        Connection conn = null;
        try {
            conn = borrowConnection();
            return conn != null && !conn.isClosed() && conn.isValid(2);
        } catch (Throwable t) {
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public synchronized void ensureConnection() throws SQLException {
        if (this.dataSource != null && !this.dataSource.isClosed()) {
            return;
        }
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            if (plugin != null) {
                init();
            }
        }
    }

    public static File resolveSqliteFile(File dataFolder, String configuredFile) {
        String name = (configuredFile != null && !configuredFile.isBlank()) ? configuredFile.trim() : "minions.db";
        if (name.contains("/") || name.contains("\\")) {
            return new File(dataFolder, name);
        }
        File legacyDataCandidate = new File(dataFolder, "data/" + name);
        File rootCandidate = new File(dataFolder, name);
        if (rootCandidate.exists() && !legacyDataCandidate.exists()) {
            return rootCandidate;
        }
        return legacyDataCandidate;
    }

    public boolean init() {
        FileConfiguration cfg = getEffectiveConfig();
        if (cfg == null) return false;
        String type = cfg.getString("storage.type", "SQLITE").toUpperCase();
        return initForType(type, getEffectiveDataFolder());
    }

    public boolean initForType(String backendType, File dataFolder) {
        FileConfiguration config = getEffectiveConfig();
        if (config == null || backendType == null) return false;
        String type = backendType.trim().toUpperCase();
        File effectiveFolder = dataFolder != null ? dataFolder : getEffectiveDataFolder();

        try {
            synchronized (this) {
                if (this.dataSource != null) {
                    try {
                        this.dataSource.close();
                    } catch (Throwable ignored) {}
                    this.dataSource = null;
                }
                this.connection = null;

                HikariConfig hikari = new HikariConfig();
                if ("MYSQL".equals(type)) {
                    String host = config.getString("storage.mysql.host", "localhost");
                    int port = config.getInt("storage.mysql.port", 3306);
                    String database = config.getString("storage.mysql.database", "minions");
                    String user = config.getString("storage.mysql.username", "root");
                    String password = config.getString("storage.mysql.password", "");
                    boolean useSsl = config.getBoolean("storage.mysql.use-ssl", false);
                    int maxPool = Math.max(1, config.getInt("storage.mysql.maximum-pool-size", 10));
                    int minIdle = Math.max(1, Math.min(maxPool, config.getInt("storage.mysql.minimum-idle", 2)));
                    long connTimeout = Math.max(1000L, config.getLong("storage.mysql.connection-timeout-ms", 5000L));

                    String url = "jdbc:mysql://" + host + ":" + port + "/" + database
                            + "?useSSL=" + useSsl
                            + "&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=utf8&serverTimezone=UTC";
                    hikari.setPoolName("MinionX-MySQL-Pool");
                    hikari.setJdbcUrl(url);
                    hikari.setUsername(user);
                    hikari.setPassword(password);
                    hikari.setMaximumPoolSize(maxPool);
                    hikari.setMinimumIdle(minIdle);
                    hikari.setConnectionTimeout(connTimeout);
                    hikari.setMaxLifetime(1_800_000L);
                    hikari.setKeepaliveTime(60_000L);
                    hikari.addDataSourceProperty("cachePrepStmts", "true");
                    hikari.addDataSourceProperty("prepStmtCacheSize", "250");
                    hikari.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
                } else {
                    File dbFile = resolveSqliteFile(effectiveFolder, config.getString("storage.sqlite.file", "minions.db"));
                    if (dbFile.getParentFile() != null && !dbFile.getParentFile().exists()) {
                        dbFile.getParentFile().mkdirs();
                    }
                    long busyTimeout = Math.max(1000L, config.getLong("storage.sqlite.busy-timeout-ms", 5000L));
                    hikari.setPoolName("MinionX-SQLite-Pool");
                    hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
                    hikari.setMaximumPoolSize(1);
                    hikari.setMinimumIdle(1);
                    hikari.setConnectionTimeout(busyTimeout);
                }

                this.dataSource = new HikariDataSource(hikari);
            }

            if (!"MYSQL".equals(type)) {
                try (Connection c = borrowConnection(); Statement pragmaStmt = c.createStatement()) {
                    pragmaStmt.execute("PRAGMA journal_mode=WAL;");
                    pragmaStmt.execute("PRAGMA synchronous=NORMAL;");
                    pragmaStmt.execute("PRAGMA busy_timeout=5000;");
                }
            }

            createTablesOrMigrate();
            return true;
        } catch (Throwable e) {
            logSevere("Failed to connect to database: " + e.getMessage(), e);
            return false;
        }
    }

    public void createTablesOrMigrate() throws SQLException {
        Connection conn = borrowConnection();
        if (conn == null) return;
        try {
            createTablesOrMigrate(conn);
        } finally {
            releaseConnection(conn);
        }
    }

    private void createTablesOrMigrate(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            // Version tracking table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS minion_schema_version (" +
                    "version INT PRIMARY KEY, " +
                    "applied_at BIGINT NOT NULL" +
                    ")");

            // Pending operations table for durable intent journaling
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS minion_pending_operations (" +
                    "operation_id VARCHAR(64) PRIMARY KEY, " +
                    "minion_id VARCHAR(36) NOT NULL, " +
                    "player_uuid VARCHAR(36) NOT NULL, " +
                    "state VARCHAR(32) NOT NULL, " +
                    "created_at BIGINT NOT NULL, " +
                    "payload TEXT" +
                    ")");

            // Permanent tombstone resurrection fence table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS minion_tombstones (" +
                    "minion_id VARCHAR(36) PRIMARY KEY, " +
                    "operation_id VARCHAR(64), " +
                    "deleted_revision BIGINT NOT NULL, " +
                    "deleted_at BIGINT NOT NULL" +
                    ")");

            // Schema v4: Persistent player bonus limits and queued unloaded chest purges
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS minion_player_limits (" +
                    "player_uuid VARCHAR(36) PRIMARY KEY, " +
                    "bonus_slots INT NOT NULL, " +
                    "updated_at BIGINT NOT NULL" +
                    ")");

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS minion_pending_storage_purges (" +
                    "coord_key VARCHAR(128) PRIMARY KEY, " +
                    "created_at BIGINT NOT NULL" +
                    ")");

            // Check current schema version
            int currentVersion = 0;
            try (ResultSet rs = stmt.executeQuery("SELECT MAX(version) AS v FROM minion_schema_version")) {
                if (rs.next()) {
                    currentVersion = rs.getInt("v");
                }
            }

            // Create initial tables if they don't exist
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS minions (" +
                    "id VARCHAR(36) PRIMARY KEY, " +
                    "owner VARCHAR(36), " +
                    "type VARCHAR(32) NOT NULL, " +
                    "tier INT NOT NULL, " +
                    "world VARCHAR(64) NOT NULL, " +
                    "x DOUBLE NOT NULL, " +
                    "y DOUBLE NOT NULL, " +
                    "z DOUBLE NOT NULL, " +
                    "yaw FLOAT NOT NULL, " +
                    "pitch FLOAT NOT NULL, " +
                    "fuel VARCHAR(64), " +
                    "fuel_end BIGINT, " +
                    "upgrade1 VARCHAR(64), " +
                    "upgrade2 VARCHAR(64), " +
                    "skin VARCHAR(64), " +
                    "shipping_id VARCHAR(64), " +
                    "shipping_coins DOUBLE DEFAULT 0.0, " +
                    "storage_id VARCHAR(64), " +
                    "storage_world VARCHAR(64), " +
                    "storage_x INT, " +
                    "storage_y INT, " +
                    "storage_z INT, " +
                    "last_action BIGINT, " +
                    "last_was_place INT, " +
                    "harvested INT, " +
                    "xp INT, " +
                    "custom_id VARCHAR(64), " +
                    "state_revision BIGINT DEFAULT 0, " +
                    "fractional_progress BIGINT DEFAULT 0, " +
                    "drop_remainders TEXT" +
                    ")");

            // Check if minion_items table exists
            boolean minionItemsExists = tableExists(conn, "minion_items");
            if (!minionItemsExists) {
                stmt.executeUpdate("CREATE TABLE minion_items (" +
                        "minion_id VARCHAR(36) NOT NULL, " +
                        "container_type VARCHAR(16) NOT NULL, " +
                        "slot_index INT NOT NULL, " +
                        "item_data TEXT NOT NULL, " +
                        "PRIMARY KEY (minion_id, container_type, slot_index)" +
                        ")");
            }

            // Perform versioned migration if needed
            if (currentVersion < CURRENT_SCHEMA_VERSION) {
                performMigration(conn, currentVersion);
            }
        }
    }

    private void performMigration(Connection conn, int fromVersion) throws SQLException {
        logInfo("Migrating SQL schema from version " + fromVersion + " to " + CURRENT_SCHEMA_VERSION + "...");

        // 1. Ensure all missing columns exist in minions table
        addColumnIfNotExists(conn, "minions", "skin", "VARCHAR(64)");
        addColumnIfNotExists(conn, "minions", "shipping_id", "VARCHAR(64)");
        addColumnIfNotExists(conn, "minions", "shipping_coins", "DOUBLE DEFAULT 0.0");
        addColumnIfNotExists(conn, "minions", "storage_id", "VARCHAR(64)");
        addColumnIfNotExists(conn, "minions", "storage_world", "VARCHAR(64)");
        addColumnIfNotExists(conn, "minions", "storage_x", "INT");
        addColumnIfNotExists(conn, "minions", "storage_y", "INT");
        addColumnIfNotExists(conn, "minions", "storage_z", "INT");
        addColumnIfNotExists(conn, "minions", "state_revision", "BIGINT DEFAULT 0");
        addColumnIfNotExists(conn, "minions", "fractional_progress", "BIGINT DEFAULT 0");
        addColumnIfNotExists(conn, "minions", "drop_remainders", "TEXT");

        // Ensure tombstone table exists
        try (Statement s = conn.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS minion_tombstones (" +
                    "minion_id VARCHAR(36) PRIMARY KEY, " +
                    "operation_id VARCHAR(64), " +
                    "deleted_revision BIGINT NOT NULL, " +
                    "deleted_at BIGINT NOT NULL" +
                    ")");
        }
        addColumnIfNotExists(conn, "minion_tombstones", "operation_id", "VARCHAR(64)");

        // Ensure payload column exists in minion_pending_operations
        if (!columnExists(conn, "minion_pending_operations", "payload")) {
            try (Statement s = conn.createStatement()) {
                s.executeUpdate("ALTER TABLE minion_pending_operations ADD COLUMN payload TEXT");
            }
        }

        // 2. Ensure container_type exists in minion_items with composite primary key
        boolean isMySQL = isMySQL(conn);
        if (!columnExists(conn, "minion_items", "container_type")) {
            if (isMySQL) {
                try (Statement s = conn.createStatement()) {
                    s.executeUpdate("ALTER TABLE minion_items ADD COLUMN container_type VARCHAR(16) NOT NULL DEFAULT 'INVENTORY'");
                    s.executeUpdate("ALTER TABLE minion_items DROP PRIMARY KEY, ADD PRIMARY KEY (minion_id, container_type, slot_index)");
                }
            } else {
                // SQLite: Table recreation migration preserving existing inventory items
                conn.setAutoCommit(false);
                try (Statement s = conn.createStatement()) {
                    s.executeUpdate("CREATE TABLE minion_items_v2 (" +
                            "minion_id VARCHAR(36) NOT NULL, " +
                            "container_type VARCHAR(16) NOT NULL, " +
                            "slot_index INT NOT NULL, " +
                            "item_data TEXT NOT NULL, " +
                            "PRIMARY KEY (minion_id, container_type, slot_index)" +
                            ")");

                    s.executeUpdate("INSERT INTO minion_items_v2 (minion_id, container_type, slot_index, item_data) " +
                            "SELECT minion_id, 'INVENTORY', slot_index, item_data FROM minion_items");

                    s.executeUpdate("DROP TABLE minion_items");
                    s.executeUpdate("ALTER TABLE minion_items_v2 RENAME TO minion_items");
                    conn.commit();
                } catch (SQLException ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            }
        }

        // Schema v4 tables ensured during migration from any older version
        try (Statement s = conn.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS minion_player_limits (" +
                    "player_uuid VARCHAR(36) PRIMARY KEY, " +
                    "bonus_slots INT NOT NULL, " +
                    "updated_at BIGINT NOT NULL" +
                    ")");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS minion_pending_storage_purges (" +
                    "coord_key VARCHAR(128) PRIMARY KEY, " +
                    "created_at BIGINT NOT NULL" +
                    ")");
        }

        // 3. Update version table using MariaDB + MySQL 5.7/8.x + SQLite compatible UPSERT
        long appliedAt = System.currentTimeMillis();
        String upsertVersion = isMySQL ?
                "INSERT INTO minion_schema_version (version, applied_at) VALUES (?,?) ON DUPLICATE KEY UPDATE applied_at = ?" :
                "INSERT INTO minion_schema_version (version, applied_at) VALUES (?,?) ON CONFLICT(version) DO UPDATE SET applied_at = excluded.applied_at";
        try (PreparedStatement ps = conn.prepareStatement(upsertVersion)) {
            ps.setInt(1, CURRENT_SCHEMA_VERSION);
            ps.setLong(2, appliedAt);
            if (isMySQL) {
                ps.setLong(3, appliedAt);
            }
            ps.executeUpdate();
        }

        logInfo("SQL schema successfully migrated to version " + CURRENT_SCHEMA_VERSION);
    }

    private boolean isMySQL(Connection conn) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            return meta != null && meta.getDatabaseProductName() != null && meta.getDatabaseProductName().toLowerCase().contains("mysql");
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean tableExists(Connection conn, String table) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, table, null)) {
                if (rs.next()) return true;
            }
            try (ResultSet rs = meta.getTables(null, null, table.toUpperCase(), null)) {
                if (rs.next()) return true;
            }
        } catch (SQLException ignored) {}
        return false;
    }

    private boolean columnExists(Connection conn, String table, String column) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getColumns(null, null, table, null)) {
                while (rs.next()) {
                    String col = rs.getString("COLUMN_NAME");
                    if (col != null && col.equalsIgnoreCase(column)) return true;
                }
            }
            try (ResultSet rs = meta.getColumns(null, null, table.toUpperCase(), null)) {
                while (rs.next()) {
                    String col = rs.getString("COLUMN_NAME");
                    if (col != null && col.equalsIgnoreCase(column)) return true;
                }
            }
            // SQLite PRAGMA fallback
            try (Statement s = conn.createStatement();
                 ResultSet rs = s.executeQuery("PRAGMA table_info(" + table + ")")) {
                while (rs.next()) {
                    String name = rs.getString("name");
                    if (name != null && name.equalsIgnoreCase(column)) return true;
                }
            } catch (SQLException ignored) {}
        } catch (SQLException ignored) {}
        return false;
    }

    private void addColumnIfNotExists(Connection conn, String table, String column, String definition) {
        if (!columnExists(conn, table, column)) {
            try (Statement s = conn.createStatement()) {
                s.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            } catch (SQLException e) {
                logFine("Column add notice for " + table + "." + column + ": " + e.getMessage());
            }
        }
    }

    public static String serializeRemainders(Map<String, Long> remainders) {
        if (remainders == null || remainders.isEmpty()) return "{}";
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Long> e : remainders.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(e.getKey()).append("\":").append(e.getValue());
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }

    public static Map<String, Long> deserializeRemainders(String str) {
        Map<String, Long> map = new HashMap<>();
        if (str == null || str.isBlank() || "{}".equals(str.trim())) return map;
        String clean = str.trim().replace("{", "").replace("}", "").replace("\"", "");
        for (String pair : clean.split(",")) {
            String[] kv = pair.split(":");
            if (kv.length == 2) {
                try {
                    map.put(kv[0].trim(), Long.parseLong(kv[1].trim()));
                } catch (NumberFormatException ignored) {}
            }
        }
        return map;
    }

    public record TombstoneRecord(UUID minionId, String operationId, long deletedRevision, long deletedAt) {}

    public enum TransactionOutcome {
        CONFIRMED_COMMIT,
        CONFIRMED_ROLLBACK,
        UNKNOWN_COMMIT_OUTCOME
    }

    public enum TransactionType {
        PICKUP_REMOVAL,
        PAYOUT_RESERVATION,
        PAYOUT_ROLLBACK,
        PAYOUT_CONFIRM,
        ORDINARY_DELETION
    }

    public enum PickupRemovalResult {
        COMMITTED_NOW,
        ALREADY_COMMITTED_MINION_REMOVED,
        ALREADY_DELIVERY_ATTEMPTED,
        ALREADY_COMPLETED,
        PRECONDITION_FAILED,
        CONFLICTING_PAYLOAD,
        CONFIRMED_ROLLBACK,
        UNKNOWN_OUTCOME
    }

    public enum PayoutReservationResult {
        RESERVED,
        ALREADY_CONFIRMED,
        FAILED_CONFIRMED_ROLLBACK,
        UNKNOWN_OUTCOME
    }

    public record MinionSnapshot(
            UUID id,
            UUID ownerId,
            String type,
            int tier,
            String world,
            double x, double y, double z,
            float yaw, float pitch,
            String fuelId,
            long fuelEndTime,
            String upgrade1Id,
            String upgrade2Id,
            String skinId,
            String shippingId,
            double shippingCoins,
            String storageId,
            String storageWorld,
            Integer storageX,
            Integer storageY,
            Integer storageZ,
            long lastActionTime,
            boolean lastActionWasPlace,
            int totalHarvested,
            int storedXp,
            String customDefinitionId,
            List<ItemStack> inventoryItems,
            List<ItemStack> storageItems,
            long stateRevision,
            long fractionalProgressMicros,
            String dropRemainders
    ) {
        public MinionSnapshot {
            inventoryItems = inventoryItems != null ? Collections.unmodifiableList(new ArrayList<>(inventoryItems)) : Collections.emptyList();
            storageItems = storageItems != null ? Collections.unmodifiableList(new ArrayList<>(storageItems)) : Collections.emptyList();
            dropRemainders = dropRemainders != null ? dropRemainders : "{}";
        }

        public MinionSnapshot(
                UUID id, UUID ownerId, String type, int tier, String world,
                double x, double y, double z, float yaw, float pitch,
                String fuelId, long fuelEndTime, String upgrade1Id, String upgrade2Id,
                String skinId, String shippingId, double shippingCoins,
                String storageId, String storageWorld, Integer storageX, Integer storageY, Integer storageZ,
                long lastActionTime, boolean lastActionWasPlace, int totalHarvested, int storedXp,
                String customDefinitionId, List<ItemStack> inventoryItems, List<ItemStack> storageItems
        ) {
            this(id, ownerId, type, tier, world, x, y, z, yaw, pitch,
                    fuelId, fuelEndTime, upgrade1Id, upgrade2Id, skinId, shippingId, shippingCoins,
                    storageId, storageWorld, storageX, storageY, storageZ,
                    lastActionTime, lastActionWasPlace, totalHarvested, storedXp,
                    customDefinitionId,
                    inventoryItems, storageItems,
                    0L, 0L, "{}");
        }

        public static MinionSnapshot fromSerializedStrings(
                UUID id, UUID ownerId, String type, int tier, String world,
                double x, double y, double z, float yaw, float pitch,
                String fuelId, long fuelEndTime, String upgrade1Id, String upgrade2Id,
                String skinId, String shippingId, double shippingCoins,
                String storageId, String storageWorld, Integer storageX, Integer storageY, Integer storageZ,
                long lastActionTime, boolean lastActionWasPlace, int totalHarvested, int storedXp,
                String customDefinitionId, List<String> serializedInventoryItems, List<String> serializedStorageItems,
                long stateRevision, long fractionalProgressMicros, String dropRemainders
        ) {
            List<ItemStack> inv = new ArrayList<>();
            if (serializedInventoryItems != null) {
                for (String raw : serializedInventoryItems) {
                    try {
                        YamlConfiguration yc = new YamlConfiguration();
                        yc.loadFromString(raw);
                        ItemStack is = yc.getItemStack("item");
                        if (is != null) inv.add(is);
                    } catch (Exception ignored) {}
                }
            }
            List<ItemStack> st = new ArrayList<>();
            if (serializedStorageItems != null) {
                for (String raw : serializedStorageItems) {
                    try {
                        YamlConfiguration yc = new YamlConfiguration();
                        yc.loadFromString(raw);
                        ItemStack is = yc.getItemStack("item");
                        if (is != null) st.add(is);
                    } catch (Exception ignored) {}
                }
            }
            return new MinionSnapshot(
                    id, ownerId, type, tier, world, x, y, z, yaw, pitch,
                    fuelId, fuelEndTime, upgrade1Id, upgrade2Id, skinId, shippingId, shippingCoins,
                    storageId, storageWorld, storageX, storageY, storageZ,
                    lastActionTime, lastActionWasPlace, totalHarvested, storedXp,
                    customDefinitionId, inv, st, stateRevision, fractionalProgressMicros, dropRemainders
            );
        }

        public List<String> serializedInventoryItems() {
            if (inventoryItems.isEmpty()) {
                return Collections.emptyList();
            }
            List<String> list = new ArrayList<>();
            for (ItemStack item : inventoryItems) {
                if (item != null) {
                    try {
                        YamlConfiguration yc = new YamlConfiguration();
                        yc.set("item", item);
                        list.add(yc.saveToString());
                    } catch (Throwable t) {
                        list.add("type: " + item.getType().name() + "\namount: " + item.getAmount());
                    }
                }
            }
            return list;
        }

        public List<String> serializedStorageItems() {
            if (storageItems.isEmpty()) {
                return Collections.emptyList();
            }
            List<String> list = new ArrayList<>();
            for (ItemStack item : storageItems) {
                if (item != null) {
                    try {
                        YamlConfiguration yc = new YamlConfiguration();
                        yc.set("item", item);
                        list.add(yc.saveToString());
                    } catch (Throwable t) {
                        list.add("type: " + item.getType().name() + "\namount: " + item.getAmount());
                    }
                }
            }
            return list;
        }

        public List<String> serializedItems() {
            return serializedInventoryItems();
        }

        public List<SerializedItemRecord> toSerializedItemRecords() {
            List<SerializedItemRecord> list = new ArrayList<>();
            int slot = 0;
            for (String data : serializedInventoryItems()) {
                list.add(new SerializedItemRecord("INVENTORY", slot++, data));
            }
            int sSlot = 0;
            for (String data : serializedStorageItems()) {
                list.add(new SerializedItemRecord("STORAGE", sSlot++, data));
            }
            return list;
        }

        public static MinionSnapshot fromMinion(Minion m) {
            Location loc = m.getLocation();
            String worldName = (loc != null && loc.getWorld() != null) ? loc.getWorld().getName() : "world";
            double x = loc != null ? loc.getX() : 0.0;
            double y = loc != null ? loc.getY() : 0.0;
            double z = loc != null ? loc.getZ() : 0.0;
            float yaw = loc != null ? loc.getYaw() : 0.0f;
            float pitch = loc != null ? loc.getPitch() : 0.0f;

            List<ItemStack> invItems = new ArrayList<>();
            for (ItemStack item : m.getInventory()) {
                if (item != null) {
                    invItems.add(item.clone());
                }
            }

            List<ItemStack> storageItems = new ArrayList<>();
            for (ItemStack item : m.getStorageContents()) {
                if (item != null) {
                    storageItems.add(item.clone());
                }
            }

            String stId = m.getStorageId();
            String stWorld = null;
            Integer stX = null, stY = null, stZ = null;
            if (m.hasLinkedStorage() && m.getLinkedStorageLocation() != null) {
                Location sl = m.getLinkedStorageLocation();
                stWorld = sl.getWorld() != null ? sl.getWorld().getName() : null;
                stX = sl.getBlockX();
                stY = sl.getBlockY();
                stZ = sl.getBlockZ();
            }

            String dropRemaindersStr = serializeRemainders(m.getDropRemaindersMicros());

            return new MinionSnapshot(
                    m.getMinionId(),
                    m.getOwnerId(),
                    m.getType() != null ? m.getType().name() : "COBBLESTONE",
                    m.getTier(),
                    worldName,
                    x, y, z,
                    yaw, pitch,
                    m.getFuelId(),
                    m.getFuelEndTime(),
                    m.getUpgrade1Id(),
                    m.getUpgrade2Id(),
                    m.getSkinId(),
                    m.getShippingId(),
                    m.getTotalShippingCoins(),
                    stId,
                    stWorld,
                    stX, stY, stZ,
                    m.getLastActionTime(),
                    m.wasLastActionPlace(),
                    m.getTotalHarvested(),
                    m.getStoredXp(),
                    m.getCustomDefinitionId(),
                    invItems,
                    storageItems,
                    m.getStateRevision(),
                    m.getFractionalProgressMicros(),
                    dropRemaindersStr
            );
        }
    }

    public Set<String> queryTombstones(Collection<String> ids) {
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return Collections.emptySet();
            return queryTombstones(conn, ids);
        } catch (SQLException e) {
            logSevere("Failed to query tombstones!", e);
            return Collections.emptySet();
        } finally {
            releaseConnection(conn);
        }
    }

    private Set<String> queryTombstones(Connection conn, Collection<String> ids) throws SQLException {
        Set<String> result = new HashSet<>();
        if (conn == null || ids == null || ids.isEmpty()) return result;
        StringBuilder sb = new StringBuilder("SELECT minion_id FROM minion_tombstones WHERE minion_id IN (");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("?");
        }
        sb.append(")");
        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            int idx = 1;
            for (String id : ids) {
                ps.setString(idx++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(rs.getString("minion_id"));
                }
            }
        }
        return result;
    }

    public Map<UUID, TombstoneRecord> loadAllTombstoneRecords() {
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return new HashMap<>();
            return loadAllTombstoneRecords(conn);
        } catch (SQLException e) {
            logSevere("Failed to load tombstone records from database!", e);
            return new HashMap<>();
        } finally {
            releaseConnection(conn);
        }
    }

    private Map<UUID, TombstoneRecord> loadAllTombstoneRecords(Connection conn) throws SQLException {
        Map<UUID, TombstoneRecord> tombstones = new HashMap<>();
        if (conn == null) return tombstones;
        try (Statement s = conn.createStatement();
             ResultSet rs = s.executeQuery("SELECT minion_id, operation_id, deleted_revision, deleted_at FROM minion_tombstones")) {
            while (rs.next()) {
                String idStr = rs.getString("minion_id");
                String opId = rs.getString("operation_id");
                long rev = rs.getLong("deleted_revision");
                long at = rs.getLong("deleted_at");
                if (idStr != null) {
                    try {
                        UUID id = UUID.fromString(idStr);
                        tombstones.put(id, new TombstoneRecord(id, opId, rev, at));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        }
        return tombstones;
    }

    public TombstoneRecord getTombstone(UUID minionId) {
        if (minionId == null) return null;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return null;
            return getTombstone(conn, minionId);
        } catch (SQLException e) {
            logSevere("Failed to query tombstone for " + minionId, e);
            return null;
        } finally {
            releaseConnection(conn);
        }
    }

    private TombstoneRecord getTombstone(Connection conn, UUID minionId) throws SQLException {
        if (conn == null || minionId == null) return null;
        try (PreparedStatement ps = conn.prepareStatement("SELECT operation_id, deleted_revision, deleted_at FROM minion_tombstones WHERE minion_id = ?")) {
            ps.setString(1, minionId.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new TombstoneRecord(minionId, rs.getString("operation_id"), rs.getLong("deleted_revision"), rs.getLong("deleted_at"));
                }
            }
        }
        return null;
    }

    public Set<UUID> loadAllTombstones() {
        return loadAllTombstoneRecords().keySet();
    }

    private Set<UUID> loadAllTombstones(Connection conn) throws SQLException {
        return loadAllTombstoneRecords(conn).keySet();
    }

    public boolean deleteMinion(UUID minionId, long revision, long deletedAt, String operationId) {
        if (minionId == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);
            try {
                // If already tombstoned, return true (idempotent deletion)
                if (getTombstone(conn, minionId) != null) {
                    conn.rollback();
                    conn.setAutoCommit(true);
                    return true;
                }

                String insertTombstone = "INSERT INTO minion_tombstones (minion_id, operation_id, deleted_revision, deleted_at) VALUES (?,?,?,?)";
                try (PreparedStatement psT = conn.prepareStatement(insertTombstone);
                     PreparedStatement psI = conn.prepareStatement("DELETE FROM minion_items WHERE minion_id = ?");
                     PreparedStatement psM = conn.prepareStatement("DELETE FROM minions WHERE id = ?")) {

                    psT.setString(1, minionId.toString());
                    psT.setString(2, operationId != null ? operationId : "MANUAL_DELETION");
                    psT.setLong(3, revision);
                    psT.setLong(4, deletedAt);
                    psT.executeUpdate();

                    psI.setString(1, minionId.toString());
                    psI.executeUpdate();

                    psM.setString(1, minionId.toString());
                    psM.executeUpdate();

                    conn.commit();
                    conn.setAutoCommit(true);
                    return true;
                }
            } catch (SQLException e) {
                executeRollbackSafely(conn);
                logSevere("Failed to execute deleteMinion transaction for " + minionId, e);
                return false;
            }
        } catch (SQLException e) {
            logSevere("Database error during deleteMinion: " + minionId, e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean deleteMinion(UUID minionId, long revision, long deletedAt) {
        return deleteMinion(minionId, revision, deletedAt, "MANUAL_DELETION");
    }

    public void saveAll(MinionManager manager) {
        if (manager == null) return;
        List<MinionSnapshot> snapshots = new ArrayList<>();
        for (Minion m : manager.getAllMinions()) {
            snapshots.add(MinionSnapshot.fromMinion(m));
        }
        saveSnapshots(snapshots);
    }

    public boolean saveSnapshots(List<MinionSnapshot> snapshots) {
        if (snapshots == null || snapshots.isEmpty()) return true;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;

            // 1. Pre-filter snapshots against minion_tombstones table
            List<String> ids = new ArrayList<>();
            for (MinionSnapshot s : snapshots) {
                ids.add(s.id().toString());
            }
            Set<String> tombstoned = queryTombstones(conn, ids);

            List<MinionSnapshot> toSave = new ArrayList<>();
            for (MinionSnapshot s : snapshots) {
                if (!tombstoned.contains(s.id().toString())) {
                    toSave.add(s);
                }
            }
            if (toSave.isEmpty()) return true;

            conn.setAutoCommit(false);
            boolean isMySQL = isMySQL(conn);

            String upsertMinion;
            if (isMySQL) {
                upsertMinion = "INSERT INTO minions (id, owner, type, tier, world, x, y, z, yaw, pitch, " +
                        "fuel, fuel_end, upgrade1, upgrade2, skin, shipping_id, shipping_coins, " +
                        "storage_id, storage_world, storage_x, storage_y, storage_z, " +
                        "last_action, last_was_place, harvested, xp, custom_id, " +
                        "state_revision, fractional_progress, drop_remainders) " +
                        "SELECT * FROM (SELECT ? AS id, ? AS owner, ? AS type, ? AS tier, ? AS world, ? AS x, ? AS y, ? AS z, ? AS yaw, ? AS pitch, " +
                        "? AS fuel, ? AS fuel_end, ? AS upgrade1, ? AS upgrade2, ? AS skin, ? AS shipping_id, ? AS shipping_coins, " +
                        "? AS storage_id, ? AS storage_world, ? AS storage_x, ? AS storage_y, ? AS storage_z, " +
                        "? AS last_action, ? AS last_was_place, ? AS harvested, ? AS xp, ? AS custom_id, " +
                        "? AS state_revision, ? AS fractional_progress, ? AS drop_remainders) AS src " +
                        "WHERE NOT EXISTS (SELECT 1 FROM minion_tombstones WHERE minion_id = src.id) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "owner=IF(src.state_revision > minions.state_revision, src.owner, minions.owner), " +
                        "type=IF(src.state_revision > minions.state_revision, src.type, minions.type), " +
                        "tier=IF(src.state_revision > minions.state_revision, src.tier, minions.tier), " +
                        "world=IF(src.state_revision > minions.state_revision, src.world, minions.world), " +
                        "x=IF(src.state_revision > minions.state_revision, src.x, minions.x), " +
                        "y=IF(src.state_revision > minions.state_revision, src.y, minions.y), " +
                        "z=IF(src.state_revision > minions.state_revision, src.z, minions.z), " +
                        "yaw=IF(src.state_revision > minions.state_revision, src.yaw, minions.yaw), " +
                        "pitch=IF(src.state_revision > minions.state_revision, src.pitch, minions.pitch), " +
                        "fuel=IF(src.state_revision > minions.state_revision, src.fuel, minions.fuel), " +
                        "fuel_end=IF(src.state_revision > minions.state_revision, src.fuel_end, minions.fuel_end), " +
                        "upgrade1=IF(src.state_revision > minions.state_revision, src.upgrade1, minions.upgrade1), " +
                        "upgrade2=IF(src.state_revision > minions.state_revision, src.upgrade2, minions.upgrade2), " +
                        "skin=IF(src.state_revision > minions.state_revision, src.skin, minions.skin), " +
                        "shipping_id=IF(src.state_revision > minions.state_revision, src.shipping_id, minions.shipping_id), " +
                        "shipping_coins=IF(src.state_revision > minions.state_revision, src.shipping_coins, minions.shipping_coins), " +
                        "storage_id=IF(src.state_revision > minions.state_revision, src.storage_id, minions.storage_id), " +
                        "storage_world=IF(src.state_revision > minions.state_revision, src.storage_world, minions.storage_world), " +
                        "storage_x=IF(src.state_revision > minions.state_revision, src.storage_x, minions.storage_x), " +
                        "storage_y=IF(src.state_revision > minions.state_revision, src.storage_y, minions.storage_y), " +
                        "storage_z=IF(src.state_revision > minions.state_revision, src.storage_z, minions.storage_z), " +
                        "last_action=IF(src.state_revision > minions.state_revision, src.last_action, minions.last_action), " +
                        "last_was_place=IF(src.state_revision > minions.state_revision, src.last_was_place, minions.last_was_place), " +
                        "harvested=IF(src.state_revision > minions.state_revision, src.harvested, minions.harvested), " +
                        "xp=IF(src.state_revision > minions.state_revision, src.xp, minions.xp), " +
                        "custom_id=IF(src.state_revision > minions.state_revision, src.custom_id, minions.custom_id), " +
                        "fractional_progress=IF(src.state_revision > minions.state_revision, src.fractional_progress, minions.fractional_progress), " +
                        "drop_remainders=IF(src.state_revision > minions.state_revision, src.drop_remainders, minions.drop_remainders), " +
                        "state_revision=GREATEST(minions.state_revision, src.state_revision)";
            } else {
                upsertMinion = "INSERT INTO minions (id, owner, type, tier, world, x, y, z, yaw, pitch, " +
                        "fuel, fuel_end, upgrade1, upgrade2, skin, shipping_id, shipping_coins, " +
                        "storage_id, storage_world, storage_x, storage_y, storage_z, " +
                        "last_action, last_was_place, harvested, xp, custom_id, " +
                        "state_revision, fractional_progress, drop_remainders) " +
                        "SELECT ?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,? " +
                        "WHERE NOT EXISTS (SELECT 1 FROM minion_tombstones WHERE minion_id = ?) " +
                        "ON CONFLICT(id) DO UPDATE SET " +
                        "owner=excluded.owner, type=excluded.type, tier=excluded.tier, world=excluded.world, " +
                        "x=excluded.x, y=excluded.y, z=excluded.z, yaw=excluded.yaw, pitch=excluded.pitch, " +
                        "fuel=excluded.fuel, fuel_end=excluded.fuel_end, upgrade1=excluded.upgrade1, upgrade2=excluded.upgrade2, " +
                        "skin=excluded.skin, shipping_id=excluded.shipping_id, shipping_coins=excluded.shipping_coins, " +
                        "storage_id=excluded.storage_id, storage_world=excluded.storage_world, storage_x=excluded.storage_x, storage_y=excluded.storage_y, storage_z=excluded.storage_z, " +
                        "last_action=excluded.last_action, last_was_place=excluded.last_was_place, harvested=excluded.harvested, " +
                        "xp=excluded.xp, custom_id=excluded.custom_id, " +
                        "state_revision=excluded.state_revision, " +
                        "fractional_progress=excluded.fractional_progress, " +
                        "drop_remainders=excluded.drop_remainders " +
                        "WHERE excluded.state_revision > minions.state_revision";
            }

            String deleteItemsForMinion = "DELETE FROM minion_items WHERE minion_id = ?";
            String insertItem = "INSERT INTO minion_items (minion_id, container_type, slot_index, item_data) VALUES (?,?,?,?)";

            try (PreparedStatement psM = conn.prepareStatement(upsertMinion);
                 PreparedStatement psDelI = conn.prepareStatement(deleteItemsForMinion);
                 PreparedStatement psInsI = conn.prepareStatement(insertItem)) {

                for (MinionSnapshot s : toSave) {
                    psM.setString(1, s.id().toString());
                    psM.setString(2, s.ownerId() != null ? s.ownerId().toString() : null);
                    psM.setString(3, s.type());
                    psM.setInt(4, s.tier());
                    psM.setString(5, s.world());
                    psM.setDouble(6, s.x());
                    psM.setDouble(7, s.y());
                    psM.setDouble(8, s.z());
                    psM.setFloat(9, s.yaw());
                    psM.setFloat(10, s.pitch());
                    psM.setString(11, s.fuelId());
                    psM.setLong(12, s.fuelEndTime());
                    psM.setString(13, s.upgrade1Id());
                    psM.setString(14, s.upgrade2Id());
                    psM.setString(15, s.skinId());
                    psM.setString(16, s.shippingId());
                    psM.setDouble(17, s.shippingCoins());
                    psM.setString(18, s.storageId());
                    psM.setString(19, s.storageWorld());
                    if (s.storageX() != null) psM.setInt(20, s.storageX()); else psM.setNull(20, Types.INTEGER);
                    if (s.storageY() != null) psM.setInt(21, s.storageY()); else psM.setNull(21, Types.INTEGER);
                    if (s.storageZ() != null) psM.setInt(22, s.storageZ()); else psM.setNull(22, Types.INTEGER);
                    psM.setLong(23, s.lastActionTime());
                    psM.setInt(24, s.lastActionWasPlace() ? 1 : 0);
                    psM.setInt(25, s.totalHarvested());
                    psM.setInt(26, s.storedXp());
                    psM.setString(27, s.customDefinitionId());
                    psM.setLong(28, s.stateRevision());
                    psM.setLong(29, s.fractionalProgressMicros());
                    psM.setString(30, s.dropRemainders() != null ? s.dropRemainders() : "{}");
                    if (!isMySQL) {
                        psM.setString(31, s.id().toString());
                    }
                    psM.addBatch();

                    psDelI.setString(1, s.id().toString());
                    psDelI.addBatch();

                    int slot = 0;
                    for (String itemData : s.serializedInventoryItems()) {
                        psInsI.setString(1, s.id().toString());
                        psInsI.setString(2, "INVENTORY");
                        psInsI.setInt(3, slot++);
                        psInsI.setString(4, itemData);
                        psInsI.addBatch();
                    }

                    int storageSlot = 0;
                    for (String itemData : s.serializedStorageItems()) {
                        psInsI.setString(1, s.id().toString());
                        psInsI.setString(2, "STORAGE");
                        psInsI.setInt(3, storageSlot++);
                        psInsI.setString(4, itemData);
                        psInsI.addBatch();
                    }
                }

                psM.executeBatch();
                psDelI.executeBatch();
                psInsI.executeBatch();
            }

            conn.commit();
            conn.setAutoCommit(true);
            logInfo("Saved " + toSave.size() + " minions to SQL database.");
            return true;
        } catch (SQLException e) {
            logSevere("Failed to save minions to database! Rolling back transaction.", e);
            executeRollbackSafely(conn);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    private record LoadedItemEntry(String containerType, String yamlData) {}

    public void loadAll(MinionManager manager) {
        if (manager == null) return;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return;

            // 1. Identify quarantined minions with pending operations
            Set<UUID> quarantinedMinionIds = resolveQuarantinedMinionIds(conn);

            // 2. Pre-load tombstones to fence deleted minions permanently
            Set<UUID> tombstones = loadAllTombstones(conn);

            // 2b. Restore pending storage purges for unloaded chunks
            List<String> pendingPurges = loadPendingStoragePurges(conn);
            if (!pendingPurges.isEmpty()) {
                manager.loadPendingStoragePurges(pendingPurges);
            }

            // 3. Bulk load all items in a single query (O(N) startup vs N+1 queries)
            Map<UUID, List<LoadedItemEntry>> itemsByMinion = new HashMap<>();
            try (Statement stmtItems = conn.createStatement();
                 ResultSet rsItems = stmtItems.executeQuery("SELECT minion_id, container_type, item_data FROM minion_items ORDER BY minion_id, slot_index ASC")) {
                while (rsItems.next()) {
                    String mIdStr = rsItems.getString("minion_id");
                    if (mIdStr != null) {
                        try {
                            UUID mId = UUID.fromString(mIdStr);
                            String cType = rsItems.getString("container_type");
                            String yamlStr = rsItems.getString("item_data");
                            itemsByMinion.computeIfAbsent(mId, k -> new ArrayList<>()).add(new LoadedItemEntry(cType, yamlStr));
                        } catch (IllegalArgumentException ignored) {}
                    }
                }
            } catch (SQLException e) {
                logSevere("Failed to bulk load items from minion_items table!", e);
            }

            int loadedCount = 0;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM minions")) {

                while (rs.next()) {
                    UUID id = UUID.fromString(rs.getString("id"));
                    if (tombstones.contains(id) || quarantinedMinionIds.contains(id)) {
                        continue;
                    }

                    String worldName = rs.getString("world");
                    World world = Bukkit.getWorld(worldName);
                    if (world == null) continue;

                    Minion minion = parseMinionFromResultSet(id, rs, world, itemsByMinion.get(id));
                    if (minion == null) continue;

                    manager.register(minion);
                    if (minion.getLocation().isChunkLoaded()) {
                        MinionVisual.spawnOrUpdate(minion);
                        MinionHologram.updateHologram(minion);
                    }
                    loadedCount++;
                }

                logInfo("Successfully loaded " + loadedCount + " minions from SQL database.");
            }
        } catch (SQLException e) {
            logSevere("Failed to load minions from database!", e);
        } finally {
            releaseConnection(conn);
        }
    }

    public void loadWorldMinions(World world, MinionManager manager) {
        if (world == null || manager == null) return;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return;

            Set<UUID> quarantinedMinionIds = resolveQuarantinedMinionIds(conn);
            Set<UUID> tombstones = loadAllTombstones(conn);

            // Bulk-fetch items for all minions belonging to this world (avoids nested open ResultSets & N+1 queries)
            Map<UUID, List<LoadedItemEntry>> itemsByMinion = new HashMap<>();
            String bulkItemsSql = "SELECT mi.minion_id, mi.container_type, mi.item_data FROM minion_items mi " +
                    "INNER JOIN minions m ON m.id = mi.minion_id " +
                    "WHERE LOWER(m.world) = LOWER(?) ORDER BY mi.minion_id, mi.slot_index ASC";
            try (PreparedStatement psItems = conn.prepareStatement(bulkItemsSql)) {
                psItems.setString(1, world.getName());
                try (ResultSet rsI = psItems.executeQuery()) {
                    while (rsI.next()) {
                        String mIdStr = rsI.getString("minion_id");
                        if (mIdStr != null) {
                            try {
                                UUID mId = UUID.fromString(mIdStr);
                                itemsByMinion.computeIfAbsent(mId, k -> new ArrayList<>())
                                        .add(new LoadedItemEntry(rsI.getString("container_type"), rsI.getString("item_data")));
                            } catch (IllegalArgumentException ignored) {}
                        }
                    }
                }
            }

            String sql = "SELECT * FROM minions WHERE LOWER(world) = LOWER(?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, world.getName());
                try (ResultSet rs = ps.executeQuery()) {
                    int count = 0;
                    while (rs.next()) {
                        UUID id = UUID.fromString(rs.getString("id"));
                        if (manager.getMinionById(id) != null) continue;
                        if (tombstones.contains(id) || quarantinedMinionIds.contains(id)) continue;

                        Minion minion = parseMinionFromResultSet(id, rs, world, itemsByMinion.get(id));
                        if (minion == null) continue;

                        manager.register(minion);
                        if (minion.getLocation().isChunkLoaded()) {
                            MinionVisual.spawnOrUpdate(minion);
                            MinionHologram.updateHologram(minion);
                        }
                        count++;
                    }
                    if (count > 0) {
                        logInfo("Loaded " + count + " minions for late-loaded world '" + world.getName() + "'.");
                    }
                }
            }
        } catch (SQLException e) {
            logSevere("Failed to load minions for world " + world.getName(), e);
        } finally {
            releaseConnection(conn);
        }
    }

    public static boolean isTerminalOperationState(String state) {
        return "CONFIRMED".equalsIgnoreCase(state)
                || "COMPLETED".equalsIgnoreCase(state)
                || "PAYOUT_FAILED".equalsIgnoreCase(state)
                || "ROLLED_BACK".equalsIgnoreCase(state);
    }

    private Set<UUID> resolveQuarantinedMinionIds(Connection conn) {
        Set<UUID> quarantinedMinionIds = new HashSet<>();
        try {
            List<PendingOperation> pending = getPendingOperations(conn);
            for (PendingOperation op : pending) {
                if (isTerminalOperationState(op.state())) {
                    continue;
                }
                quarantinedMinionIds.add(op.minionId());
                if (loggedQuarantineWarnings.add(op.minionId())) {
                    logWarning("Minion " + op.minionId() + " has unresolved operation " + op.operationId() +
                            " (" + op.state() + ") by player " + op.playerUuid() + ". Quarantining from active ticking.");
                }
            }
        } catch (SQLException e) {
            logSevere("Failed to query pending operations during startup!", e);
        }
        return quarantinedMinionIds;
    }

    private Minion parseMinionFromResultSet(UUID id, ResultSet rs, World world, List<LoadedItemEntry> loadedItems) throws SQLException {
        String ownerStr = rs.getString("owner");
        UUID ownerId = ownerStr != null ? UUID.fromString(ownerStr) : null;
        MinionType type = MinionType.fromString(rs.getString("type"));
        String customId = rs.getString("custom_id");
        if (type == null && (customId == null || customId.isBlank())) return null;
        if (type == null) {
            type = MinionType.COBBLESTONE;
        }

        int tier = rs.getInt("tier");
        Location loc = new Location(world, rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw"), rs.getFloat("pitch"));
        Minion minion = new Minion(id, ownerId, type, tier, loc);

        String fuelStr = rs.getString("fuel");
        if (fuelStr != null && !fuelStr.isBlank()) {
            minion.setFuel(fuelStr);
            minion.setFuelEndTime(rs.getLong("fuel_end"));
        }

        String up1 = rs.getString("upgrade1");
        if (up1 != null) minion.setUpgrade1Id(up1);
        String up2 = rs.getString("upgrade2");
        if (up2 != null) minion.setUpgrade2Id(up2);

        String skin = rs.getString("skin");
        if (skin != null) minion.setSkinId(skin);

        String shipping = rs.getString("shipping_id");
        if (shipping != null) minion.setShippingId(shipping);
        minion.setShippingCoins(rs.getDouble("shipping_coins"));

        String stId = rs.getString("storage_id");
        String stWorld = rs.getString("storage_world");
        if (stId != null && !stId.isBlank() && stWorld != null) {
            World sw = Bukkit.getWorld(stWorld);
            if (sw != null) {
                minion.linkStorage(new Location(sw, rs.getInt("storage_x"), rs.getInt("storage_y"), rs.getInt("storage_z")), stId);
            }
        }

        minion.setLastActionTime(rs.getLong("last_action"));
        minion.setLastActionWasPlace(rs.getInt("last_was_place") == 1);
        minion.setTotalHarvested(rs.getInt("harvested"));
        minion.setStoredXp(rs.getInt("xp"));
        if (customId != null && !customId.isBlank()) {
            minion.setCustomDefinitionId(customId);
        }

        long rev = rs.getLong("state_revision");
        minion.setFractionalProgressMicros(rs.getLong("fractional_progress"));
        String remStr = rs.getString("drop_remainders");
        if (remStr != null && !remStr.isBlank()) {
            Map<String, Long> remMap = deserializeRemainders(remStr);
            for (Map.Entry<String, Long> entry : remMap.entrySet()) {
                minion.setChannelRemainder(entry.getKey(), entry.getValue());
            }
        }
        minion.setStateRevision(rev);

        if (loadedItems != null) {
            for (LoadedItemEntry entry : loadedItems) {
                try {
                    YamlConfiguration yc = new YamlConfiguration();
                    yc.loadFromString(entry.yamlData());
                    ItemStack item = yc.getItemStack("item");
                    if (item != null) {
                        if ("STORAGE".equalsIgnoreCase(entry.containerType())) {
                            minion.getStorageContents().add(item);
                        } else {
                            minion.getInventory().add(item);
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        return minion;
    }

    public boolean minionExists(UUID minionId) {
        if (minionId == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            return minionExists(conn, minionId);
        } catch (SQLException e) {
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    private boolean minionExists(Connection conn, UUID minionId) throws SQLException {
        if (conn == null || minionId == null) return false;
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM minions WHERE id = ?")) {
            ps.setString(1, minionId.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // --- Durable Operations Journal & Finalization ---

    public void recordPendingOperation(PendingOperation op) throws SQLException {
        Connection conn = borrowConnection();
        if (conn == null) return;
        try {
            boolean isMySQL = isMySQL(conn);
            String sql = isMySQL ?
                    "INSERT INTO minion_pending_operations (operation_id, minion_id, player_uuid, state, created_at, payload) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE state = ?, payload = ?" :
                    "INSERT INTO minion_pending_operations (operation_id, minion_id, player_uuid, state, created_at, payload) VALUES (?,?,?,?,?,?) ON CONFLICT(operation_id) DO UPDATE SET state = excluded.state, payload = excluded.payload";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, op.operationId());
                ps.setString(2, op.minionId().toString());
                ps.setString(3, op.playerUuid().toString());
                ps.setString(4, op.state());
                ps.setLong(5, op.createdAt());
                ps.setString(6, op.payload());
                if (isMySQL) {
                    ps.setString(7, op.state());
                    ps.setString(8, op.payload());
                }
                ps.executeUpdate();
            }
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean updatePendingOperationState(String operationId, String newState, String payload) throws SQLException {
        Connection conn = borrowConnection();
        if (conn == null) return false;
        try {
            String sql = "UPDATE minion_pending_operations SET state = ?, payload = ? WHERE operation_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newState);
                ps.setString(2, payload);
                ps.setString(3, operationId);
                int updated = ps.executeUpdate();
                if (!conn.getAutoCommit()) {
                    conn.commit();
                }
                return updated > 0;
            }
        } finally {
            releaseConnection(conn);
        }
    }

    public void removePendingOperation(String operationId) throws SQLException {
        Connection conn = borrowConnection();
        if (conn == null) return;
        try {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM minion_pending_operations WHERE operation_id = ?")) {
                ps.setString(1, operationId);
                ps.executeUpdate();
            }
        } finally {
            releaseConnection(conn);
        }
    }

    public List<PendingOperation> getPendingOperations() throws SQLException {
        Connection conn = borrowConnection();
        if (conn == null) return new ArrayList<>();
        try {
            return getPendingOperations(conn);
        } finally {
            releaseConnection(conn);
        }
    }

    private List<PendingOperation> getPendingOperations(Connection conn) throws SQLException {
        List<PendingOperation> list = new ArrayList<>();
        if (conn == null) return list;
        try (Statement s = conn.createStatement();
             ResultSet rs = s.executeQuery("SELECT operation_id, minion_id, player_uuid, state, created_at, payload FROM minion_pending_operations")) {
            while (rs.next()) {
                list.add(new PendingOperation(
                        rs.getString("operation_id"),
                        UUID.fromString(rs.getString("minion_id")),
                        UUID.fromString(rs.getString("player_uuid")),
                        rs.getString("state"),
                        rs.getLong("created_at"),
                        rs.getString("payload")
                ));
            }
        }
        return list;
    }

    private boolean executeRollbackSafely(Connection conn) {
        if (conn == null) return false;
        try {
            conn.rollback();
            conn.setAutoCommit(true);
            return true;
        } catch (SQLException e) {
            logSevere("CRITICAL: Rollback execution or autoCommit reset threw an exception! Connection compromised.", e);
            invalidateBrokenConnection(conn);
            return false;
        }
    }

    private void invalidateBrokenConnection(Connection conn) {
        if (conn == null) return;
        try {
            conn.close();
        } catch (SQLException ignored) {}
        synchronized (this) {
            if (conn == this.connection) {
                this.connection = null;
            }
        }
    }

    /**
     * Atomically records MINION_REMOVED with escrow payload, inserts tombstone,
     * and deletes minion from active tables in a single ACID transaction.
     */
    public PickupRemovalResult executePickupRemoval(String operationId, UUID minionId, UUID playerUuid, long revision, String payload) {
        if (operationId == null || minionId == null) return PickupRemovalResult.PRECONDITION_FAILED;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) {
                quarantineMinion(minionId);
                return PickupRemovalResult.UNKNOWN_OUTCOME;
            }
            conn.setAutoCommit(false);
            boolean commitAttempted = false;
            try {
                // 1. Check if operationId already exists in minion_pending_operations BEFORE deleting anything!
                try (PreparedStatement psCheck = conn.prepareStatement(
                        "SELECT minion_id, player_uuid, state, payload FROM minion_pending_operations WHERE operation_id = ?")) {
                    psCheck.setString(1, operationId);
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next()) {
                            String storedMinion = rs.getString("minion_id");
                            String storedPlayer = rs.getString("player_uuid");
                            String storedState = rs.getString("state");
                            String storedPayload = rs.getString("payload");

                            if (!minionId.toString().equalsIgnoreCase(storedMinion) ||
                                (playerUuid != null && !playerUuid.toString().equalsIgnoreCase(storedPlayer)) ||
                                !Objects.equals(payload, storedPayload)) {
                                executeRollbackSafely(conn);
                                return PickupRemovalResult.CONFLICTING_PAYLOAD;
                            }

                            // Verify consistency: active minion must be absent AND matching tombstone must exist
                            boolean activeMinionExists = false;
                            try (PreparedStatement psM = conn.prepareStatement("SELECT 1 FROM minions WHERE id = ?")) {
                                psM.setString(1, minionId.toString());
                                try (ResultSet rsM = psM.executeQuery()) {
                                    activeMinionExists = rsM.next();
                                }
                            }

                            boolean tombstoneMatches = false;
                            try (PreparedStatement psT = conn.prepareStatement("SELECT operation_id FROM minion_tombstones WHERE minion_id = ?")) {
                                psT.setString(1, minionId.toString());
                                try (ResultSet rsT = psT.executeQuery()) {
                                    if (rsT.next()) {
                                        String tOp = rsT.getString("operation_id");
                                        tombstoneMatches = operationId.equalsIgnoreCase(tOp);
                                    }
                                }
                            }

                            if (activeMinionExists || !tombstoneMatches) {
                                executeRollbackSafely(conn);
                                quarantineMinion(minionId);
                                return PickupRemovalResult.UNKNOWN_OUTCOME;
                            }

                            executeRollbackSafely(conn);
                            return switch (storedState != null ? storedState.toUpperCase() : "") {
                                case "MINION_REMOVED" -> PickupRemovalResult.ALREADY_COMMITTED_MINION_REMOVED;
                                case "DELIVERY_ATTEMPTED", "UNKNOWN" -> PickupRemovalResult.ALREADY_DELIVERY_ATTEMPTED;
                                case "COMPLETED" -> PickupRemovalResult.ALREADY_COMPLETED;
                                default -> PickupRemovalResult.UNKNOWN_OUTCOME;
                            };
                        }
                    }
                }

                // 2. Reject if a tombstone already exists for this minionId before deleting active row!
                try (PreparedStatement psTCheck = conn.prepareStatement("SELECT 1 FROM minion_tombstones WHERE minion_id = ?")) {
                    psTCheck.setString(1, minionId.toString());
                    try (ResultSet rsT = psTCheck.executeQuery()) {
                        if (rsT.next()) {
                            executeRollbackSafely(conn);
                            quarantineMinion(minionId);
                            return PickupRemovalResult.UNKNOWN_OUTCOME;
                        }
                    }
                }

                // 3. Precondition check: Delete active minion row with strict revision check
                int deletedMinions;
                try (PreparedStatement psM = conn.prepareStatement("DELETE FROM minions WHERE id = ? AND state_revision = ?")) {
                    psM.setString(1, minionId.toString());
                    psM.setLong(2, revision);
                    deletedMinions = psM.executeUpdate();
                }

                if (deletedMinions == 0) {
                    boolean minionStillExists = false;
                    try (PreparedStatement psCheck = conn.prepareStatement("SELECT 1 FROM minions WHERE id = ?")) {
                        psCheck.setString(1, minionId.toString());
                        try (ResultSet rsCheck = psCheck.executeQuery()) {
                            minionStillExists = rsCheck.next();
                        }
                    } catch (SQLException ignored) {}

                    boolean rbOk = executeRollbackSafely(conn);
                    if (!rbOk) {
                        quarantineMinion(minionId);
                        return PickupRemovalResult.UNKNOWN_OUTCOME;
                    }
                    if (minionStillExists) {
                        logWarning("Pickup removal rejected: revision mismatch for minion " + minionId + " (supplied rev: " + revision + ")");
                    }
                    return PickupRemovalResult.PRECONDITION_FAILED;
                }

                // 4. Delete child items
                try (PreparedStatement psI = conn.prepareStatement("DELETE FROM minion_items WHERE minion_id = ?")) {
                    psI.setString(1, minionId.toString());
                    psI.executeUpdate();
                }

                // 5. Insert permanent immutable tombstone (NO update on conflict!)
                try (PreparedStatement psT = conn.prepareStatement(
                        "INSERT INTO minion_tombstones (minion_id, operation_id, deleted_revision, deleted_at) VALUES (?,?,?,?)")) {
                    psT.setString(1, minionId.toString());
                    psT.setString(2, operationId);
                    psT.setLong(3, revision);
                    psT.setLong(4, System.currentTimeMillis());
                    psT.executeUpdate();
                }

                // 6. Plain INSERT into minion_pending_operations with state MINION_REMOVED
                try (PreparedStatement psOp = conn.prepareStatement(
                        "INSERT INTO minion_pending_operations (operation_id, minion_id, player_uuid, state, created_at, payload) VALUES (?,?,?,?,?,?)")) {
                    psOp.setString(1, operationId);
                    psOp.setString(2, minionId.toString());
                    psOp.setString(3, playerUuid != null ? playerUuid.toString() : "");
                    psOp.setString(4, "MINION_REMOVED");
                    psOp.setLong(5, System.currentTimeMillis());
                    psOp.setString(6, payload);
                    psOp.executeUpdate();
                }

                commitAttempted = true;
                conn.commit();
                conn.setAutoCommit(true);
                return PickupRemovalResult.COMMITTED_NOW;
            } catch (SQLException e) {
                if (commitAttempted) {
                    invalidateBrokenConnection(conn);
                    conn = null;
                    logSevere("Commit/autoCommit exception in executePickupRemoval for " + minionId + ", probing reconciliation...", e);
                    TransactionOutcome outcome = probeCommitReconciliation(minionId, operationId, TransactionType.PICKUP_REMOVAL);
                    if (outcome == TransactionOutcome.CONFIRMED_COMMIT) {
                        return PickupRemovalResult.COMMITTED_NOW;
                    } else if (outcome == TransactionOutcome.CONFIRMED_ROLLBACK) {
                        return PickupRemovalResult.CONFIRMED_ROLLBACK;
                    } else {
                        quarantineMinion(minionId);
                        return PickupRemovalResult.UNKNOWN_OUTCOME;
                    }
                } else {
                    boolean rbOk = executeRollbackSafely(conn);
                    if (!rbOk) {
                        conn = null;
                        logSevere("Rollback failed after statement error in executePickupRemoval for " + minionId, e);
                        quarantineMinion(minionId);
                        return PickupRemovalResult.UNKNOWN_OUTCOME;
                    }
                    logSevere("Failed to execute atomic pickup removal for " + minionId, e);
                    return PickupRemovalResult.CONFIRMED_ROLLBACK;
                }
            }
        } catch (SQLException e) {
            logSevere("Database error during executePickupRemoval: " + operationId, e);
            quarantineMinion(minionId);
            return PickupRemovalResult.UNKNOWN_OUTCOME;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean claimDeliveryAttempt(String operationId) {
        if (operationId == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE minion_pending_operations SET state = 'DELIVERY_ATTEMPTED' WHERE operation_id = ? AND state = 'MINION_REMOVED'")) {
                    ps.setString(1, operationId);
                    updated = ps.executeUpdate();
                }
                if (updated == 1) {
                    conn.commit();
                    conn.setAutoCommit(true);
                    return true;
                } else {
                    executeRollbackSafely(conn);
                    return false;
                }
            } catch (SQLException e) {
                executeRollbackSafely(conn);
                logSevere("Failed to claim delivery attempt: " + operationId, e);
                return false;
            }
        } catch (SQLException e) {
            logSevere("Database error during claimDeliveryAttempt: " + operationId, e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean completeDelivery(String operationId) {
        if (operationId == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE minion_pending_operations SET state = 'COMPLETED' WHERE operation_id = ? AND state = 'DELIVERY_ATTEMPTED'")) {
                    ps.setString(1, operationId);
                    updated = ps.executeUpdate();
                }
                if (updated == 1) {
                    conn.commit();
                    conn.setAutoCommit(true);
                    return true;
                } else {
                    executeRollbackSafely(conn);
                    return false;
                }
            } catch (SQLException e) {
                executeRollbackSafely(conn);
                logSevere("Failed to complete delivery: " + operationId, e);
                return false;
            }
        } catch (SQLException e) {
            logSevere("Database error during completeDelivery: " + operationId, e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public PayoutReservationResult reservePayoutAtomic(String operationId, UUID minionId, UUID playerUuid, double amount, long revision) {
        if (operationId == null || minionId == null || playerUuid == null || !Double.isFinite(amount) || amount < 0.0001) {
            return PayoutReservationResult.FAILED_CONFIRMED_ROLLBACK;
        }
        double normalizedAmount = BigDecimal.valueOf(amount).setScale(4, RoundingMode.HALF_UP).doubleValue();
        if (normalizedAmount < 0.0001) {
            return PayoutReservationResult.FAILED_CONFIRMED_ROLLBACK;
        }

        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) {
                quarantineMinion(minionId);
                return PayoutReservationResult.UNKNOWN_OUTCOME;
            }
            conn.setAutoCommit(false);
            boolean commitAttempted = false;
            try {
                // Check if operationId already exists (idempotency reconciliation)
                try (PreparedStatement psCheck = conn.prepareStatement(
                        "SELECT minion_id, player_uuid, state, payload FROM minion_pending_operations WHERE operation_id = ?")) {
                    psCheck.setString(1, operationId);
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next()) {
                            String storedMinion = rs.getString("minion_id");
                            String storedPlayer = rs.getString("player_uuid");
                            String storedState = rs.getString("state");
                            String storedPayload = rs.getString("payload");

                            boolean minionMatches = minionId.toString().equalsIgnoreCase(storedMinion);
                            boolean playerMatches = storedPlayer != null && playerUuid.toString().equalsIgnoreCase(storedPlayer);
                            boolean amountMatches = false;
                            try {
                                if (storedPayload != null) {
                                    double storedAmt = Double.parseDouble(storedPayload);
                                    amountMatches = BigDecimal.valueOf(storedAmt).setScale(4, RoundingMode.HALF_UP)
                                            .compareTo(BigDecimal.valueOf(normalizedAmount).setScale(4, RoundingMode.HALF_UP)) == 0;
                                }
                            } catch (Exception ignored) {}

                            if (!minionMatches || !playerMatches || !amountMatches) {
                                executeRollbackSafely(conn);
                                quarantineMinion(minionId);
                                return PayoutReservationResult.UNKNOWN_OUTCOME;
                            }

                            boolean rbOk = executeRollbackSafely(conn);
                            if (!rbOk) {
                                conn = null;
                                quarantineMinion(minionId);
                                return PayoutReservationResult.UNKNOWN_OUTCOME;
                            }

                            return switch (storedState != null ? storedState.toUpperCase() : "") {
                                case "CONFIRMED" -> PayoutReservationResult.ALREADY_CONFIRMED;
                                case "PAYOUT_FAILED" -> PayoutReservationResult.FAILED_CONFIRMED_ROLLBACK;
                                case "ATTEMPTED" -> {
                                    quarantineMinion(minionId);
                                    yield PayoutReservationResult.UNKNOWN_OUTCOME;
                                }
                                default -> {
                                    quarantineMinion(minionId);
                                    yield PayoutReservationResult.UNKNOWN_OUTCOME;
                                }
                            };
                        }
                    }
                }

                // Deduct exact shipping coins with optimistic revision check
                int updated;
                try (PreparedStatement psU = conn.prepareStatement(
                        "UPDATE minions SET shipping_coins = ROUND(shipping_coins - ?, 4), state_revision = state_revision + 1 WHERE id = ? AND shipping_coins >= ? AND state_revision = ?")) {
                    psU.setDouble(1, normalizedAmount);
                    psU.setString(2, minionId.toString());
                    psU.setDouble(3, normalizedAmount);
                    psU.setLong(4, revision);
                    updated = psU.executeUpdate();
                }

                if (updated != 1) {
                    boolean rbOk = executeRollbackSafely(conn);
                    if (!rbOk) {
                        conn = null;
                        quarantineMinion(minionId);
                        return PayoutReservationResult.UNKNOWN_OUTCOME;
                    }
                    return PayoutReservationResult.FAILED_CONFIRMED_ROLLBACK;
                }

                // Plain INSERT into minion_pending_operations with state ATTEMPTED
                try (PreparedStatement psOp = conn.prepareStatement(
                        "INSERT INTO minion_pending_operations (operation_id, minion_id, player_uuid, state, created_at, payload) VALUES (?, ?, ?, 'ATTEMPTED', ?, ?)")) {
                    psOp.setString(1, operationId);
                    psOp.setString(2, minionId.toString());
                    psOp.setString(3, playerUuid.toString());
                    psOp.setLong(4, System.currentTimeMillis());
                    psOp.setString(5, String.valueOf(normalizedAmount));
                    psOp.executeUpdate();
                }

                commitAttempted = true;
                conn.commit();
                conn.setAutoCommit(true);
                return PayoutReservationResult.RESERVED;
            } catch (SQLException e) {
                if (commitAttempted) {
                    invalidateBrokenConnection(conn);
                    conn = null;
                    logSevere("Commit/autoCommit exception during reservePayoutAtomic for " + minionId + ", probing reconciliation...", e);
                    TransactionOutcome outcome = probeCommitReconciliation(minionId, operationId, TransactionType.PAYOUT_RESERVATION);
                    if (outcome == TransactionOutcome.CONFIRMED_COMMIT) {
                        return PayoutReservationResult.RESERVED;
                    } else if (outcome == TransactionOutcome.CONFIRMED_ROLLBACK) {
                        return PayoutReservationResult.FAILED_CONFIRMED_ROLLBACK;
                    } else {
                        quarantineMinion(minionId);
                        return PayoutReservationResult.UNKNOWN_OUTCOME;
                    }
                } else {
                    boolean rbOk = executeRollbackSafely(conn);
                    if (!rbOk) {
                        conn = null;
                        logSevere("Rollback failed after statement exception in reservePayoutAtomic for " + minionId, e);
                        quarantineMinion(minionId);
                        return PayoutReservationResult.UNKNOWN_OUTCOME;
                    }
                    logSevere("Failed to reserve payout in database for " + minionId, e);
                    return PayoutReservationResult.FAILED_CONFIRMED_ROLLBACK;
                }
            }
        } catch (SQLException e) {
            logSevere("Database error during reservePayoutAtomic: " + operationId, e);
            quarantineMinion(minionId);
            return PayoutReservationResult.UNKNOWN_OUTCOME;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean rollbackPayoutAtomic(String operationId, UUID minionId, double amount) {
        if (operationId == null || minionId == null || amount <= 0.0) return false;
        double normalizedAmount = BigDecimal.valueOf(amount).setScale(4, RoundingMode.HALF_UP).doubleValue();
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);
            boolean commitAttempted = false;
            try {
                // Guard state transition: only if currently ATTEMPTED
                int opUpdated;
                try (PreparedStatement psOp = conn.prepareStatement(
                        "UPDATE minion_pending_operations SET state = 'PAYOUT_FAILED' WHERE operation_id = ? AND state = 'ATTEMPTED'")) {
                    psOp.setString(1, operationId);
                    opUpdated = psOp.executeUpdate();
                }

                if (opUpdated != 1) {
                    executeRollbackSafely(conn);
                    return false;
                }

                // Additive restoration of shipping coins to minion row
                try (PreparedStatement psM = conn.prepareStatement(
                        "UPDATE minions SET shipping_coins = ROUND(shipping_coins + ?, 4), state_revision = state_revision + 1 WHERE id = ?")) {
                    psM.setDouble(1, normalizedAmount);
                    psM.setString(2, minionId.toString());
                    psM.executeUpdate();
                }

                commitAttempted = true;
                conn.commit();
                conn.setAutoCommit(true);
                return true;
            } catch (SQLException e) {
                if (commitAttempted) {
                    invalidateBrokenConnection(conn);
                    conn = null;
                    logSevere("Commit/autoCommit exception during rollbackPayoutAtomic for " + operationId, e);
                    return false;
                }
                executeRollbackSafely(conn);
                logSevere("Failed to rollback payout in database for " + minionId, e);
                return false;
            }
        } catch (SQLException e) {
            logSevere("Database error during rollbackPayoutAtomic: " + operationId, e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean confirmPayoutAtomic(String operationId) {
        return confirmPayoutAtomic(operationId, null);
    }

    public boolean confirmPayoutAtomic(String operationId, UUID minionId) {
        if (operationId == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) {
                if (minionId != null) quarantineMinion(minionId);
                return false;
            }
            conn.setAutoCommit(false);
            boolean commitAttempted = false;
            try {
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE minion_pending_operations SET state = 'CONFIRMED' WHERE operation_id = ? AND state = 'ATTEMPTED'")) {
                    ps.setString(1, operationId);
                    updated = ps.executeUpdate();
                }
                if (updated == 1) {
                    commitAttempted = true;
                    conn.commit();
                    conn.setAutoCommit(true);
                    return true;
                } else {
                    executeRollbackSafely(conn);
                    return false;
                }
            } catch (SQLException e) {
                if (commitAttempted) {
                    invalidateBrokenConnection(conn);
                    conn = null;
                    logSevere("Commit exception during confirmPayoutAtomic for " + operationId + ", probing reconciliation...", e);
                    TransactionOutcome outcome = probeCommitReconciliation(minionId, operationId, TransactionType.PAYOUT_CONFIRM);
                    if (outcome == TransactionOutcome.CONFIRMED_COMMIT) {
                        return true;
                    } else if (outcome == TransactionOutcome.CONFIRMED_ROLLBACK) {
                        return false;
                    } else {
                        if (minionId != null) quarantineMinion(minionId);
                        return false;
                    }
                } else {
                    boolean rbOk = executeRollbackSafely(conn);
                    if (!rbOk) {
                        conn = null;
                        if (minionId != null) quarantineMinion(minionId);
                    }
                    logSevere("Database error during confirmPayoutAtomic: " + operationId, e);
                    return false;
                }
            }
        } catch (SQLException e) {
            logSevere("Database error during confirmPayoutAtomic: " + operationId, e);
            if (minionId != null) quarantineMinion(minionId);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean ambiguousPayoutAtomic(String operationId) {
        if (operationId == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE minion_pending_operations SET state = 'PAYOUT_AMBIGUOUS' WHERE operation_id = ? AND state = 'ATTEMPTED'")) {
                ps.setString(1, operationId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            logSevere("Database error during ambiguousPayoutAtomic: " + operationId, e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public TransactionOutcome probeCommitReconciliation(UUID minionId, String operationId) {
        return probeCommitReconciliation(minionId, operationId, TransactionType.PICKUP_REMOVAL);
    }

    public TransactionOutcome probeCommitReconciliation(UUID minionId, String operationId, TransactionType type) {
        if (type == null) type = TransactionType.PICKUP_REMOVAL;
        if (minionId == null && operationId == null) return TransactionOutcome.CONFIRMED_ROLLBACK;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;

            switch (type) {
                case PICKUP_REMOVAL -> {
                    boolean hasTombstone = false;
                    if (operationId != null && minionId != null) {
                        try (PreparedStatement psT = conn.prepareStatement(
                                "SELECT 1 FROM minion_tombstones WHERE minion_id = ? AND operation_id = ?")) {
                            psT.setString(1, minionId.toString());
                            psT.setString(2, operationId);
                            try (ResultSet rs = psT.executeQuery()) {
                                hasTombstone = rs.next();
                            }
                        }
                    }
                    boolean hasMinion = minionId != null && minionExists(conn, minionId);
                    String opState = null;
                    if (operationId != null) {
                        try (PreparedStatement psOp = conn.prepareStatement("SELECT state FROM minion_pending_operations WHERE operation_id = ?")) {
                            psOp.setString(1, operationId);
                            try (ResultSet rs = psOp.executeQuery()) {
                                if (rs.next()) opState = rs.getString("state");
                            }
                        }
                    }
                    if (hasTombstone && !hasMinion && ("MINION_REMOVED".equalsIgnoreCase(opState) || "DELIVERY_ATTEMPTED".equalsIgnoreCase(opState) || "COMPLETED".equalsIgnoreCase(opState))) {
                        return TransactionOutcome.CONFIRMED_COMMIT;
                    } else if (!hasTombstone && hasMinion && opState == null) {
                        return TransactionOutcome.CONFIRMED_ROLLBACK;
                    } else {
                        return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    }
                }
                case PAYOUT_RESERVATION -> {
                    if (operationId == null) return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    String opState = null;
                    try (PreparedStatement psOp = conn.prepareStatement("SELECT state FROM minion_pending_operations WHERE operation_id = ?")) {
                        psOp.setString(1, operationId);
                        try (ResultSet rs = psOp.executeQuery()) {
                            if (rs.next()) opState = rs.getString("state");
                        }
                    }
                    if ("ATTEMPTED".equalsIgnoreCase(opState)) {
                        return TransactionOutcome.CONFIRMED_COMMIT;
                    } else if (opState == null) {
                        return TransactionOutcome.CONFIRMED_ROLLBACK;
                    } else {
                        return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    }
                }
                case PAYOUT_ROLLBACK -> {
                    if (operationId == null) return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    String opState = null;
                    try (PreparedStatement psOp = conn.prepareStatement("SELECT state FROM minion_pending_operations WHERE operation_id = ?")) {
                        psOp.setString(1, operationId);
                        try (ResultSet rs = psOp.executeQuery()) {
                            if (rs.next()) opState = rs.getString("state");
                        }
                    }
                    if ("PAYOUT_FAILED".equalsIgnoreCase(opState)) {
                        return TransactionOutcome.CONFIRMED_COMMIT;
                    } else if ("ATTEMPTED".equalsIgnoreCase(opState)) {
                        return TransactionOutcome.CONFIRMED_ROLLBACK;
                    } else {
                        return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    }
                }
                case PAYOUT_CONFIRM -> {
                    if (operationId == null) return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    String opState = null;
                    try (PreparedStatement psOp = conn.prepareStatement("SELECT state FROM minion_pending_operations WHERE operation_id = ?")) {
                        psOp.setString(1, operationId);
                        try (ResultSet rs = psOp.executeQuery()) {
                            if (rs.next()) opState = rs.getString("state");
                        }
                    }
                    if ("CONFIRMED".equalsIgnoreCase(opState)) {
                        return TransactionOutcome.CONFIRMED_COMMIT;
                    } else if ("ATTEMPTED".equalsIgnoreCase(opState)) {
                        return TransactionOutcome.CONFIRMED_ROLLBACK;
                    } else {
                        return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    }
                }
                case ORDINARY_DELETION -> {
                    boolean hasMinion = minionId != null && minionExists(conn, minionId);
                    boolean hasTombstone = false;
                    if (minionId != null) {
                        try (PreparedStatement psT = conn.prepareStatement("SELECT 1 FROM minion_tombstones WHERE minion_id = ?")) {
                            psT.setString(1, minionId.toString());
                            try (ResultSet rs = psT.executeQuery()) {
                                hasTombstone = rs.next();
                            }
                        }
                    }
                    if (!hasMinion && hasTombstone) {
                        return TransactionOutcome.CONFIRMED_COMMIT;
                    } else if (hasMinion && !hasTombstone) {
                        return TransactionOutcome.CONFIRMED_ROLLBACK;
                    } else {
                        return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                    }
                }
                default -> {
                    return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
                }
            }
        } catch (SQLException e) {
            logSevere("Failed to execute reconciliation probe for minion " + minionId, e);
            return TransactionOutcome.UNKNOWN_COMMIT_OUTCOME;
        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Atomically completes pickup by removing the pending operation and child/active rows.
     */
    public boolean finalizePickup(String operationId, UUID minionId) {
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);

            try (PreparedStatement psOp = conn.prepareStatement("DELETE FROM minion_pending_operations WHERE operation_id = ?");
                 PreparedStatement psItems = conn.prepareStatement("DELETE FROM minion_items WHERE minion_id = ?");
                 PreparedStatement psMinion = conn.prepareStatement("DELETE FROM minions WHERE id = ?")) {

                psOp.setString(1, operationId);
                psOp.executeUpdate();

                psItems.setString(1, minionId.toString());
                psItems.executeUpdate();

                psMinion.setString(1, minionId.toString());
                psMinion.executeUpdate();

                conn.commit();
                conn.setAutoCommit(true);
                return true;
            } catch (SQLException e) {
                executeRollbackSafely(conn);
                logSevere("Failed to finalize pickup operation: " + operationId, e);
                return false;
            }
        } catch (SQLException e) {
            logSevere("Database error during finalizePickup: " + operationId, e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    private void logInfo(String msg) {
        if (plugin != null) plugin.getLogger().info(msg);
        else if (loggerOverride != null) loggerOverride.info(msg);
    }

    private void logFine(String msg) {
        if (plugin != null) plugin.getLogger().fine(msg);
        else if (loggerOverride != null) loggerOverride.fine(msg);
    }

    private void logWarning(String msg) {
        if (plugin != null) plugin.getLogger().warning(msg);
        else if (loggerOverride != null) loggerOverride.warning(msg);
    }

    private void logSevere(String msg, Throwable t) {
        if (plugin != null) plugin.getLogger().log(Level.SEVERE, msg, t);
        else if (loggerOverride != null) loggerOverride.log(Level.SEVERE, msg, t);
    }

    public boolean deleteMinionData(UUID minionId) {
        if (minionId == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);
            try (PreparedStatement psI = conn.prepareStatement("DELETE FROM minion_items WHERE minion_id = ?");
                 PreparedStatement psM = conn.prepareStatement("DELETE FROM minions WHERE id = ?")) {
                psI.setString(1, minionId.toString());
                psI.executeUpdate();
                psM.setString(1, minionId.toString());
                psM.executeUpdate();
                conn.commit();
                conn.setAutoCommit(true);
                return true;
            } catch (SQLException e) {
                executeRollbackSafely(conn);
                logSevere("Failed to delete minion data for tombstone: " + minionId, e);
                return false;
            }
        } catch (SQLException e) {
            logSevere("Database error during deleteMinionData: " + minionId, e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean purgeAllMinions() {
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            conn.setAutoCommit(false);
            try (Statement s = conn.createStatement()) {
                s.executeUpdate("DELETE FROM minion_items");
                s.executeUpdate("DELETE FROM minions");
                s.executeUpdate("DELETE FROM minion_pending_operations");
                conn.commit();
                conn.setAutoCommit(true);
                logInfo("Successfully purged all active minions, items, and pending operations from database.");
                return true;
            } catch (SQLException e) {
                executeRollbackSafely(conn);
                logSevere("Failed to purge all minions from database", e);
                return false;
            }
        } catch (SQLException e) {
            logSevere("Database error during purgeAllMinions", e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean createBackup(File targetBackupFile) {
        if (targetBackupFile == null) return false;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            if (isMySQL(conn)) {
                logWarning("Online VACUUM INTO backup is only supported for SQLite; use mysqldump for external MySQL backups.");
                return false;
            }

            if (targetBackupFile.exists()) {
                targetBackupFile.delete();
            }
            File parent = targetBackupFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            String path = targetBackupFile.getAbsolutePath().replace('\\', '/').replace("'", "''");
            try (Statement s = conn.createStatement()) {
                s.executeUpdate("VACUUM INTO '" + path + "'");
            }
            logInfo("Created online database backup: " + targetBackupFile.getName());
            return true;
        } catch (SQLException e) {
            logSevere("Failed to create online database backup: " + targetBackupFile.getName(), e);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    // --- Schema v4: Player Limits, Pending Storage Purges & Cross-Backend Migration ---

    public Map<UUID, Integer> loadPlayerLimits() {
        Map<UUID, Integer> limits = new HashMap<>();
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null || !tableExists(conn, "minion_player_limits")) return limits;
            try (Statement s = conn.createStatement();
                 ResultSet rs = s.executeQuery("SELECT player_uuid, bonus_slots FROM minion_player_limits")) {
                while (rs.next()) {
                    try {
                        UUID uid = UUID.fromString(rs.getString("player_uuid"));
                        limits.put(uid, rs.getInt("bonus_slots"));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        } catch (SQLException e) {
            logSevere("Failed to load player bonus limits from SQL database!", e);
        } finally {
            releaseConnection(conn);
        }
        return limits;
    }

    public boolean savePlayerLimit(UUID playerUuid, int bonusSlots) {
        if (playerUuid == null) return false;
        return saveAllPlayerLimits(Collections.singletonMap(playerUuid, Math.max(0, bonusSlots)));
    }

    public boolean saveAllPlayerLimits(Map<UUID, Integer> limits) {
        if (limits == null || limits.isEmpty()) return true;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            boolean isMySQL = isMySQL(conn);
            String sql = isMySQL
                    ? "INSERT INTO minion_player_limits (player_uuid, bonus_slots, updated_at) VALUES (?,?,?) ON DUPLICATE KEY UPDATE bonus_slots = ?, updated_at = ?"
                    : "INSERT INTO minion_player_limits (player_uuid, bonus_slots, updated_at) VALUES (?,?,?) ON CONFLICT(player_uuid) DO UPDATE SET bonus_slots = excluded.bonus_slots, updated_at = excluded.updated_at";
            conn.setAutoCommit(false);
            long now = System.currentTimeMillis();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Map.Entry<UUID, Integer> entry : limits.entrySet()) {
                    if (entry.getKey() == null) continue;
                    int val = Math.max(0, entry.getValue());
                    ps.setString(1, entry.getKey().toString());
                    ps.setInt(2, val);
                    ps.setLong(3, now);
                    if (isMySQL) {
                        ps.setInt(4, val);
                        ps.setLong(5, now);
                    }
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            conn.commit();
            conn.setAutoCommit(true);
            return true;
        } catch (SQLException e) {
            logSevere("Failed to save player limits to SQL database!", e);
            executeRollbackSafely(conn);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public List<String> loadPendingStoragePurges() {
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return Collections.emptyList();
            return loadPendingStoragePurges(conn);
        } catch (SQLException e) {
            logSevere("Failed to load pending storage purges from SQL!", e);
            return Collections.emptyList();
        } finally {
            releaseConnection(conn);
        }
    }

    private List<String> loadPendingStoragePurges(Connection conn) throws SQLException {
        List<String> coords = new ArrayList<>();
        if (conn == null || !tableExists(conn, "minion_pending_storage_purges")) return coords;
        try (Statement s = conn.createStatement();
             ResultSet rs = s.executeQuery("SELECT coord_key FROM minion_pending_storage_purges")) {
            while (rs.next()) {
                String coord = rs.getString("coord_key");
                if (coord != null && !coord.isBlank()) {
                    coords.add(coord);
                }
            }
        }
        return coords;
    }

    public boolean addPendingStoragePurge(String coordKey) {
        if (coordKey == null || coordKey.isBlank()) return false;
        return savePendingStoragePurges(Collections.singletonList(coordKey));
    }

    public boolean savePendingStoragePurges(Collection<String> coordKeys) {
        if (coordKeys == null || coordKeys.isEmpty()) return true;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            boolean isMySQL = isMySQL(conn);
            String sql = isMySQL
                    ? "INSERT IGNORE INTO minion_pending_storage_purges (coord_key, created_at) VALUES (?,?)"
                    : "INSERT OR IGNORE INTO minion_pending_storage_purges (coord_key, created_at) VALUES (?,?)";
            long now = System.currentTimeMillis();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (String coord : coordKeys) {
                    if (coord == null || coord.isBlank()) continue;
                    ps.setString(1, coord);
                    ps.setLong(2, now);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            conn.commit();
            conn.setAutoCommit(true);
            return true;
        } catch (SQLException e) {
            logSevere("Failed to persist pending storage purges to SQL!", e);
            executeRollbackSafely(conn);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean removePendingStoragePurges(Collection<String> coordKeys) {
        if (coordKeys == null || coordKeys.isEmpty()) return true;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null || !tableExists(conn, "minion_pending_storage_purges")) return true;
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM minion_pending_storage_purges WHERE coord_key = ?")) {
                for (String coord : coordKeys) {
                    if (coord == null || coord.isBlank()) continue;
                    ps.setString(1, coord);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            conn.commit();
            conn.setAutoCommit(true);
            return true;
        } catch (SQLException e) {
            logSevere("Failed to remove processed pending storage purges from SQL!", e);
            executeRollbackSafely(conn);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public List<MinionSnapshot> loadAllRawSnapshots() {
        List<MinionSnapshot> snapshots = new ArrayList<>();
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return snapshots;
            Set<UUID> tombstones = loadAllTombstones(conn);

            Map<UUID, List<LoadedItemEntry>> itemsByMinion = new HashMap<>();
            try (Statement stmtItems = conn.createStatement();
                 ResultSet rsItems = stmtItems.executeQuery("SELECT minion_id, container_type, item_data FROM minion_items ORDER BY minion_id, slot_index ASC")) {
                while (rsItems.next()) {
                    String mIdStr = rsItems.getString("minion_id");
                    if (mIdStr != null) {
                        try {
                            UUID mId = UUID.fromString(mIdStr);
                            itemsByMinion.computeIfAbsent(mId, k -> new ArrayList<>())
                                    .add(new LoadedItemEntry(rsItems.getString("container_type"), rsItems.getString("item_data")));
                        } catch (IllegalArgumentException ignored) {}
                    }
                }
            }

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM minions")) {
                while (rs.next()) {
                    UUID id = UUID.fromString(rs.getString("id"));
                    if (tombstones.contains(id)) continue;
                    MinionSnapshot snap = parseSnapshotFromResultSet(id, rs, itemsByMinion.get(id));
                    if (snap != null) snapshots.add(snap);
                }
            }
        } catch (SQLException e) {
            logSevere("Failed to load raw minion snapshots from SQL!", e);
        } finally {
            releaseConnection(conn);
        }
        return snapshots;
    }

    private MinionSnapshot parseSnapshotFromResultSet(UUID id, ResultSet rs, List<LoadedItemEntry> loadedItems) throws SQLException {
        String ownerStr = rs.getString("owner");
        UUID ownerId = ownerStr != null ? UUID.fromString(ownerStr) : null;
        String typeStr = rs.getString("type");
        String customId = rs.getString("custom_id");
        if ((typeStr == null || typeStr.isBlank()) && (customId == null || customId.isBlank())) return null;

        List<String> invRaw = new ArrayList<>();
        List<String> stRaw = new ArrayList<>();
        if (loadedItems != null) {
            for (LoadedItemEntry entry : loadedItems) {
                if ("STORAGE".equalsIgnoreCase(entry.containerType())) {
                    stRaw.add(entry.yamlData());
                } else {
                    invRaw.add(entry.yamlData());
                }
            }
        }

        String stId = rs.getString("storage_id");
        String stWorld = rs.getString("storage_world");
        Object stXObj = rs.getObject("storage_x");
        Object stYObj = rs.getObject("storage_y");
        Object stZObj = rs.getObject("storage_z");
        Integer stX = stXObj != null ? ((Number) stXObj).intValue() : null;
        Integer stY = stYObj != null ? ((Number) stYObj).intValue() : null;
        Integer stZ = stZObj != null ? ((Number) stZObj).intValue() : null;

        return MinionSnapshot.fromSerializedStrings(
                id,
                ownerId,
                typeStr != null ? typeStr : "COBBLESTONE",
                rs.getInt("tier"),
                rs.getString("world"),
                rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"),
                rs.getFloat("yaw"), rs.getFloat("pitch"),
                rs.getString("fuel"), rs.getLong("fuel_end"),
                rs.getString("upgrade1"), rs.getString("upgrade2"),
                rs.getString("skin"), rs.getString("shipping_id"), rs.getDouble("shipping_coins"),
                stId, stWorld, stX, stY, stZ,
                rs.getLong("last_action"), rs.getInt("last_was_place") == 1,
                rs.getInt("harvested"), rs.getInt("xp"),
                customId,
                invRaw, stRaw,
                rs.getLong("state_revision"),
                rs.getLong("fractional_progress"),
                rs.getString("drop_remainders")
        );
    }

    public boolean importTombstones(Collection<TombstoneRecord> tombstones) {
        if (tombstones == null || tombstones.isEmpty()) return true;
        Connection conn = null;
        try {
            conn = borrowConnection();
            if (conn == null) return false;
            boolean isMySQL = isMySQL(conn);
            String sql = isMySQL
                    ? "INSERT IGNORE INTO minion_tombstones (minion_id, operation_id, deleted_revision, deleted_at) VALUES (?,?,?,?)"
                    : "INSERT OR IGNORE INTO minion_tombstones (minion_id, operation_id, deleted_revision, deleted_at) VALUES (?,?,?,?)";
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (TombstoneRecord rec : tombstones) {
                    if (rec == null || rec.minionId() == null) continue;
                    ps.setString(1, rec.minionId().toString());
                    ps.setString(2, rec.operationId() != null ? rec.operationId() : "MIGRATED");
                    ps.setLong(3, rec.deletedRevision());
                    ps.setLong(4, rec.deletedAt());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            conn.commit();
            conn.setAutoCommit(true);
            return true;
        } catch (SQLException e) {
            logSevere("Failed to import tombstones during migration!", e);
            executeRollbackSafely(conn);
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    public boolean importPendingOperations(Collection<PendingOperation> ops) {
        if (ops == null || ops.isEmpty()) return true;
        try {
            for (PendingOperation op : ops) {
                if (op != null) {
                    recordPendingOperation(op);
                }
            }
            return true;
        } catch (SQLException e) {
            logSevere("Failed to import pending operations during migration!", e);
            return false;
        }
    }

    public void close() {
        synchronized (this) {
            if (this.dataSource != null) {
                try {
                    this.dataSource.close();
                } catch (Throwable ignored) {}
                this.dataSource = null;
            }
            if (this.connection != null) {
                try {
                    this.connection.close();
                } catch (SQLException ignored) {}
                this.connection = null;
            }
        }
    }
}
