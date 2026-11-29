---
description: "Diagnostics and solutions for FULL minion auto-wake, Super Compactor metadata isolation, tier auto-compression, offline catch-up, MySQL/SQLite migration, and escrow recovery."
icon: circle-question
---

# Troubleshooting & FAQ

Quick answers for server owners diagnosing tier recipes, storage saturation, offline catch-up, database migrations, and crash recovery. Still stuck? Reach out on **[Discord Support](https://discord.gg/b8VeXPQmSQ)**.

---

## 1. Custom Minions, Upgrades & Tiers

**Q: Why did my `/minion give` command say `Unknown minion or item type`?**  
A: Only **skins** and **storage chests** take a category prefix (`/minion give <player> skin <skin_id>` and `/minion give <player> storage <storage_id> [amount]`). Custom minions, built-in minions, fuels, and upgrades pass their ID directly as the 3rd argument: `/minion give <player> ruby_minion 1`, `/minion give <player> lava_bucket`, or `/minion give <player> flycatcher`.

**Q: When I place a chest or equip an upgrade/hopper on a `FULL` minion, why didn't its status change immediately—and how does it work now?**  
A: As of `v1.0.4`, linking an external Minion Storage chest, installing a Compactor / Super Compactor 3000 / Auto-Smelter (built-in or custom), equipping a Slot `28` Automated Shipping hopper, upgrading the minion's tier (unlocking more slots), or removing items directly from a linked chest immediately re-evaluates capacity, clears `(Full)` on the hologram, and wakes the minion cleanly. Equipping a pure speed/expander upgrade while storage remains `100%` full intentionally keeps `(Full)` to avoid hologram flickering.

**Q: Will Super Compactor 3000 swallow custom RPG drops from plugins or quests?**  
A: No. Vanilla compression rules in `recipes.yml` strictly require unmodified items—anything carrying custom display names, lore, `CustomModelData`, or PDC tags is skipped safely unless you define an explicit matching rule in `recipes.yml`.

**Q: Why does a high-tier upgrade cost require Enchanted blocks instead of thousands of raw items, and can I cap a minion below Tier XII?**  
A: When a single-item `upgrade-cost` exceeds `640` items (or cannot fit in 36 player inventory slots), MinionX automatically converts costs into matching Enchanted items from `recipes.yml`. To use custom multi-ingredient costs or lower caps, define `max-tier` and per-tier `upgrade-requirements:` in `minions.yml` or inside **Tier Studio (`/minion tier <id>`)**.

---

## 2. World Mechanics & Container Protections

**Q: Why is there a `9×9` (`max-working-radius: 4`) working area cap?**  
A: Radius `4` matches vanilla farmland hydration (`4` blocks from a central water block) and avoids crossing `16×16` chunk borders into unloaded chunks or neighboring player claims.

**Q: Why are players blocked from placing a chest beside their Minion Storage?**  
A: Placing regular or trapped chests next to a linked Minion Storage chest is blocked intentionally to stop vanilla double-chest merging and hopper siphon bypasses (`InventoryMoveItemEvent`).

**Q: A minion stopped spawning mobs and shows `No Mobs in Range!`. Is that a bug?**  
A: No. If spawned mobs are knocked outside the minion's working boundary, MinionX pauses spawning and tracks those living mobs until they return or are slain, preventing infinite entity over-spawning.

---

## 3. Offline Production, Quarantine & Database Recovery

**Q: Does offline catch-up treat temporary fuels as permanent across 7 days?**  
A: No. MinionX splits downtime cleanly at the exact remaining burn timestamp of temporary fuels—simulating boosted cycles during the fuel's remaining life and standard base-delay cycles afterward, up to `settings.max-offline-hours` (`168` hours default; bypassed with `minionx.offline.unlimited`).

**Q: What triggers runtime auto-quarantine, and does it edit `config.yml`?**  
A: Reaching **`3` consecutive storage write failures** triggers an in-memory runtime quarantine lock to prevent duplication without overwriting `settings.quarantine-mode` in `config.yml`. Enable `settings.quarantine-auto-recovery.enabled: true` so MinionX probes storage every `interval-seconds` (`>= 10s`), flushes pending mutations once healthy, and lifts quarantine automatically.

**Q: What should I check before migrating from `YAML` to `SQLite` or `MySQL`?**  
A:
1. Run **`/minion backup`** (for YAML/SQLite) or **`mysqldump`** (for external MySQL).
2. On MySQL 8+, ensure your user has full permissions on the isolated target schema and verify `storage.mysql.use-ssl` matches your server TLS setup.
3. Run `/minion migrate <yaml|sqlite|mysql> confirm`, update `storage.type` in `config.yml`, and run `/minion reload` (or restart for clean pool startup).

**Q: A player crashed during pickup and says items vanished—where did they go?**  
A: MinionX logs interrupted pickups and overflows in the recovery ledger. Ask the player to clear inventory slots and run **`/minion claim`**. If an entry is flagged ambiguous after an unclean shutdown, inspect it with **`/minion recover list`**, verify console logs, and resolve safely using **`/minion recover resolve <opId> deliver [reason]`** *(or `deliver-force-all` / `deliver-force-all-with-xp` only after audit)*.
