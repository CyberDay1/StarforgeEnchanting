package com.cyberday1.starforge.common;

import com.cyberday1.starforge.adapter.Mc;
import com.cyberday1.starforge.api.StarforgeAccessEvent;
import com.cyberday1.starforge.api.StarforgeAccessEvent.Gate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/** Immutable server rules. Cache the conditions, never a player's progress or advancement holders. */
public final class UnlockRules {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final String GENERAL = "enchanting";
    private static final String EXTRA = "overenchanting";
    private static final Predicate<ServerPlayer> EVENT_ONLY = player -> false;
    private final Map<String, Predicate<ServerPlayer>> rules;
    private final Set<String> enchantments;

    public static boolean validId(String id) {
        return id.length() <= TableAccess.MAX_ID_LENGTH && ID.matcher(id).matches();
    }

    public UnlockRules(boolean general, boolean extra, Set<String> locked, List<?> lines) {
        Map<String, Predicate<ServerPlayer>> parsed = new HashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            try {
                if (!(lines.get(i) instanceof String line)) {
                    throw new IllegalArgumentException("Expected a string");
                }
                String[] parts = line.strip().split("\\s+");
                String target = parts[0];
                if (!GENERAL.equals(target) && !EXTRA.equals(target) && !validId(target)) {
                    throw new IllegalArgumentException("Unknown target '" + target + "'");
                }
                if (parsed.putIfAbsent(target, conditions(parts)) != null) {
                    throw new IllegalArgumentException("Duplicate target '" + target + "'");
                }
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("access.unlockRules entry " + (i + 1) + " - " + e.getMessage(), e);
            }
        }
        if (general) {
            parsed.putIfAbsent(GENERAL, EVENT_ONLY);
        }
        if (extra) {
            parsed.putIfAbsent(EXTRA, EVENT_ONLY);
        }
        for (String id : locked) {
            parsed.putIfAbsent(id, EVENT_ONLY);
        }
        Set<String> ids = new HashSet<>(parsed.keySet());
        ids.remove(GENERAL);
        ids.remove(EXTRA);
        if (ids.size() > TableAccess.MAX_LOCKS) {
            throw new IllegalArgumentException("Too many locked enchantments");
        }
        enchantments = Set.copyOf(ids);
        rules = Map.copyOf(parsed);
    }

    private static Predicate<ServerPlayer> conditions(String[] parts) {
        if (parts.length < 3 || !("any".equals(parts[1]) || "all".equals(parts[1]))) {
            throw new IllegalArgumentException("Expected a target, any or all, and at least one condition");
        }
        boolean all = "all".equals(parts[1]);
        List<Predicate<ServerPlayer>> checks = new ArrayList<>();
        for (int i = 2; i < parts.length; i++) {
            String token = parts[i];
            if (token.startsWith("tag:") && token.length() > 4) {
                String tag = token.substring(4);
                checks.add(player -> Mc.hasPlayerTag(player, tag));
            } else if (token.startsWith("advancement:") && validId(token.substring("advancement:".length()))) {
                String id = token.substring("advancement:".length());
                checks.add(player -> Mc.hasAdvancement(player, id));
            } else {
                throw new IllegalArgumentException("Invalid condition '" + token + "'");
            }
        }
        return all ? player -> checks.stream().allMatch(check -> check.test(player))
                   : player -> checks.stream().anyMatch(check -> check.test(player));
    }

    Set<String> enchantments() {
        return enchantments;
    }

    boolean allows(ServerPlayer player, Gate gate, @Nullable String id) {
        String target = switch (gate) {
            case ENCHANTING -> GENERAL;
            case OVERENCHANTING -> EXTRA;
            case ENCHANTMENT -> id;
        };
        var rule = rules.get(target);
        if (rule == null) {
            return true;
        }
        StarforgeAccessEvent event = new StarforgeAccessEvent(player, gate, id);
        if (rule.test(player)) {
            event.grant();
        }
        NeoForge.EVENT_BUS.post(event);
        return event.granted();
    }
}
