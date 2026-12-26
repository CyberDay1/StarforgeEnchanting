---
title: Testing and troubleshooting
parent: Guides
nav_order: 5
---

# Testing and troubleshooting

Start in Survival with a plain book and no search filter. Creative skips payment, so it can hide a pricing mistake. It still checks unlock rules.

## Read the preview

| What you see | What to check |
|---|---|
| **No matches** | Right-click the search field to clear it. Try a plain book and the full ID. |
| **Enchanting is locked for you at this table.** | Check the `enchanting` rule and `requireEnchantingAccess`. |
| **You haven't unlocked this enchantment.** | Check the individual ID in `unlockRules` and `lockedEnchantments`. |
| **Extra locked** | Check the `overenchanting` rule and `requireOverenchantingAccess`. Normal levels can still be bought. |
| **Already at max level** | Read the loaded cap and `extraLevels`. A grant alone cannot raise the cap. |
| **Conflicts with …** | Check the enchantments already on the item. Try a fresh item to isolate the conflict. |
| **XP short** | The cost is in XP points. Check the number beside **have**. |
| **XP too high** | The game cannot represent the exact balance after payment. Reduce the player's unusually large XP balance before trying again. |
| **Starforge prices or access changed** | Reopen the menu for a fresh quote and current permissions. |

## Check the list

1. Search for the full ID on a book, for example `neoveinminer:vein_mine`.
2. If it appears on the book, try an unenchanted pickaxe. A difference points to item support.
3. If it is missing on both, check that the server loaded the mod or datapack and that the ID belongs to [the offered tag](../ENCHANTMENTS.md).
4. Check the server log for missing references, reload the datapack and reopen the table.

## Test an unlock

Use [the quest example](../COOKBOOK.md#gate-vein-mine-with-a-quest) with NeoVeinminer installed. Start with a player who lacks `pack.miner` and has enough XP and diamonds to buy Vein Mine I.

![The row shows Locked and the preview explains that Vein Mine has not been unlocked.](../assets/images/locked.png)

1. Confirm that the book lists Vein Mine as **Locked** and ordinary enchantments remain available.
2. Run `/tag @s add pack.miner` as that player with operator permissions. Reopen the menu and select Vein Mine I.
3. Keep the preview open. From the server console run `tag PlayerName remove pack.miner` with the buyer's name.
4. Click **Enchant**. The book, XP and diamonds should stay unchanged. Reopen the table to see the lock again.

If access remains, check for another grant from [a script](../KUBEJS.md) or [Java listener](../JAVA_API.md). If everyone is locked out, search the server log for `Starforge purchases disabled` and the failing `access.unlockRules` entry.

## Check which config loaded

Stop the server before editing. A world override wins over the instance file. Check the [version-specific folder](../modpack-configuration.md#which-file-to-edit). Use `/reload` for datapacks and restart after changing server TOML.

When [reporting an issue](https://github.com/CyberDay1/StarforgeEnchanting/issues), include the Minecraft, NeoForge and Starforge versions, the item and enchantment IDs, the relevant config lines and the steps that reproduced it.
