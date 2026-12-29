package com.cyberday1.starforge.neoforge;

import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.TableAccess;
import com.cyberday1.starforge.common.UnlockRules;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableCommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import net.minecraft.world.item.enchantment.Enchantment;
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
    private static final Pattern LIMIT_ENTRY = Pattern.compile("([^=\\s]+)\\s*=\\s*([0-9]{1,3})");
    private static final IConfigSpec SPEC;
    private static final Map<String, String> POLICY_PATHS = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private static final ModConfigSpec.ConfigValue<Object> XP;
    private static final ModConfigSpec.ConfigValue<Object> DIAMONDS;
    private static final ModConfigSpec.ConfigValue<Object> EXTRA;
    private static final ModConfigSpec.ConfigValue<Object> MULTIPLIER;
    private static final ModConfigSpec.ConfigValue<Object> MODDED_EXTRA;
    private static final ModConfigSpec.ConfigValue<Object> LIMITS;
    private static final ModConfigSpec.ConfigValue<Object> APOTHIC_LIMITS;
    private static final ModConfigSpec.ConfigValue<Object> ENCHANTING;
    private static final ModConfigSpec.ConfigValue<Object> OVERENCHANTING;
    private static final ModConfigSpec.ConfigValue<Object> LOCKED;
    private static final ModConfigSpec.ConfigValue<Object> UNLOCKS;
    /** Read once per menu opening or purchase. A null rule set disables purchases. */
    public record Policy(Pricing pricing, @Nullable UnlockRules access, boolean useApothicEnchantingLimits) {}
    private static volatile Policy policy = new Policy(Pricing.DEFAULT, null, false);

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
        EXTRA = b.comment("Global ceiling on levels above each enchantment's loaded maximum, up to level 255.",
                "0 disables all extra levels, including overrides. Vanilla enchantments have individual limits.",
                "Whole numbers from 0 to " + Pricing.MAX_EXTRA)
            .define("extraLevels", Pricing.DEFAULT.extraLevels(), Objects::nonNull);
        MULTIPLIER = b.comment("Only levels above the loaded maximum use this price multiplier.",
                "XP and diamonds are rounded up separately for each extra level.",
                "Range: 1.0 ~ " + Pricing.MAX_MULTIPLIER)
            .define("extraLevelMultiplier", Pricing.DEFAULT.extraLevelMultiplier(), Objects::nonNull);
        MODDED_EXTRA = b.comment("Extra levels for modded enchantments without an override.",
                "-1 follows extraLevels, 0 disables extra levels, and 1 to " + Pricing.MAX_EXTRA
                    + " limits the number of extra levels. Some mods do not scale above the normal maximum.")
            .define("moddedExtraLevels", Pricing.DEFAULT.moddedExtraLevels(), Objects::nonNull);
        APOTHIC_LIMITS = b.comment("Cap each enchantment at Apothic Enchanting's limit, even with extra levels or overrides.",
                "Only applies with Apothic Enchanting on 1.21.1 or 26.1.2. Does not change prices or grant levels.")
            .define("useApothicEnchantingLimits", false, Objects::nonNull);
        LIMITS = b.comment("Override the vanilla or modded limit for individual enchantments.",
                "Use an absolute maximum level from 1 to 255, or 0 to disable extra levels for that ID.",
                "Overrides cannot lower the loaded maximum or exceed the extraLevels ceiling.",
                "Example: [\"minecraft:efficiency=8\", \"neoveinminer:vein_mine=0\"]",
                "Use up to " + Pricing.MAX_OVERRIDES + " unique IDs. Invalid or duplicate entries block purchases.")
            .define("enchantmentLimits", List.of(), Objects::nonNull);
        b.pop();
        b.comment("Unlock rules and integration grants apply to the Starforge table, including in Creative.",
                "Any enabled lock stays closed until a rule matches or a listener grants access.").push("access");
        ENCHANTING = b.comment("Require an ENCHANTING grant to buy any enchantment at a Starforge table.")
            .define("requireEnchantingAccess", false, Objects::nonNull);
        OVERENCHANTING = b.comment("Require an OVERENCHANTING grant for levels above the loaded maximum.")
            .define("requireOverenchantingAccess", false, Objects::nonNull);
        LOCKED = b.comment("Require a separate ENCHANTMENT grant for each listed ID. Up to " + TableAccess.MAX_LOCKS + " IDs.",
                "Example: [\"minecraft:fortune\", \"neoenchants:vein_mine\"]")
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
        ModConfigSpec spec = b.build();
        // All policy keys are unique. Keep the expected spelling and section in sync with the spec.
        for (var section : spec.getValues().entrySet()) {
            String name = section.getKey();
            POLICY_PATHS.put(name, name);
            UnmodifiableConfig settings = section.getRawValue();
            for (var setting : settings.entrySet()) {
                POLICY_PATHS.put(setting.getKey(), name + "." + setting.getKey());
            }
        }
        SPEC = new SectionSpec(spec);
    }

    private ServerConfig() {}

    private static @Nullable String structureError(Object value, String parent) {
        if (value instanceof UnmodifiableConfig config) {
            for (var entry : config.entrySet()) {
                String key = entry.getKey();
                // A quoted TOML key containing dots is one literal key, even if it looks like a valid path.
                String part = key.contains(".") || key.isEmpty() ? "'" + key + "'" : key;
                String path = parent.isEmpty() ? part : parent + "." + part;
                String expected = POLICY_PATHS.get(key.substring(key.lastIndexOf('.') + 1));
                Object child = entry.getRawValue();
                if (parent.isEmpty() && path.equals(expected) && !(child instanceof CommentedConfig)) {
                    return "Expected a single [" + path + "] table. Check the section header.";
                }
                // Prefer the full path to the misplaced lock over just the name of its parent table.
                String error = structureError(child, path);
                if (error != null) {
                    return error;
                }
                if (expected != null && !path.equals(expected)) {
                    return "Unexpected setting " + path + ". Use " + expected + ".";
                }
                if (expected == null && path.startsWith("access.")) {
                    return "Unknown setting " + path + ". Check the spelling of keys in [access].";
                }
            }
        } else if (value instanceof List<?> entries) {
            for (int i = 0; i < entries.size(); i++) {
                Object child = entries.get(i);
                if (child instanceof UnmodifiableConfig || child instanceof List<?>) {
                    String error = structureError(child, parent + "[" + (i + 1) + "]");
                    if (error != null) {
                        return error;
                    }
                }
            }
        }
        return null;
    }

    /**
     * NeoForge replaces malformed sections and removes unknown keys before the load event. Keep
     * misplaced policy settings intact for readPolicy to reject on every load. Missing settings
     * and unrelated obsolete keys still get normal correction.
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
            return structureError(config, "") != null || delegate.isCorrect(config);
        }

        @Override
        public void correct(CommentedConfig config) {
            if (structureError(config, "") == null) {
                delegate.correct(config);
            }
        }

        @Override
        public void acceptConfig(@Nullable ILoadedConfig loaded) {
            // The delegate also attempts correction on acceptance. Clear any previous cached values.
            delegate.acceptConfig(loaded != null && structureError(loaded.config(), "") != null ? null : loaded);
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
            String error = structureError(event.getConfig().getLoadedConfig().config(), "");
            if (error != null) {
                throw new IllegalArgumentException(error);
            }
            if (!(MULTIPLIER.get() instanceof Number multiplier) || !Double.isFinite(multiplier.doubleValue())
                    || multiplier.doubleValue() < 1 || multiplier.doubleValue() > Pricing.MAX_MULTIPLIER) {
                throw new IllegalArgumentException("overenchanting.extraLevelMultiplier must be a number from 1 to "
                    + Pricing.MAX_MULTIPLIER);
            }
            pricing = new Pricing(integer(XP, Pricing.MAX_XP), integer(DIAMONDS, Pricing.MAX_DIAMONDS),
                integer(EXTRA, Pricing.MAX_EXTRA), multiplier.doubleValue(),
                integer(MODDED_EXTRA, -1, Pricing.MAX_EXTRA), enchantmentLimits(list(LIMITS)));
            policy = new Policy(pricing, new UnlockRules(requireEnchantingAccess(), requireOverenchantingAccess(),
                list(LOCKED), list(UNLOCKS)), flag(APOTHIC_LIMITS));
        } catch (IllegalArgumentException e) {
            policy = new Policy(pricing, null, false);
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
        return integer(setting, 0, max);
    }

    private static int integer(ModConfigSpec.ConfigValue<Object> setting, int min, int max) {
        if (setting.get() instanceof Number number) {
            double value = number.doubleValue();
            if (value >= min && value <= max && value == Math.rint(value)) {
                return (int) value;
            }
        }
        throw new IllegalArgumentException(String.join(".", setting.getPath())
            + " must be a whole number from " + min + " to " + max);
    }

    private static Map<String, Integer> enchantmentLimits(List<?> entries) {
        if (entries.size() > Pricing.MAX_OVERRIDES) {
            throw new IllegalArgumentException("overenchanting.enchantmentLimits allows at most "
                + Pricing.MAX_OVERRIDES + " entries");
        }
        Map<String, Integer> limits = new HashMap<>();
        for (int i = 0; i < entries.size(); i++) {
            String at = "overenchanting.enchantmentLimits entry " + (i + 1) + " - ";
            if (!(entries.get(i) instanceof String line)) {
                throw new IllegalArgumentException(at + "Expected a string");
            }
            var match = LIMIT_ENTRY.matcher(line.strip());
            if (!match.matches() || !UnlockRules.validId(match.group(1))) {
                throw new IllegalArgumentException(at
                    + "Expected an enchantment ID and level such as 'minecraft:efficiency=8'");
            }
            String id = match.group(1);
            int level = Integer.parseInt(match.group(2));
            if (level > Enchantment.MAX_LEVEL) {
                throw new IllegalArgumentException(at + "Expected a level from 0 to " + Enchantment.MAX_LEVEL);
            }
            if (limits.putIfAbsent(id, level) != null) {
                throw new IllegalArgumentException(at + "Duplicate enchantment ID '" + id + "'");
            }
        }
        return limits;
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
