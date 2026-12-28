package com.cyberday1.starforge.common;

import io.netty.buffer.ByteBuf;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.enchantment.Enchantment;

/** The server's prices and level limits for one open table menu. */
public record Pricing(int xpPerLevel, int diamondsPerLevel, int extraLevels, double extraLevelMultiplier,
                      int moddedExtraLevels, Map<String, Integer> enchantmentLimits) {
    public static final int MAX_XP = 1_000_000;
    public static final int MAX_DIAMONDS = 65_535;
    public static final int MAX_EXTRA = Enchantment.MAX_LEVEL - 1;
    public static final int MAX_OVERRIDES = 256;
    public static final double MAX_MULTIPLIER = 100.0;
    public static final Pricing DEFAULT = new Pricing(Tuning.XP_PER_LEVEL, Tuning.DIAMONDS_PER_LEVEL, 0, 2.0);
    private static final StreamCodec<ByteBuf, Map<String, Integer>> LIMITS = ByteBufCodecs.map(
        HashMap::new, ByteBufCodecs.stringUtf8(TableAccess.MAX_ID_LENGTH), ByteBufCodecs.VAR_INT, MAX_OVERRIDES);
    public static final StreamCodec<ByteBuf, Pricing> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, Pricing::xpPerLevel, ByteBufCodecs.VAR_INT, Pricing::diamondsPerLevel,
        ByteBufCodecs.VAR_INT, Pricing::extraLevels, ByteBufCodecs.DOUBLE, Pricing::extraLevelMultiplier,
        ByteBufCodecs.VAR_INT, Pricing::moddedExtraLevels, LIMITS, Pricing::enchantmentLimits, Pricing::new);

    public Pricing(int xpPerLevel, int diamondsPerLevel, int extraLevels, double extraLevelMultiplier) {
        this(xpPerLevel, diamondsPerLevel, extraLevels, extraLevelMultiplier, -1, Map.of());
    }

    public Pricing {
        if (xpPerLevel < 0 || xpPerLevel > MAX_XP) {
            throw new IllegalArgumentException("Invalid XP per level " + xpPerLevel);
        }
        if (diamondsPerLevel < 0 || diamondsPerLevel > MAX_DIAMONDS) {
            throw new IllegalArgumentException("Invalid diamonds per level " + diamondsPerLevel);
        }
        if (extraLevels < 0 || extraLevels > MAX_EXTRA) {
            throw new IllegalArgumentException("Invalid extra levels " + extraLevels);
        }
        if (!Double.isFinite(extraLevelMultiplier) || extraLevelMultiplier < 1 || extraLevelMultiplier > MAX_MULTIPLIER) {
            throw new IllegalArgumentException("Invalid extra level multiplier " + extraLevelMultiplier);
        }
        if (moddedExtraLevels < -1 || moddedExtraLevels > MAX_EXTRA) {
            throw new IllegalArgumentException("Invalid modded extra levels " + moddedExtraLevels);
        }
        if (enchantmentLimits.size() > MAX_OVERRIDES) {
            throw new IllegalArgumentException("Too many enchantment limits");
        }
        enchantmentLimits = Map.copyOf(enchantmentLimits);
        enchantmentLimits.forEach((id, limit) -> {
            if (!UnlockRules.validId(id) || limit < 0 || limit > Enchantment.MAX_LEVEL) {
                throw new IllegalArgumentException("Invalid enchantment limit " + id + "=" + limit);
            }
        });
    }

    public int maxLevel(Holder<Enchantment> ench) {
        int normal = normalMax(ench);
        if (extraLevels == 0 || normal == Enchantment.MAX_LEVEL) {
            return normal;
        }
        String id = Rules.id(ench);
        int ceiling = globalMax(normal);
        Integer limit = enchantmentLimits.get(id);
        // Overrides replace the default for this ID, within the pack's global budget.
        if (limit != null) {
            return Math.clamp(limit, normal, ceiling);
        }
        if (id.startsWith("minecraft:")) {
            return Math.min(ceiling, Overenchanting.vanillaLimit(id, normal));
        }
        return moddedExtraLevels < 0 ? ceiling : Math.min(ceiling, normal + moddedExtraLevels);
    }

    /** A mod can change the reported maximum, but item components still store at most 255. */
    public static int normalMax(Holder<Enchantment> ench) {
        return Math.clamp(ench.value().getMaxLevel(), 1, Enchantment.MAX_LEVEL);
    }

    private int globalMax(int normalMax) {
        if (normalMax < 1 || normalMax > Enchantment.MAX_LEVEL) {
            throw new IllegalArgumentException("Invalid normal maximum " + normalMax);
        }
        return Math.min(Enchantment.MAX_LEVEL, normalMax + extraLevels);
    }

    public record Cost(long points, int diamonds) {}

    /** Pay for the new levels only. Each level past the enchantment's normal limit has the same premium. */
    public Cost cost(int normalMax, int from, int to) {
        if (from < 0 || from >= to || to > globalMax(normalMax)) {
            throw new IllegalArgumentException("Invalid upgrade from " + from + " to " + to);
        }
        int extra = Math.max(0, to - Math.max(from, normalMax));
        int normal = to - from - extra;
        return new Cost(charge(xpPerLevel, normal, extra), Math.toIntExact(charge(diamondsPerLevel, normal, extra)));
    }

    private long charge(int rate, int normal, int extra) {
        long base = (long) rate * normal;
        if (extra == 0 || rate == 0) {
            return base;
        }
        // Round each level in decimal first, so buying them separately always costs the same.
        long perExtra = BigDecimal.valueOf(extraLevelMultiplier).multiply(BigDecimal.valueOf(rate))
            .setScale(0, RoundingMode.CEILING).longValueExact();
        return base + perExtra * extra;
    }
}
