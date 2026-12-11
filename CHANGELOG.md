# Changelog

All notable changes to **MinionX** are documented in this file.

---

## [1.0.5] - 2026-12-11

### Grounded Overview for Buyers & Server Owners
> **MinionX v1.0.5** upgrades minion animations, sounds, and particle effects for every archetype (Mining, Foraging, Farming, and Combat), adds a drooping idle posture when minions pause, eliminates wasted animation work in empty chunks, introduces a visual 54-slot Ideal Layout Blueprint GUI with accurate crop/tree layouts (`1×1` custom mini-trees, `7`-water/`18`-cane Sugar Cane plots, checkerboard Pumpkin/Melon & Cactus plots, and `3`-high Cocoa pillars), adds built-in default heads for Amethyst & Cocoa Beans, and fixes startup quarantine false-positives on completed coin payouts.

---

### Added
* **Visual 54-Slot Ideal Layout Blueprint GUI:** Clicking the Ideal Layout torch (Slot 3) opens an interactive top-down `5×5`, `7×7`, or `9×9` blueprint canvas with `North / Center / South` camera panning (keeping the minion center tile anchored in view), storage chest placement & `Y+1` lid clearance notes, and dynamic layout/lore generation so custom Creator Studio minions automatically display matching blueprints.
* **Cocoa Beans Minion, Amethyst & Cocoa Default Heads & Enchanted Compaction:** Added the `cocoa_beans` minion (building missing 3-block-high Jungle Log pillars on layout anchor spots, honoring player-built Jungle Logs, planting pods strictly inside the working boundary, and cycling `COCOA` in Creator Studio) alongside a `160x COCOA_BEANS` Enchanted Cocoa Bean compaction recipe in `recipes.yml`, plus built-in heads for both `cocoa_beans` and `amethyst` (including automatic head fallback when updating existing servers with older `minions.yml` files).
* **Unified `mushroom` Minion:** Consolidated `red_mushroom` and `brown_mushroom` into a single `mushroom` minion that works at any light level on Podzol, Mycelium, Dirt, Grass Block, or Coarse Dirt (with daylight physics protection) and alternates Red and Brown Mushroom harvests `50/50` (`1x` per harvest) both online and offline.
* **Archetype-Specific Animations, Sounds & Particles:** Combat minions now perform weapon slash sweeps with sweep/crit effects instead of stone-breaking sounds and spawn mobs with soft puff particles; Foraging minions play clean wood/sapling effects; Farming minions play till, crop harvest, and crop growth sprinkle animations.
* **Target Head Tilt & Sleeping Idle Posture:** Active minions tilt their heads down naturally toward ground targets during work cycles, and cleanly enter a drooping head posture when `FULL`, blocked (`NO SPACE`), or paused under global Quarantine (updating only when state changes, with zero extra packets while sleeping).
* **New Wiki Reference Hub & Crash Recovery Guides:** Added a dedicated **Commands, Permissions & Placeholders** reference page, added real-world `/minion claim` overflow and `/minion recover` crash audit scenarios, expanded the buyer-friendly YAML / SQLite / MySQL setup guide, and simplified GitBook header branding (`MinionX`).

### Changed
* **1×1 Custom Compact Mini-Trees & Full Tree/Leaf Felling:** Foraging minions (`oak`, `birch`, `spruce`, `dark_oak`, `acacia`, `jungle`) plant saplings strictly matching the `8 / 12 / 24` anchor blueprint (`5×5 / 7×7 / 9×9`), grow deterministic 4-log `1×1` species-styled custom mini-trees (no overflowing canopies), complete full planting and growth setup before chopping (`4` logs per harvest online and offline), and harvest whole trees—bridging upper branches and cleaning non-persistent canopy leaves so zero floating logs or leaves remain while sparing neighboring trees and player-placed persistent foliage.
* **Balanced Farming Yields, Player-Built Platforms & Blueprint Parity:**
  * Updated default per-harvest drops across configs and offline simulation (`melon`: `5` slices, `sugar_cane`: `3`, `cactus`: `3`, `pumpkin`: `1`, `nether_wart`: `2.5` avg via `2` @ `100%` + `1` @ `50%`, `carrot`: `3`, `potato`: `3` + `2%` Poisonous Potato, `cocoa_beans`: `3`).
  * Removed `(2, 2)` water pocket cutouts from normal soil crops and stem crops; players build platforms, minions keep farmland hydrated (`moisture 7`) and protected against reverting to dirt, wait for all clear plants to mature before starting harvests, and leave ground clutter (`SHORT_GRASS`, snow, rails, torches) untouched.
  * **Pumpkin & Melon:** Strictly alternate checkerboard stem slots and untilled dirt fruit pads (`STEM_SLOT` / `FRUIT_SLOT`) with physics-backed fruit breaking.
  * **Sugar Cane & Cactus:** Sugar Cane requires adjacent `WATER` on Dirt/Grass/Sand/Red Sand and uses the `7`-water/`18`-cane `5×5` Ideal Layout (including water directly underneath `(0, 0)`, scaling cleanly to `7×7` and `9×9`); Cactus uses minion-relative checkerboard parity (fixing world/negative coordinate drift) and orthogonal air-gap checks; both grow every valid stalk to `3` blocks tall during setup before alternating upper-stalk harvest/regrowth.
  * **Cocoa Beans:** Builds missing `3`-high (`Y..Y+2`) Jungle Log pillars, matures all planted pods before starting steady-state harvests, and prevents outer logs from placing pods beyond the minion's working boundary.
* **Storage Chest, Double Chest & Barrel Clearance Protection:** Tree generation predicates, crop placement/growth handlers, and miner replacement checks exclude minion-occupied columns, utility/decoration blocks (`TORCH`, `RAIL`, signs, redstone, carpets, buttons), linked storage chests (`DoubleChest` halves included), and the `Y+1` lid clearance block above non-Barrel containers.
* **Cleaner Chat Prefix & Unified `messages.yml` Layout:** Refreshed the default chat prefix in `messages.yml` to a bracketless gold/aqua `MINIONX |` format, removed the redundant `messages:` duplicate block from `config.yml` and duplicate root `prefix:` key from `messages.yml` (keeping automatic fallback for legacy configs), and corrected the `/minion give <player> <fuel_id>` command hint in `fuels.yml`.
* **Enforced `settings.max-working-radius` Setting:** Wired `settings.max-working-radius` (`2`–`4`, default `4`) into minion expansion clamping, region checks, and the Ideal Layout view so lowering the maximum working radius in `config.yml` actively caps expander growth (`5x5`, `7x7`, or `9x9`).
* **Unobserved Chunk Animation Skipping & Rate Limiting:** Distance checks (`24` blocks) now run *before* rotation, pose changes, sound lookups, and particle spawning—skipping all animation work when no players are nearby—while combat sweep and crop sprinkle effects include a lightweight per-minion cooldown (`10` ticks).
* **Cross-Version Sound & Particle Caching (`1.20.4 – 1.21+`):** Resolves and caches all animation sounds and particles once on server startup so missing or version-shifted entries are silently skipped with zero runtime errors.

### Fixed
* **False Startup Quarantine & Console Spam on Completed Payouts:** Resolved a startup/world-load issue where already-confirmed coin payout audit records triggered false quarantine warnings and stopped healthy minions from loading. Completed payout records stay safely preserved in storage while only genuinely unresolved operations quarantine affected minions (logged once per minion).
* **`messages.yml` Routing, Consistent Chat Prefix & Single-Item Upgrade Fixes:** Unified chat prefix formatting (`messages.prefix` and `%prefix%` placeholder support without double-prefixing) across minion GUIs, commands, placement, interaction, protection, and storage notifications; fixed GUI collection, upgrade, co-op pickup, island access, linked-chest break, hologram obstructed/no-mobs statuses, dialogue formatting, and dialogue duration reading `config.yml` directly instead of `messages.yml`; fixed single-item upgrade failures showing the generic `not-enough-resources` text instead of `not-enough-items` (`%cost%x %material%`); aligned visual toggle lookup order with `settings.enable-*`; and unified default `max-offline-hours` (`168`).
* **Double-Sound & Toggle Bypass Fixes:** Fixed tree chopping playing both stone and wood break sounds, and routed wood chopping and hoe tilling audio cleanly through the `settings.enable-sounds` toggle and `24`-block player culling check.
* **Rapid Swing Reset Overlap & Rotation `NaN` Fix:** Added per-minion swing tracking so rapid high-tier minions no longer have their arm reset prematurely mid-swing, fixed wraparound angle comparisons across `-180°/+180°`, and prevented invalid rotation math when a mob stands directly on top of a minion.

