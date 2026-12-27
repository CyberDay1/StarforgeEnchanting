---
title: Prices and settings
parent: Pack reference
nav_order: 1
---

# Configuring Starforge Enchanting

## Which file to edit

Install matching Starforge builds on the server and clients. Version 1.0.1 uses network protocol 5. In singleplayer, the integrated server reads the instance configuration.

Start the game or server once to generate `config/starforge_enchanting-server.toml`. Edit it while the server is stopped, then restart. For a pack that wants two extra levels, use the [example TOML](starforge_enchanting-server.toml). The shipped defaults keep normal enchantment limits and require no unlocks.

NeoForge also supports a world-specific file of the same name. Use the world's `serverconfig/` folder on 1.21.1, 26.1.2 and 26.2, or `syncedconfig/` on 26.3 and 26.4.1. A world override takes precedence over the instance file.

Use one pair of brackets for each section header, such as `[pricing]`, `[overenchanting]` or `[access]`. Missing sections receive defaults. If you accidentally write `[[access]]` or `access = false`, Starforge leaves the file intact and blocks purchases until you fix the section. Check the server log for the affected header.

## Prices and levels

| Section | Key | Default | Allowed values |
|---|---|---|---|
| `pricing` | `xpPerLevel` | 160 | 0 to 1,000,000 XP points |
| `pricing` | `diamondsPerLevel` | 1 | 0 to 65,535 diamonds |
| `overenchanting` | `extraLevels` | 0 | 0 to 254 |
| `overenchanting` | `extraLevelMultiplier` | 2.0 | 1.0 to 100.0 |

The global price applies to every enchantment. Zero disables that currency. Setting both prices to zero makes purchases free. Creative players skip payment and still need access. The table spends stored diamonds first, then the buyer's inventory and offhand.

Use whole numbers for both prices and the number of extra levels. Only the multiplier accepts fractions. Invalid values disable purchases. Look for `Starforge purchases disabled` in the server log, correct the named setting and reopen the table after the configuration reloads.

Starforge starts from each enchantment's loaded maximum, including changes made by mods and datapacks. Extra levels apply to every offered enchantment, up to the item storage limit of 255. Existing higher levels remain on the item. Item compatibility, conflicts and the `starforge_enchanting:offered` tag still apply.

Test high levels on the intended equipment. Vanilla anvils can cap an enchantment transferred from a book, and some effects stop scaling. Piercing can fail above level 127. With vanilla fishing, fish never bite at Lure VI or higher.

Check that players can afford at least one level at a time. Under standard stack limits, 36 inventory slots, the offhand and the table together hold at most 2,432 diamonds. Starforge skips armor slots, even if a mod lets players equip diamonds there.

## What an upgrade costs

Use the [upgrade calculator](guides/upgrade-cost.html) to try your settings before changing the server config.

Only newly added levels cost anything. Each level **above** the loaded maximum costs the base price times the multiplier. Starforge rounds XP and diamonds up separately for each such level. Buying several levels together costs the same as buying them individually.

For an enchantment with a normal cap of V, a base price of 37 XP and 3 diamonds, and a multiplier of 1.5, each extra level costs 56 XP and 5 diamonds. Upgrading III to VII costs two normal and two extra levels, or **186 XP and 16 diamonds**.

![A custom pack previews Vein Mine VII on a blank book at 297 XP and 25 diamonds.](assets/images/extra-levels.png)

Here the same prices apply to a **blank book**. Five normal levels cost 185 XP and 15 diamonds. Two extra levels bring the total to 297 XP and 25 diamonds. The shared slot pays 24 diamonds and the player supplies one. [How mods handle extra levels](COMPATIBILITY.md#neoveinminer).

## Access controls

Enable only the gates your pack needs. These settings apply to purchases at the Starforge table. Players can still use the shared diamond slot. Vanilla enchanting, anvils, loot and other mods' menus keep their own rules.

### Advancements and player tags

Use [unlock rules](UNLOCKS.md) to grant purchases through vanilla tags and advancements. A rule automatically locks its target. [Download the example TOML](advancements-and-tags/starforge_enchanting-server.toml) or merge the example `unlockRules` list into your existing `[access]` section.

### Integration locks

| `[access]` setting | Default | Grant required |
|---|---|---|
| `requireEnchantingAccess` | `false` | `ENCHANTING` for any purchase |
| `lockedEnchantments` | `[]` | `ENCHANTMENT` for the matching enchantment ID |
| `requireOverenchantingAccess` | `false` | `OVERENCHANTING` for a target above the loaded maximum |
| `unlockRules` | `[]` | One [rule per target](UNLOCKS.md) using `any` or `all` |

All applicable gates must pass. For instance, with both switches enabled and `lockedEnchantments = ["minecraft:fortune", "neoveinminer:vein_mine"]`, a player buying Fortune IV above a cap of III needs the general grant, the Fortune grant and the extra-level grant. A grant cannot increase the configured cap.

Supply exact, lowercase namespaced IDs, up to 256 characters each. If the two lists contain more than 1,024 unique enchantment IDs combined, Starforge blocks purchases until you shorten the list. **A matching rule, server script or Java listener can each grant the same gate.** Remove other grants for that target if you want its config rule to be mandatory.

## KubeJS server scripts

The [KubeJS guide](KUBEJS.md) covers supported builds, dependencies and a complete tag-based listener. To check XP levels or quest progress, see [custom progression](KUBEJS.md#custom-progression).

## NeoForge integration

The [Java API](JAVA_API.md) lets another mod grant each gate through `StarforgeAccessEvent` on all five builds. Grants from scripts, Java and native rules are additive.

## Client settings

To hide the floating stars above placed tables, close the game and edit **`config/starforge_enchanting-client.properties`** on that client.

```properties
table_stars=false
```

Restart the client. Set the value back to `true` to restore the stars. The glints **inside the menu** follow Minecraft's screen effects scale. Set that slider to zero for a still menu.

[Recipes for common pack settings](COOKBOOK.md) · [Test a change](guides/testing.md)
