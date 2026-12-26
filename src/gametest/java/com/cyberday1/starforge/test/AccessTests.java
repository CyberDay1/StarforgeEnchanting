package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.INPUT;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.at;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.deposit;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.holder;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.request;
import static com.cyberday1.starforge.test.GameTestSupport.slotOf;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;

import com.cyberday1.starforge.api.StarforgeAccessEvent;
import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.UnlockRules;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;

final class AccessTests {
    private AccessTests() {}

    private static final String EFFICIENCY_ID = "minecraft:efficiency";
    private static final String VEIN_MINE_ID = "neoveinminer:vein_mine";

    /** Stand in for a progression mod for the lifetime of one test player. */
    private static final class Grants implements Consumer<StarforgeAccessEvent> {
        final ServerPlayer player;
        final Set<String> unlocked = new HashSet<>();
        boolean enchanting;
        boolean overenchanting;
        int checks;

        Grants(ServerPlayer player) {
            this.player = player;
        }

        @Override
        public void accept(StarforgeAccessEvent event) {
            if (event.player() != player) {
                return;
            }
            checks++;
            boolean granted = switch (event.gate()) {
                case ENCHANTING -> enchanting;
                case OVERENCHANTING -> overenchanting;
                case ENCHANTMENT -> unlocked.contains(event.enchantmentId());
            };
            if (granted) {
                event.grant();
            }
        }
    }

    private static void withPolicy(GameTestHelper h, BiConsumer<ServerPlayer, Grants> body) {
        withPlayer(h, p -> {
            Grants grants = new Grants(p);
            NeoForge.EVENT_BUS.addListener(StarforgeAccessEvent.class, grants);
            try {
                place(h, p);
                body.accept(p, grants);
            } finally {
                NeoForge.EVENT_BUS.unregister(grants);
            }
        });
    }

    private static TableMenu reopen(GameTestHelper h, ServerPlayer p) {
        ItemStack before = at(p, INPUT).copy();
        p.doCloseContainer();
        TableMenu m = menu(h, p);
        for (int i = 0; i < 36; i++) {
            if (ItemStack.matches(p.getInventory().getItem(i), before)) {
                click(p, slotOf(i), 0, "QUICK_MOVE");
                break;
            }
        }
        h.assertTrue(ItemStack.matches(m.item(), before), "could not restore input after reopening");
        return m;
    }

    private static void rejected(GameTestHelper h, ServerPlayer p, BuyPayload buy, String reason) {
        TableMenu m = (TableMenu) p.containerMenu;
        ItemStack input = m.item().copy();
        ItemStack deposit = m.diamonds().copy();
        int revision = m.inputRevision();
        int diamonds = Rules.diamonds(p);
        long points = Experience.points(p);
        TableMenu.request(p, buy);
        h.assertTrue(p.containerMenu == m && m.getCarried().isEmpty(), reason + " closed the menu or moved the cursor");
        h.assertTrue(ItemStack.matches(m.item(), input) && revision == m.inputRevision(), reason + " changed the input");
        h.assertTrue(ItemStack.matches(m.diamonds(), deposit) && diamonds == Rules.diamonds(p), reason + " charged diamonds");
        eq(h, Experience.points(p), points, reason + " XP");
        eq(h, worldItems(h), 0, reason + " drops");
    }