---

## [1.0.4] - 2026-11-30

### Grounded Overview for Buyers & Server Owners
> **MinionX v1.0.4** is a database reliability, economy ledger, and engine stability update for **Paper / Purpur 1.20.4 – 1.21+** (Java 17+). It adds live storage migration (`/minion migrate`) and backups (`/minion backup`), pooled MySQL (`HikariCP 5.1.0` + `mysql-connector-j 8.4.0`) and SQLite WAL hardening with Schema v4 parity, pre-payout snapshot synchronization across YAML/SQLite/MySQL to stop `"Failed to secure payout ledger. Payout aborted."` errors, smart auto-wake recovery for `FULL` minions, relocated `storage-layouts` inside `storages.yml`, duplicate `"Minion Minion"` title fixes, `mcMMO` XP integration, and consolidated 4-pillar GitBook documentation.

---

### Added
* **Live Storage Migration & Backups (`/minion migrate` & `/minion backup`):** Added `/minion migrate <yaml|sqlite|mysql> confirm` to migrate placed minions, tombstones, pending storage purges, and player limits between YAML, SQLite, and MySQL, plus `/minion backup` for SQLite `VACUUM INTO` and YAML archive snapshots (with a safety guard for external MySQL backups).
* **Schema v4 Parity (`DatabaseStorage`):** Added `minion_player_limits` (auto-importing legacy `data/player_limits.yml` on first SQL initialization) and `minion_pending_storage_purges` tables across SQLite and MySQL.
* **Integrations & Permissions:** Added **mcMMO** skill XP support (`SkillHook`), declared `softdepend` entries in `plugin.yml` for `RoyaleEconomy`, `LuckPerms`, `mcMMO`, `Oraxen`, and `Nexo`, and registered `minionx.quarantine.bypass`.
* **Vault Provider & Paired Storage Docs:** Added a paired custom storage chest + custom layout example (`emerald_vault` `capacity: 5` + `layouts: 5: [4, 10, 13, 16, 22]`) in `storages.yml` and documented **Vault** `ServicesManager` registration behavior for economy plugins (EssentialsX, CMI, CoinsEngine, RoyaleEconomy) in `docs/wiki/`.

### Changed
* **SQLite & MySQL Connection Pooling:** Added `HikariCP` (`5.1.0`) and `mysql-connector-j` (`8.4.0`) via Paper's runtime `libraries:` loader; configured SQLite WAL mode (`PRAGMA journal_mode=WAL`, `synchronous=NORMAL`, `busy_timeout=5000`), `storage.sqlite.file` path resolution, pooled MySQL settings (`maximum-pool-size`, `minimum-idle`, `connection-timeout-ms`, `use-ssl`, UTF-8), MariaDB/MySQL-compatible upserts, and joined bulk chunk/world loading.
* **Moved `storage-layouts` to `storages.yml`:** Relocated `storage-layouts` (`use-custom-layouts` and `layouts:`) out of `config.yml` into `storages.yml` with a `0–26` visual slot index guide, `layouts.<capacity>` / direct `<capacity>` path resolution, strict unique-bounds validation, and `MinionStorageRegistry` section guards.
* **Async Command Offloading & `/minion reload`:** Moved `/minion claim`, `/minion recover list`, and `/minion killall` storage queries/purges off the main thread, added per-player `/minion claim` concurrency locking, and updated `/minion reload` to refresh quarantine state and loaded minion visuals.
* **Runtime Auto-Quarantine Isolation:** Separated the runtime circuit breaker (`3` consecutive storage failures) from the manual `config.yml` `quarantine-mode` flag so automatic recovery flushes queued mutations cleanly without rewriting `config.yml`.
* **Closed-Source Release & Docs Consolidation:** Disabled background GitHub polling in `UpdateChecker` (`update-checker.enabled: false` by default, referencing BuiltByBit Updates) and consolidated `docs/wiki/` into a 4-pillar GitBook guide (`Getting Started`, `Core Systems & Customization`, `Operations & Integrations`, `Reference & Developers`).

### Fixed
* **Payout Ledger Pre-Sync Across YAML, SQLite & MySQL (`MinionStorage`, `Minion`, `MinionGUIListener`):** Added `syncPrePayoutAndReserveAtomic(...)` so un-flushed pre-payout minion snapshots are synced atomically into `minions_data.yml`, SQLite, or MySQL immediately before `reservePayoutAtomic(...)`, eliminating `"Failed to secure payout ledger. Payout aborted."` failures between 5-minute auto-save intervals and keeping live memory `stateRevision` aligned across confirmations and rollbacks.
* **Economy Availability Guard (`EconomyHook`):** Guarded shipping/hopper Vault payouts behind `EconomyHook.hasEconomy()` availability checks.
* **Smart `FULL` Minion Wake/Resume (`Minion` & `MinionStorageListener`):** Linking an external storage chest, upgrading minion tier, equipping `COMPACTOR`/`SUPER_COMPACTOR`/`AUTO_SMELTER` upgrades (which immediately compact existing inventory items), equipping an `AUTO_SELLER` shipping hopper, or withdrawing items from a linked chest now re-evaluates capacity and resumes working automatically, while speed-only upgrades keep `FULL` without hologram flicker.
* **`"Minion Minion"` Title Deduplication:** Wired `ColorUtil.formatMinionTitle(...)` across `MinionStorageListener`, `MinionCommand`, and `OperatorGUI` to prevent `"Ruby Minion Minion"` duplicate titles when linking/unlinking storage chests and in `/minion give`, `/minion list`, and Operator tier menus.
* **Custom Item & Chest Linking Fixes:** Tightened custom item protection matching and ensured auto-linked chests on placement are recorded before the initial storage mutation.

---

## [1.0.3] - 2026-11-01

### Grounded Overview for Buyers & Server Owners
> **MinionX v1.0.3** introduces native island claim protection and team access integration for **SuperiorSkyblock2**, along with critical security, compatibility, and performance overhauls across all supported soft dependencies (**Vault**, **PlaceholderAPI**, **Geyser-Spigot**, **floodgate**, **MythicMobs**, **AuraSkills**, **EcoSkills**, **EcoCollections**, **ItemsAdder**, **MMOItems**, **EcoItems**, **BentoBox**, **Towny**, **Lands**, and **GriefPrevention**).
>
> On servers running SuperiorSkyblock2 or BentoBox, minion placement is now strictly checked against island boundaries, preventing non-members from placing minions on other players' islands and closing void/wilderness placement exploits. Towny integration has been re-engineered using canonical `PlayerCacheUtil` permissions, fixing a startup failure where Towny silently disabled itself.
>
> Across all non-protection soft dependencies, Vault integration now supports canonical `OfflinePlayer` parameter signatures, eliminating silent transaction failures on strict economy providers. A native `PlaceholderExpansion` registers `%minionx_...%` placeholders with PlaceholderAPI for scoreboards, tab lists, and chat. Cross-platform Bedrock detection supports modern Floodgate 2.0+ (`isFloodgatePlayer`) and standalone `GeyserApi`. Combat minions support modern MythicMobs v5 (`MythicBukkit.inst().getAPIHelper()`) and legacy v4, and all hook lookups utilize zero-allocation cached reflection handles refreshed on startup and reload.

---

### Key Highlights & Technical Changes

