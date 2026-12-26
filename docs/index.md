---
title: Home
layout: home
nav_order: 1
permalink: /
---

<div class="forge-hero">
  <span class="orbit" aria-hidden="true"></span>
  <h1>Starforge Enchanting</h1>
  <p>Choose your enchantment and level. Pay for the upgrade with XP and diamonds.</p>
  <div class="forge-actions"><a class="btn btn-primary" href="{{ '/guides/getting-started.html' | relative_url }}">First enchantment</a><a class="btn" href="{{ '/COOKBOOK.html' | relative_url }}">Pack examples</a></div>
</div>

## Start here

**NeoForge** · [Choose your build](COMPATIBILITY.md) for Minecraft 1.21.1, 26.1.2, 26.2, 26.3 or 26.4.1.

| If you are… | Start with | Then try |
|---|---|---|
| Playing | [Craft the table](guides/getting-started.md#craft-the-table) | [Search by name or mod](guides/getting-started.md#search-the-list) |
| Running a server | [Set prices](modpack-configuration.md) | [Manage shared diamonds](guides/getting-started.md#shared-diamonds) |
| Making a modpack | [Unlocks and quests](UNLOCKS.md) | [Allow extra levels](COOKBOOK.md#allow-two-extra-levels) |
| Building a datapack | [Choose which enchantments appear](ENCHANTMENTS.md) | [Test your changes](guides/testing.md) |
| Writing an integration | [KubeJS](KUBEJS.md) | [Java API](JAVA_API.md) |

## What does an upgrade cost?

<div class="forge-price"><span class="xp">160 XP points</span><span class="diamond">1 diamond</span><span>per added level</span></div>

Going from Efficiency III to V adds two levels, so the default price is **320 XP points and two diamonds**. The preview shows the exact charge before you click **Enchant**.

[Calculate an upgrade](guides/upgrade-cost.html) with your server's prices and level limits.

![A book with Vein Mine V selected. The table shows 800 XP points and five diamonds.](assets/images/vein-mine.png)

This example uses [NeoVeinminer](COMPATIBILITY.md#neoveinminer). To try the table with just Starforge, start with [Protection on a book](guides/getting-started.md#enchant-a-book).

[All guides](START_HERE.md) · [Troubleshooting](guides/testing.md)
