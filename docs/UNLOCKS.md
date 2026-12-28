---
title: Unlock rules
parent: Pack reference
nav_order: 2
---

# Unlocks with advancements and player tags

All five versions support [this ready-to-use config](advancements-and-tags/starforge_enchanting-server.toml) without KubeJS or a custom mod. In an existing pack, merge new rules into `unlockRules` under `[access]`. Keep unrelated rules and combine conditions for the same target on one line. To allow extra levels, set `extraLevels` above zero under `[overenchanting]`. Unlocks respect each [enchantment's limit](modpack-configuration.md#extra-level-limits).

```toml
[access]
unlockRules = [
    "enchanting any advancement:minecraft:story/enter_the_nether tag:pack.enchanting",
    "minecraft:efficiency any advancement:minecraft:story/mine_diamond",
    "neoenchants:vein_mine all advancement:minecraft:story/mine_diamond tag:pack.miner",
    "neoveinminer:vein_mine all advancement:minecraft:story/mine_diamond tag:pack.miner",
    "overenchanting any advancement:minecraft:end/kill_dragon"
]
```

## Read a rule

Each line locks its target automatically. You can leave both access switches off and `lockedEnchantments` empty. The first word is `enchanting`, `overenchanting`, or an exact enchantment ID. Use **any** for at least one condition, or **all** to require every condition on that line. Include the mode even for one condition. Separate conditions with spaces.

| Target in the example | What unlocks it |
|---|---|
| Ordinary table purchases | Enter the Nether **or** receive the `pack.enchanting` player tag |
| Efficiency | Also complete the Diamonds! advancement |
| Vein Mine from NeoEnchants or NeoVeinminer | Also complete Diamonds! **and** have the `pack.miner` tag |
| Levels above the loaded cap | Also complete the dragon kill advancement |

The two Vein Mine rules cover separate enchantment IDs. You can keep both lines when [switching mods](modpack-configuration.md#upgrading-to-102). Starforge ignores IDs that are absent from the game.

All applicable lines must pass. A player with general access and the dragon advancement still needs the Vein Mine conditions to buy Vein Mine VI. An advancement can come from vanilla, a mod or a datapack. A missing advancement counts as incomplete. Tags are exact, case-sensitive player tags set by the vanilla `/tag` command.

## Try the example

To try the example, run these commands as an operator in-game. For a quest reward or the server console, replace `@s` with the intended player. Reopen the table after each step to refresh the preview.

```text
/tag @s add pack.enchanting
/advancement grant @s only minecraft:story/mine_diamond
/tag @s add pack.miner
/advancement grant @s only minecraft:end/kill_dragon
```

To revoke a grant, use `/tag @s remove pack.miner` or `/advancement revoke @s only minecraft:end/kill_dragon`. Starforge checks the current player state again before charging. A revoked condition cannot authorize an old request. Existing enchantments stay on the item.

## Check a rule

Use one rule per target. Invalid lock IDs, malformed rules, duplicate rule targets and incorrect setting types in `[access]` block Starforge purchases until corrected. The server log identifies the setting or entry. Set `unlockRules = []` to remove the built-in rules. Existing integration locks remain in effect.

- Use lowercase namespaced IDs, including the namespace for vanilla advancements. Check the advancement ID with command completion in `/advancement grant @s only`.
- Use the exact player tag. A quest can award `pack.miner` with a command. An item tag such as `#minecraft:pickaxes` does not grant player progress.
- A missing advancement makes that condition false. Another matching condition can still satisfy `any`.
- A [KubeJS script](KUBEJS.md) or [Java listener](JAVA_API.md) can independently grant the same gate. Keep all mandatory requirements for one target in a single rule and remove other grants for that target.
- Keep the combined list of distinct enchantments in `unlockRules` and `lockedEnchantments` at or below 1,024. Use IDs of at most 256 characters.

[Try a single quest reward](COOKBOOK.md#gate-vein-mine-with-a-quest) · [Test an unlock](guides/testing.md#test-an-unlock)
