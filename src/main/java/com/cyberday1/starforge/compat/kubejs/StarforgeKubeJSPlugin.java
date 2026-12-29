package com.cyberday1.starforge.compat.kubejs;

import com.cyberday1.starforge.api.StarforgeAccessEvent;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/** Discovered by KubeJS. Starforge's ordinary startup never loads this class. */
public final class StarforgeKubeJSPlugin implements KubeJSPlugin {
    private static final EventGroup EVENTS = EventGroup.of("StarforgeEvents");
    private static final EventHandler ACCESS = EVENTS.server("access", () -> Access.class);

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(EVENTS);
    }

    @Override
    public void init() {
        NeoForge.EVENT_BUS.addListener((StarforgeAccessEvent check) -> {
            if (ACCESS.hasListeners()) {
                ACCESS.post(new Access(check));
            }
        });
    }

    /** A live permission check, valid only during the server script callback. */
    public static final class Access implements KubeEvent {
        private final StarforgeAccessEvent check;

        private Access(StarforgeAccessEvent check) {
            this.check = check;
        }

        public ServerPlayer getPlayer() {
            return check.player();
        }

        public String getGate() {
            return check.gate().name();
        }

        public @Nullable String getEnchantmentId() {
            return check.enchantmentId();
        }

        /** Vanilla command tags have a different accessor in 26.x. */
        public boolean hasTag(String tag) {
            return check.hasTag(tag);
        }

        public boolean hasAdvancement(@Nullable String id) {
            return check.hasAdvancement(id);
        }

        public void grant() {
            check.grant();
        }
    }
}
