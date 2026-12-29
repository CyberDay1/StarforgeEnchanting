---
title: Testing and troubleshooting
parent: Guides
nav_order: 5
---

# Testing and troubleshooting

Start in Survival with a plain book and no search filter. Creative skips payment, so it can hide a pricing mistake. It still checks unlock rules.

## Missing stars

The three stars above a placed table are decorative. If the table opens but the stars are missing, try these checks.

1. Move within 32 blocks of the table.
2. Leave the space directly above the table empty. Even a transparent block such as glass can block the orbit.
3. If only one player is missing the stars, check that player's [client settings](../modpack-configuration.md#client-settings). Set `table_stars=true` and restart their game.

For the glints inside the menu, raise Minecraft's **Screen Effects** slider above zero. Set it to zero to keep the menu still.

## Read the preview

If the server declines a payment, the right panel explains why and confirms that nothing was spent. Only the buyer sees the message.

| What you see | What to check |
|---|---|
| **No offers** | Try a book. If it also has no offers, check the server log for missing IDs in the offered tag. Correct the datapack and reload it. |
| **No matches** | Right-click the search field to clear it. Try a plain book and the full ID. |
| **Enchanting is locked for you at this table.** | Check the `enchanting` rule and `requireEnchantingAccess`. |
| **You haven't unlocked this enchantment.** | Check the individual ID in `unlockRules` and `lockedEnchantments`. |
| **Extra locked** | Check the `overenchanting` rule and `requireOverenchantingAccess`. Normal levels can still be bought. |
| **Already at max level** | Check `extraLevels`, the [individual limit](../modpack-configuration.md#extra-level-limits) and any [Apothic ceiling](../modpack-configuration.md#apothic-enchanting-ceilings). For modded enchantments without an override, also check `moddedExtraLevels`. A grant alone cannot raise the cap. |
| **Apothic Enchanting disables this enchantment.** | The pack has set its effective level cap to zero. Ask the pack author whether this is intentional. |
| **Enchantment limits unavailable.** | Wait for Apothic Enchanting to finish loading, then reopen the table. If this persists, check the server log for `Starforge cannot read Apothic Enchanting limits`. |
| **Conflicts with …** | Check the enchantments already on the item. Try a fresh item to isolate the conflict. |
| **XP short** | The cost is in XP points. Check the number beside **have**. |
| **Your cost changed** | Check the new split. Press **Review cost** to accept the increase, then **Enchant** to buy. If the server rejected a pending purchase, select the enchantment again. No payment was taken. |
| **Payment failed** | Check your current XP and diamonds, then select the enchantment again. |
| **Item refused upgrade** | Check whether the item supports the selected level. A conversion can also fail if it changes another enchantment or activates a conflicting, locked or over-limit enchantment. |
| **Anvils cap book levels** | Apply extra levels directly to the gear. A vanilla anvil can discard the extra levels on transfer. |
| **Effect may be capped** | Check whether the enchantment gives an additional benefit above its normal maximum. |
| **Piercing may fail** | Choose level 127 or lower. Test projectile behavior in your pack before enabling higher levels. |
| **Fish may never bite** | Use Lure V or lower. In vanilla fishing, Lure VI or higher keeps resetting the wait for a bite. |
| **XP too high** | The game cannot represent the exact balance after payment. Reduce the player's unusually large XP balance before trying again. |
| **Settings changed** | Reopen the menu for a fresh quote and current permissions. |

## Check the list

1. Insert a plain book. Search for the full ID, for example `neoenchants:vein_mine`. A search with a colon matches from the start of the ID. Hover over a result to confirm the full ID.
2. If it appears on the book, try an unenchanted pickaxe. A difference points to item support.
3. If it is missing on both, check the ID length. Starforge skips IDs longer than 256 characters, including the namespace and colon. The search field accepts up to 256 characters.
4. Check that the server loaded the mod or datapack and that the ID belongs to [the offered tag](../ENCHANTMENTS.md). Check the server log for missing references, reload the datapack and reopen the table.

## Test an unlock

Use [the quest example](../COOKBOOK.md#gate-vein-mine-with-a-quest) with NeoEnchants installed. Start with a player who lacks `pack.miner` and has enough XP and diamonds to buy Vein Mine I.

![The row shows Locked and the preview explains that Vein Mine has not been unlocked.](../assets/images/locked.png)

1. Confirm that the book lists Vein Mine as **Locked** and ordinary enchantments remain available.
2. Run `/tag @s add pack.miner` as that player with operator permissions. Reopen the menu and select Vein Mine I.
3. Keep the preview open. From the server console run `tag PlayerName remove pack.miner` with the buyer's name.
4. Click **Enchant**. The book, XP and diamonds should stay unchanged. Reopen the table to see the lock again.

If access remains, check for another grant from [a script](../KUBEJS.md) or [Java listener](../JAVA_API.md). If everyone is locked out, search the server log for `Starforge purchases disabled`. The message identifies the setting or list entry to correct.

## Check which config loaded

Stop the server before editing. A world override wins over the instance file. Check the [version-specific folder](../modpack-configuration.md#which-file-to-edit). Use `/reload` for datapacks and restart after changing server TOML.

When [reporting an issue](https://github.com/CyberDay1/StarforgeEnchanting/issues), include the Minecraft, NeoForge and Starforge versions, the item and enchantment IDs, the relevant config lines and the steps that reproduced it.
