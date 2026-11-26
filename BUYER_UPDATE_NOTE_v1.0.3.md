# MinionX Update — Version 1.0.3

## Release Overview
**MinionX v1.0.3** is a stability, security, and customization update for Paper / Spigot **1.20.4 – 1.21+**. It adds built-in support for customizing all **37 default minions** in `minions.yml`, YAML-based texture configuration (`minion_heads.yml` & `skins.yml`), multi-item tier upgrade requirements with 36-slot player inventory validation, Studio spawn-egg and bulk tier-skin tools, a redesigned symmetric 54-slot Operator Hub, native island/claim boundary protection (**SuperiorSkyblock2** & **WorldGuard 7.x**), faster async storage persistence, official **bStats** metrics, and piston/dispenser tamper protection.

---

## Key Highlights & Changes for Server Owners

### 1. Customizable Built-In Minions, YAML Textures & Skins
- **All 37 Default Minions Exposed in `minions.yml`**: Every built-in minion definition, tier progression table, per-tier head texture, armor tint, and held tool is now configurable directly in `minions.yml`.
- **YAML Texture Consolidation (`minion_heads.yml` & `skins.yml`)**: Replaced legacy `.json` texture files with editable YAML configs processed through `SkullUtil` (supports Base64 payloads, `textures.minecraft.net` URLs, 64-character skin hashes, usernames, and UUIDs).
- **Custom Example Minions Polished**:
  - Fixed `ruby_minion` ("Ruby Minion Minion" duplicate naming across items/GUIs/holograms/messages, Tier 2 vanilla Redstone Dust & Iron Ingot matching, and Tier 7 unavailable storage slots beyond 8 displaying neutral gray panes instead of false lock prompts).
  - Equipped `amethyst` minion with a verified Amethyst Block head texture, purple leather armor tint (`155, 90, 215`), and an `amethyst` Super Compactor recipe (`AMETHYST_SHARD` x160 -> `AMETHYST_BLOCK`) in `recipes.yml`.
- **Non-Leather Skin Preservation**: Cosmetic skins configured with Gold, Iron, Diamond, Netherite, or Chainmail armor preserve their metal armor rather than reverting to dyed leather.

### 2. Redesigned Operator Hub & In-Game Creator Studios
- **Symmetric 54-Slot Operator Hub (`/minionx`)**: Reorganized into dedicated Catalogs and Studios rows (adding direct shortcuts to Fuel Studio, Upgrade Studio, and Storage Studio), live Server Overview stats (`Slot 4`), hidden vanilla item tooltips, and **Shift-Click confirmation** on the isolated `Purge All Active Minions` TNT button (`Slot 53`).
- **Studio Spawn Eggs, Grouped Skins & Multi-Item Cost Editor**:
  - **Combat & Husbandry Spawn Eggs**: Drop or click vanilla spawn eggs onto Slot 10 in Minion Creator Studio to configure `target-mob`.
  - **Grouped Family Head Browser & Bulk Skin Copy**: Browse built-in tier head families (such as Cobblestone) in Minion Studio and copy a full 12-tier head progression onto a custom minion in one click.
  - **Tier Studio Pagination & Multi-Item Editor**: Configure paginated tiers (`1–54`), per-minion tier overrides, and multi-item upgrade requirements directly in-game while preserving custom names, CustomModelData, and PDC tags.
  - **Upgrade Creator Studio**: 54-slot dashboard for composite multi-behavior upgrades (Auto-Smelter, Compactor/Super Compactor, Speed Buff, Expander, Item Spreading), paginated spreading shelves, CMD tuning (`Slot 6`), preset cloning (`Slot 8`), and hotbar `1–9` / `F` offhand input parity.
- **Clean Smithing Template Tooltips (1.21.4+)**: Max Tier buttons (`MinionCreatorGUI` Slot 34 / `TierEditorGUI` Slot 49) render `minecraft:netherite_upgrade_smithing_template` via `item_model` on Paper 1.21.4+, eliminating hardcoded vanilla `"Applies to / Ingredients"` lore.

