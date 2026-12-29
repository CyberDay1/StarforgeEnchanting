package com.cyberday1.starforge.compat;

import com.cyberday1.starforge.common.Pricing;
//? if <26.2 {
import com.mojang.logging.LogUtils;
import dev.shadowsoffire.apothic_enchanting.ApothicEnchanting;
//?}
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
//? if <26.2 {
import net.neoforged.fml.ModList;
//?}

/** Optional hard ceilings from Apothic Enchanting, resolved on the server. */
public final class ApothicLevels {
    /** Zero is a real limit. Negative values indicate missing server data. */
    public static final int UNAVAILABLE = -1;
    public static final StreamCodec<RegistryFriendlyByteBuf, Map<Holder<Enchantment>, Integer>> CODEC =
        ByteBufCodecs.map(HashMap::new, Enchantment.STREAM_CODEC, ByteBufCodecs.VAR_INT, 65_535);
    //? if <26.2 {
    private static boolean reportedFailure;
    private static final boolean INSTALLED = ModList.get().isLoaded("apothic_enchanting");
    //?} else {
    /*private static final boolean INSTALLED = false;
    *///?}

    private ApothicLevels() {}

    /** Send only differences. Holder IDs are compact and use the same registry as the menu. */
    public static Map<Holder<Enchantment>, Integer> snapshot(Level level, Pricing pricing, boolean enabled) {
        if (!enabled || !INSTALLED) {
            return Map.of();
        }
        Map<Holder<Enchantment>, Integer> changes = new HashMap<>();
        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(ench -> {
            int max = current(ench, true);
            if (max < pricing.maxLevel(ench)) {
                changes.put(ench, max);
            }
        });
        return changes;
    }

    public static int current(Holder<Enchantment> ench, boolean enabled) {
        //? if <26.2 {
        if (enabled && INSTALLED) {
            try {
                int result = Math.clamp(Hooks.maximum(ench), 0, Enchantment.MAX_LEVEL);
                reportedFailure = false;
                return result;
            } catch (UnsupportedOperationException | LinkageError unavailable) {
                // Apothic Enchanting 1.21.1 throws until its configuration has loaded.
                if (!reportedFailure) {
                    LogUtils.getLogger().error("Starforge cannot read Apothic Enchanting limits. Purchases requiring them are disabled.", unavailable);
                    reportedFailure = true;
                }
                return UNAVAILABLE;
            }
        }
        //?}
        return Enchantment.MAX_LEVEL;
    }

    //? if <26.2 {
    private static final class Hooks {
        private static int maximum(Holder<Enchantment> ench) {
            var info = ApothicEnchanting.getEnchInfo(ench);
            //? if >=26 {
            /*// A data map can cap the effective level below the advertised maximum.
            int advertised = info.getMaxLevel(ench);
            return info.levelCap() < 0 ? advertised : Math.min(advertised, info.levelCap());
            *///?} else {
            return info.getMaxLevel();
            //?}
        }
    }
    //?}
}
