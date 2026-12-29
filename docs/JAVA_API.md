---
title: Java API
parent: "Scripting & Java"
nav_order: 2
---

# Starforge Enchanting Java API

Use `StarforgeAccessEvent` to grant access at a Starforge table from your
NeoForge mod. A listener can read your quest system, permissions or another
source of player progress. The event is available on Minecraft **1.21.1,
26.1.2, 26.2, 26.3 and 26.4.1**.

> **Pack authors** can configure [advancements and player tags](UNLOCKS.md)
> on all five versions or use [KubeJS](KUBEJS.md) on 1.21.1 and 26.1.2.
> See [Start here](START_HERE.md) and [Modpack configuration](modpack-configuration.md)
> for installation, prices and level limits.

---

## Dependency setup

Compile against the Starforge JAR for your Minecraft version. For example,
copy the 1.21.1 JAR into your addon's `libs/` folder and add this dependency
to `build.gradle.kts`. Change the filename to match the build you use.

```kotlin
dependencies {
    compileOnly(files("libs/starforge_enchanting-neoforge-1.0.3+1.21.1.jar"))
}
```

Install Starforge in the test instance on both client and server.
`compileOnly` leaves it off the runtime classpath. The NeoForge mod ID is
`starforge_enchanting`. If your addon can run without Starforge, keep the
listener in a separate class and check `ModList.get().isLoaded("starforge_enchanting")`
before calling its registration method.

---

## `StarforgeAccessEvent`

Register a listener for
`com.cyberday1.starforge.api.StarforgeAccessEvent`
on the **NeoForge game bus**. Starforge posts the event on the logical
server. Your mod should register once from its constructor.

| Method | Returns | Meaning |
|---|---|---|
| `player()` | `ServerPlayer` | The player using the table. |
| `gate()` | `StarforgeAccessEvent.Gate` | The permission being checked. |
| `enchantmentId()` | `@Nullable String` | The namespaced ID for `ENCHANTMENT`, otherwise `null`. |
| `hasTag(String name)` | `boolean` | Checks an exact player tag on all five versions. |
| `hasAdvancement(String id)` | `boolean` | Checks completion of a namespaced advancement. Missing or invalid IDs return false. |
| `grant()` | `void` | Grants this check for this player. |
| `granted()` | `boolean` | Whether a built-in rule or listener has already granted this check. |

For example, enable `requireOverenchantingAccess` and set a positive `extraLevels`. Register this listener in your mod constructor to grant the extra-level gate to players with both requirements.

```java
NeoForge.EVENT_BUS.addListener((StarforgeAccessEvent event) -> {
    if (event.gate() == StarforgeAccessEvent.Gate.OVERENCHANTING
            && event.hasTag("pack.master")
            && event.hasAdvancement("minecraft:story/obtain_armor")) {
        event.grant();
    }
});
```

A grant does not override [claim protection or level ceilings](COMPATIBILITY.md#open-parties-and-claims).

### Which checks run

The `[access]` section of `config/starforge_enchanting-server.toml` controls
which gates are enabled. An [unlock rule](UNLOCKS.md) also enables the gate
for its target.

| Gate | Integration setting | Required for |
|---|---|---|
| `ENCHANTING` | `requireEnchantingAccess = true` | Every purchase at the table. |
| `ENCHANTMENT` | An ID in `lockedEnchantments` | Purchases of that enchantment. |
| `OVERENCHANTING` | `requireOverenchantingAccess = true` | A target above the enchantment's loaded maximum. |

**Every applicable gate must pass.** Within a single gate, any grant is
enough. A passing config rule sets `granted()` before the event reaches the
bus. A Java listener or KubeJS script can also grant it. A later listener
cannot revoke a grant. If a quest and a permission must both be present,
check both in the same listener and keep other grants off that gate.

Starforge builds a preview when the player opens the menu. It checks
individually locked IDs only for enchantments registered on the server.
Registered enchantments can trigger a preview event even if the table
doesn't offer them or the input slot is empty.
Before payment, the server checks the relevant gates again. This includes
enchantments that become active when an item changes form, such as a book
becoming an enchanted book. A failed general check can stop the remaining checks.

---

## Example integration

This listener uses vanilla player tags as a stand-in for your mod's progress
data. The same code works on all five builds. Call `PackAccess.register()` once
from your mod constructor.

```java
import com.cyberday1.starforge.api.StarforgeAccessEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class PackAccess {
    public static void register() {
        NeoForge.EVENT_BUS.addListener(PackAccess::check);
    }

    private static void check(StarforgeAccessEvent event) {
        String required = switch (event.gate()) {
            case ENCHANTING -> "pack.enchanting";
            case OVERENCHANTING -> "pack.overenchanting";
            case ENCHANTMENT -> "pack.unlock." + event.enchantmentId().replace(':', '+').replace("/", "++");
        };
        if (event.hasTag(required)) event.grant();
    }
}
```

The example encodes `:` as `+` and `/` as `++` in vanilla command tags. Keep
the original namespaced IDs in the TOML.

### Test all three gates

In an isolated test world, edit the existing sections in the server config
while the server is stopped. Keep other integrations off these gates for
this test.

```toml
[overenchanting]
extraLevels = 1

[access]
requireEnchantingAccess = true
requireOverenchantingAccess = true
lockedEnchantments = ["minecraft:fortune", "neoenchants:vein_mine"]
unlockRules = []
```

Restart the server. Start with a fresh iron pickaxe and a player without
the example tags. Run each command in-game as an operator and reopen the
table after each step. The expected levels assume Fortune's normal cap is III.

| Command | Expected result |
|---|---|
| Before any commands | All purchases are locked. |
| `/tag @s add pack.enchanting` | Ordinary purchases unlock. Fortune and Vein Mine stay locked. |
| `/tag @s add pack.unlock.minecraft+fortune` | Fortune becomes available through III. Vein Mine stays locked. |
| `/tag @s add pack.overenchanting` | Fortune IV becomes available. Vein Mine still needs its individual grant. |

For a revocation test, give the player enough XP and diamonds to buy
Fortune IV in Survival. Leave the preview open. From the server console,
run `tag PlayerName remove pack.overenchanting` with the buyer's name.
Try to buy IV using the open menu. The server should reject the request
and leave the pickaxe, XP and diamonds unchanged. Reopen the table to see
the new cap.

### Common mistakes

- **Listening on the mod bus.** Use `NeoForge.EVENT_BUS`. A disabled gate
  passes without posting an event.
- **Treating a check as a purchase.** Never spend an unlock token, charge
  currency or issue rewards from this listener. A check can run repeatedly
  without a sale. Keep it fast and query current progress every time.
- **Expecting a grant to change the cap.** Extra levels require a positive
  `extraLevels` value and room under the [enchantment's limit](modpack-configuration.md#extra-level-limits).
  The grant leaves item compatibility, conflicts and prices intact.
  Creative players skip payment and still need access.