#### 1. Native SuperiorSkyblock2 Claim Protection (`ProtectionHookManager`)
- **Reflective Island Lookup**: Added reflective island boundary and membership checking via `SuperiorSkyblockAPI.getIslandAt(location)`.
- **Placement Enforcement**: Prevents non-members from placing minions on SuperiorSkyblock2 islands (`ProtectionHookManager.canPlaceMinion`).
- **SkyBlock Wilderness Guarding**: Integrates with SuperiorSkyblock's `GridManager.isIslandsWorld(World)` to prevent players from placing minions outside islands in designated SkyBlock worlds.
- **Team Access & Co-op Support**: In `security.access-mode: TEAM_ACCESS`, queries `Island.isMember(SuperiorPlayer)` and `Island.isCoop(SuperiorPlayer)` to allow island team members to open minion GUIs and deposit fuel (`ProtectionHookManager.canAccessMinion`).
- **Co-op Dismantle Security**: Prevents teammates and visitors from picking up minions unless `security.allow-team-pickup: true` or `security.access-mode: FULL_COOP` is explicitly enabled.
- **Fail-Safe Reflection & Clean Reloads**: Automatically detects SuperiorSkyblock2 and gracefully falls back to default Bukkit protections if absent. Nulls cached reflection handles on disable to prevent ClassLoader leaks across server reloads.

#### 2. Protection Soft-Dependency Overhaul & Bug Fixes
- **Towny Runtime Activation (`PlayerCacheUtil`)**: Resolved a critical issue where `TownBlock.canPlayerBuild` failed with `NoSuchMethodException` on startup. Implemented Towny's canonical `PlayerCacheUtil.getCachePermission` targeting `ActionType.BUILD` for placement and `ActionType.SWITCH` for GUI container access.
- **BentoBox Wilderness Guarding (`IWM`)**: Hooked BentoBox's `IslandWorldManager.inWorld(World)`. In BentoBox island worlds where no island exists (`isPresent() == false`), placement is now vetoed to prevent void/wilderness minion exploits.
- **BentoBox Co-op & Trusted Access**: Extended island membership checks to inspect `Island.getMembers()`, allowing players with Coop (rank 100) or Trusted (rank 200) status to place minions and access GUI menus under `TEAM_ACCESS`.
- **Lands 6.x/7.x Trust Resolution**: Added modern Lands compatibility for `Area.isTrusted(UUID)` alongside legacy `canBuild`/`canAccess`, ensuring continuous protection across all Lands release generations.
- **Pure Negative-Guard Veto Chain**: Converted `canPlaceMinion` across all 5 providers into a non-short-circuiting veto chain. A plugin only vetoes when an unauthorized action is detected in its domain; authorized actions continue through remaining providers to verify overlapping regions before permitting placement.

#### 3. Soft-Dependencies Audit & Cross-Version Hardening
- **Vault Economy Method Resolution (`EconomyHook`)**: Resolved parameter signature mismatch where `EconomyHook` was querying `Player.class`, whereas Vault's `net.milkbowl.vault.economy.Economy` declares `OfflinePlayer.class`. Implemented tiered parameter lookup (`OfflinePlayer` -> `Player` -> `String`) and cached reflection handles, eliminating `NoSuchMethodException` and silent transaction failures.
- **Native PlaceholderAPI Expansion (`MinionXPlaceholderExpansion`)**: Registered native `minionx` expansion with PlaceholderAPI exposing `%minionx_placed%`, `%minionx_limit%`, `%minionx_available%`, `%minionx_bonus%`, and `%minionx_quarantine_status%` for external scoreboards, TAB, chat, and menus.
- **Cached PlaceholderAPI Reflection (`PlaceholderUtil`)**: Cached `PlaceholderAPI.setPlaceholders` reflection calls to eliminate per-string classloader contention and heap allocation during high-frequency parsing.
- **Cross-Platform Bedrock Detection (`GeyserHook`)**: Updated Floodgate API reflection to target canonical Floodgate 2.0+ `isFloodgatePlayer(UUID)` with fallback to legacy `isFloodgateId(UUID)`. Integrated `org.geysermc.geyser.api.GeyserApi.api().isBedrockPlayer(UUID)` for standalone Geyser-Spigot instances.
- **Combat Mob Spawning Resilience (`MythicMobsHook`)**: Added modern MythicMobs v5 resolution via `MythicBukkit.inst().getAPIHelper().spawnMythicMob(String, Location)` returning Bukkit `Entity` directly, with fallbacks to `MythicBukkit.get().getMobManager()` and legacy MythicMobs v4 (`MythicMobs.inst().getAPIHelper()`).
- **Skills Hook Caching & AureliumSkills Fallback (`SkillHook`)**: Cached reflection handles for AuraSkills and EcoSkills. Added fallback support for legacy AureliumSkills (`com.archyx.aureliumskills.api.AureliumSkillsApi`) and server null guards.
- **Custom Item Reverse Identification (`CustomItemHook`)**: Added cached reflection handles and reverse item detection (`isCustomItem` / `identifyCustomItem`) for ItemsAdder, MMOItems, and EcoItems.
- **Lifecycle Hook Refreshing (`MinionX` & `MinionCommand`)**: Wired all hook detection logic into `MinionX.onEnable()` and `/minion reload` (`checkHooks()`), ensuring dynamic plugin reloads and late-loading dependencies are detected without restarting the server.

#### 4. Zero-Allocation Reflection Optimization (`CollectionsHook` & `ProtectionHookManager`)
- **Collections Hook Caching**: Cached reflective method handles for EcoCollections (`EcoCollectionsAPI.addProgress`) and SuperiorSkyblock2 (`SuperiorSkyblockAPI.getPlayer`, `SuperiorPlayer.getIsland`, `Island.handleBlockBreak`) during plugin initialization.
- **Eliminated Per-Harvest Lookups**: Replaced per-tick `Class.forName` and `Class.getMethod` lookups on minion harvests with static cached invocations, removing JVM classloader synchronization overhead and heap allocations during mass minion operation.
- **Cached Parameter Types**: Cached `getPlayer` UUID/Player signature flags to eliminate repeated `Method.getParameterTypes()` array cloning on minion access and placement checks.

#### 5. Backwards Compatibility Delegate (`IslandHookManager`)
- Added `canPickupMinion(Player player, Minion minion)` delegating to `ProtectionHookManager` to maintain binary and source compatibility for external addons referencing `IslandHookManager`.

#### 6. Native WorldGuard 7.x Region Protection & Perimeter Guarding
- **WorldGuard 7.x Integration (`Flags.BUILD` & `Flags.INTERACT`)**: Added reflective WorldGuard 7.x support checking `RegionQuery.testState(...)` for `Flags.BUILD` during minion placement and `Flags.INTERACT` during GUI container access. Protects server spawns, warzones, and admin regions.
- **Minion Operational Area Guarding**: Upgraded `ProtectionHookManager.canPlaceMinion(player, location, radius)` to evaluate both the center placement block and the 8 boundary points of the minion's working area (default 5x5, radius 2). Prevents players from placing minions near claim edges to exploit neighboring claims or wilderness.
- **Admin & Bypass Permissions**: Respects `minionx.admin`, `minionx.bypass.protection`, and `worldguard.region.bypass.*` to allow server operators to manage minions globally.
- **Native Custom Item Pricing (`PriceRegistry`)**: Integrated `CustomItemHook.identifyCustomItem(item)` directly into `PriceRegistry.getPrice(ItemStack item)`, allowing ItemsAdder, MMOItems, and EcoItems custom items to match configured prices by their native plugin namespaced ID.

#### 7. Compiler Warnings Remediation & Tooling Configuration
- **Clean `-Xlint:all` Compilation (0 Warnings)**:
  - Fixed Paper 1.20+ `getDescription()` deprecation in `MinionXPlaceholderExpansion.java` using `getPluginMeta().getVersion()` with backwards-compatible fallback.
  - Eliminated unchecked raw cast warnings in `ProtectionHookManager.java` for Towny `ActionType` by invoking `valueOf` dynamically via reflection.
- **Git Line-Ending Normalization (`.gitattributes`)**: Added root `.gitattributes` file to standardize LF normalization on text sources and binary handling on `.jar` files, eliminating Windows Git conversion warnings.