### 3. Carryable Upgrade Cost Recipes, PDC Compression & Auto-Sell
- **Balanced Default & Multi-Item Custom Upgrade Costs (`recipes.yml` & `minions.yml`)**: Updated `ender_pearl` compression (`20 ENDER_PEARL` -> `1x ENDER_EYE` Enchanted Ender Pearl, 64-stackable) and `enderman` Tiers `1–4` (`64/128/192/256` pearls, `<= 16` slots), added the `amethyst` compression recipe (`AMETHYST_SHARD` x160 -> `AMETHYST_BLOCK`), gave custom minions (`amethyst`, `spider_example`, `ruby_minion`) multi-item vanilla -> compressed PDC upgrade progressions (`<= 9` slots), and added read-only `X/36 inv slots` overflow warnings in `MinionGUI` & `TierEditorGUI` without altering `UpgradeCostHelper` rules (`Tier 5+` or `> 2,000`).
- **Compressed Item PDC Protection (`minionx:compressed`)**: Super Compactor outputs carry PDC recipe identifiers so low-tier vanilla requirements never consume compressed resources; enchanted requirements validate by PDC tag, recipe ID, and CustomModelData.
- **Full-Inventory Drop Safety & Auto-Sell Fallback**: Removing/swapping upgrades, fuels, hoppers, or skins with a full player inventory drops excess items naturally at the player's feet. Unpriced drops sold by Budget/Enchanted Hoppers fall back to `default-price` (`1.0` in `prices.yml`), while `0.0` pauses safely in `FULL` state.
- **Online & Offline Parity**: Offline catchup splits downtime cleanly at `fuelEnd`, preserves `AUTO_SMELTER` and `ITEM_SPREADING` parity, and enforces `settings.max-working-radius: 4` (`9x9` max).

### 4. World Tamper Protection & Claim Security
- **Piston, Dispenser & Equipment Locks**: Blocked pistons from shifting minion armor stands, blocked Dispensers from equipping armor/pumpkins/shields onto minions, blocked manual armor-stand equipment swaps, and applied native Paper `ArmorStand` equipment/movement locks (`setCanMove(false)`).
- **SuperiorSkyblock2, WorldGuard 7.x & 9-Point Perimeter Protection**: Added native SuperiorSkyblock2 island & co-op checks, WorldGuard 7.x region build/interact flags, BentoBox/Towny/Lands protection updates, storage-chest linking authorization, and 9-point perimeter validation for placement and Expander upgrades.

### 5. Persistence Performance, bStats & Ecosystem Hardening
- **Async Persistence & Late-World Loading**: Main-thread snapshots copy `ItemStack` lists in memory and defer SnakeYAML encoding to the background executor; SQL startup loads minion inventories in bulk (`2` queries total); autosave skips unchanged minions; `WorldLoadEvent` and join/teleport proximity checks restore late-loaded island worlds; `/stop` awaits pending writes before exit.
- **bStats Metrics & Hook Hardening**: Added non-blocking bStats `3.2.1` telemetry (Plugin ID `35617`, tracking `active_minions`) and compatibility updates across Vault (`OfflinePlayer`), PlaceholderAPI (`%minionx_placed%`, `%minionx_limit%`, `%minionx_available%`, `%minionx_bonus%`, `%minionx_quarantine_status%`, `%tier_roman%`), Floodgate 2.0 / Geyser, MythicMobs v4/v5, AuraSkills, EcoSkills, ItemsAdder, MMOItems, EcoItems, Oraxen, and Nexo.
- **Java Compatibility**: Targets Java 17 bytecode (`61.0`), verified across Java 17 and Java 21+ LTS runtimes.

---

## Upgrade Instructions (From v1.0.2 or Earlier)
1. Stop your Minecraft server.
2. Replace `MinionX.jar` in `plugins/` with `MinionX-1.0.3.jar`.
3. **Configuration Refresh Recommended**: Back up and remove cached `plugins/MinionX/minions.yml`, `plugins/MinionX/recipes.yml`, `plugins/MinionX/skins.yml`, and `plugins/MinionX/storages.yml` (or merge your custom edits) so updated 37 default minion definitions, `ruby_minion`/`amethyst` fixes, and new compression recipes regenerate cleanly.
4. Start your server; existing minion save data (`YAML` / `SQLite` / `MySQL`) remains backward-compatible.

---

## Technical Verification Metrics
- **Test Suite**: **353 unit tests passed** across **47 test classes** (`0` failures, `0` errors, `0` skipped).
- **Compiler Warnings**: Compiled cleanly with `javac -Xlint:all` targeting Java 17 (**0 warnings, 0 errors**).
- **Target Platform**: Paper / Spigot **1.20.4 – 1.21+**.
