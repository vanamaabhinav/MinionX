---
description: "Buyer guide to anti-theft & chest locks, step-by-step /minion claim & server crash recovery scenarios, /minion recover audit commands, Emergency Quarantine, and backups."
icon: shield-halved
layout:
  width: wide
---

# Anti-Theft Security, Quarantine & Crash Recovery

MinionX enforces layered safeguards around placed minions, linked chests, inventory pickups, and storage backends so player drops cannot be duped, stolen, or lost across full inventories, crashes, or database hiccups.

> Looking for the full quick-reference table of every command, permission, LuckPerms setup, and placeholder? See **[Commands, Permissions & Placeholders](commands-permissions-and-placeholders.md)**.

---

## 1. Anti-Theft, Entity & Container Protections

### World & Entity Tamper Blocking
- **Piston & Movement Locks:** Pistons cannot push or pull active minion models, and placed minions lock their movement natively so players or explosions cannot displace them out of protected regions.
- **Dispenser & Equipment Tamper Protection:** Dispensers are blocked from equipping armor, carved pumpkins, skulls, or shields onto minions, and players cannot right-click or shift-click minion entities to steal equipped armor or tools.
- **Custom Item World Protection:** Fuels and upgrades (including buckets such as Enchanted Lava Bucket, Magma Bucket, Plasma Bucket, and edible fuels such as Enchanted Bread) are blocked from being poured as liquids, placed as blocks, dispensed, eaten by players, or consumed inside vanilla crafting tables.

### Linked Storage Chest Safeguards
- **No Double-Chest Merging or Hopper Siphoning:** MinionX blocks placing regular or trapped chests directly beside (North/South/East/West) a linked Minion Storage chest, and blocks placing a new Minion Storage beside any existing chest. Vanilla hoppers, droppers, and hopper minecarts are also blocked from extracting or inserting items.
- **Withdrawal-Only Container UI:** Players can withdraw items cleanly from linked storage chests, while dragging or inserting outside items back in is rejected.

### Island & Claim Co-op Security (`security:` in `config.yml`)

{% tabs %}
{% tab title="Access Modes Explained" %}
- **`TEAM_ACCESS` *(Default)*:** Co-op teammates inside your island or claim can open the Minion Dashboard, insert fuel/upgrades, and withdraw harvested resources—**but dismantling/picking up someone else's minion and breaking linked chests remain blocked** (`allow-team-pickup: false`, `allow-team-break-storage: false`).
- **`OWNER_ONLY`:** Strict private mode. Only the original minion placer (or staff with `minionx.admin` / `minionx.bypass.protection`) can open the GUI, claim items, or pick up the minion.
- **`FULL_COOP`:** Shared island ownership. Trusted co-op members can manage and pick up minions freely (chest breaking still follows `allow-team-break-storage`).
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
```yaml
# plugins/MinionX/config.yml
security:
  # TEAM_ACCESS (default), OWNER_ONLY, or FULL_COOP
  access-mode: "TEAM_ACCESS"

  # Allow island/claim teammates to dismantle other players' minions
  allow-team-pickup: false

  # Allow island/claim teammates to break chests linked to others' minions
  allow-team-break-storage: false
```

**Key Explanation:**
- Keep `allow-team-pickup: false` on public SkyBlock networks so temporary island members cannot take high-tier minions.
- Keep `allow-team-break-storage: false` so breaking a chest containing 27 slots of items requires either ownership or `minionx.admin`.
{% endtab %}
{% endtabs %}

---

## 2. Full-Inventory Protection (`/minion claim`) & Crash Recovery (`/minion recover`)

### What Happens When Picking Up a Minion
When a player clicks **Pickup Minion (Slot 53)** inside the dashboard:
1. **Coin Safety Check First:** If an equipped Budget/Enchanted Hopper still holds uncollected coins, MinionX asks the player to collect those coins before dismantling so money is never left behind.
2. **Everything Bundled Safely:** MinionX gathers the minion item itself, equipped skin, upgrades, shipping hopper item, permanent fuel *(temporary fuel follows `settings.destroy-temporary-fuel-on-removal`)*, linked storage chest + its stored items, internal drops, and stored XP, then permanently locks the removed minion slot against duplication.

### Scenario A: Player's Inventory Is Full (`/minion claim`)
Suppose a player picks up a Tier XI Diamond Minion with a full Storage chest while they only have `2` free slots in their 36-slot inventory:
1. MinionX places as many items as fit cleanly into the player's inventory.
2. The remaining items and stored minion XP stay safely locked inside MinionX's pickup escrow rather than spilling onto the ground to despawn or get stolen.
3. Chat prompts the player to free inventory space and run **`/minion claim`**.
4. Once slots are free and the player runs `/minion claim`, MinionX delivers the saved items. *(If inventory fills up again partway through, partial items are delivered while remaining items stay held safely—stored XP is only granted once all leftover items have fit.)*

{% hint style="info" %}
Only one `/minion claim` request runs at a time per player, so spam-clicking or binding `/minion claim` to a macro cannot duplicate items.
{% endhint %}

