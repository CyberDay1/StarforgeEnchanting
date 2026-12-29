---
title: Prices and settings
parent: Pack reference
nav_order: 1
---

# Configuring Starforge Enchanting

## Which file to edit

Install matching Starforge builds on the server and clients. Version 1.0.3 uses network protocol 7. Update both sides together. In singleplayer, the integrated server reads the instance configuration.

Start the game or server once to generate `config/starforge_enchanting-server.toml`. Edit it while the server is stopped, then restart. For a pack that wants up to two extra levels, use the [example TOML](starforge_enchanting-server.toml). The shipped defaults keep normal enchantment limits and require no unlocks.

NeoForge also supports a world-specific file of the same name. Use the world's `serverconfig/` folder on 1.21.1, 26.1.2 and 26.2, or `syncedconfig/` on 26.3 and 26.4.1. A world override takes precedence over the instance file.

Use one pair of brackets for each section header, such as `[pricing]`, `[overenchanting]` or `[access]`. Missing sections receive defaults. If you accidentally write `[[access]]` or `access = false`, Starforge leaves the file intact and blocks purchases until you fix the section. The same protection applies to misplaced settings such as `requireEnchantingAccess` under `[access.permissions]` and unknown keys in `[access]`. Check the server log for the path to correct. Keep a backup before editing. If the file is invalid TOML, NeoForge can replace it before Starforge reads it.

## Prices and levels

| Section | Key | Default | Allowed values |
|---|---|---|---|
| `pricing` | `xpPerLevel` | 160 | 0 to 1,000,000 XP points |
| `pricing` | `diamondsPerLevel` | 1 | 0 to 65,535 diamonds |
| `overenchanting` | `extraLevels` | 0 | 0 to 254 |
| `overenchanting` | `extraLevelMultiplier` | 2.0 | 1.0 to 100.0 |
| `overenchanting` | `moddedExtraLevels` | -1 | -1 to 254 |
| `overenchanting` | `useApothicEnchantingLimits` | false | `true` or `false` |
| `overenchanting` | `enchantmentLimits` | `[]` | Up to 256 unique IDs, each with a limit from 0 to 255 |

The global price applies to every enchantment. Zero disables that currency. Setting both prices to zero makes purchases free. Creative players skip payment and still need access. The table spends stored diamonds first, then the buyer's inventory and offhand.

Use whole numbers for both prices and the number of extra levels. Only the multiplier accepts fractions. Invalid values disable purchases. Look for `Starforge purchases disabled` in the server log, correct the named setting and reopen the table after the configuration reloads.

Check that players can afford at least one level at a time. Under standard stack limits, 36 inventory slots, the offhand and the table together hold at most 2,432 diamonds. Starforge skips armor slots, even if a mod lets players equip diamonds there.

## Extra level limits

**`extraLevels = 0` disables all extra levels**, even for enchantments with an override. A positive value sets how many levels Starforge can add above each enchantment's normal maximum. Starforge reads that maximum from the loaded definition, including changes made by mods and datapacks. The table stops at level 255.

Within that ceiling, the table uses the first matching rule.