    static void policyAccess(GameTestHelper h) {
        withPolicy(h, (p, grants) -> {
            Holder<Enchantment> efficiency = holder(h, Enchantments.EFFICIENCY);
            TableMenu m = menu(h, p);
            eq(h, m.pricing(), new Pricing(37, 3, 2, 1.5), "server pricing");
            h.assertTrue(!m.access().enchanting() && !m.access().overenchanting(), "default access");
            eq(h, m.maxLevel(efficiency), 0, "global lock");
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            deposit(h, p, 5);
            fund(p, 800, 40);
            rejected(h, p, request(h, p, Enchantments.UNBREAKING, 0, 1), "global lock");
            p.setGameMode(GameType.CREATIVE);
            rejected(h, p, request(h, p, Enchantments.UNBREAKING, 0, 1), "creative global lock");
            p.setGameMode(GameType.SURVIVAL);
            grants.unlocked.add(EFFICIENCY_ID);
            grants.overenchanting = true;
            reopen(h, p);
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 0, 1), "missing global grant");

            grants.enchanting = true;
            grants.unlocked.clear();
            grants.overenchanting = false;
            m = reopen(h, p);
            h.assertTrue(m.access().enchanting() && !m.access().overenchanting(), "ordinary enchanting only");
            h.assertTrue(m.access().locked(EFFICIENCY_ID) && !m.access().locked("minecraft:unbreaking"), "individual locks");
            eq(h, m.maxLevel(efficiency), 0, "locked Efficiency");
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 0, 1), "missing Efficiency grant");
            ask(h, p, Enchantments.UNBREAKING, 0, 1);
            eq(h, level(h, m.item(), Enchantments.UNBREAKING), 1, "unlocked enchantment");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "763/2/40", "ordinary charge");

            grants.unlocked.add(EFFICIENCY_ID);
            m = reopen(h, p);
            eq(h, m.maxLevel(efficiency), 5, "ordinary Efficiency cap");
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 0, 6), "missing overenchanting grant");
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, Rules.levelOn(m.item(), efficiency), 5, "ordinary cap allowed");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "578/0/27", "ordinary split payment");
        });
    }

    static void policyPurchase(GameTestHelper h) {
        withPolicy(h, (p, grants) -> {
            grants.enchanting = true;
            grants.overenchanting = true;
            grants.unlocked.add(EFFICIENCY_ID);
            Holder<Enchantment> efficiency = holder(h, Enchantments.EFFICIENCY);
            TableMenu m = menu(h, p);
            eq(h, m.maxLevel(efficiency), 7, "extra Efficiency cap");
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            deposit(h, p, 10);
            fund(p, 500, 20);
            eq(h, m.quote(efficiency, 0, 3), new Rules.Quote(111, 9, 500, 30, false), "ordinary quote");
            ask(h, p, Enchantments.EFFICIENCY, 0, 3);
            eq(h, Rules.levelOn(m.item(), efficiency), 3, "ordinary purchase");
            eq(h, m.quote(efficiency, 3, 7), new Rules.Quote(186, 16, 389, 21, false), "mixed quote");
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 3, 8), "forged level VIII");
            fund(p, 185, 15);
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 3, 7), "one point short");
            fund(p, 186, 14);
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 3, 7), "one diamond short");
            fund(p, 186, 15);
            BuyPayload upgrade = request(h, p, Enchantments.EFFICIENCY, 3, 7);
            eq(h, upgrade.fromTable(), 1, "table contribution");
            TableMenu.request(p, upgrade);
            eq(h, Rules.levelOn(m.item(), efficiency), 7, "mixed purchase");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "0/0/0", "exact mixed charge");

            click(p, INPUT, 0, "QUICK_MOVE");
            insert(h, p, tool(h, Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 8));
            fund(p, 500, 20);
            h.assertTrue(m.ruledOut(m.item(), efficiency) != null, "overleveled input can be upgraded");
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 8, 9), "past configured cap");
            ask(h, p, Enchantments.UNBREAKING, 0, 1);
            eq(h, Rules.levelOn(m.item(), efficiency) + "/" + level(h, m.item(), Enchantments.UNBREAKING), "8/1", "preserved existing overlevel");
        });
    }

    static void policyRevocation(GameTestHelper h) {
        withPolicy(h, (p, grants) -> {
            grants.enchanting = true;
            grants.overenchanting = true;
            grants.unlocked.add(EFFICIENCY_ID);
            TableMenu m = menu(h, p);
            int opened = grants.checks;
            insert(h, p, tool(h, Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 6));
            fund(p, 56, 3);
            deposit(h, p, 2);
            eq(h, m.quote(holder(h, Enchantments.EFFICIENCY), 6, 7), new Rules.Quote(56, 5, 56, 5, false), "premium quote");
            BuyPayload pending = request(h, p, Enchantments.EFFICIENCY, 6, 7);
            eq(h, pending.fromTable(), 2, "premium split");
            eq(h, grants.checks, opened, "access rechecked before purchase");
            grants.overenchanting = false;
            rejected(h, p, pending, "revoked overenchanting");
            grants.overenchanting = true;
            grants.unlocked.clear();
            rejected(h, p, pending, "revoked Efficiency");
            grants.unlocked.add(EFFICIENCY_ID);
            grants.enchanting = false;
            rejected(h, p, pending, "revoked global access");
            grants.enchanting = true;
            m = reopen(h, p);
            ask(h, p, Enchantments.EFFICIENCY, 6, 7);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 7, "restored grants");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "0/0/0", "premium split charge");
        });
    }

    private static ResourceKey<Enchantment> veinMineKey(GameTestHelper h) {
        return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
            .filter(e -> VEIN_MINE_ID.equals(Rules.id(e))).findFirst().orElseThrow().key();
    }

    static void policyNeoVeinminer(GameTestHelper h) {
        ResourceKey<Enchantment> key = veinMineKey(h);
        Holder<Enchantment> vein = holder(h, key);
        withPolicy(h, (p, grants) -> {
            grants.enchanting = true;
            grants.overenchanting = true;
            grants.unlocked.add(EFFICIENCY_ID);
            TableMenu m = menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            fund(p, 297, 17);
            deposit(h, p, 8);
            h.assertTrue(m.access().locked(VEIN_MINE_ID) && !m.access().locked(EFFICIENCY_ID), "Vein Mine locked separately");
            eq(h, m.maxLevel(vein), 0, "Vein Mine lock");
            rejected(h, p, request(h, p, key, 0, 1), "locked Vein Mine");
            grants.unlocked.clear();
            grants.unlocked.add(VEIN_MINE_ID);
            m = reopen(h, p);
            h.assertTrue(!m.access().locked(VEIN_MINE_ID) && m.access().locked(EFFICIENCY_ID), "Vein Mine grant isolation");
            eq(h, m.maxLevel(vein), 7, "Vein Mine extended cap");
            eq(h, m.quote(vein, 0, 7), new Rules.Quote(297, 25, 297, 25, false), "Vein Mine mixed quote");
            ask(h, p, key, 0, 7);
            eq(h, Rules.levelOn(m.item(), vein), 7, "Vein Mine premium purchase");
            eq(h, Experience.points(p) + "/" + Rules.diamonds(p) + "/" + m.diamonds().getCount(), "0/0/0", "Vein Mine payment");
        });
    }

    /** Exercise the same tag commands a quest reward or datapack can run. */
    private static void playerTag(GameTestHelper h, ServerPlayer p, String name, boolean add) {
        var server = h.getLevel().getServer();
        var source = server.createCommandSourceStack().withEntity(p).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "tag @s " + (add ? "add " : "remove ") + name);
        //? if >=26 {
        /*eq(h, p.entityTags().contains(name), add, "player tag " + name);
        *///?} else {
        eq(h, p.getTags().contains(name), add, "player tag " + name);
        //?}
    }

    private static void advancement(GameTestHelper h, ServerPlayer p, String id, boolean grant) {
        var server = h.getLevel().getServer();
        var source = server.createCommandSourceStack().withEntity(p).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "advancement " + (grant ? "grant" : "revoke") + " @s only " + id);
        //? if >=26 {
        /*var key = net.minecraft.resources.Identifier.parse(id);
        *///?} else {
        var key = net.minecraft.resources.ResourceLocation.parse(id);
        //?}
        var holder = server.getAdvancements().get(key);
        h.assertTrue(holder != null, "missing test advancement " + id);
        eq(h, p.getAdvancements().getOrStartProgress(holder).isDone(), grant, "advancement " + id);
    }

    // Config-only profile. See src/gametest/fixtures/unlocks/starforge_enchanting-server.toml.
    static void unlockValidation(GameTestHelper h) {
        String first = "enchanting any tag:pack.magic";
        for (String bad : List.of("enchanting all tag:pack.duplicate", "minecraft:fortune all",
                "invalid any tag:pack.magic", "overenchanting maybe tag:pack.master",
                "minecraft:fortune all tag:", "minecraft:fortune any advancement:bad ID")) {
            try {
                new UnlockRules(false, false, Set.of(), List.of(first, bad));
            } catch (IllegalArgumentException expected) {
                h.assertTrue(expected.getMessage().contains("entry 2"), "missing unlock rule location");
                continue;
            }
            h.assertTrue(false, "accepted invalid unlock rule " + bad);
        }
        h.succeed();
    }

    // Each test uses a fresh UUID, with no script or Java grant listener.
    private static void unlockTable(GameTestHelper h, ServerPlayer p) {
        place(h, p);
        TableMenu m = menu(h, p);
        eq(h, m.pricing(), new Pricing(37, 3, 2, 1.5), "unlock test pricing");
        h.assertTrue(!m.access().enchanting(), "new player already unlocked enchanting");
        insert(h, p, new ItemStack(Items.IRON_PICKAXE));
        deposit(h, p, 18);
        fund(p, 500, 22);
    }

    static void unlockGeneral(GameTestHelper h) {
        withPlayer(h, p -> {
            unlockTable(h, p);
            rejected(h, p, request(h, p, Enchantments.UNBREAKING, 0, 1), "missing both general unlocks");
            playerTag(h, p, "pack.enchanting", true);
            TableMenu m = reopen(h, p);
            h.assertTrue(m.access().enchanting() && !m.access().overenchanting(), "tag alone should grant ordinary enchanting");
            BuyPayload pending = request(h, p, Enchantments.UNBREAKING, 0, 1);
            playerTag(h, p, "pack.enchanting", false);
            rejected(h, p, pending, "revoked general tag");

            advancement(h, p, "minecraft:story/enter_the_nether", true);
            m = reopen(h, p);
            h.assertTrue(m.access().enchanting(), "advancement alone should grant enchanting");
            h.assertTrue(m.access().locked("minecraft:fortune"), "unknown advancement unlocked Fortune");
            rejected(h, p, request(h, p, Enchantments.FORTUNE, 0, 1), "missing advancement definition");
            pending = request(h, p, Enchantments.UNBREAKING, 0, 1);
            advancement(h, p, "minecraft:story/enter_the_nether", false);
            rejected(h, p, pending, "revoked general advancement");
            advancement(h, p, "minecraft:story/enter_the_nether", true);
            m = reopen(h, p);
            ask(h, p, Enchantments.UNBREAKING, 0, 1);
            eq(h, level(h, m.item(), Enchantments.UNBREAKING), 1, "unrestricted enchantment");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "463/15/22", "base charge");
        });
    }

    static void unlockEfficiency(GameTestHelper h) {
        Holder<Enchantment> efficiency = holder(h, Enchantments.EFFICIENCY);
        withPlayer(h, p -> {
            unlockTable(h, p);
            playerTag(h, p, "pack.enchanting", true);
            playerTag(h, p, "pack.efficiency", true);
            eq(h, reopen(h, p).maxLevel(efficiency), 0, "tag alone unlocked Efficiency");
            playerTag(h, p, "pack.efficiency", false);
            advancement(h, p, "minecraft:story/cure_zombie_villager", true);
            eq(h, reopen(h, p).maxLevel(efficiency), 0, "advancement alone unlocked Efficiency");
            playerTag(h, p, "pack.efficiency", true);
            TableMenu m = reopen(h, p);
            eq(h, m.maxLevel(efficiency), 5, "both conditions grant normal Efficiency");
            h.assertTrue(m.access().locked(VEIN_MINE_ID), "Efficiency unlocked Vein Mine");
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 0, 6), "missing extra-level advancement");
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, Rules.levelOn(m.item(), efficiency), 5, "normal Efficiency purchase");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "315/3/22", "ordinary charge");

            advancement(h, p, "minecraft:story/obtain_armor", true);
            m = reopen(h, p);
            eq(h, m.maxLevel(efficiency), 7, "extra levels granted");
            rejected(h, p, request(h, p, Enchantments.EFFICIENCY, 5, 8), "configured cap");
            BuyPayload pending = request(h, p, Enchantments.EFFICIENCY, 5, 7);
            for (String id : List.of("minecraft:story/obtain_armor", "minecraft:story/cure_zombie_villager")) {
                advancement(h, p, id, false);
                rejected(h, p, pending, "revoked " + id);
                advancement(h, p, id, true);
            }
            playerTag(h, p, "pack.efficiency", false);
            rejected(h, p, pending, "revoked individual tag");
            playerTag(h, p, "pack.efficiency", true);
            m = reopen(h, p);
            ask(h, p, Enchantments.EFFICIENCY, 5, 7);
            eq(h, Rules.levelOn(m.item(), efficiency), 7, "restored extra levels");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "203/0/15", "premium split charge");
        });
    }

    static void unlockNeoVeinminer(GameTestHelper h) {
        var key = veinMineKey(h);
        withPlayer(h, p -> {
            unlockTable(h, p);
            playerTag(h, p, "pack.enchanting", true);
            advancement(h, p, "minecraft:story/obtain_armor", true);
            h.assertTrue(reopen(h, p).access().locked(VEIN_MINE_ID), "extra levels unlocked Vein Mine");
            rejected(h, p, request(h, p, key, 0, 1), "missing Vein Mine tag");
            playerTag(h, p, "pack.miner", true);
            TableMenu m = reopen(h, p);
            h.assertTrue(m.access().locked(EFFICIENCY_ID), "Vein Mine unlocked Efficiency");
            eq(h, m.maxLevel(holder(h, key)), 7, "Vein Mine extended cap");
            BuyPayload pending = request(h, p, key, 0, 7);
            playerTag(h, p, "pack.miner", false);
            rejected(h, p, pending, "revoked Vein Mine tag");
            playerTag(h, p, "pack.miner", true);
            m = reopen(h, p);
            ask(h, p, key, 0, 7);
            eq(h, level(h, m.item(), key), 7, "Vein Mine purchase");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "203/0/15", "mixed split charge");
        });
    }

    static void kubejsEfficiency(GameTestHelper h) {
        kubejsAccess(h, Enchantments.EFFICIENCY, "pack.unlock.minecraft+efficiency", VEIN_MINE_ID);
    }

    static void kubejsNeoVeinminer(GameTestHelper h) {
        kubejsAccess(h, veinMineKey(h), "pack.unlock.neoveinminer+vein_mine", EFFICIENCY_ID);
    }

    /** Only the installed server script can grant access here. No test listener is registered. */
    private static void kubejsAccess(GameTestHelper h, ResourceKey<Enchantment> key, String unlock, String otherId) {
        Holder<Enchantment> ench = holder(h, key);
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            eq(h, m.pricing(), new Pricing(37, 3, 2, 1.5), "KubeJS test pricing");
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            deposit(h, p, 18);
            fund(p, 500, 22);
            h.assertTrue(!m.access().enchanting(), "untagged player can enchant");
            rejected(h, p, request(h, p, key, 0, 1), "missing general tag");

            playerTag(h, p, "pack.enchanting", true);
            m = reopen(h, p);
            h.assertTrue(m.access().enchanting() && m.access().locked(Rules.id(ench)), "general grant and individual lock");
            rejected(h, p, request(h, p, key, 0, 1), "missing individual tag");

            playerTag(h, p, unlock, true);
            m = reopen(h, p);
            h.assertTrue(m.access().locked(otherId) && !m.access().overenchanting(), "individual grant leaked");
            eq(h, m.maxLevel(ench), 5, "script granted normal levels");
            rejected(h, p, request(h, p, key, 0, 6), "missing overenchanting tag");
            ask(h, p, key, 0, 5);
            eq(h, Rules.levelOn(m.item(), ench), 5, "script allowed level V");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "315/3/22", "ordinary charge");

            playerTag(h, p, "pack.overenchanting", true);
            m = reopen(h, p);
            eq(h, m.maxLevel(ench), 7, "script granted extra levels");
            rejected(h, p, request(h, p, key, 5, 8), "level VIII beyond configured cap");
            BuyPayload pending = request(h, p, key, 5, 7);
            for (String tag : List.of("pack.overenchanting", unlock, "pack.enchanting")) {
                playerTag(h, p, tag, false);
                rejected(h, p, pending, "revoked " + tag);
                playerTag(h, p, tag, true);
            }
            m = reopen(h, p);
            ask(h, p, key, 5, 7);
            eq(h, Rules.levelOn(m.item(), ench), 7, "script allowed level VII");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "203/0/15", "premium split charge");
        });
    }
}