### Scenario B: Server Crash Mid-Pickup or Mid-Claim (`/minion recover`)
Suppose a server loses power or shuts down hard **right in the middle** of handing items/XP back to a player during pickup or `/minion claim`:
1. Because the crash happened before delivery finished, MinionX marks that ticket as **requiring staff audit** (`DELIVERY_ATTEMPTED` or `AMBIGUOUS_PARTIAL_DELIVERY`).
2. When the server boots back up, if the player runs **`/minion claim`**, MinionX **refuses automatic delivery** and tells them to contact staff—preventing a player from re-claiming items they might have already kept before the crash.
3. **How an Administrator Safely Resolves It:**
   - **Step 1 — List Open Tickets:** Run **`/minion recover list`** (also works as `/minion recover`) to view the `<opId>`, status, minion ID, and player UUID without lagging gameplay.
   - **Step 2 — Check Server Logs (`logs/latest.log`):** Check whether the player already received their items/XP right before or after the crash, and make sure the player is **online** for any item delivery.
   - **Step 3 — Choose the Matching Resolve Mode (`[reason]` is logged to console):**

| Subcommand | Required Player State | Exact Behavior & When to Use It |
|---|---|---|
| `/minion recover resolve <opId> deliver [reason]` | Online | **Safest default.** Delivers verified saved items and XP. **Automatically blocks** crash-ambiguous tickets so nothing can be duped. If inventory fills up partway, leftover items stay saved and XP is held until 0 items remain. |
| `/minion recover resolve <opId> deliver-force-all [reason]` | Online | **Logs show player did NOT get their items, XP uncertain.** Forces delivery of saved items (preserving overflow back into escrow if full), while **withholding unresolved XP** in the ticket until verified. *(Not shown in tab-complete by design—type manually after auditing logs.)* |
| `/minion recover resolve <opId> deliver-force-all-with-xp [reason]` | Online | **Logs confirm player received NEITHER items nor XP.** Grants stored XP and delivers all items—**dropping any inventory overflow naturally at the player's feet**—and clears the ticket. *(Not shown in tab-complete by design.)* |
| `/minion recover resolve <opId> complete [reason]` | Online or Offline | **Logs show player already received their items/XP** (or ticket is invalid). Closes the ticket and records an audit line in console without giving duplicate items. |

{% hint style="warning" %}
For safety, `deliver-force-all` and `deliver-force-all-with-xp` are intentionally omitted from tab-completion so staff cannot trigger a force-override accidentally—always inspect `/minion recover list` and server logs first.
{% endhint %}

---

## 3. Emergency Quarantine, Runtime Auto-Protection & Storage Migration

Running **`/minion quarantine on`** (or toggling **Slot 49** in `/minionx`) broadcasts a network alert and immediately locks placement, pickups, GUI withdrawals, and storage chest access across the server—without shutting down or kicking players.

### Manual Quarantine vs. Runtime Auto-Quarantine Circuit Breaker

{% tabs %}
{% tab title="How Auto-Protection Works" %}
1. **Manual Quarantine (`settings.quarantine-mode`):** Saved in `config.yml` and survives restarts until an admin runs `/minion quarantine off` or toggles `/minionx` Slot 49.
2. **Runtime Auto-Quarantine Circuit Breaker:** If `3` consecutive storage write failures occur (e.g., temporary SQL disconnect or full disk), MinionX automatically engages **runtime quarantine** to freeze withdrawals and prevent item loss/duplication—**without overwriting your manual `quarantine-mode: false` setting in `config.yml`**.
3. **Automatic Recovery (`quarantine-auto-recovery`):** When enabled, MinionX pings the storage engine every `interval-seconds` (minimum enforced at `10` seconds, default `60`). Once healthy, it flushes queued pending mutations, resets failure counts, and lifts runtime quarantine automatically.
4. **Optional AI Freeze (`quarantine-freeze-ticks`):** When `false` (default), placed minions still run harvest cycles privately while players cannot withdraw; when `true`, harvesting ticks pause too.
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
```yaml
# plugins/MinionX/config.yml
settings:
  quarantine-mode: false           # Manual emergency lockdown flag
  quarantine-freeze-ticks: false   # true = freeze minion harvest ticks as well as GUI actions
  quarantine-auto-recovery:
    enabled: false                 # Periodically verify storage and lift quarantine once healthy
    interval-seconds: 60           # Health check interval (minimum 10s)
```
{% endtab %}
{% endtabs %}

### On-Demand Backups & Live Backend Migration
- **`/minion backup`:** Creates an online snapshot cleanly without stopping the server for **SQLite** and **YAML** storage. *(For external MySQL/MariaDB databases, `/minion backup` prints a safety notice recommending `mysqldump` rather than locking tables directly from Minecraft.)*
- **`/minion migrate <yaml|sqlite|mysql> confirm`:** Safely transfers all placed minions, unclaimed pickup items, anti-dupe removal locks, queued chest cleanups, and per-player bonus limits between YAML, SQLite, and MySQL.

{% hint style="info" %}
Players with `minionx.admin`, `minionx.admin.bypass`, or `minionx.quarantine.bypass` (or OP) can bypass quarantine restrictions to inspect chests, release minions safely, or verify recovery states.
{% endhint %}

---

## 4. Commands, Permissions & Further Help

- **All Commands, Permissions, LuckPerms & Placeholders:** See **[Commands, Permissions & Placeholders](commands-permissions-and-placeholders.md)** for the complete scannable reference hub.
- **Detailed Diagnostics & Troubleshooting:** See **[Troubleshooting & FAQ](troubleshooting-and-faq.md)** for compression isolation checks, tier auto-compression limits, `FULL` smart auto-wake rules, MySQL/SQLite migrations, and crash escrow recovery.
