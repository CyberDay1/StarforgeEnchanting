# Starforge Enchanting

Choose an enchantment and its level, see the full price, then pay with XP and diamonds. The **Starforge Enchanting Table** works on gear, books and enchanted books. An upgrade from Efficiency IV to V costs one level of enchanting, even if you bought IV somewhere else.

**NeoForge** · Minecraft **1.21.1**, **26.1.2**, **26.2**, **26.3** and **26.4.1** · Install on the server and each client.

[Starforge guide](https://cyberday1.github.io/StarforgeEnchanting/) · [First enchantment](docs/guides/getting-started.md) · [Upgrade calculator](https://cyberday1.github.io/StarforgeEnchanting/guides/upgrade-cost.html) · [Pack configuration](docs/modpack-configuration.md) · [Build from source](DEVELOPMENT.md)

![Starforge Enchanting Table with three floating stars in a library](docs/assets/images/starforge-table.png)

## I want to…

| Task | Where to start |
|---|---|
| Install the right jar | [Minecraft, Java and NeoForge versions](docs/COMPATIBILITY.md) |
| Craft a table or look up an enchantment | [First enchantment](docs/guides/getting-started.md) |
| Share diamonds at a community table | [Who can spend or withdraw them](docs/guides/getting-started.md#shared-diamonds) |
| Change the price or allow higher levels | [Prices and levels](docs/modpack-configuration.md#prices-and-levels) |
| Unlock purchases with quests or advancements | [Player tags and advancement rules](docs/UNLOCKS.md) |
| Add Mending or limit the list to specific enchantments | [Offered enchantments](docs/ENCHANTMENTS.md) |
| Integrate another mod | [Claims and Apotheosis](docs/COMPATIBILITY.md#open-parties-and-claims) · [KubeJS](docs/KUBEJS.md) · [Java API](docs/JAVA_API.md) |
| Figure out why a purchase failed | [Testing and troubleshooting](docs/guides/testing.md) |

## Crafting

| Left | Center | Right |
|---|---|---|
| Nether Star | Block of Lapis Lazuli | Nether Star |
| Netherite Ingot | Enchanting Table | Netherite Ingot |
| Block of Diamond | Dragon Head | Block of Diamond |

Place the table and right-click it. You can leave the diamond slot empty and pay from your inventory. **Anyone using that table can take diamonds left in the slot.** Your gear stays private.

## Defaults

- Each added level costs **160 XP points and one diamond**. Bookshelves have no effect on the price or selection.
- Starforge follows the loaded enchantment limits. Extra levels and access restrictions start off.
- The default list follows `#minecraft:in_enchanting_table`. Other mods can contribute enchantments through tags, including [Vein Mine from NeoEnchants](docs/assets/images/vein-mine.png).
- Open Parties and Claims protects access to the whole table. Packs can opt into Apothic Enchanting ceilings on 1.21.1 and 26.1.2.
- Every build supports config rules and the Java event. KubeJS integration is available on 1.21.1 and 26.1.2.

See the [configuration cookbook](docs/COOKBOOK.md) for examples and [Development](DEVELOPMENT.md) for builds and GameTests.