1. **Exact ID.** An entry in `enchantmentLimits` sets an absolute maximum. Use `0` to disable extra levels for that ID. A limit at or below the normal maximum leaves all normal levels available.
2. **Vanilla.** IDs in the `minecraft` namespace use the [vanilla limits](#vanilla-limits) below.
3. **Other namespaces.** `moddedExtraLevels = -1` follows `extraLevels`. Use `0` to allow only normal levels, or a positive number to limit how many extra levels a modded enchantment can gain.

```toml
[overenchanting]
extraLevels = 3
extraLevelMultiplier = 2.0
moddedExtraLevels = 1
enchantmentLimits = ["minecraft:efficiency=8", "neoveinminer:vein_mine=0"]
```

With the usual Efficiency cap of V, this lets players buy VIII. Reducing `extraLevels` to 2 brings the limit back to VII. Vein Mine from NeoVeinminer stays at its normal maximum. Other modded enchantments can gain one extra level.

Use the exact ID shown when you hover over the search result. For [NeoEnchants](COMPATIBILITY.md#neoenchants), use `neoenchants:vein_mine=0` instead. Each ID must be lowercase and at most 256 characters including the namespace and colon. A duplicate ID or malformed entry blocks purchases until corrected.

### Apothic Enchanting ceilings

On **1.21.1 and 26.1.2**, install Apothic Enchanting and set `useApothicEnchantingLimits = true` under `[overenchanting]`. Leave the setting off to keep Starforge's existing limits. Installing Apotheosis alone does not enable it.

```toml
[overenchanting]
extraLevels = 5
enchantmentLimits = ["minecraft:efficiency=10"]
useApothicEnchantingLimits = true
```

The lower limit wins. If Apothic caps Efficiency at IX, this example stops at IX. If you lower `extraLevels` to 2, Starforge stops at VII. A cap below the normal Minecraft maximum also applies. The table leaves existing items above the cap alone.

On 26.1.2, an Apothic data map can set a separate `level_cap` for the enchantment's effect. With `max_level = 9` and `level_cap = 6`, the table stops at VI. A `level_cap` of `0` blocks purchases for that enchantment. A value of `-1` leaves only the advertised maximum in effect.

Ceilings never grant extra levels. The usual unlock and extra price still start above the enchantment's loaded Minecraft maximum. With `extraLevels = 0`, a higher Apothic limit makes no additional levels available. If the integration is absent or unsupported, Starforge uses its own limits. Reopen the table after changing either mod's settings.

### Vanilla limits

These limits assume the usual vanilla definitions. Players still need enough `extraLevels`, access to the enchantment and a compatible item. The [offered tag](ENCHANTMENTS.md) controls which enchantments appear.

| Maximum | Enchantments |
|---|---|
| VII | Bane of Arthropods, Density, Efficiency, Impaling, Power, Sharpness, Smite |
| VI | Blast Protection, Breach, Feather Falling, Fire Protection, Piercing, Projectile Protection |
| V | Fortune, Looting, Loyalty, Luck of the Sea, Lunge (26.x), Lure, Protection, Respiration, Riptide, Sweeping Edge, Thorns, Unbreaking |
| IV | Fire Aspect, Knockback, Punch, Quick Charge |
| Normal maximum | All other vanilla enchantments, including Aqua Affinity, Channeling, Depth Strider, Flame, Infinity, Multishot and Silk Touch |

Four pieces with Protection V reach the shared protection cap. Combining other protection effects can also reach that cap. Test higher overrides on the intended equipment. Quick Charge V reduces charging time to zero, Lure VI can prevent fish from biting and Piercing can fail above level 127. Vanilla anvils can lower extra levels when transferring an enchantment from a book.

### Upgrading to 1.0.3

Update the server and clients together. Existing prices and level limits remain in effect unless you enable the new Apothic setting. With Open Parties and Claims, losing block-use permission closes an open menu. See the [compatibility guide](COMPATIBILITY.md#open-parties-and-claims).

### Upgrading to 1.0.2

Update the server and all clients together. Keep your existing prices, unlock rules and `extraLevels`. If your pack already allows extra levels, review the new vanilla limits. For example, a pack with `extraLevels = 3` used to offer Efficiency VIII. Add `"minecraft:efficiency=8"` to `enchantmentLimits` to keep offering it. Modded enchantments keep the previous behavior with the default `moddedExtraLevels = -1`.

Starforge preserves higher levels already on items. If a datapack raises the normal maximum above a listed limit, players can still buy through that new normal maximum at the regular price.

**Switching from NeoVeinminer to NeoEnchants?** The enchantment IDs change. A lock on `neoveinminer:vein_mine` leaves `neoenchants:vein_mine` unlocked. Update IDs in `lockedEnchantments`, `unlockRules`, `enchantmentLimits` and any scripts that check them. The [example unlock rules](UNLOCKS.md) cover both IDs. If you use the [KubeJS example](KUBEJS.md#try-the-example-script), update quest rewards and existing players' tags from `pack.unlock.neoveinminer+vein_mine` to `pack.unlock.neoenchants+vein_mine`.

## What an upgrade costs

Use the [upgrade calculator](guides/upgrade-cost.html) to try your settings before changing the server config.

Only newly added levels cost anything. Each level **above** the loaded maximum costs the base price times the multiplier. Starforge rounds XP and diamonds up separately for each such level. Buying several levels together costs the same as buying them individually.

For an enchantment with a normal cap of V, a base price of 37 XP and 3 diamonds, and a multiplier of 1.5, each extra level costs 56 XP and 5 diamonds. Upgrading III to VII costs two normal and two extra levels, or **186 XP and 16 diamonds**.

![A custom pack previews Vein Mine VII on a blank book at 297 XP and 25 diamonds.](assets/images/extra-levels.png)

Here the same prices apply to a **blank book**. Five normal levels cost 185 XP and 15 diamonds. Two extra levels bring the total to 297 XP and 25 diamonds. The shared slot pays 24 diamonds and the player supplies one. [How mods handle extra levels](COMPATIBILITY.md#neoenchants).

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

All applicable gates must pass. For instance, with both switches enabled and `lockedEnchantments = ["minecraft:fortune", "neoenchants:vein_mine"]`, a player buying Fortune IV above a cap of III needs the general grant, the Fortune grant and the extra-level grant. A grant cannot increase the configured cap.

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
