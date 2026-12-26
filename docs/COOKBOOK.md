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

With the default base price and a loaded cap of V, going from V to VII costs **640 XP points and four diamonds**. Levels VI and VII each cost twice the normal rate. This setting affects every offered enchantment.

## Gate Vein Mine with a quest

```toml
[access]
unlockRules = ["neoveinminer:vein_mine any tag:pack.miner"]
```

Give the quest a command reward that runs `tag PlayerName add pack.miner` on the server. Replace `PlayerName` with the quest system's player placeholder. For a manual check in-game, run `/tag @s add pack.miner` as an operator and reopen the table with a book.

[NeoVeinminer](COMPATIBILITY.md#neoveinminer) must supply the enchantment. A grant alone cannot add it to the table.

## Reserve extra levels for dragon slayers

```toml
[overenchanting]
extraLevels = 1
extraLevelMultiplier = 3.0

[access]
unlockRules = ["overenchanting any advancement:minecraft:end/kill_dragon"]
```

Everyone can buy normal levels. Once the player has the advancement, the table offers one more level at triple the base price.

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
