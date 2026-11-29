---
description: "Technical server administrator and Java developer documentation for MinionX v1.0.4."
icon: server
cover: .gitbook/assets/cover.png
coverY: 0
layout:
  width: default
  cover:
    visible: true
    size: hero
  title:
    visible: true
  description:
    visible: true
  tableOfContents:
    visible: true
  outline:
    visible: true
---

# MinionX Administrator & Developer Documentation

{% hint style="info" %}
**Production Manual (`v1.0.4`):** Covers Paper `libraries:` loading, SQLite WAL, HikariCP MySQL pooling, Schema v4 migrations & backups, runtime quarantine recovery, protection hooks, and the Java Developer API.
{% endhint %}

This technical manual covers production installation, storage engine configuration (`YAML`, `SQLite`, `MySQL`), Schema v4 migration & backups, Studio persistence, anti-dupe/quarantine architecture, protection hooks, and the Java Developer API.

---

## Quick Section Index

<table data-view="cards">
  <thead>
    <tr>
      <th></th>
      <th data-hidden data-card-target data-type="content-ref"></th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Installation &amp; Quick Start</strong><br>Paper/Java requirements, Paper runtime libraries resolution, and JAR deployment.</td>
      <td><a href="installation-and-quickstart.md">Installation &amp; Quick Start</a></td>
    </tr>
    <tr>
      <td><strong>Work Cycles &amp; Storage</strong><br>Bounded scheduler, SQLite WAL, HikariCP MySQL pooling, Schema v4, and migration.</td>
      <td><a href="work-cycles-and-storage.md">Work Cycles &amp; Storage</a></td>
    </tr>
    <tr>
      <td><strong>Studios &amp; Tier Customization</strong><br>All 6 Creator Studio internals, per-minion max tiers, and multi-item requirements.</td>
      <td><a href="studios-and-tier-customization.md">Studios &amp; Tier Customization</a></td>
    </tr>
    <tr>
      <td><strong>Compactors, Items &amp; Drops</strong><br>Unified custom item schema, Super Compactor 3000 isolation, and multi-drop rates.</td>
      <td><a href="compactors-items-and-drops.md">Compactors, Items &amp; Drops</a></td>
    </tr>
    <tr>
      <td><strong>Operator Hub &amp; Quarantine</strong><br>Runtime auto-quarantine circuit breaker, auto-recovery, and escrow ledger recovery.</td>
      <td><a href="operator-hub-and-quarantine.md">Operator Hub &amp; Quarantine</a></td>
    </tr>
    <tr>
      <td><strong>Integrations &amp; Protection</strong><br>9-point claim boundaries, MythicMobs, economy, RPG skills, and PAPI placeholders.</td>
      <td><a href="integrations-and-protection.md">Integrations &amp; Protection</a></td>
    </tr>
    <tr>
      <td><strong>Commands &amp; Permissions</strong><br>Full admin/player command matrix, /minion backup &amp; migrate, and permission nodes.</td>
      <td><a href="commands-and-permissions.md">Commands &amp; Permissions</a></td>
    </tr>
    <tr>
      <td><strong>Troubleshooting &amp; FAQ</strong><br>Production diagnostics for compression isolation, storage recovery, and offline caps.</td>
      <td><a href="troubleshooting-and-faq.md">Troubleshooting &amp; FAQ</a></td>
    </tr>
    <tr>
      <td><strong>Developer API &amp; Events</strong><br>Maven 1.0.4 provided dependency, static MinionXAPI methods, and Bukkit events.</td>
      <td><a href="developer-api.md">Developer API &amp; Events</a></td>
    </tr>
  </tbody>
</table>
