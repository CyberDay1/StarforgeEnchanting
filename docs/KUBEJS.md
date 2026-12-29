---
title: KubeJS
parent: "Scripting & Java"
nav_order: 1
---

# KubeJS Integration

Use `StarforgeEvents.access` to decide who can buy enchantments at a
Starforge table. A server script can check quest progress, a player's XP
level or any other condition your pack exposes to KubeJS.

> **Only need advancements or player tags?** [Built-in unlock rules](UNLOCKS.md)
> handle both on all five versions. See [Start here](START_HERE.md) for setup
> and [Modpack configuration](modpack-configuration.md) for prices and caps.

---

## Availability

KubeJS is optional. The Starforge builds for **1.21.1** and **26.1.2** include
the plugin. The same server script works on both. These are the combinations
tested with NeoEnchants.

| Minecraft | KubeJS | Supporting mods |
|---|---|---|
| 1.21.1 | [2101.7.2-build.381](https://modrinth.com/mod/kubejs/version/GDXCpKlp) | [Rhino 2101.2.8-build.91](https://modrinth.com/mod/rhino/version/SqkDvOLG) |
| 26.1.2 | [26.1.2-8.0.9](https://modrinth.com/mod/kubejs/version/ti729rEI) | [Rhino 2101.2.8-build.91](https://modrinth.com/mod/rhino/version/SqkDvOLG) and [Better Advanced Tooltips 2601.1.0-build.11](https://modrinth.com/project/better-advanced-tooltips) |

Install the matching mods and their dependencies in your pack. The 26.1.2
build above needs Better Advanced Tooltips separately **on the server too**.
A startup error mentioning `BATIcons` is a reason to check that dependency.

The 26.2, 26.3 and 26.4.1 Starforge builds have no `StarforgeEvents` global.
Use [unlock rules](UNLOCKS.md) or the [Java API](JAVA_API.md) on those versions.

---

## Try the example script

Copy [starforge_access.js](kubejs/server_scripts/starforge_access.js) into
`kubejs/server_scripts/` in your instance. The example uses vanilla player
tags so you can exercise every gate with commands.

With the server stopped, edit the existing sections in
`config/starforge_enchanting-server.toml`. These settings give the script
control over ordinary enchanting, Efficiency, Vein Mine and extra levels.
Use a test world with no other unlock rules or listeners for these gates.

These examples use NeoEnchants. For NeoVeinminer, replace `neoenchants` with
`neoveinminer` in the enchantment IDs and player tags throughout the examples.
See [upgrading a pack](modpack-configuration.md#upgrading-to-102) for existing worlds.

```toml
[overenchanting]
extraLevels = 2

[access]
requireEnchantingAccess = true
requireOverenchantingAccess = true
lockedEnchantments = ["minecraft:efficiency", "neoenchants:vein_mine"]
unlockRules = []
```

Restart the server. Open the table with an unenchanted iron pickaxe and a
player who has none of the example tags. Purchases should be locked. Run
each command as an operator in-game and reopen the table after each step.
For a console command or quest reward, replace `@s` with the player's name.

| Command | What changes |
|---|---|
| `/tag @s add pack.enchanting` | Ordinary purchases unlock. Efficiency and Vein Mine stay locked. |
| `/tag @s add pack.unlock.minecraft+efficiency` | Efficiency unlocks through its normal maximum. |
| `/tag @s add pack.unlock.neoenchants+vein_mine` | Vein Mine unlocks if NeoEnchants is installed. |
| `/tag @s add pack.overenchanting` | Unlocked enchantments can gain up to two extra levels within their [individual limits](modpack-configuration.md#extra-level-limits). |

Try `/tag @s remove pack.overenchanting` and reopen the table. With the
usual Efficiency cap of V, VI and VII should now be unavailable. Any
levels already on the pickaxe stay there.

The example maps `:` to `+` and `/` to `++` in command tags. In the TOML and
in `event.enchantmentId`, keep the original ID, such as `minecraft:efficiency`.

---

## The `StarforgeEvents.access` event

The server checks enabled gates when the menu opens. Preview events for
`ENCHANTMENT` skip IDs that aren't registered on the server. A registered
enchantment can still trigger a check even if the table doesn't offer it.
The server checks the gates needed for the selected purchase again before payment.

| Property or method | Meaning |
|---|---|
| `event.player` | The server player using the table. |
| `event.gate` | `ENCHANTING` for table access, `ENCHANTMENT` for one ID or `OVERENCHANTING` for extra levels. |
| `event.enchantmentId` | The full ID for `ENCHANTMENT`. Both other gates supply `null`. |
| `event.hasTag(name)` | Checks an exact vanilla player tag on either supported version. |
| `event.hasAdvancement(id)` | Checks a completed advancement by full ID. Returns false for missing, malformed or incomplete advancements. |
| `event.grant()` | Grants the current check. A later check reads the player's progress again. |

### Require a tag and an advancement

Copy [starforge_mastery.js](kubejs/examples/starforge_mastery.js) into `kubejs/server_scripts/`. Set `requireOverenchantingAccess = true` and choose a positive `extraLevels`. The example grants extra levels to a player with both the `pack.master` tag and the `minecraft:story/obtain_armor` advancement.

Other rules or listeners can still grant this gate. Remove any other grants if both checks must be required. Grants respect [claim protection and level ceilings](COMPATIBILITY.md#open-parties-and-claims).

### Custom progression

Replace the example listener with this one to let everyone use the table,
require the `pack.miner` tag for Vein Mine and reserve extra levels for
players with at least 30 XP levels.

```js
StarforgeEvents.access(event => {
    const gate = String(event.gate)
    if (gate === 'ENCHANTING') event.grant()
    if (gate === 'OVERENCHANTING' && event.player.experienceLevel >= 30) event.grant()
    if (gate === 'ENCHANTMENT' && String(event.enchantmentId) === 'neoenchants:vein_mine'
            && event.hasTag('pack.miner')) event.grant()
})
```

With the TOML above, **Efficiency stays locked** because this listener
never grants it. Remove `minecraft:efficiency` from `lockedEnchantments`
if you want ordinary access to include it. Spending XP can take a player
below level 30, so access to extra levels may change between purchases.

### Common mistakes

- **Nothing calls the script.** Put the listener in `server_scripts/` and
  enable the intended gate. Check the server log for `starforge_access.js`.
  A world-specific config can override the instance file.
- **A player still has access.** A built-in rule, another script or a Java
  listener can each grant the same gate. If two conditions must both hold,
  check them together and remove competing grants for that gate.
- **The callback runs more than once.** Opening a menu can check every
  registered locked enchantment. Keep the listener fast. Never consume items, charge
  XP or issue rewards here. A check can run without a purchase.
