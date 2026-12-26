package com.cyberday1.starforge.common;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The screen's offers and choice belong to one input and one set of tags. */
public final class TableSelection {
    private static final AtomicInteger TAG_REVISION = new AtomicInteger();
    private static final Pattern SEPARATORS = Pattern.compile("[\\s_-]+", Pattern.UNICODE_CHARACTER_CLASS);

    private int tagRevision;
    private int inputRevision;
    private ItemStack shown = ItemStack.EMPTY;
    private String query = "";
    private List<Holder<Enchantment>> all = List.of();
    private List<Holder<Enchantment>> offers = List.of();
    private @Nullable Holder<Enchantment> picked;

    /** Defer registry access to the next screen draw or click, including on an integrated server. */
    public static void tagsUpdated() {
        TAG_REVISION.incrementAndGet();
    }

    /** Keep search and scroll together across upgrades, including a book's first enchantment. */
    public static boolean sameList(ItemStack before, ItemStack now) {
        return !now.isEmpty() && (ItemStack.isSameItem(before, now) || before.is(Items.BOOK) && now.is(Items.ENCHANTED_BOOK));
    }

    /** A successful purchase, a swap (even identical stacks), or a tag reload requires a fresh choice. */
    public boolean refresh(Level world, ItemStack stack, int revision) {
        int tags = TAG_REVISION.get();
        if (inputRevision == revision && tagRevision == tags && ItemStack.matches(stack, shown)) {
            return false;
        }
        if (!sameList(shown, stack)) {
            query = "";
        }
        shown = stack.copy();
        all = Rules.offers(world, stack);
        inputRevision = revision;
        tagRevision = tags;
        picked = null;
        filter();
        return true;
    }

    public String query() {
        return query;
    }

    public int totalOffers() {
        return all.size();
    }

    /** Keep the text exactly as typed so the screen can restore it after a refresh. */
    public void search(String query) {
        if (this.query.equals(query)) {
            return;
        }
        this.query = query;
        filter();
        if (picked != null && !offers.contains(picked)) {
            picked = null;
        }
    }

    private void filter() {
        String text = query.strip();
        if (text.isEmpty()) {
            offers = all;
            return;
        }
        String namespace;
        if (text.startsWith("@")) {
            String[] parts = text.substring(1).split("\\s+", 2);
            namespace = parts[0].toLowerCase(Locale.ROOT);
            text = parts.length == 2 ? parts[1] : "";
        } else {
            namespace = "";
        }
        String term = normalize(text);
        offers = all.stream().filter(e -> matches(e, namespace, term)).toList();
    }

    private static boolean matches(Holder<Enchantment> ench, String namespace, String term) {
        String id = Rules.id(ench);
        int colon = id.indexOf(':');
        if (!namespace.isEmpty() && (colon < 0 || !id.substring(0, colon).startsWith(namespace))) {
            return false;
        }
        if (term.isEmpty()) {
            return true;
        }
        if (term.contains(":")) {
            return normalize(id).startsWith(term);
        }
        if (normalize(id.substring(colon + 1)).contains(term)) {
            return true;
        }
        Component name = Rules.name(ench);
        String display = name.getString();
        // An untranslated key can contain the entire namespace, e.g. enchantment.neoveinminer.smelter.
        if (name.getContents() instanceof TranslatableContents translation && display.equals(translation.getKey())) {
            return false;
        }
        return normalize(display).contains(term);
    }

    private static String normalize(String text) {
        return SEPARATORS.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ");
    }

    public ItemStack shown() {
        return shown;
    }

    public List<Holder<Enchantment>> offers() {
        return offers;
    }

    public @Nullable Holder<Enchantment> picked() {
        return picked;
    }

    public void pick(@Nullable Holder<Enchantment> enchantment) {
        picked = enchantment != null && offers.contains(enchantment) ? enchantment : null;
    }
}
