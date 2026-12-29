package com.cyberday1.starforge.common;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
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
    private boolean available = true;
    private ItemStack shown = ItemStack.EMPTY;
    private String query = "";
    private List<Holder<Enchantment>> all = List.of();
    private List<Holder<Enchantment>> offers = List.of();
    private final Map<String, String> sources = new HashMap<>();
    private @Nullable Holder<Enchantment> picked;

    /** Defer registry access to the next screen draw or click, including on an integrated server. */
    public static void tagsUpdated() {
        TAG_REVISION.incrementAndGet();
    }

    static int tagRevision() {
        return TAG_REVISION.get();
    }

    /** Keep search and scroll together across upgrades, including a book's first enchantment. */
    public static boolean sameList(ItemStack before, ItemStack now) {
        return !now.isEmpty() && (ItemStack.isSameItem(before, now) || before.is(Items.BOOK) && now.is(Items.ENCHANTED_BOOK));
    }

    /** A successful purchase, a swap (even identical stacks), or a tag reload requires a fresh choice. */
    public boolean refresh(Level world, ItemStack stack, int revision) {
        return refresh(world, stack, revision, true);
    }

    public boolean refresh(Level world, ItemStack stack, int revision, boolean offersAvailable) {
        int tags = tagRevision();
        if (inputRevision == revision && tagRevision == tags && available == offersAvailable && ItemStack.matches(stack, shown)) {
            return false;
        }
        if (!sameList(shown, stack)) {
            query = "";
        }
        shown = stack.copy();
        available = offersAvailable;
        all = available ? Rules.offers(world, stack) : List.of();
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
        offers = filteredOffers();
        sources.clear();
        // Group the filtered results once, not on every frame or scroll.
        var names = offers.stream().collect(Collectors.groupingBy(e -> Rules.name(e).getString().toLowerCase(Locale.ROOT)));
        for (var group : names.values()) {
            if (group.size() > 1) {
                sources.putAll(sourceLabels(group.stream().map(Rules::id).toList()));
            }
        }
    }

    /** Compact @mod hints for IDs sharing one localized name. Number equal prefixes in stable ID order. */
    public static Map<String, String> sourceLabels(List<String> ids) {
        if (ids.size() < 2) {
            return Map.of();
        }
        var groups = ids.stream().sorted().collect(Collectors.groupingBy(id -> {
            String namespace = id.substring(0, id.indexOf(':'));
            return "@" + (namespace.length() <= 6 ? namespace : namespace.substring(0, 5) + "…");
        }));
        Map<String, String> labels = new HashMap<>();
        groups.forEach((source, matches) -> {
            for (int i = 0; i < matches.size(); i++) {
                labels.put(matches.get(i), matches.size() == 1 ? source : source + " " + (i + 1));
            }
        });
        return labels;
    }

    public String sourceLabel(Holder<Enchantment> enchantment) {
        return sources.isEmpty() ? "" : sources.getOrDefault(Rules.id(enchantment), "");
    }

    private List<Holder<Enchantment>> filteredOffers() {
        String text = query.strip();
        if (text.isEmpty()) {
            return all;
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
        return all.stream().filter(e -> matches(e, namespace, term)).toList();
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
        // An untranslated key can contain the entire namespace, e.g. enchantment.neoenchants.smelter.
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
