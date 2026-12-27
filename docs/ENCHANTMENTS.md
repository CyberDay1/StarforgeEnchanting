---
title: Offered enchantments
parent: Pack reference
nav_order: 3
---

# Offered enchantments

Starforge builds its list from the enchantment tag `#starforge_enchanting:offered`. By default it includes `#minecraft:in_enchanting_table`, including additions made by mods and datapacks.

Try a **plain book** first. It lists enchantments in the offered tag whose full IDs fit the **256-character limit**. Count the namespace, colon and path together. Starforge skips longer IDs so every listed enchantment can fit in a purchase request. The search field accepts the same 256 characters.

Gear narrows the list to enchantments the item supports. A [player lock](UNLOCKS.md) leaves the row visible, and conflicts can still block the purchase. Hover over a [search result](guides/getting-started.md#search-the-list) to check its full ID.

## Add Mending

This datapack adds Mending at Starforge tables and leaves the vanilla table's list alone. Create the following folder in the world's `datapacks/` directory.

```text
starforge-mending/
  pack.mcmeta
  data/starforge_enchanting/tags/enchantment/offered.json
```

**`pack.mcmeta` for 1.21.1**

```json
{
  "pack": {
    "description": "Offer Mending at Starforge tables",
    "pack_format": 48
  }
}
```

**`pack.mcmeta` for 26.1.2**

```json
{
  "pack": {
    "description": "Offer Mending at Starforge tables",
    "min_format": 101,
    "max_format": 101
  }
}
```

For other 26.x builds change both numbers to the data format major for the version.

| Minecraft | `min_format` | `max_format` |
|---|---|---|
| 26.1.2 | 101 | 101 |
| 26.2 | 107 | 107 |
| 26.3 | 121 | 121 |
| 26.4.1 | 129 | 129 |

**`data/starforge_enchanting/tags/enchantment/offered.json` on all five versions**

```json
{
  "replace": false,
  "values": ["minecraft:mending"]
}
```

Run `/reload` as an operator. Check `/datapack list enabled`, then open the table, insert a book and search for `minecraft:mending`. You should also still see Protection when you clear the filter.

## Limit the list

To offer only a small set, replace the contents of the same `offered.json` file. This example includes NeoVeinminer when present.

```json
{
  "replace": true,
  "values": [
    "minecraft:efficiency",
    "minecraft:unbreaking",
    { "id": "neoveinminer:vein_mine", "required": false }
  ]
}
```

`replace` clears entries from lower-priority packs. A pack with higher priority can still add entries. With this example active, search for Protection on a book to check that the previous list was replaced.

[Missing an enchantment?](guides/testing.md#check-the-list) · [Change who can buy it](UNLOCKS.md)
