package com.cyberday1.starforge.api;

import com.cyberday1.starforge.adapter.Mc;
import com.cyberday1.starforge.common.UnlockRules;
import java.util.Objects;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on the NeoForge game bus on the logical server for an enabled access gate.
 * Starforge checks access when the table opens and checks the relevant gates again
 * before a purchase. Listeners should only query progress and call {@link #grant()}
 * when eligible. A check can run more than once, even without a purchase.
 */
public final class StarforgeAccessEvent extends Event {
    public enum Gate {
        /** Permission to enchant at the table. */
        ENCHANTING,
        /** Permission to buy a particular enchantment. */
        ENCHANTMENT,
        /** Permission to exceed an enchantment's normal maximum level. */
        OVERENCHANTING
    }

    private final ServerPlayer player;
    private final Gate gate;
    private final @Nullable String enchantmentId;
    private boolean granted;

    public StarforgeAccessEvent(ServerPlayer player, Gate gate, @Nullable String enchantmentId) {
        this.player = Objects.requireNonNull(player);
        this.gate = Objects.requireNonNull(gate);
        if ((gate == Gate.ENCHANTMENT) != (enchantmentId != null)) {
            throw new IllegalArgumentException("Only the ENCHANTMENT gate requires an enchantment ID");
        }
        this.enchantmentId = enchantmentId;
    }

    public ServerPlayer player() {
        return player;
    }

    public Gate gate() {
        return gate;
    }

    /** The namespaced enchantment ID for {@link Gate#ENCHANTMENT}, otherwise null. */
    public @Nullable String enchantmentId() {
        return enchantmentId;
    }

    /** Read a player's current command tags on every supported Minecraft version. */
    public boolean hasTag(String tag) {
        return Mc.hasPlayerTag(player, tag);
    }

    /** Check a full advancement ID. Missing, malformed and incomplete advancements return false. */
    public boolean hasAdvancement(@Nullable String id) {
        return id != null && UnlockRules.validId(id) && Mc.hasAdvancement(player, id);
    }

    /** Any listener can grant this check. A later listener cannot revoke the grant. */
    public void grant() {
        granted = true;
    }

    public boolean granted() {
        return granted;
    }
}