#### 8. Final Dependencies Audit & Redundant Code Cleanup
- **Expander Upgrade Boundary Guarding (`MinionGUIListener`)**: Equipping a Minion Expander dynamically calculates the prospective working radius (`2 + expansion`) and verifies that the enlarged perimeter does not encroach into an unauthorized claim or region via `ProtectionHookManager.canPlaceMinion`.
- **Minion Storage Linking Authorization (`MinionStorageListener`)**: Placing a custom Minion Storage chest adjacent to a minion now verifies `ProtectionHookManager.canAccessMinion(player, targetMinion)` before linking, preventing unauthorized players from linking chests to other players' minions.
- **Redundant Code Removal (`EconomyHook` & `ProtectionHookManager`)**: Removed dead `royaleEconomyDirect` field in `EconomyHook` and removed unreferenced static field `ssApiClass` in `ProtectionHookManager`.
- **Direct Hook Invocation (`MinionInteractListener`)**: Replaced internal legacy `IslandHookManager` delegation with direct `ProtectionHookManager.canAccessMinion` call while retaining `IslandHookManager` for external compatibility.
- **Multi-Variant Custom Item Price Matching (`PriceRegistry`)**: Enhanced `getPrice(ItemStack)` to check full namespaced IDs (`itemsadder:custom_ores:ruby`), plugin-trimmed IDs (`custom_ores:ruby`), and short IDs (`ruby`).

#### 9. Public Developer API Expansion & Javadoc Remediation
- **Public API Surface Hardening (`MinionXAPI`)**: Added `getMinion(UUID)`, `createMinionItem(typeOrId, tier)`, `createMinionItem(MinionType, tier)`, `isMinionItem(ItemStack)`, `registerCustomStorage(CustomMinionStorage)`, `registerCustomSkin(MinionSkin)`, and `isQuarantined()`.
- **Bulletproof Minion Item Check (`MinionItemFactory`)**: Wrapped PDC item metadata retrieval in `isMinionItem(ItemStack)` with defensive null/exception handling to eliminate potential NPEs when evaluated against mock or unloaded item instances.
- **Doclint & HTML Entity Remediation (`MinionSkin`)**: Corrected bare ampersand entity in `MinionSkin.java` class Javadoc, achieving clean `javadoc -Xdoclint:all` compilation without fatal errors.
- **Comprehensive API Tests (`DeveloperApiTest`)**: Added 3 unit tests verifying item generation, identification, UUID lookups, and dynamic registrations.

---

#### 10. 3-Phase Verification & Remediation (Core, Protection, API/GUI)
- **Phase 1: Core Engine & Data Integrity**:
  - **Cross-Java Compatibility**: Replaced Java 21-only `Math.clamp` calls across 15 classes with `Math.max(min, Math.min(max, val))`, guaranteeing compile and runtime compatibility across Java 17, 21, and future LTS releases.
  - **Configurable Offline Catchup Cap**: Added `settings.max-offline-hours: 168` (7 days default) in `config.yml` with `-1` unlimited support, `0` disabled toggle, and `minionx.offline.unlimited` permission bypass.
  - **Quarantine Auto-Recovery**: Added optional `settings.quarantine-auto-recovery` (disabled by default) with configurable ping interval (default 60s) and automatic lifting of storage quarantine once database connectivity is restored.
- **Phase 2: External Ecosystem & Multi-Region Protection**:
  - **WorldGuard 7.x Instance Handle**: Corrected static instance passing in `ProtectionHookManager.java` for `wrapPlayer(Player)`.
  - **9-Point Perimeter Area Verification**: Wired minion placement to validate all 8 perimeter boundary blocks of the minion's working radius (in addition to the center block), completely preventing border griefing into neighboring claims.
  - **Expanded Custom Item Ecosystem**: Added reflection hooks for Oraxen (`oraxen:item_id`) and Nexo (`nexo:item_id`) with safe fallbacks alongside ItemsAdder, MMOItems, and EcoItems.
  - **Vault Economy Test Coverage**: Created comprehensive `EconomyHookTest` verifying deposit results, balance lookups, and transaction failures.
- **Phase 3: Developer API, In-Game Tooling & Release**:
  - **GUI Anti-Dupe Click Debounce**: Added a 75ms click debounce in `MinionGUIListener.java` and `OperatorGUIListener.java` to prevent autoclicker/packet spam duplication exploits.
  - **Custom Events Contract Verification**: Added `CustomEventsTest` verifying all 8 custom events (`MinionPlaceEvent`, `MinionPickupEvent`, `MinionHarvestEvent`, `MinionUpgradeEvent`, `MinionStorageLinkEvent`, `MinionQuarantineEvent`, `MinionFuelConsumeEvent`, and `MinionCollectionEvent`).
  - **Javadoc Doclint Remediation**: Fixed bare ampersands and unescaped HTML entities in Javadoc across `MinionTickTask.java`, `PlayerLimitManager.java`, `UpgradeCreatorGUI.java`, `GeyserHook.java`, `SkillHook.java`, and `ColorUtil.java`, achieving 100% clean `javadoc -Xdoclint:all,-missing` compilation.

#### 11. In-Game Creator Studio Audit & Configurable Multi-Item Tier Upgrades
- **Configurable Multi-Item Tier Upgrades (`UpgradeRequirement` & `UpgradeCostHelper`)**: Introduced `UpgradeRequirement` allowing server administrators to configure multiple distinct item requirements per minion tier upgrade in `minions.yml` and `tiers.yml` with custom display names, quantities, custom model data, and PersistentDataContainer keys.
- **Interactive Upgrade Checklist GUI (`MinionGUI` & `MinionGUIListener`)**: Dynamic multi-item checklist in next-tier and quick-upgrade icons showing item name, required count, and real-time inventory count with colorized status (`§a✔ Have: X/Y` / `§c✘ Have: X/Y`), missing items breakdown upon failed upgrade, and atomic multi-item inventory consumption.
- **In-Game Creator Studio Security & Polish (`MinionCreatorListener`)**: Added 75ms click debouncing across all creator studios, replaced unbounded chat input maps with 60-second expiring `PromptSession` handlers, supported chat cancellation without reopen, and unblocked player inventory navigation (`slot >= 54`).
- **Defensive ID Sanitization & Numeric Bounding**: Standardized regex `[^a-z0-9_-]+` ID sanitization across all creator sessions (`MinionCreatorSession`, `MinionSkinCreatorSession`, `MinionStorageCreatorSession`, `FuelCreatorSession`, `UpgradeCreatorSession`), enforced 32-character caps, bounded fuel speed buff multipliers to `[0.01, 10.0]`, and capped tier additions to max tier 54 in `TierEditorListener`.
- **Live Armor Stand Refresh (`MinionManager.refreshMinionVisuals`)**: Automatically refreshes armor stand equipment and text holograms for all loaded active minions across all worlds when creator studio modifications are saved.
- **Dual-Mode Head Texture Resolution (`MinionCreatorGUI` & `MinionSkinCreatorGUI`)**: Distinguishes Base64 skin payloads from Minecraft usernames (`^[a-zA-Z0-9_]{3,16}$`) using `SkullUtil.applySkin(meta, value)` for textures and `setOwningPlayer` for player names.
- **Defensive Directory Creation (`MinionTier`, `MinionRegistry`, `FuelRegistry`)**: Added `file.getParentFile().mkdirs()` checks ensuring clean first-time directory creation when saving custom definitions.
- **Zero Unnecessary Files**: Removed legacy `.bak` files and Python bytecode caches.

