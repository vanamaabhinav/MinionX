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

| Category | Page | Focus |
|---|---|---|
| **Deployment & Architecture** | **[Installation & Quick Start](installation-and-quickstart.md)** | Requirements, Paper `libraries:` resolution, JAR deployment |
| **Deployment & Architecture** | **[Work Cycles & Storage](work-cycles-and-storage.md)** | Generation/harvest loop, SQLite WAL, HikariCP MySQL, Schema v4 |
| **Content & Engine** | **[Studios & Tier Customization](studios-and-tier-customization.md)** | All 6 Studios internals, per-minion overrides, `tier-styles` |
| **Content & Engine** | **[Compactors, Items & Drops](compactors-items-and-drops.md)** | Super Compactor 3000 isolation, unified custom schema, multi-drop |
| **Operations & Security** | **[Operator Hub & Quarantine](operator-hub-and-quarantine.md)** | `/minionx`, runtime auto-quarantine circuit breaker, escrow recovery |
| **Operations & Security** | **[Integrations & Protection](integrations-and-protection.md)** | 9-point claim checks, co-op rules, economy, skills, placeholders |
| **Reference & API** | **[Commands & Permissions](commands-and-permissions.md)** | Complete command matrix, `/minion backup` & `/minion migrate`, permission nodes |
| **Reference & API** | **[Troubleshooting & FAQ](troubleshooting-and-faq.md)** | Common production checks and operational diagnostics |
| **Reference & API** | **[Developer API & Events](developer-api.md)** | Maven `1.0.4` dependency, registry hooks, Bukkit events |
