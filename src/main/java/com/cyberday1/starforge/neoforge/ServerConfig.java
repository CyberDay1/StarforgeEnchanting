package com.cyberday1.starforge.neoforge;

import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.TableAccess;
import com.cyberday1.starforge.common.UnlockRules;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableCommentedConfig;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Server policy. Each menu receives the same immutable prices on both sides. */
public final class ServerConfig {
    public static final String FILE = "starforge_enchanting-server.toml";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final IConfigSpec SPEC;
    private static final ModConfigSpec.ConfigValue<Object> XP;
    private static final ModConfigSpec.ConfigValue<Object> DIAMONDS;
    private static final ModConfigSpec.ConfigValue<Object> EXTRA;
    private static final ModConfigSpec.ConfigValue<Object> MULTIPLIER;
    private static final ModConfigSpec.ConfigValue<Object> ENCHANTING;
    private static final ModConfigSpec.ConfigValue<Object> OVERENCHANTING;
    private static final ModConfigSpec.ConfigValue<Object> LOCKED;
    private static final ModConfigSpec.ConfigValue<Object> UNLOCKS;
    /** Read once per menu opening or purchase. A null rule set disables purchases. */
    public record Policy(Pricing pricing, @Nullable UnlockRules access) {}
    private static volatile Policy policy = new Policy(Pricing.DEFAULT, null);

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        // Only default absent keys. NeoForge correction can discard a lock or clamp a negative
        // price to zero. An IntValue would also truncate fractions and convert NaN to zero.
        b.push("pricing");
        XP = b.comment("XP points per added level. Set to 0 to disable the XP cost.",
                "Whole numbers from 0 to " + Pricing.MAX_XP)
            .define("xpPerLevel", Pricing.DEFAULT.xpPerLevel(), Objects::nonNull);
        DIAMONDS = b.comment("Diamonds per added level. Set to 0 to disable the diamond cost.",
                "Whole numbers from 0 to " + Pricing.MAX_DIAMONDS)
            .define("diamondsPerLevel", Pricing.DEFAULT.diamondsPerLevel(), Objects::nonNull);
        b.pop();
        b.push("overenchanting");
        EXTRA = b.comment("Additional levels above each enchantment's loaded maximum, up to level 255.",
                "0 disables overenchanting. Some mods do not scale their effects past the normal maximum.",
                "Whole numbers from 0 to " + Pricing.MAX_EXTRA)
            .define("extraLevels", Pricing.DEFAULT.extraLevels(), Objects::nonNull);
        MULTIPLIER = b.comment("Only levels above the loaded maximum use this price multiplier.",
                "XP and diamonds are rounded up separately for each extra level.",
                "Range: 1.0 ~ " + Pricing.MAX_MULTIPLIER)
            .define("extraLevelMultiplier", Pricing.DEFAULT.extraLevelMultiplier(), Objects::nonNull);
        b.pop();
        b.comment("Unlock rules and integration grants apply to the Starforge table, including in Creative.",
                "Any enabled lock stays closed until a rule matches or a listener grants access.").push("access");
        ENCHANTING = b.comment("Require an ENCHANTING grant to buy any enchantment at a Starforge table.")
            .define("requireEnchantingAccess", false, Objects::nonNull);
        OVERENCHANTING = b.comment("Require an OVERENCHANTING grant for levels above the loaded maximum.")
            .define("requireOverenchantingAccess", false, Objects::nonNull);
        LOCKED = b.comment("Require a separate ENCHANTMENT grant for each listed ID. Up to " + TableAccess.MAX_LOCKS + " IDs.",
                "Example: [\"minecraft:fortune\", \"neoveinminer:vein_mine\"]")
            .define("lockedEnchantments", List.of(), Objects::nonNull);
        UNLOCKS = b.comment("Each rule locks its target automatically. Use one string per target.",
                "Format: <enchanting | overenchanting | enchantment ID> <any | all> <conditions...>",
                "Use tag:name or advancement:namespace:path. Separate conditions with spaces.",
                "Example: [\"enchanting any tag:pack.magic advancement:minecraft:story/mine_diamond\",",
                "          \"minecraft:fortune all tag:pack.miner advancement:minecraft:story/enchant_item\",",
                "          \"overenchanting any tag:pack.master\"]",
                "Malformed or duplicate rules block purchases. Check the server log for the entry number.")
            .define("unlockRules", List.of(), Objects::nonNull);
        b.pop();
        SPEC = new SectionSpec(b.build());
    }

    private ServerConfig() {}

    private static @Nullable String malformedSection(UnmodifiableCommentedConfig config) {
        for (String section : List.of("pricing", "overenchanting", "access")) {
            Object value = config.getRaw(section);
            if (value != null && !(value instanceof CommentedConfig)) {
                return section;
            }
        }
        return null;
    }

    /**
     * NeoForge replaces a non-table section with defaults before the load event. That can erase
     * every lock in an accidental [[access]] array. Keep such files intact for readPolicy to reject
     * on every load. Missing sections and ordinary tables still get the normal defaults and comments.
     */
    private record SectionSpec(ModConfigSpec delegate) implements IConfigSpec {
        @Override
        public boolean isEmpty() {
            return delegate.isEmpty();
        }

        @Override
        public void validateSpec(ModConfig config) {
            delegate.validateSpec(config);
        }

        @Override
        public boolean isCorrect(UnmodifiableCommentedConfig config) {
            // FML asks whether to rewrite the file. Only readPolicy decides if it permits purchases.
            return malformedSection(config) != null || delegate.isCorrect(config);
        }

        @Override
        public void correct(CommentedConfig config) {
            if (malformedSection(config) == null) {
                delegate.correct(config);
            }
        }

        @Override
        public void acceptConfig(@Nullable ILoadedConfig loaded) {
            // The delegate also attempts correction on acceptance. Clear any previous cached values.
            delegate.acceptConfig(loaded != null && malformedSection(loaded.config()) != null ? null : loaded);
        }
    }

    static void register(ModContainer mod, IEventBus modBus) {
        modBus.addListener((ModConfigEvent.Loading event) -> readPolicy(event));
        modBus.addListener((ModConfigEvent.Reloading event) -> readPolicy(event));
        //? if >=26.3 {
        /*mod.registerConfig(ModConfig.Type.SYNCED, SPEC, FILE);
        *///?} else {
        mod.registerConfig(ModConfig.Type.SERVER, SPEC, FILE);
        //?}
    }

    private static void readPolicy(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }
        Pricing pricing = Pricing.DEFAULT;
        try {
            String section = malformedSection(event.getConfig().getLoadedConfig().config());
            if (section != null) {
                throw new IllegalArgumentException("Expected a single [" + section + "] table. Check the section header.");
            }
            if (!(MULTIPLIER.get() instanceof Number multiplier) || !Double.isFinite(multiplier.doubleValue())
                    || multiplier.doubleValue() < 1 || multiplier.doubleValue() > Pricing.MAX_MULTIPLIER) {
                throw new IllegalArgumentException("overenchanting.extraLevelMultiplier must be a number from 1 to "
                    + Pricing.MAX_MULTIPLIER);
            }
            pricing = new Pricing(integer(XP, Pricing.MAX_XP), integer(DIAMONDS, Pricing.MAX_DIAMONDS),
                integer(EXTRA, Pricing.MAX_EXTRA), multiplier.doubleValue());
            policy = new Policy(pricing, new UnlockRules(requireEnchantingAccess(), requireOverenchantingAccess(),
                list(LOCKED), list(UNLOCKS)));
        } catch (IllegalArgumentException e) {
            policy = new Policy(pricing, null);
            if (LOGGER.isErrorEnabled()) {
                LOGGER.error("Starforge purchases disabled due to invalid {}. {}", FILE, e.getMessage());
            }
        }
    }

    public static Policy policy() {
        return policy;
    }

    public static @Nullable UnlockRules access() {
        return policy.access();
    }

    public static Pricing pricing() {
        return policy.pricing();
    }

    public static boolean requireEnchantingAccess() {
        return flag(ENCHANTING);
    }

    public static boolean requireOverenchantingAccess() {
        return flag(OVERENCHANTING);
    }

    public static Set<String> lockedEnchantments() {
        return UnlockRules.lockedIds(list(LOCKED));
    }

    private static int integer(ModConfigSpec.ConfigValue<Object> setting, int max) {
        if (setting.get() instanceof Number number) {
            double value = number.doubleValue();
            if (value >= 0 && value <= max && value == Math.rint(value)) {
                return (int) value;
            }
        }
        throw new IllegalArgumentException(String.join(".", setting.getPath()) + " must be a whole number from 0 to " + max);
    }

    private static boolean flag(ModConfigSpec.ConfigValue<Object> setting) {
        if (setting.get() instanceof Boolean flag) {
            return flag;
        }
        throw new IllegalArgumentException(String.join(".", setting.getPath()) + " must be true or false");
    }

    private static List<?> list(ModConfigSpec.ConfigValue<Object> setting) {
        if (setting.get() instanceof List<?> list) {
            return list;
        }
        throw new IllegalArgumentException(String.join(".", setting.getPath()) + " must be a list of strings");
    }
}