#### 12. Fuels & Upgrades Subsystem Audit, Dynamic Item Spreading & Multi-Drop Upgrades
- **Offline Fuel Segmentation Fix (AUD-F01 & AUD-F02)**: Resolved critical logic condition in `OfflineCalculator.java` where temporary fuel burning out while offline was skipped because `isFuelActive()` evaluated to false at calculation time. The calculation now segments offline downtime into two phases: active fuel boost period (Segment 1) up to `fuelEnd`, followed by baseline minion speed (Segment 2), deactivating the expired fuel cleanly.
- **Expander Boundary Claim Guarding (AUD-U01)**: Added claim perimeter check to shift-clicking Minion Expanders in `MinionGUIListener.java` (`ProtectionHookManager.canPlaceMinion(player, loc, 2 + expansion)`), preventing unauthorized enlargement into protected land.
- **Dynamic Configurable Item Spreading (AUD-U02 & AUD-U03)**: Decoupled hardcoded diamond spreading logic in `MinionTickTask.java` and `OfflineCalculator.java`. Any item can now be configured as a spreading drop with custom material, amount, chance, display name, and custom model data. Registered default `potato_spreading` upgrade (10% chance for Potato drop).
- **Multi-Drop Bonus Generator Upgrades (`BONUS_DROPS`)**: Introduced `BONUS_DROPS` behavior supporting multiple distinct items per upgrade, each with individual probability chances, amounts, custom display names, custom model data, and external plugin hook IDs. Added default showcase `bountiful_potato` (`Bountiful Potato`: 25% Potato, 10% Poisonous Potato, 5% Baked Potato x2).
- **Duplicate Unique Upgrade Prevention (AUD-U04)**: Blocked equipping duplicate unique non-stackable upgrades (e.g. 2x Super Compactor or 2x Auto-Smelter) across both slot-click and shift-click interactions in `MinionGUIListener.java`.
- **Defensive Directory Creation (AUD-U05)**: Added `file.getParentFile().mkdirs()` in `UpgradeRegistry.saveCustomUpgrade()` to prevent `FileNotFoundException` when saving new upgrades on fresh servers.
- **Synchronized Offline Simulation**: Remainder channels (`bonus_<material>_<chance>`) accurately track fractional yields across offline catchup cycles, maintaining identical item generation ratios between online ticking and offline catchup.

#### 13. Multi-Behavior Upgrade Architecture & Modular In-Game Studio
- **Composite Multi-Behavior Capabilities (`CustomUpgrade`)**: Upgraded `CustomUpgrade` from single-behavior to composite `Set<UpgradeBehavior>` capabilities. An upgrade can now simultaneously combine multiple characteristics (e.g. `AUTO_SMELTER`, `SPEED_BUFF`, `EXPANDER`, `ITEM_SPREADING`, and `AUTO_SELLER`) executing in parallel across both online ticking and offline catchup simulation.
- **Unified Multi-Item Spreading Engine**: Eliminated redundant `DIAMOND_SPREADING` and `BONUS_DROPS` enums in favor of a single unified `ITEM_SPREADING` schema. Spreading upgrades can define multiple distinct bonus items with individual materials, quantities, probabilities, display names, custom model data, and external hook IDs.
- **In-Game Upgrade Creator Studio Overhaul (`UpgradeCreatorGUI`)**: Redesigned the 54-slot upgrade studio into a modular capability dashboard:
  - Row 1 features dedicated controls for Auto-Smelter toggle, 3-state Compactor mode cycle (`NONE` / `STANDARD` / `SUPER`), Speed Buff (+/- 5%), Area Expansion (+/- 1 block), and Auto-Seller (+/- 5%).
  - Rows 2–3 feature an interactive Multi-Item Spreading Shelf (Slots 20–24) supporting direct cursor item setting, chance tuning, quantity tuning, drop deletion via [Q], and adding new items via Slot 25.
- **Concurrency Barrier Precedence (`MinionStorage`)**: Guaranteed that `barrierMinions.remove(minionId)` runs before completing the barrier `CompletableFuture`, eliminating race conditions when awaiting barrier task completion.

#### 14. Configuration Files Audit, Discrepancy Remediation, & Bundled Template
- **Compactor Recipes Dynamic Loader Fix (`MinionX.java`)**: Resolved an issue where `compactor-recipes:` in `recipes.yml` was bypassed during startup; `MinionX.loadRegistries()` now invokes `CompressionManager.loadCompactorRecipes(compSec)`.
- **Target Aliases in Minion Definitions (`MinionRegistry.java`)**: Added resolution support for `target-crop`, `target-log`, and `target-sapling` configuration keys, aligning runtime parsing with the documented YAML schema.
- **Default Storage Template Resource (`src/main/resources/storages.yml`)**: Bundled a fully documented `storages.yml` default template containing standard storage chests (`small_storage`, `medium_storage`, `large_storage`, `max_storage`), loaded automatically when storage chests are enabled.
- **Message Fallback Parity (`config.yml`)**: Added missing fuel messages (`fuel-burned-out`, `fuel-extended`, `cannot-stack-permanent-fuel`) to the fallback messages section in `config.yml`.
- **Windows File System Lock Recovery (`MinionStorage.java`)**: Added fallback file copy/delete when atomic moves on Windows encounter transient destination file locks.
- **Automated Configuration Audit Test Suite (`ConfigAuditAndRemediationTest.java`)**: Added 8 automated tests validating YAML syntax, compactor recipes, target aliases, storage registries, message parity, upgrade schema, and fuels across all resources.

#### 15. In-Game Creator Metadata Preservation, Unified Head Engine, & %tier_roman% Fixes
- **Placeholder Formatting (`MinionGUI.java` & `PlaceholderUtil.java`)**:
  - Resolved an issue where the central minion head item in `MinionGUI` rendered `%tier_roman%` literally on the GUI stat lore.
  - Added full replacement support for `%tier%`, `%tier_roman%`, `%minion_tier%`, and `%minion_tier_roman%` in `MinionGUI.java` and `PlaceholderUtil.java`.
- **Unified Head Skin Engine (`SkullUtil.java`)**:
  - Implemented centralized `SkullUtil` handling skull texture extraction and skin application across minion armor stands, GUI menus, items, and in-game creator studios.
  - Supports Base64 texture payloads, direct Mojang skin URLs (`textures.minecraft.net/texture/...`), 64-character hex skin hashes, player usernames (`^[a-zA-Z0-9_]{3,16}$`), and player UUIDs.
  - Eliminates silent Steve head fallbacks when setting custom minion skins or player heads.
- **Full-Fidelity Custom Item Specification (`CustomItemSpec.java`)**:
  - Added native support for `skull-texture` and `enchantments` map in `CustomItemSpec`.
  - Updated `fromItemStack(ItemStack)` to preserve custom display names, multi-line lore, all active enchantments, glowing effect, and skull skins.
  - Updated `isCustom()` to detect items with custom lore, enchantments, or skull textures, ensuring they are preserved intact during YAML serialization (`toConfigMap`) and deserialization (`fromMap`).
- **In-Game Creator Studio Cursor Preservation**:
  - `MinionCreatorListener`: Slot 10 (Miner target) clones the cursor item to preserve custom metadata instead of creating an empty `new ItemStack(Material)`.
  - `MinionCreatorListener`: Slot 15 (Skull Texture) and Slot 10 (Skin Creator) utilize `SkullUtil.extractTexture(cursor)` to copy skin textures from held player heads.
  - `MinionCreatorGUI`: Slots 12 and 13 display custom lore lines, active enchantments, and custom head texture status alongside slot instructions instead of overwriting the item's lore in the menu.
  - `UpgradeCreatorListener` & `UpgradeCreatorSession`: Slot 4 uses `applyIconFrom(cursor)` to preserve custom display name, lore, custom model data, and glow on upgrade items. Slots 20–24 use `BonusDropEntry.fromItemStack(cursor)` to preserve custom attributes on spreading bonus items.

#### 16. Final Pre-Release Audit, Data Value Verification & Overflow Protection
- **Persistent Data Value Tracking for Compressed Items (`CompressionManager.java`)**:
  - Introduced canonical `CompressionManager.COMPRESSED_KEY = new NamespacedKey("minionx", "compressed")`.
  - When `CompressionManager` builds compressed or enchanted items (via Super Compactor or recipes), the resulting `ItemStack` is stamped with this PDC tag and the recipe identifier (`minionx:compressed = "<recipe_id>"`).
