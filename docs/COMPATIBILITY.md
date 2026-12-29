---
title: Installation and versions
parent: Guides
nav_order: 2
---

# Installation and versions

## Choose the right build

Use the same Starforge JAR on the server and every client. Two builds cover more than one Minecraft version.

- For Minecraft **26.1, 26.1.1 or 26.1.2**, use the JAR ending in `+26.1.2.jar`.
- For Minecraft **26.4 or 26.4.1**, use the JAR ending in `+26.4.1.jar`.
- For **1.21.1, 26.2 or 26.3**, match the version after `+` exactly.

The table lists the five build targets. Choose a NeoForge loader for your exact Minecraft version that also works with the rest of your pack.

| Build target | Java | NeoForge minimum declared | Built with | KubeJS plugin |
|---|---|---|---|---|
| 1.21.1 | 21 | `21.1.200` | `21.1.268` | Yes |
| 26.1.2 | 25 | `26.1.0.19-beta` | `26.1.2.130` | Yes |
| 26.2 | 25 | `26.2.0.3-beta` | `26.2.0.95` | No |
| 26.3 | 25 | `26.3.0.83` | `26.3.0.119` | No |
| 26.4.1 | 25 | `26.4.0.34-beta` | `26.4.1.3-beta` | No |

All five builds support [player tags and advancements](UNLOCKS.md) and the [Java API](JAVA_API.md). You can play without any integration mods.

## Install the jar

1. Close the game or stop the server. Put one matching Starforge jar in the instance's `mods/` folder. For example, the 26.2 jar ends in `+26.2.jar`.
2. For multiplayer, use the same build on the server and every client. A client with an incompatible menu protocol cannot join.
3. Start the game and look for **Starforge Enchanting Table** under **Functional Blocks** in Creative. In Survival, [craft it](guides/getting-started.md#craft-the-table).
4. Open the table with a plain book. A search for `Protection` should find Protection in an unmodified pack.

To change prices or unlocks, edit the [server config](modpack-configuration.md#which-file-to-edit). Players receive the menu's settings when they open it.

## NeoEnchants

With a matching NeoEnchants build installed, put a book in the input and type `@neoenchants`. Try `neoenchants:vein_mine` for the specific enchantment. If it appears on the book but not on a tool, check the tool's support for Vein Mine.

[Extra levels](modpack-configuration.md#prices-and-levels) raise the level stored on the item. Each mod controls how the level affects gameplay. With the default NeoEnchants settings, Vein Mine can break up to 64 connected blocks at V and 144 at X. The effective level also depends on the limits in `config/neoenchants.json`.

## Open Parties and Claims

With [Open Parties and Claims](https://modrinth.com/mod/open-parties-and-claims) installed, Starforge follows the claim's block-use rules. Anyone allowed to use the table can spend or withdraw its shared diamonds. A Starforge progression lock only controls enchanting.

If the claim changes while the table is open, the server rechecks access. Losing access closes the menu, returns private items and leaves the shared slot in the table. A pending purchase cannot charge the player after access is lost. Changing claim settings does not grant enchantment unlocks.

On 26.4.1, Open Parties and Claims 0.34.2 requires **NeoForge 26.4.1.7-beta or newer**. This is higher than the version used for Starforge's regular build.

## Apotheosis and Apothic Enchanting

[Apothic Enchanting](https://modrinth.com/mod/apothic-enchanting) supplies the enchantment caps. On 1.21.1 and 26.1.2 you can [enable hard ceilings](modpack-configuration.md#apothic-enchanting-ceilings) with or without the main Apotheosis mod. Only the server reads these limits. They apply to Starforge purchases, including explicit overrides. Affix bonuses, loot and anvil rules stay with their respective mods.

## Other mods and datapacks

Starforge reads the server's loaded enchantments and the [offered tag](ENCHANTMENTS.md). For gear it also checks the item's supported enchantments. Modded compatibility rules and conflicts still apply. Anvils, loot, vanilla enchanting and other mods' menus keep their own level limits and costs.

[KubeJS setup and dependencies](KUBEJS.md#availability) · [Troubleshooting](guides/testing.md)
