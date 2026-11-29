---
description: "Production diagnostics for tier caps, compression safety, offline catch-up, runtime auto-quarantine, migrations, and escrow recovery."
icon: circle-question
---

# Administrator FAQ & Troubleshooting

## 1. Tiers, Fuels & Custom Items

**Q: Can I cap a custom minion at Tier V without affecting standard 12-tier minions?**  
A: Yes. Set `max-tier: 5` under that minion in `minions.yml`, or adjust **Slot 34** inside `/minion create` (or `/minion tier <id>`).

**Q: Do custom fuels created in-game persist across server restarts?**  
A: Yes. Fuels designed in **Fuel Studio** (`/minion create fuel`) write atomically into `fuels.yml` and load automatically on startup or reload.

**Q: Will Super Compactor 3000 consume rare custom RPG items?**  
A: No. Vanilla compression rules strictly require unmodified items and ignore custom display names, `CustomModelData`, or PDC tags unless an explicit matching recipe exists in `recipes.yml`.

---

## 2. Offline Production, Storage & Recovery Diagnostics

**Q: How does offline catch-up handle downtime and fuel burn?**  
A: Upon chunk load or startup, MinionX evaluates elapsed time since last tick sequentially across active fuel burn windows, executing Super Compactor batches and saturating storage safely at `FULL` (or shipping hopper overflow).

**Q: What triggers automatic Quarantine Mode during runtime?**  
A: Reaching `3` consecutive storage write failures activates runtime quarantine without rewriting `settings.quarantine-mode` in `config.yml`. Enable `settings.quarantine-auto-recovery.enabled: true` to have MinionX probe storage periodically, flush queued mutations, and lift runtime quarantine once healthy.

**Q: How do I safely switch storage from YAML to SQLite or MySQL?**  
A: Run `/minion migrate sqlite confirm` (or `mysql` / `yaml` matching your target config) to transfer placed minions, recovery tombstones, pending storage purges, and `minion_player_limits` cleanly. Always run `/minion backup` (or `mysqldump` for MySQL) before migrating.

**Q: A player says items disappeared during a full-inventory pickup or crash.**  
A: Tell the player to clear inventory slots and run `/minion claim`. If an entry was flagged as ambiguous during a crash, inspect it via `/minion recover list` and verify server logs before resolving with `/minion recover resolve <opId> ...`.