- **Strict Data Value Verification in Upgrade Requirements (`UpgradeRequirement.java` & `UpgradeCostHelper.java`)**:
  - Enforced proper data value validation in `UpgradeRequirement.matches`:
    - **Enchanted Requirements**: Match candidate items by PDC tag (`minionx:compressed`), recipe identifier, and custom model data.
    - **Vanilla Requirements**: Strictly isolate against compressed items by rejecting any item carrying `minionx:compressed`, custom model data, or custom display names—preventing costly compressed resources (e.g. Enchanted Diamonds) from being consumed for low-tier vanilla upgrades.
  - In `UpgradeCostHelper.java`, Tier 5+ auto-generated enchanted requirements now construct an explicit `UpgradeRequirement` carrying the recipe's PDC data value.
- **GUI Full-Inventory Overflow Drop Protection (`MinionGUIListener.java`)**:
  - Replaced bare `player.getInventory().addItem(...)` calls across all 9 retrieval and swap slots (skins, hoppers, fuels, and upgrades) with a unified `giveOrDrop` helper that drops leftover items naturally at the player's feet via `player.getWorld().dropItemNaturally(...)`, completely preventing item voiding when player inventories are full.
- **Upgrade Creator Studio Spreading Metadata Retention (`MinionCreatorListener.java`)**:
  - Preserved custom display names, custom model data, and external plugin hook IDs (`current.getDisplayName()`, `current.getCustomModelData()`, `current.getHookId()`) when adjusting quantities (+/- 1) or probabilities (+/- 5%) in Slots 20–24 of the Upgrade Creator Studio.
- **Auto-Smelter Online vs. Offline Parity (`MinionTickTask.java` & `OfflineCalculator.java`)**:
  - Centralized auto-smelting conversions in `CompressionManager.applyAutoSmelt(...)` across both online ticking and offline catchup simulation, ensuring uniform output for `COBBLESTONE` -> `STONE`, `RAW_*` -> ingots, `*_LOG`/`*_WOOD` -> `CHARCOAL`, `SAND` -> `GLASS`, `CLAY_BALL` -> `BRICK`, `CACTUS` -> `GREEN_DYE`, and `POTATO` -> `BAKED_POTATO`.

#### 17. Upgrades GUI Lore Preservation, Shipper Icons, Spreading Pagination & Parity
- **Custom Shipping Hopper Icon & Metadata Preservation (`MinionGUI.java`)**:
  - Preserved custom material (`hopper.getMaterial()`), custom model data, enchantment glow, and original configured lore for equipped shipping hoppers in Slot 28 rather than forcing a vanilla `Material.HOPPER`.
- **Configurable Equipped Lore Footers (`config.yml` & `MinionGUI.java`)**:
  - Added configurable footers `gui.upgrade-equipped-lore` (supporting `%name%`, `%id%`) and `gui.shipping-equipped-lore` (supporting `%name%`, `%id%`, `%ratio%`, `%coins%`) appended to equipped upgrades and hoppers while retaining their underlying definition lore.
- **Spreading Shelf Pagination & Cap Removal (`UpgradeCreatorSession.java` & `UpgradeCreatorGUI.java`)**:
  - Removed the 5-item cap on the item spreading shelf in the in-game Upgrade Creator Studio.
  - Implemented multi-page shelf pagination with Previous Page (Slot 18), Page Info (Slot 19), 5 active drop slots (Slots 20–24), Add Drop (Slot 25), and Next Page (Slot 26).
- **Strict Mutual Exclusivity for Auto-Sellers (`UpgradeRegistry.java` & `UpgradeCreatorSession.java`)**:
  - Enforced that auto-selling shipping hoppers (`AUTO_SELLER` or `sellRatio > 0`) are strictly standalone accessories for Slot 28 and cannot combine with utility behaviors (`COMPACTOR`, `AUTO_SMELTER`, `SPEED_BUFF`, `EXPANDER`, `ITEM_SPREADING`).
  - In `UpgradeRegistry.load()`, conflicting utility behaviors on hoppers are automatically stripped with an informative log warning.
  - In `UpgradeCreatorSession`, setting a positive sell ratio purges utility behaviors and resets buffs, while adding a utility behavior resets the sell ratio to 0.0. Default creator values set to neutral (`Material.NETHER_STAR`, `sellRatio = 0.0`).
- **9x9 Working Area Limit Enforcement (`config.yml` & `MinionGUI.java`)**:
  - Added `settings.max-working-radius: 4` ($9 \times 9$ blocks max, $+2$ expansion max) with clear technical documentation regarding chunk boundary traversal and vanilla 4-block water hydration constraints.
- **Full Multi-Page Pagination Across Operator Catalogs (`OperatorGUI.java` & `OperatorGUIListener.java`)**:
  - Implemented full pagination with Previous (Slot 45) and Next (Slot 53) controls across all 5 Operator catalogs (`Minions`, `Fuels`, `Upgrades`, `Skins`, `Storages`), ensuring all items remain accessible regardless of quantity.
- **Offline Calculation Speed Parity & Multi-Drop Evaluation (`OfflineCalculator.java`)**:
  - Verified exact mathematical parity between live action ticking and offline simulation: both use $EffectiveDelay = BaseDelay / (1.0 + TotalBuff)$ and $2 \times EffectiveDelay$ per harvest cycle.
  - Extended `simulateSegment()` to evaluate and iterate all drop entries defined in `def.getDrops()` using micro-math fractional remainders and auto-smelter support.

#### 18. Studio Input Parity, Custom Model Data Tuning, & Persistence Hardening
- **Universal Keybind Input Resolution (`MinionCreatorListener.java`)**:
  - Added support for hotbar number keys 1–9 (`ClickType.NUMBER_KEY`) and offhand swap key F (`ClickType.SWAP_OFFHAND`) across all in-game studios via `resolveCursorOrKeybindItem()`.
  - Players can set materials and items using cursor drop, direct inventory click, hotbar keys 1–9, or offhand swap in Upgrade Creator (Slot 4 icon), Minion Creator (target, drops, hand item), and Skin Creator (head texture, hand item).
  - Storage Creator preserves placeable inventory container cycling (ensuring valid placeable inventory blocks) with standardized return (Slots 0 & 45) and save (Slots 8 & 49) controls.
- **Direct Custom Model Data Tuner (`UpgradeCreatorGUI.java` & `UpgradeCreatorSession.java`)**:
  - Added an interactive `ITEM_FRAME` at Slot 6 in the Upgrade Creator Studio for tuning Custom Model Data: Left-Click (`+1`), Right-Click (`-1`), Shift-Left (`+100`), Shift-Right (`Reset to 0`), clamped at minimum 0.
- **Upgrade Preset Selector Browser (`UpgradePresetSelectorGUI.java` & `UpgradePresetSelectorHolder.java`)**:
  - Added a "Customize Existing Preset" button (`KNOWLEDGE_BOOK`) at Slot 8 opening a 54-slot paginated preset selector.
  - Clicking any registered default or custom upgrade clones its material, display name, lore, CMD, glow, behaviors, sell ratio, speed multiplier, area expansion, and item spreading configuration into the active creator session.
- **Persistence Shutdown Barrier & Clean Minion Purging (`MinionStorage.java`, `DatabaseStorage.java`, & `MinionManager.java`)**:
  - Resolved an issue where removed minions could reappear after a fast server restart (`/stop`) by adding a 5-second `persistenceExecutor.awaitTermination(5, TimeUnit.SECONDS)` shutdown barrier in `MinionStorage.close()`.
  - Added `purgeAllMinions()` in both `DatabaseStorage` (atomic transaction across `minions`, `minion_items`, and `minion_pending_operations`) and `MinionStorage` (atomic YAML clearance).
  - Wired `MinionManager.killAndPurgeAll()` directly into `purgeAllMinions()`, guaranteeing complete disk wipe so deleted minions never reappear on server restart.

