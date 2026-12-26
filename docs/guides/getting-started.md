---
title: First enchantment
parent: Guides
nav_order: 3
---

# Your first enchantment

Make a **Protection I** book with the default server settings. Bring a plain book, one diamond and **160 XP points**. If you're starting from zero XP, reaching level 10 gives you exactly 160 points.

## Craft the table

Getting a Nether Star unlocks the recipe in your recipe book. Arrange the ingredients in a crafting table.

| Left | Center | Right |
|---|---|---|
| Nether Star | Block of Lapis Lazuli | Nether Star |
| Netherite Ingot | Enchanting Table | Netherite Ingot |
| Block of Diamond | Dragon Head | Block of Diamond |

Place the Starforge Enchanting Table and right-click it. You can use it without bookshelves or loose lapis. For a test world, use `/give @s starforge_enchanting:enchanting_table` with commands enabled.

![Three stars float over a purple Starforge Enchanting Table in a library.](../assets/images/starforge-table.png)

## Enchant a book

1. Put one book in the upper-left slot. Shift-clicking a stack moves one book into the table.
2. Click **Search enchantments** and type `Protection`. Choose **Protection** in the list.
3. Select **I**. Check that the price on the right is **160 XP and one diamond**.
4. Click **Enchant** and take the enchanted book from the same slot. Closing the menu returns your item. If your inventory is full, look for it at your feet.

![Searching for Protection returns four matches. Protection IV is selected on a book.](../assets/images/search.png)

*This player has enough XP and diamonds for Protection IV. Click I to buy just the first level.*

## Search the list

| Type | What you get |
|---|---|
| `protection` | Names or ID paths containing that word |
| `@minecraft` | Enchantments with a namespace starting with `minecraft` |
| `@neoveinminer vein mine` | A mod filter and name together |
| `neoveinminer:vein_mine` | A match from the beginning of the full ID |

Search ignores case and treats spaces, underscores and hyphens alike. Right-click the field or click **×** to clear it. **Enter** or **Esc** leaves the field and keeps the text. Scroll over the list or drag the scrollbar to see more results.

## Choose a level

Starforge suggests the highest affordable normal level. If you cannot afford the next level, the preview tells you what is missing. When the allowed cap is above V, use the arrows to change the target. If you already have the normal maximum, the next available step can be an [extra level](../modpack-configuration.md#prices-and-levels).

A purchase changes the item in place. Select the enchantment again to upgrade it further. Incompatible enchantments stay visible so you can check what conflicts.

## Shared diamonds

**Anyone using this table can spend or withdraw the diamonds in its upper-right slot.** A lock on enchanting still leaves this slot accessible. Leave it empty if you want to keep your diamonds private.

![Hovering the diamond slot explains shared storage and payment order.](../assets/images/shared-diamonds.png)

- Shift-click diamonds to deposit them. Shift-click the stored stack to take it back.
- The table spends stored diamonds first, then the buyer's inventory and offhand. A three-diamond purchase with two stored takes one of yours.
- Closing the menu leaves the remaining diamonds in that table. Breaking the table drops them. Other players cannot take your gear from your own input slot.

[Change the price](../modpack-configuration.md) · [Why is Enchant disabled?](testing.md#read-the-preview)
