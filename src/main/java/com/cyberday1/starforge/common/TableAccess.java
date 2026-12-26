package com.cyberday1.starforge.common;

import com.cyberday1.starforge.api.StarforgeAccessEvent.Gate;
import com.cyberday1.starforge.neoforge.ServerConfig;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;

/** The server's access decisions for the player opening this menu. */
public record TableAccess(boolean enchanting, boolean overenchanting, Set<String> lockedEnchantments) {
    public static final int MAX_LOCKS = 1024;
    public static final int MAX_ID_LENGTH = 256;
    public static final TableAccess OPEN = new TableAccess(true, true, Set.of());
    private static final TableAccess CLOSED = new TableAccess(false, false, Set.of());
    private static final StreamCodec<ByteBuf, Set<String>> LOCKS = ByteBufCodecs.collection(
        HashSet::new, ByteBufCodecs.stringUtf8(MAX_ID_LENGTH), MAX_LOCKS);
    public static final StreamCodec<ByteBuf, TableAccess> CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, TableAccess::enchanting, ByteBufCodecs.BOOL, TableAccess::overenchanting,
        LOCKS, TableAccess::lockedEnchantments, TableAccess::new);

    public TableAccess {
        lockedEnchantments = Set.copyOf(lockedEnchantments);
    }

    public boolean locked(String id) {
        return !enchanting || lockedEnchantments.contains(id);
    }

    /** Send only the individually gated enchantments this player has yet to unlock. */
    public static TableAccess resolve(ServerPlayer player) {
        UnlockRules rules = ServerConfig.access();
        if (rules == null || !rules.allows(player, Gate.ENCHANTING, null)) {
            return CLOSED;
        }
        boolean extra = rules.allows(player, Gate.OVERENCHANTING, null);
        if (extra && rules.enchantments().isEmpty()) {
            return OPEN;
        }
        Set<String> blocked = new HashSet<>();
        for (String id : rules.enchantments()) {
            if (!rules.allows(player, Gate.ENCHANTMENT, id)) {
                blocked.add(id);
            }
        }
        return new TableAccess(true, extra, blocked);
    }

    /** Recheck just this purchase against current server policy and progress. */
    public static boolean allows(ServerPlayer player, String id, boolean extra) {
        UnlockRules rules = ServerConfig.access();
        return rules != null && id.length() <= MAX_ID_LENGTH && rules.allows(player, Gate.ENCHANTING, null)
            && rules.allows(player, Gate.ENCHANTMENT, id)
            && (!extra || rules.allows(player, Gate.OVERENCHANTING, null));
    }
}