#### 19. Minion Persistence Optimization, Bottleneck Elimination & Anti-Dupe Hardening
- **Zero-SnakeYAML Main Thread Snapshotting (`DatabaseStorage.MinionSnapshot`)**:
  - Re-architected `MinionSnapshot` to store in-memory cloned `List<ItemStack>` instead of serializing items to YAML strings via SnakeYAML on the main server thread.
  - Snapshot generation for 100 fully-stocked minions (6,900 items) executes in under 5 milliseconds (reduced from ~150-300ms of synchronous SnakeYAML encoding on the server tick).
  - All YAML string conversions required for SQL `item_data` columns are deferred exclusively to the background asynchronous `persistenceExecutor`.
- **Elimination of Double-Conversion Overhead in YAML Persistence (`MinionStorage`)**:
  - Direct assignment of `List<ItemStack>` to `config.set(path + ".items", ...)` with native `ConfigurationSerializable` support.
  - Eliminated redundant `ItemStack -> String -> ItemStack -> minions.yml` double-parsing cycle, with safe fallback to serialized strings in headless test harnesses where `Bukkit.getServer()` is null.
- **Resolution of N+1 SQL Query Problem on Startup (`DatabaseStorage.loadAll`)**:
  - Replaced the iterative per-minion query with a single bulk query: `SELECT minion_id, container_type, item_data FROM minion_items ORDER BY minion_id, slot_index ASC`, reconstructing items in $O(N)$ startup time.
- **Dirty-Revision Filtering in Autosave (`MinionStorage.saveAllAsync`)**:
  - Tracks persisted revisions in `ConcurrentMap<UUID, Long> lastSavedRevisions` and skips idle/unchanged minions during periodic autosave ticks.
- **Crash-Resilience & Anti-Dupe Gap Closures (`ChunkLifecycleListener` & `MinionGUIListener`)**:
  - Snapshots unloading chunk minions (`onChunkUnload`) and GUI-modified minions (`onInventoryClose`) for immediate async persistence.
- **Streamlined YAML Atomic Write Verification (`MinionStorage.writeYamlAtomically`)**:
  - Validates temp files once upon write and uses `Files.copy` for backups, eliminating redundant quadruple whole-file YAML parsing.

#### 20. Automated Shipping Default Price Fallback & Pricing Synchronization
- **Universal Default Price Fallback (`PriceRegistry.getDefaultPrice`)**:
  - Unpriced or custom drops without explicit entries in `prices.yml` fall back to `default-price: 1.0` (loaded from `prices.yml` and `config.yml`), so Budget/Enchanted Hoppers continue selling overflow at `default-price * hopper_ratio` without halting in `FULL` sleep.
- **Synchronized Overflow Predicates (`Minion.canAccept` & `Minion.addItem`)**:
  - Synchronized `canAccept` and `addItem` to check `PriceRegistry.getPrice(item) > 0.0`; explicit `0.0` prices pause safely in `FULL` state so items are never discarded for zero coins.

#### 21. Late-Loaded World Minion Recovery & Chunk Visual Entity Synchronization
- **Dynamic World Loading Support (`WorldLoadEvent` & `loadWorldMinions`)**:
  - Implemented `MinionStorage.loadWorldMinions` and `DatabaseStorage.loadWorldMinions` (sharing `resolveQuarantinedMinionIds()` and `parseMinionFromResultSet()` with `loadAll`) wired into Bukkit's `WorldLoadEvent`, automatically loading stored minions when Multiverse/SkyBlock worlds initialize late while respecting tombstones and quarantine fences.
- **Player Join & Teleport Visual Entity Restoration (`ChunkLifecycleListener`)**:
  - Added `PlayerJoinEvent` and `PlayerTeleportEvent` proximity scans (`ensureVisualsNear` across loaded chunks within ±2 chunk radius) to restore missing visual armor stands and holograms and mark active chunks loaded even when `ChunkLoadEvent` does not fire.

#### 22. Official bStats Telemetry & Non-Leather Skin Armor Preservation
- **bStats 3.2.1 Integration (`MinionXMetrics.java` & `pom.xml`)**:
  - Added non-blocking official bStats metrics (Plugin ID `35617`) with shade relocation under `com.minionx.bstats` and a `SingleLineChart` reporting `active_minions`.
- **Non-Leather Cosmetic Armor Preservation (`MinionVisual.java` & `MinionSkinRegistry.java`)**:
  - Fixed cosmetic minion skins configured with Metal/Gem armor materials (`GOLD`, `IRON`, `DIAMOND`, `NETHERITE`, `CHAINMAIL`) so they preserve explicit armor materials rather than falling back to dyed leather.

#### 23. Spawn Egg Studio Assignment & Tier Studio Multi-Item Pagination
- **Spawn Egg Support (`MinionCreatorListener` & `MinionCreatorGUI`)**:
  - Clicking, dragging, or hotbar-swapping vanilla Spawn Eggs onto Slot 10 in Minion Creator Studio automatically resolves cross-version entity names to configure `targetMob` for Combat and Animal Husbandry minions.
- **Tier Studio Multi-Item Editor & Pagination (`TierEditorGUI` & `TierEditorListener`)**:
  - Added full overview pagination supporting Tiers `1–54`, per-minion tier customization saved to `minions.yml`, and an interactive Multi-Item Requirements Editor with inventory-slot capacity feedback.

#### 24. YAML Resource Consolidation, 37 Built-In Definitions & Grouped Studio Skins
- **JSON-to-YAML Texture Consolidation (`minion_heads.yml` & `skins.yml`)**:
  - Migrated legacy JSON texture stores (`minion_heads.json` / `minion_skins.json`) into clean editable YAML files (`minion_heads.yml` and `skins.yml`).
- **All 37 Default Minions Exported to `minions.yml` (`MinionRegistry`)**:
  - Exposed every built-in minion type, tier table, head texture progression, armor tint, and held tool in `minions.yml` for direct server customization, and equipped the `amethyst` example with a verified Amethyst Block texture (`3f4876b6...`) and purple leather armor (`155, 90, 215`).
  - Added partial YAML override preservation so editing display names/lore in `minions.yml` no longer strips built-in tier heads (`MinionGUI` & `MinionPlaceListener`).
- **Grouped Family Head Browser & Bulk 12-Tier Copy (`MinionCreatorGUI` & `MinionCreatorListener`)**:
  - Added grouped family head categories (such as Cobblestone) with 1-click bulk copying of all 12 tier textures onto a minion in Minion Creator Studio.
- **Clean 1.21.4+ Smithing Template Icons (`ServerCompatibilityUtil.createCleanDisplayItem`)**:
  - Max Tier controls (`MinionCreatorGUI` Slot 34 / `TierEditorGUI` Slot 49) render `minecraft:netherite_upgrade_smithing_template` on a `Material.PAPER` base via `ItemMeta#setItemModel(NamespacedKey)` on Paper 1.21.4+ (suppressing hardcoded 1.21.5+ vanilla template lore) with clean fallback on `1.20.4–1.21.3`.

#### 25. Piston, Dispenser & ArmorStand Lock Protection
- **Piston & Equipment Tamper Blocking (`MinionPlaceListener`, `MinionInteractListener` & `MinionVisual`)**:
  - Prevented piston extension/retraction (`BlockPistonExtendEvent` / `BlockPistonRetractEvent`) from displacing minion armor stands.
  - Blocked vanilla Dispensers (`BlockDispenseArmorEvent`) from equipping armor, pumpkins, skulls, or shields onto minions, blocked direct manual stand manipulation (`PlayerArmorStandManipulateEvent`), and applied native Paper `ArmorStand#addEquipmentLock` + `setCanMove(false)`.

#### 26. `ruby_minion` Fixes, Carryable YAML Recipes, Slot Warnings & Operator Hub Redesign
- **Duplicate Title & `ruby_minion` Fixes (`ColorUtil.formatMinionTitle`, `MinionGUI` & `minions.yml`)**:
  - Prevented `"Minion Minion"` duplication on minions whose names already end with `"Minion"` across items, GUIs, holograms, placement messages, and upgrade announcements.
  - Fixed `ruby_minion` Tier 2 requirements in `minions.yml` to match plain vanilla `REDSTONE` (`128`) and `IRON_INGOT` (`16`), and updated `MinionGUI.getUnlockTierForStorageSlot(...)` to render neutral gray `"Slot Unavailable"` panes for slots un-unlockable beyond a minion's max tier.
