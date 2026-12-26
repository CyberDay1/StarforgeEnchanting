---
title: "Scripting & Java"
nav_order: 4
has_children: true
has_toc: false
---

# Scripting & Java

If a quest can run a vanilla command, give the player a [tag](UNLOCKS.md) and let Starforge handle the check. For progress that only your script or mod can read, use a listener.

| Integration | Minecraft versions | Entry point |
|---|---|---|
| [KubeJS](KUBEJS.md) | 1.21.1 and 26.1.2 | `StarforgeEvents.access` in a server script |
| [Java API](JAVA_API.md) | All five builds | `StarforgeAccessEvent` on the NeoForge game bus |

All listeners share grants. To require two conditions together, check both before granting access and avoid any additional grant for that gate.
