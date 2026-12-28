---
title: Configuration cookbook
parent: Pack reference
nav_order: 4
---

# Configuration cookbook

Use these examples in [the server TOML](modpack-configuration.md#which-file-to-edit). Edit keys inside the existing sections. TOML rejects duplicate section headers. Restart the server after editing.

## Charge XP only

```toml
[pricing]
xpPerLevel = 80
diamondsPerLevel = 0
```

Efficiency III to V costs **160 XP points**. Stored diamonds stay put. To charge diamonds only, set `xpPerLevel = 0` and choose a positive diamond price.

## Allow two extra levels

```toml
[overenchanting]
extraLevels = 2
extraLevelMultiplier = 2.0
```

At the default price, upgrading Efficiency V to VII costs **640 XP points and four diamonds**. Each extra level costs twice the normal rate. With these settings, Protection stops at V and Silk Touch stays at I. See the [vanilla limits](modpack-configuration.md#vanilla-limits).

## Limit extra levels to selected modded enchantments

```toml
[overenchanting]
extraLevels = 2
moddedExtraLevels = 0
enchantmentLimits = ["neoenchants:vein_mine=6", "minecraft:fortune=0"]
```

If [NeoEnchants](COMPATIBILITY.md#neoenchants) sets Vein Mine's normal maximum to V, players can buy VI. Other modded enchantments stay at their normal limits. Fortune also stays at its normal maximum, while other vanilla enchantments follow the built-in limits. To allow one extra level on other modded enchantments, change `moddedExtraLevels` to `1`.

## Gate Vein Mine with a quest

```toml
[access]
unlockRules = ["neoenchants:vein_mine any tag:pack.miner"]
```

Give the quest a command reward that runs `tag PlayerName add pack.miner` on the server. Replace `PlayerName` with the quest system's player placeholder. For a manual check in-game, run `/tag @s add pack.miner` as an operator and reopen the table with a book.

[NeoEnchants](COMPATIBILITY.md#neoenchants) must supply the enchantment. A grant alone cannot add it to the table.

## Reserve extra levels for dragon slayers

```toml
[overenchanting]
extraLevels = 1
extraLevelMultiplier = 3.0

[access]
unlockRules = ["overenchanting any advancement:minecraft:end/kill_dragon"]
```

Everyone can buy normal levels. Once the player has the advancement, eligible enchantments gain one more level at triple the base price.

## Require a milestone and a permission

```toml
[access]
unlockRules = [
    "enchanting any tag:pack.apprentice advancement:minecraft:story/enter_the_nether",
    "minecraft:fortune all tag:pack.miner advancement:minecraft:story/mine_diamond"
]
```

Either the apprentice tag or a trip to the Nether opens ordinary purchases. Fortune also requires the miner tag **and** the Diamonds! advancement.

[All rule fields](UNLOCKS.md) · [Test in Survival](guides/testing.md)
