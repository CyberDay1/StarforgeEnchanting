package com.cyberday1.starforge.common;

import com.cyberday1.starforge.adapter.Mc;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What the table offers, refuses and charges. The screen shows it, the server decides by it. */
public final class Rules {
    public static final TagKey<Enchantment> OFFERED = Mc.tag(Registries.ENCHANTMENT, "offered");
    // The inventory container also exposes armor slots, where packs can equip cosmetic diamonds.
    private static final int[] PAYMENT_SLOTS = IntStream.concat(
        IntStream.range(0, Inventory.INVENTORY_SIZE), IntStream.of(Inventory.SLOT_OFFHAND)).toArray();

    private Rules() {}

    private static Stream<Holder<Enchantment>> tagged(Level level) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(OFFERED)
            .stream().flatMap(tag -> tag.stream())
            // A failed 1.21.1 tag reload can leave old entries in the named set after unbinding them.
            .filter(ench -> ench.is(OFFERED))
            // A datapack can supply a longer id than the purchase packet can carry.
            .filter(ench -> id(ench).length() <= TableAccess.MAX_ID_LENGTH);
    }

    static boolean hasOffers(Level level) {
        return tagged(level).findAny().isPresent();
    }

    static boolean acceptsInput(Level level, ItemStack stack) {
        return !stack.isEmpty() && (isBook(stack) || tagged(level).anyMatch(stack::supportsEnchantment));
    }

    /** Validate just the requested ID against the current tag and item, without sorting the menu. */
    static @Nullable Holder<Enchantment> findOffer(Level level, ItemStack stack, String requestedId) {
        if (stack.isEmpty()) {
            return null;
        }
        return tagged(level)
            .filter(ench -> id(ench).equals(requestedId))
            .filter(ench -> isBook(stack) || stack.supportsEnchantment(ench))
            .findFirst().orElse(null);
    }

    /** Only the screen needs every eligible enchantment in localized name order. */
    public static List<Holder<Enchantment>> offers(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return List.of();
        }
        return tagged(level)
            .filter(ench -> isBook(stack) || stack.supportsEnchantment(ench))
            .sorted(Comparator.comparing(ench -> name(ench).getString().toLowerCase(Locale.ROOT)))
            .toList();
    }

    public static String id(Holder<Enchantment> ench) {
        return ench.unwrapKey().map(Mc::id).orElse("");
    }

    public static Component name(Holder<Enchantment> ench) {
        return ench.value().description();
    }

    /** Vanilla only has numerals up to X. */
    public static Component numeral(int level) {
        return level <= 10 ? Component.translatable("enchantment.level." + level) : Component.literal(String.valueOf(level));
    }

    public static boolean isBook(ItemStack stack) {
        return stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK);
    }

    public static int levelOn(ItemStack stack, Holder<Enchantment> ench) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(ench);
    }

    /** The enchantment already on {@code stack} that rules {@code ench} out. */
    public static @Nullable Holder<Enchantment> conflict(ItemStack stack, Holder<Enchantment> ench) {
        for (Holder<Enchantment> other : EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet()) {
            if (!other.equals(ench) && !Enchantment.areCompatible(other, ench)) {
                return other;
            }
        }
        return null;
    }

    public static boolean isMax(ItemStack stack, Holder<Enchantment> ench) {
        return levelOn(stack, ench) >= ench.value().getMaxLevel();
    }

    /** Why nothing the player pays gets {@code ench} further on {@code stack}, or null. */
    public static @Nullable Component ruledOut(ItemStack stack, Holder<Enchantment> ench) {
        return ruledOut(stack, ench, ench.value().getMaxLevel());
    }

    static @Nullable Component ruledOut(ItemStack stack, Holder<Enchantment> ench, int maximum) {
        Holder<Enchantment> other = conflict(stack, ench);
        if (other != null) {
            return Component.translatable("starforge_enchanting.conflict", name(other));
        }
        return levelOn(stack, ench) >= maximum ? Component.translatable("starforge_enchanting.max_level") : null;
    }

    /** The player's own diamond count, including the offhand and excluding the table. */
    public static int diamonds(Player player) {
        Inventory inventory = player.getInventory();
        int n = 0;
        for (int slot : PAYMENT_SLOTS) {
            ItemStack s = inventory.getItem(slot);
            if (s.is(Items.DIAMOND)) {
                n += s.getCount();
            }
        }
        return n;
    }

    static void takeDiamonds(ServerPlayer player, int amount) {
        Inventory inventory = player.getInventory();
        for (int slot : PAYMENT_SLOTS) {
            if (amount <= 0) {
                break;
            }
            ItemStack s = inventory.getItem(slot);
            if (!s.is(Items.DIAMOND)) {
                continue;
            }
            int n = Math.min(amount, s.getCount());
            inventory.removeItem(slot, n);
            // A quick close can discard the table's slot packet. TableMenu already tracks the offhand.
            if (slot != Inventory.SLOT_OFFHAND) {
                Mc.syncInventorySlot(player, slot);
            }
            amount -= n;
        }
    }

    /** The price of some more levels against what the player has. */
    public record Quote(long points, int diamonds, long havePoints, int haveDiamonds, boolean free) {
        public static Quote of(Player player, Pricing.Cost cost, int stored) {
            return new Quote(cost.points(), cost.diamonds(),
                Experience.points(player), stored + Rules.diamonds(player), player.hasInfiniteMaterials());
        }

        public long shortPoints() {
            return free ? 0 : Math.max(0, points - havePoints);
        }

        public int shortDiamonds() {
            return free ? 0 : Math.max(0, diamonds - haveDiamonds);
        }

        public boolean affordable() {
            return free || (shortDiamonds() == 0 && (points == 0 || Experience.canPayExactly(havePoints, points)));
        }

        /** One line per thing the player is short of; empty if none. */
        public List<Component> shortage() {
            List<Component> out = new ArrayList<>();
            if (shortPoints() > 0) {
                out.add(Component.translatable("starforge_enchanting.short_xp", shortPoints()));
            } else if (!free && points != 0 && !Experience.canPayExactly(havePoints, points)) {
                out.add(Component.translatable("starforge_enchanting.xp_precision"));
            }
            if (shortDiamonds() > 0) {
                out.add(Component.translatable(shortDiamonds() == 1 ? "starforge_enchanting.short_diamond" : "starforge_enchanting.short_diamonds", shortDiamonds()));
            }
            return out;
        }

        public int levelAfter() {
            return Experience.levelAt(Math.max(0, havePoints - points));
        }
    }
}
