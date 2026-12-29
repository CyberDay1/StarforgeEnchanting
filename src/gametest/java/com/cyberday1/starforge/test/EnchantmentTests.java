package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.INPUT;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.deposit;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.holder;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.key;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;

import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.TableSelection;
import com.cyberday1.starforge.test.neoforge.StarforgeTestMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class EnchantmentTests {
    private static final Logger LOGGER = LoggerFactory.getLogger("starforge-test");

    private EnchantmentTests() {}

    private static List<String> offeredIds(GameTestHelper h, ItemStack stack) {
        return Rules.offers(h.getLevel(), stack).stream().map(Rules::id).toList();
    }

    static void selection(GameTestHelper h) {
        TableSelection selection = new TableSelection();
        Holder<Enchantment> efficiency = holder(h, Enchantments.EFFICIENCY);
        ItemStack pick = tool(h, Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 4);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        Level world = h.getLevel();
        h.assertTrue(selection.refresh(world, pick, 1) && selection.offers().contains(efficiency), "missing Efficiency");
        selection.pick(efficiency);
        h.assertTrue(!selection.refresh(world, pick.copy(), 1) && selection.picked() == efficiency, "selection flicker");
        h.assertTrue(selection.refresh(world, axe, 1) && selection.picked() == null, "kept selection on another item");
        selection.pick(efficiency);
        h.assertTrue(selection.refresh(world, axe.copy(), 2) && selection.picked() == null, "kept selection on identical swap");
        selection.pick(efficiency);
        TableSelection.tagsUpdated();
        h.assertTrue(selection.refresh(world, axe, 2) && selection.picked() == null, "ignored tag reload");
        selection.pick(efficiency);
        h.assertTrue(selection.refresh(world, axe, 2, false) && selection.picked() == null
            && selection.totalOffers() == 0, "kept a selection after the server lost all offers");
        h.assertTrue(selection.refresh(world, axe, 2, true) && selection.offers().contains(efficiency),
            "repaired server tag did not restore offers");
        selection.pick(efficiency);
        axe.enchant(efficiency, 1);
        h.assertTrue(selection.refresh(world, axe, 2) && selection.picked() == null, "second purchase armed on success");
        h.succeed();
    }

    static void search(GameTestHelper h) {
        // A dedicated server may have translation keys instead of the client's identical names.
        String miner = "neoveinminer:vein_mine";
        String enchants = "neoenchants:vein_mine";
        eq(h, TableSelection.sourceLabels(List.of(miner)), Map.of(), "unique name needs no label");
        eq(h, TableSelection.sourceLabels(List.of(miner, enchants)),
            Map.of(miner, "@neove…", enchants, "@neoen…"), "distinct source prefixes");
        eq(h, TableSelection.sourceLabels(List.of("pack:b", "pack:a")),
            Map.of("pack:a", "@pack 1", "pack:b", "@pack 2"), "same namespace needs stable labels");
        eq(h, TableSelection.sourceLabels(List.of("prefix_b:air", "prefix_a:air")),
            Map.of("prefix_a:air", "@prefi… 1", "prefix_b:air", "@prefi… 2"), "same truncated prefix");
        TableSelection selection = new TableSelection();
        Level world = h.getLevel();
        ItemStack book = new ItemStack(Items.BOOK);
        selection.refresh(world, book, 1);
        List<Holder<Enchantment>> original = selection.offers();
        Holder<Enchantment> silk = holder(h, Enchantments.SILK_TOUCH);
        selection.pick(silk);
        for (String query : List.of("  SiLk   toUch  ", "silk_touch", "SILK-touch", "Minecraft:silk_touch", "@MineCraft silk")) {
            selection.search(query);
            eq(h, selection.query(), query, "original search text");
            eq(h, selection.offers(), List.of(silk), "matches for " + query);
            eq(h, selection.totalOffers(), original.size(), "unfiltered count");
            h.assertTrue(selection.picked() == silk, "matching choice lost for " + query);
        }
        selection.search("fortune");
        eq(h, selection.offers(), List.of(holder(h, Enchantments.FORTUNE)), "changed search");
        h.assertTrue(selection.picked() == null, "hidden choice still armed");
        selection.pick(silk);
        h.assertTrue(selection.picked() == null, "picked a hidden offer");
        selection.search("minecraft");
        h.assertTrue(selection.offers().isEmpty(), "bare namespace matched all vanilla enchantments");
        selection.search("  ");
        eq(h, selection.offers(), original, "blank search restores original order");
        h.assertTrue(selection.picked() == null, "clearing search rearmed choice");

        String query = " Silk_tou ";
        selection.search(query);
        selection.pick(silk);
        ItemStack upgraded = new ItemStack(Items.ENCHANTED_BOOK);
        selection.refresh(world, upgraded, 2);
        eq(h, selection.query(), query, "search after book upgrade");
        eq(h, selection.offers(), List.of(silk), "book upgrade matches");
        h.assertTrue(selection.picked() == null, "book upgrade left choice armed");
        selection.pick(silk);
        TableSelection.tagsUpdated();
        selection.refresh(world, upgraded, 2);
        eq(h, selection.query(), query, "search after tag reload");
        eq(h, selection.offers(), List.of(silk), "reloaded matches");
        h.assertTrue(selection.picked() == null, "tag reload left choice armed");
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        selection.refresh(world, pick, 3);
        eq(h, selection.query(), "", "new item clears search");
        eq(h, selection.offers(), Rules.offers(world, pick), "new item offers");
        selection.search("eff");
        selection.pick(holder(h, Enchantments.EFFICIENCY));
        selection.refresh(world, pick.copy(), 4);
        eq(h, selection.query(), "eff", "same item keeps search");
        h.assertTrue(selection.picked() == null, "same-item swap left choice armed");
        selection.refresh(world, ItemStack.EMPTY, 5);
        h.assertTrue(selection.query().isEmpty() && selection.offers().isEmpty() && selection.totalOffers() == 0, "removed input kept search");
        h.succeed();
    }

    static void searchNeoEnchants(GameTestHelper h, List<String> companions) {
        TableSelection selection = new TableSelection();
        selection.refresh(h.getLevel(), new ItemStack(Items.BOOK), 1);
        var all = selection.offers();
        selection.search("@neo");
        eq(h, selection.offers(), all.stream().filter(e -> Rules.id(e).startsWith("neo")).toList(), "prefix search");
        for (String namespace : companions) {
            var mod = all.stream().filter(e -> Rules.id(e).startsWith(namespace + ":")).toList();
            h.assertTrue(!mod.isEmpty(), "missing " + namespace + " offers");
            for (String query : List.of("@" + namespace.toUpperCase(java.util.Locale.ROOT), namespace + ":")) {
                selection.search(query);
                eq(h, selection.offers(), mod, "mod matches for " + query);
            }
            String vein = namespace + ":vein_mine";
            for (String query : List.of(vein, "@" + namespace + " vein")) {
                selection.search(query);
                eq(h, selection.offers().stream().map(Rules::id).toList(), List.of(vein), "matches for " + query);
                eq(h, selection.sourceLabel(selection.offers().getFirst()), "", "single result kept a source label");
            }
        }
        var veins = companions.stream().map(id -> id + ":vein_mine").sorted().toList();
        for (String query : List.of("vein", "Vein Mine", "vein_mine", "Vein-Mine", "@NeO  VeIn")) {
            selection.search(query);
            eq(h, selection.offers().stream().map(Rules::id).sorted().toList(), veins, "matches for " + query);
        }
        selection.search("@minecraft vein");
        h.assertTrue(selection.offers().isEmpty(), "mod search crossed namespaces");
        selection.search("@neo Ender Pull");
        eq(h, selection.offers().stream().map(Rules::id).sorted().toList(),
            companions.stream().map(id -> id + ":ender_pull").sorted().toList(), "hyphenated name");
        h.succeed();
    }

    static void offered(GameTestHelper h) {
        List<String> pick = offeredIds(h, new ItemStack(Items.IRON_PICKAXE));
        for (String s : List.of("efficiency", "fortune", "silk_touch", "unbreaking")) {
            h.assertTrue(pick.contains("minecraft:" + s), s + " missing: " + pick);
        }
        for (String s : List.of("mending", "vanishing_curse", "sharpness")) {
            h.assertTrue(!pick.contains("minecraft:" + s), s + " offered: " + pick);
        }
        // As on an anvil, not only what the vanilla table rolls.
        h.assertTrue(offeredIds(h, new ItemStack(Items.IRON_AXE)).contains("minecraft:sharpness"), "Sharpness on an axe");
        h.assertTrue(offeredIds(h, new ItemStack(Items.STONE)).isEmpty() && offeredIds(h, ItemStack.EMPTY).isEmpty(), "offers for nothing");
        h.succeed();
    }

    /** Check both directions of the NeoForge item override, including actual server purchases. */
    static void itemSupport(GameTestHelper h) {
        withPlayer(h, p -> {
            Holder<Enchantment> efficiency = holder(h, Enchantments.EFFICIENCY);
            ItemStack allow = new ItemStack(StarforgeTestMod.OPT_IN.get());
            ItemStack deny = new ItemStack(StarforgeTestMod.OPT_OUT.get());
            h.assertTrue(!efficiency.value().canEnchant(allow) && efficiency.value().canEnchant(deny), "test tags");
            place(h, p);
            TableMenu m = menu(h, p);
            fund(p, 320, 2);
            h.assertTrue(m.getSlot(INPUT).mayPlace(allow) && !m.getSlot(INPUT).mayPlace(deny), "item eligibility");
            m.getSlot(INPUT).set(deny);
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 0, "denied item enchanted");
            m.getSlot(INPUT).set(allow);
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 1, "allowed item refused");
            eq(h, Experience.points(p) + "/" + Rules.diamonds(p), "160/1", "charge once");
        });
    }

    static void itemHooks(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            fund(p, 1000, 5);
            deposit(h, p, 1);
            ItemStack original = tool(h, StarforgeTestMod.HOOK.get(), Enchantments.EFFICIENCY, 1, Enchantments.UNBREAKING, 2);
            insert(h, p, original.copy());
            ItemStack input = m.item();
            int revision = m.inputRevision();
            List<PlayerEnchantItemEvent> events = new ArrayList<>();
            Consumer<PlayerEnchantItemEvent> listener = event -> {
                if (event.getEntity() == p) {
                    h.assertTrue(event.getEnchantedItem() == m.item(), "event before input replacement");
                    eq(h, Experience.points(p) + "/" + Rules.diamonds(p) + "/" + m.diamonds().getCount(), "360/2/0", "payment at event");
                    events.add(event);
                }
            };
            NeoForge.EVENT_BUS.addListener(PlayerEnchantItemEvent.class, listener);
            try {
                // The fixture returns an empty stack, the wrong level and two items, respectively.
                for (int to : List.of(2, 3, 4)) {
                    ask(h, p, Enchantments.EFFICIENCY, 1, to);
                    eq(h, m.rejection(), TableMenu.Rejection.ITEM_REFUSED, "missing item refusal at " + to);
                    h.assertTrue(ItemStack.matches(original, m.item()) && m.inputRevision() == revision, "hook changed input at " + to);
                    eq(h, Experience.points(p) + "/" + Rules.diamonds(p) + "/" + m.diamonds().getCount(), "1000/5/1", "charged at " + to);
                    eq(h, events.size(), 0, "event on refusal at " + to);
                }
                ask(h, p, Enchantments.EFFICIENCY, 1, 5);
                h.assertTrue(ItemStack.matches(input, original), "hook mutated original stack");
                h.assertTrue(m.item().is(Items.DIAMOND_PICKAXE) && m.item().getCount() == 1, "lost hook transformation");
                eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 5, "transformed level");
                eq(h, level(h, m.item(), Enchantments.UNBREAKING), 2, "lost previous enchantment");
                ask(h, p, Enchantments.EFFICIENCY, 1, 5);
                eq(h, events.size(), 1, "successful purchase and stale retry");
                var applied = events.getFirst().getEnchantments();
                eq(h, applied.size(), 1, "event included unrelated enchantments");
                //? if >=26 {
                /*eq(h, applied.getFirst().enchantment(), holder(h, Enchantments.EFFICIENCY), "event enchantment");
                eq(h, applied.getFirst().level(), 5, "event level");
                *///?} else {
                eq(h, applied.getFirst().enchantment, holder(h, Enchantments.EFFICIENCY), "event enchantment");
                eq(h, applied.getFirst().level, 5, "event level");
                //?}
            } finally {
                NeoForge.EVENT_BUS.unregister(listener);
            }
        });
    }

    static void transformedOutput(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            fund(p, 1000, 5);
            deposit(h, p, 1);
            ItemStack fresh = tool(h, StarforgeTestMod.FRESH.get(), Enchantments.EFFICIENCY, 1, Enchantments.UNBREAKING, 2);
            ItemStack silk = tool(h, Items.ENCHANTED_BOOK, Enchantments.SILK_TOUCH, 1);
            ItemStack book = new ItemStack(Items.BOOK);
            book.set(DataComponents.STORED_ENCHANTMENTS, silk.get(DataComponents.STORED_ENCHANTMENTS));
            ItemStack changed = tool(h, Items.BOOK, Enchantments.UNBREAKING, 1);
            ItemStack stored = tool(h, Items.ENCHANTED_BOOK, Enchantments.UNBREAKING, 2);
            changed.set(DataComponents.STORED_ENCHANTMENTS, stored.get(DataComponents.STORED_ENCHANTMENTS));
            ItemStack excessive = new ItemStack(Items.BOOK);
            var overLimit = tool(h, Items.ENCHANTED_BOOK, Enchantments.SILK_TOUCH, 2);
            excessive.set(DataComponents.STORED_ENCHANTMENTS, overLimit.get(DataComponents.STORED_ENCHANTMENTS));
            for (ItemStack original : List.of(fresh, book, changed, excessive)) {
                m.getSlot(INPUT).set(original.copy());
                int revision = m.inputRevision();
                if (original == book) {
                    ask(h, p, Enchantments.FORTUNE, 0, 1);
                } else {
                    ask(h, p, Enchantments.EFFICIENCY, original == fresh ? 1 : 0, 5);
                }
                eq(h, m.rejection(), TableMenu.Rejection.ITEM_REFUSED, "unsafe transformation " + original);
                h.assertTrue(ItemStack.matches(m.item(), original), "input changed on refusal");
                eq(h, m.inputRevision(), revision, "revision on refusal");
                eq(h, Experience.points(p) + "/" + Rules.diamonds(p) + "/" + m.diamonds().getCount(), "1000/5/1", "charged on refusal");
            }

            // A compatible request can still convert the same book and retain the hidden stored enchantment.
            m.getSlot(INPUT).set(book);
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            h.assertTrue(m.item().is(Items.ENCHANTED_BOOK), "compatible book refused");
            eq(h, level(h, m.item(), Enchantments.SILK_TOUCH), 1, "stored Silk Touch lost");
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 1, "missing Efficiency");
            eq(h, Experience.points(p) + "/" + Rules.diamonds(p) + "/" + m.diamonds().getCount(), "840/5/0", "compatible book charge");
        });
    }

    /** Exercise all NeoEnchants purchases available for this Minecraft version. */
    static void neoEnchantsOffered(GameTestHelper h, String namespace) {
        record Target(String name, Item suitable, Item unsuitable) {}
        List<Target> targets = List.of(
            new Target("vein_mine", Items.IRON_PICKAXE, Items.IRON_AXE),
            new Target("lumberjack", Items.IRON_AXE, Items.IRON_PICKAXE),
            new Target("smelter", Items.IRON_PICKAXE, Items.IRON_HOE),
            new Target("ender_pull", Items.IRON_SWORD, Items.IRON_HELMET),
            new Target("harvester", Items.IRON_HOE, Items.IRON_SHOVEL),
            new Target("intuition", Items.BOW, Items.IRON_BOOTS),
            new Target("cavesight", Items.IRON_HELMET, Items.IRON_BOOTS),
            new Target("soft_step", Items.IRON_BOOTS, Items.IRON_HELMET),
            new Target("cultivator", Items.IRON_HOE, Items.IRON_PICKAXE),
            new Target("preservation", Items.CROSSBOW, Items.IRON_HELMET),
            new Target("wayback", Items.COMPASS, Items.IRON_PICKAXE),
            new Target("flock", Items.SHEARS, Items.IRON_SWORD),
            new Target("sure_grip", Items.IRON_LEGGINGS, Items.IRON_HELMET),
            new Target("airbrake", Items.ELYTRA, Items.IRON_PICKAXE),
            new Target("bulwark", Items.SHIELD, Items.IRON_SWORD),
            new Target("heel", Items.WOLF_ARMOR, Items.IRON_CHESTPLATE),
            new Target("retreat", Items.WOLF_ARMOR, Items.IRON_CHESTPLATE),
            new Target("smothering", Items.IRON_CHESTPLATE, Items.IRON_HELMET),
            //? if >=26 {
            /*new Target("short_grip", Items.IRON_SPEAR, Items.TRIDENT),
            new Target("brace", Items.IRON_SPEAR, Items.MACE),
            new Target("air_reserves", Items.IRON_NAUTILUS_ARMOR, Items.IRON_HELMET),
            // Harnesses moved into a color collection in 26.2.
            new Target("mooring", net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                net.minecraft.resources.Identifier.withDefaultNamespace("white_harness")), Items.IRON_PICKAXE),
            *///?}
            new Target("concussion", Items.MACE, Items.IRON_SWORD),
            new Target("recall", Items.TRIDENT, Items.MACE)
        );
        Map<String, ResourceKey<Enchantment>> registered = new LinkedHashMap<>();
        h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
            .forEach(e -> registered.put(Rules.id(e), e.key()));
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            List<String> book = offeredIds(h, new ItemStack(Items.BOOK));
            for (Target target : targets) {
                String id = namespace + ":" + target.name();
                h.assertTrue(book.contains(id), id + " missing on book: " + book);
                ResourceKey<Enchantment> key = registered.get(id);
                Holder<Enchantment> enchantment = holder(h, key);
                int max = enchantment.value().getMaxLevel();
                if ("vein_mine".equals(target.name())) {
                    eq(h, max, 5, "Vein Mine cap");
                }

                fund(p, 1000, 5);
                insert(h, p, new ItemStack(target.unsuitable()));
                h.assertTrue(!offeredIds(h, m.item()).contains(id), id + " offered on " + target.unsuitable());
                ask(h, p, key, 0, 1);
                eq(h, Rules.levelOn(m.item(), enchantment), 0, id + " applied to " + target.unsuitable());
                eq(h, Experience.points(p) + "/" + Rules.diamonds(p), "1000/5", id + " rejected charge");
                click(p, INPUT, 0, "QUICK_MOVE");

                // Only Recall declares the exclusion. Check that the table enforces it in both directions.
                boolean recall = "recall".equals(target.name());
                if (recall) {
                    insert(h, p, tool(h, Items.TRIDENT, Enchantments.RIPTIDE, 1));
                    eq(h, Rules.conflict(m.item(), enchantment), holder(h, Enchantments.RIPTIDE), "Riptide blocks Recall");
                    ItemStack trident = m.item().copy();
                    ask(h, p, key, 0, 1);
                    h.assertTrue(ItemStack.matches(m.item(), trident), "Recall changed a Riptide trident");
                    eq(h, Experience.points(p) + "/" + Rules.diamonds(p), "1000/5", "charged for conflicting Recall");
                    click(p, INPUT, 0, "QUICK_MOVE");
                }
                boolean smelter = "smelter".equals(target.name());
                insert(h, p, smelter ? tool(h, target.suitable(), Enchantments.SILK_TOUCH, 1) : new ItemStack(target.suitable()));
                h.assertTrue(offeredIds(h, m.item()).contains(id), id + " missing on " + target.suitable());
                ask(h, p, key, 0, 1);
                eq(h, Rules.levelOn(m.item(), enchantment), 1, id + " first rank");
                eq(h, Experience.points(p) + "/" + Rules.diamonds(p), "840/4", id + " first charge");
                if (max > 1) {
                    ask(h, p, key, 1, max);
                }
                eq(h, Rules.levelOn(m.item(), enchantment), max, id + " upgrade");
                h.assertTrue(Rules.isMax(m.item(), enchantment), id + " cap");
                ItemStack bought = m.item().copy();
                ask(h, p, key, max, max + 1);
                if (smelter) {
                    // Smelter can coexist with Silk Touch. Fortune must still be refused.
                    eq(h, level(h, m.item(), Enchantments.SILK_TOUCH), 1, "Smelter removed Silk Touch");
                    ask(h, p, Enchantments.FORTUNE, 0, 1);
                } else if (recall) {
                    eq(h, Rules.conflict(m.item(), holder(h, Enchantments.RIPTIDE)), enchantment, "Recall blocks Riptide");
                    ask(h, p, Enchantments.RIPTIDE, 0, 1);
                }
                h.assertTrue(ItemStack.matches(m.item(), bought), id + " changed after rejected request");
                eq(h, Experience.points(p) + "/" + Rules.diamonds(p), (1000 - max * 160) + "/" + (5 - max), id + " total charge");
                if (LOGGER.isInfoEnabled()) {
                    LOGGER.info("STARFORGE-{} bought {} {} on {}", namespace.equals("neoveinminer") ? "NVM" : "NEOENCHANTS",
                        id, max, target.suitable());
                }
                click(p, INPUT, 0, "QUICK_MOVE");
                p.getInventory().clearContent();
            }
        });
    }

    static void conflicts(GameTestHelper h) {
        ItemStack stack = tool(h, Items.IRON_PICKAXE, Enchantments.SILK_TOUCH, 1, Enchantments.EFFICIENCY, 5, Enchantments.UNBREAKING, 1);
        eq(h, ((TranslatableContents) Rules.ruledOut(stack, holder(h, Enchantments.FORTUNE)).getContents()).getKey(), "starforge_enchanting.conflict", "Fortune");
        eq(h, key(Rules.ruledOut(stack, holder(h, Enchantments.EFFICIENCY))), "starforge_enchanting.max_level[]", "Efficiency");
        h.assertTrue(Rules.ruledOut(stack, holder(h, Enchantments.UNBREAKING)) == null, "Unbreaking ruled out");
        h.succeed();
    }
}