- **Carryable YAML Upgrade Recipes & Inventory Slot Warnings (`recipes.yml`, `minions.yml`, `UpgradeCostHelper` & `TierEditorGUI`)**:
  - Updated `ender_pearl` compression in `recipes.yml` (`20 ENDER_PEARL -> 1 ENDER_EYE`, 64-stackable), configured `enderman` Tiers `1–4` (`64/128/192/256`, `<= 16` slots), and added `amethyst` compression (`AMETHYST_SHARD` x160 -> `AMETHYST_BLOCK`).
  - Added progressive multi-item `upgrade-requirements` (`<= 9` slots per tier, vanilla Tiers `1–4` + `minionx:compressed` Tiers `5+`) to `amethyst`, `spider_example`, and `ruby_minion`.
  - Preserved `UpgradeCostHelper`'s original `Tier 5+` / `> 2,000` compression rule without silent cost clamping while adding read-only `X/36 inv slots` overflow warnings in `MinionGUI` and `TierEditorGUI`.
- **Symmetric 54-Slot Operator Hub (`OperatorGUI` & `OperatorGUIListener`)**:
  - Reorganized `/minionx` with a Server Overview card (`Slot 4`), symmetric Catalogs & Studios rows (direct Fuel/Upgrade/Storage Studio access), `HIDE_ITEM_SPECIFICS` + `HIDE_ATTRIBUTES` button flags, and Shift-Click confirmation on `Purge All Active Minions` TNT (`Slot 53`).

### Verification & Technical Metrics
- **Test Suite**: **353 unit tests passed** across **47 test classes** (`0` failures, `0` errors, `0` skipped).
- **Compiler Checks**: Compiled with `javac --release 17 -Xlint:all` (**0 warnings, 0 errors** across 107 main and 47 test source files).
- **Artifact Versioning**: Bumped to `1.0.3` across `plugin.yml`, `pom.xml`, `README.md`, and test suites.
- **Production Artifacts**: Packaged `target/MinionX-1.0.3.jar`.

---

## [1.0.2] - 2026-10-30

### Grounded Overview for Buyers & Server Owners
> **MinionX v1.0.2** adds modular subsystem toggles, proximity-culled hologram nametags (`nametags.mode: TARGETED`), and full integration for previously unread configuration options, messages, and permission checks.
>
> Subsystems (fuels, upgrades, automated hoppers, skins, external storage chests, and offline simulation) can now be individually enabled or disabled in `config.yml`. When a feature is disabled, its corresponding GUI slots are replaced with standard background border panes, its subcommands and tab-completions are hidden, and default configuration files for that feature are omitted from disk on initial startup.

---

### Key Highlights & Technical Changes

#### 1. Modular Subsystem Toggles (`features:` in `config.yml`)
Server administrators can selectively enable or disable any minion subsystem:
- `features.fuels: true/false` - Custom fuels, burn timers, and speed multipliers (`fuels.yml`).
- `features.upgrades: true/false` - Modifier accessories (Compactor, Auto-Smelter, Diamond Spreading, Flycatcher, etc. - `upgrades.yml`).
- `features.automated-shipping: true/false` - Budget & Enchanted Hoppers for automated offsite selling (`prices.yml`).
- `features.skins: true/false` - Minion skin cosmetic transformations (`skins.yml`).
- `features.storage-chests: true/false` - Physical adjacent external chests (Small, Medium, Large - `storages.yml`).
- `features.offline-catchup: true/false` - Offline resource catchup calculation on chunk/island loading.

**"Feature Never Existed" Behavior:**
- **GUI Consistency**: When a subsystem is disabled (e.g., `features.fuels: false` or `features.skins: false`), its GUI slot (Slots 10, 19, 28, 37, 46) renders as a standard `BLACK_STAINED_GLASS_PANE` with title `" "`, matching the surrounding menu border without showing locked or error items.
- **Config Suppression**: Disabling a feature prevents the plugin from saving the unused default configuration file to disk on first startup.
- **Dynamic Tab-Completion & Studio Guarding**: `/minion create <type>` and `/minion give <player> <item>` hide disabled features from tab-completion and prevent opening disabled creator studios.
- **Inventory Shift-Click Protection**: Shift-clicking disabled feature items from player inventory into the minion GUI is prevented.

#### 2. Client-Side Hologram Culling (`nametags.mode: TARGETED`)
- Implemented **Proximity Culling** for `nametags.mode: TARGETED` using Paper's native `Display.setViewRange(0.1f)` API.
- Minion floating nametags cull on the client beyond approximately 6 blocks distance, reducing visual clutter in dense minion setups.
- **Architecture**: Delegates culling to the Minecraft client rendering engine, avoiding per-tick player raycasting or server-side distance calculation loops.
- Supported nametag modes: `ALWAYS`, `TARGETED`, and `DISABLED`.

#### 3. Configuration & Message Remediation (19 Keys Audited)
Previously unread or mismatched configuration options, messages, and permissions are now connected:
1. `settings.enable-animations`: Controls arm swinging and head turning in `MinionAnimation.java`.
2. `settings.enable-sounds`: Controls block breaking, tree chopping, and GUI audio feedback.
3. `settings.enable-particles`: Controls block break particles, crop growth particles, and tree harvest particles.
4. `settings.geyser-touch-friendly`: Respected in `OperatorGUIListener.java` alongside Bedrock player detection.
5. `storage-layouts.use-custom-layouts`: Checked in `SymmetricalSlotCalculator.java` before reading custom chest slot layouts.
6. `settings.max-offline-hours: 0`: Disables offline simulation calculations in `OfflineCalculator.java` and `FeatureToggle.java`.
7. `gui.head-lore`: Documented in `config.yml` with placeholders `%delay%`, `%harvested%`, `%stored%`, `%capacity%`, `%status%`, and `%tier_roman%`.
8. `messages.inventory-full`: Dispatched when player inventory has no room during item collection.
9. `messages.already-max-tier`: Dispatched when attempting to upgrade a minion already at maximum tier.
10. `messages.not-enough-resources` & `messages.not-enough-items`: Unified with automatic fallback aliasing.
11. `messages.picked-up`: Dispatched when reclaiming placed minions with `%minion%` and `%type%` placeholders.
12. `messages.area-blocked`: Dispatched in `MinionPlaceListener.java` when vertical space above the block is obstructed.
13. `messages.fuel-burned-out`: Dispatched when temporary fuels finish burning on removal.
14. `messages.cannot-stack-permanent-fuel`: Dispatched when attempting to insert multiple permanent fuels.
15. `messages.fuel-extended`: Dispatched when adding matching temporary fuel to extend duration.
16. `messages.no-permission`: Routed across `/minion` subcommands.
17. `messages.no-minion-access-permission`: Dispatched when unauthorized players interact with protected minion entities or linked storage.
18. `minionx.use`: Checked in `MinionPlaceListener.java` and `MinionInteractListener.java`.
19. `minionx.storage`: Checked in `MinionStorageListener.java` before placing or opening minion storage chests.
20. `softdepend`: Declared explicit load-order list in `plugin.yml` for all 16 supported external plugins (Vault, PlaceholderAPI, GriefPrevention, BentoBox, Towny, Lands, AuraSkills, EcoSkills, SuperiorSkyblock2, EcoCollections, ItemsAdder, MMOItems, EcoItems, Geyser-Spigot, floodgate, MythicMobs).

---

### Verification & Technical Metrics (v1.0.2)
- **Test Suite**: 236 unit tests passed across 34 test classes (`100% pass rate`).
- **Compiler Checks**: Compiled with `javac 21 -parameters -proc:none -Xlint:all` (0 warnings, 0 errors).
- **Artifact Versioning**: Bumped to `1.0.2` across `plugin.yml`, `pom.xml`, and test suites.
- **Git State**: Clean commit on branch `v1.0.2`. Merged into `main`.
