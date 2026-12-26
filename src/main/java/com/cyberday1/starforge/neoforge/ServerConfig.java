package com.cyberday1.starforge.neoforge;

import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.TableAccess;
import com.cyberday1.starforge.common.UnlockRules;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Server policy. Each menu receives the same immutable prices on both sides. */
public final class ServerConfig {
    public static final String FILE = "starforge_enchanting-server.toml";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue XP;
    private static final ModConfigSpec.IntValue DIAMONDS;
    private static final ModConfigSpec.IntValue EXTRA;
    private static final ModConfigSpec.DoubleValue MULTIPLIER;
    private static final ModConfigSpec.BooleanValue ENCHANTING;
    private static final ModConfigSpec.BooleanValue OVERENCHANTING;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> LOCKED;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> UNLOCKS;
    // Config reloads publish a complete immutable policy to the game thread in one write.
    private static volatile @Nullable UnlockRules access;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("pricing");
        XP = b.comment("XP points per added level. Set to 0 to disable the XP cost.")
            .defineInRange("xpPerLevel", Pricing.DEFAULT.xpPerLevel(), 0, Pricing.MAX_XP);
        DIAMONDS = b.comment("Diamonds per added level. Set to 0 to disable the diamond cost.")
            .defineInRange("diamondsPerLevel", Pricing.DEFAULT.diamondsPerLevel(), 0, Pricing.MAX_DIAMONDS);
        b.pop();
        b.push("overenchanting");
        EXTRA = b.comment("Additional levels above each enchantment's loaded maximum, up to level 255.",
                "0 disables overenchanting. Some mods do not scale their effects past the normal maximum.")
            .defineInRange("extraLevels", Pricing.DEFAULT.extraLevels(), 0, Pricing.MAX_EXTRA);
        MULTIPLIER = b.comment("Only levels above the loaded maximum use this price multiplier.",
                "XP and diamonds are rounded up separately for each extra level.")
            .defineInRange("extraLevelMultiplier", Pricing.DEFAULT.extraLevelMultiplier(), 1.0, Pricing.MAX_MULTIPLIER);
        b.pop();
        b.comment("Unlock rules and integration grants apply to the Starforge table, including in Creative.",
                "Any enabled lock stays closed until a rule matches or a listener grants access.").push("access");
        ENCHANTING = b.comment("Require an ENCHANTING grant to buy any enchantment at a Starforge table.")
            .define("requireEnchantingAccess", false);
        OVERENCHANTING = b.comment("Require an OVERENCHANTING grant for levels above the loaded maximum.")
            .define("requireOverenchantingAccess", false);
        LOCKED = b.comment("Require a separate ENCHANTMENT grant for each listed ID. Up to " + TableAccess.MAX_LOCKS + " IDs.",
                "Example: [\"minecraft:fortune\", \"neoveinminer:vein_mine\"]")
            .defineListAllowEmpty("lockedEnchantments", List.<String>of(), () -> "minecraft:fortune",
                value -> value instanceof String id && UnlockRules.validId(id));
        UNLOCKS = b.comment("Each rule locks its target automatically. Use one string per target.",
                "Format: <enchanting | overenchanting | enchantment ID> <any | all> <conditions...>",
                "Use tag:name or advancement:namespace:path. Separate conditions with spaces.",
                "Example: [\"enchanting any tag:pack.magic advancement:minecraft:story/mine_diamond\",",
                "          \"minecraft:fortune all tag:pack.miner advancement:minecraft:story/enchant_item\",",
                "          \"overenchanting any tag:pack.master\"]",
                "Malformed or duplicate rules block purchases. Check the server log for the entry number.")
            .defineListAllowEmpty("unlockRules", List.<String>of(), () -> "enchanting any tag:pack.magic",
                value -> value instanceof String);
        b.pop();
        SPEC = b.build();
    }

    private ServerConfig() {}

    static void register(ModContainer mod, IEventBus modBus) {
        modBus.addListener((ModConfigEvent.Loading event) -> readAccess(event));
        modBus.addListener((ModConfigEvent.Reloading event) -> readAccess(event));
        //? if >=26.3 {
        /*mod.registerConfig(ModConfig.Type.SYNCED, SPEC, FILE);
        *///?} else {
        mod.registerConfig(ModConfig.Type.SERVER, SPEC, FILE);
        //?}
    }

    private static void readAccess(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }
        try {
            access = new UnlockRules(requireEnchantingAccess(), requireOverenchantingAccess(),
                lockedEnchantments(), UNLOCKS.get());
        } catch (IllegalArgumentException e) {
            access = null;
            if (LOGGER.isErrorEnabled()) {
                LOGGER.error("Starforge purchases disabled due to invalid {}. {}", FILE, e.getMessage());
            }
        }
    }

    /** No purchases until a valid server policy has loaded. */
    public static @Nullable UnlockRules access() {
        return access;
    }

    public static Pricing pricing() {
        return new Pricing(XP.getAsInt(), DIAMONDS.getAsInt(), EXTRA.getAsInt(), MULTIPLIER.getAsDouble());
    }

    public static boolean requireEnchantingAccess() {
        return ENCHANTING.getAsBoolean();
    }

    public static boolean requireOverenchantingAccess() {
        return OVERENCHANTING.getAsBoolean();
    }

    public static Set<String> lockedEnchantments() {
        return Set.copyOf(LOCKED.get());
    }
}
