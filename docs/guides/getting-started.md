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

Place the Starforge Enchanting Table and right-click it. Leave one block of air above it so the [three stars can orbit](testing.md#missing-stars). The table still works under a low ceiling. You can enchant without bookshelves or loose lapis. For a test world, use `/give @s starforge_enchanting:enchanting_table` with commands enabled.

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
| `@neoenchants vein mine` | A mod filter and name together |
| `neoenchants:vein_mine` | A match from the beginning of the full ID |

Search ignores case and treats spaces, underscores and hyphens alike. Hover over a result to see its full enchantment ID. Right-click the field or click **×** to clear it. **Enter** or **Esc** leaves the field and keeps the text. Scroll over the list or drag the scrollbar to see more results.

## Keyboard controls

With an item in the table, press **Ctrl+F** and type a name. Press **Down** to select the first visible match. The Minecraft narrator can read the selection, cost, warnings and reasons an upgrade is unavailable.

| Keys | Action |
|---|---|
| Up / Down | Move through the enchantments |
| Left / Right | Adjust the target by one level |
| Page Up / Page Down | Raise or lower the target by ten levels |
| Home / End | Jump to the first available level or the maximum |
| Ctrl+Enter | Buy the displayed upgrade after leaving the search field |

## Choose a level

Starforge suggests the highest affordable normal level. If you cannot afford the next level, the preview tells you what is missing. When the allowed cap is above V, use the arrows to change the target.

Extra levels are off by default. If your pack allows two extra levels, you might see Efficiency VII, Protection V and Silk Touch I at the same table. Each enchantment has its own [level limit](../modpack-configuration.md#extra-level-limits).

A purchase changes the item in place. Select the enchantment again to upgrade it further. Incompatible enchantments stay visible. Hover over a long conflict or lock message to read the full text.

For levels above the normal cap, **enchant your gear directly**. Vanilla anvils can reduce the level when transferring an enchantment from a book. Hover over a warning in the price panel for details.

## Shared diamonds

**Anyone using this table can spend or withdraw the diamonds in its upper-right slot.** A lock on enchanting still leaves this slot accessible. Leave it empty if you want to keep your diamonds private.

![Hovering the diamond slot explains shared storage and payment order.](../assets/images/shared-diamonds.png)

- Shift-click diamonds to deposit them. Shift-click the stored stack to take it back.
- The table spends stored diamonds first, then the buyer's inventory and offhand. A three-diamond purchase with two stored takes one of yours.
- Closing the menu leaves the remaining diamonds in that table. Breaking the table drops them. Other players cannot take your gear from your own input slot.
- If you die with the table open and `keepInventory` is off, items with Curse of Vanishing disappear from the input and cursor. Other items drop at your feet. With `keepInventory` on, you keep both stacks, including cursed items, and any overflow drops at your feet.

If the server stops unexpectedly, Starforge restores the input and cursor from your last completed player save when you rejoin. Check your inventory and the ground at your feet. Shared diamonds stay in the table's world save. Changes after the last save can still be lost.

[Change the price](../modpack-configuration.md) · [Why is Enchant disabled?](testing.md#read-the-preview)
