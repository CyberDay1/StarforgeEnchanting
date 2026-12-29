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
import static com.cyberday1.starforge.test.GameTestSupport.mirror;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.request;
import static com.cyberday1.starforge.test.GameTestSupport.slotOf;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;
import static com.cyberday1.starforge.test.StarforgeTests.VEIN_NAMESPACE;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.api.StarforgeAccessEvent;
import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableAccess;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.UnlockRules;
import com.cyberday1.starforge.neoforge.ServerConfig;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfigs;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;

final class AccessTests {
    private AccessTests() {}

    private static final String EFFICIENCY_ID = "minecraft:efficiency";
    private static final String VEIN_MINE_ID = VEIN_NAMESPACE + ":vein_mine";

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

    /** A pack can keep locks for optional mods that are absent from this server. */
    static void largeUnlocks(GameTestHelper h) {
        List<String> locked = new ArrayList<>(List.of(EFFICIENCY_ID, VEIN_MINE_ID, "minecraft:mending"));
        for (int i = locked.size(); i < TableAccess.MAX_LOCKS - 1; i++) {
            locked.add("absent_pack:optional_" + i);
        }
        UnlockRules rules = new UnlockRules(false, false, locked, List.of("minecraft:fortune all tag:pack.miner"));
        Set<String> expected = new HashSet<>(Set.of("minecraft:mending"));
        if (ModList.get().isLoaded(VEIN_NAMESPACE)) {
            expected.add(VEIN_MINE_ID);
        }
        withPolicy(h, (p, grants) -> {
            playerTag(h, p, "pack.miner", true);
            grants.unlocked.add(EFFICIENCY_ID);
            TableAccess preview = TableAccess.resolve(p, rules);
            eq(h, grants.checks, expected.size() + 2, "preview checked unregistered enchantments");
            eq(h, preview.lockedEnchantments(), expected, "registered locks in preview");
            h.assertTrue(TableAccess.allows(p, rules, EFFICIENCY_ID, false), "live grant ignored");
            grants.unlocked.clear();
            playerTag(h, p, "pack.miner", false);
            h.assertTrue(!TableAccess.allows(p, rules, EFFICIENCY_ID, false), "cached grant after revocation");
            h.assertTrue(!TableAccess.allows(p, rules, "minecraft:fortune", false), "cached player tag");
            h.assertTrue(!TableAccess.allows(p, rules, "absent_pack:optional_3", false), "missing ID lost its rule");
            expected.add(EFFICIENCY_ID);
            expected.add("minecraft:fortune");
            eq(h, TableAccess.resolve(p, rules).lockedEnchantments(), expected, "fresh preview after revocation");
        });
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
            eq(h, upgrade.payment().fromTable(), 1, "table contribution");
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
            eq(h, pending.payment().fromTable(), 2, "premium split");
            eq(h, grants.checks, opened, "access rechecked before purchase");
            grants.overenchanting = false;
            rejected(h, p, pending, "revoked overenchanting");
            eq(h, m.rejection(), TableMenu.Rejection.SETTINGS_CHANGED, "permission change notice");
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

    static void vanillaLimits(GameTestHelper h) {
        Pricing automatic = new Pricing(160, 1, Pricing.MAX_EXTRA, 2);
        Map.of(
            7, List.of(Enchantments.EFFICIENCY, Enchantments.SHARPNESS, Enchantments.POWER, Enchantments.SMITE),
            6, List.of(Enchantments.FEATHER_FALLING, Enchantments.PIERCING),
            5, List.of(Enchantments.FORTUNE, Enchantments.LOOTING, Enchantments.UNBREAKING, Enchantments.LURE),
            4, List.of(Enchantments.FIRE_ASPECT, Enchantments.QUICK_CHARGE),
            1, List.of(Enchantments.SILK_TOUCH, Enchantments.AQUA_AFFINITY, Enchantments.INFINITY)
        ).forEach((cap, keys) -> keys.forEach(key ->
            eq(h, automatic.maxLevel(holder(h, key)), cap, "automatic cap for " + key)));
        var efficiency = holder(h, Enchantments.EFFICIENCY);
        eq(h, new Pricing(160, 1, 1, 2).maxLevel(efficiency), 6, "global ceiling below automatic limit");
        eq(h, new Pricing(160, 1, 4, 2, -1, Map.of(EFFICIENCY_ID, 3)).maxLevel(efficiency), 5, "preserve loaded cap");
        eq(h, new Pricing(160, 1, 2, 2, -1, Map.of("minecraft:silk_touch", 2))
            .maxLevel(holder(h, Enchantments.SILK_TOUCH)), 2, "explicit opt-in for a single-level enchantment");
        overridePurchase(h, Enchantments.EFFICIENCY);
    }

    static void moddedLimits(GameTestHelper h) {
        var key = veinMineKey(h);
        var vein = holder(h, key);
        eq(h, Pricing.DEFAULT.maxLevel(vein), 5, "default Vein Mine cap");
        eq(h, new Pricing(160, 1, 3, 2).maxLevel(vein), 8, "modded fallback inherits global extras");
        eq(h, new Pricing(160, 1, 3, 2, 1, Map.of()).maxLevel(vein), 6, "modded fallback limits extras");
        eq(h, new Pricing(160, 1, 1, 2, 3, Map.of()).maxLevel(vein), 6, "global ceiling below fallback");
        eq(h, new Pricing(160, 1, 3, 2, 0, Map.of("other:vein_mine", 8)).maxLevel(vein), 5, "fallback off and wrong namespace");
        eq(h, new Pricing(160, 1, 3, 2, 3, Map.of(VEIN_MINE_ID, 6)).maxLevel(vein), 6, "override below fallback");
        overridePurchase(h, key);
    }

    /** Both fixtures have five normal levels. Exercise the real config, menu data and purchase handler. */
    private static void overridePurchase(GameTestHelper h, ResourceKey<Enchantment> key) {
        var enchantment = holder(h, key);
        String id = Rules.id(enchantment);
        withConfig(h, (p, reload) -> {
            String config = "overenchanting.extraLevels = 4\noverenchanting.moddedExtraLevels = 0\n"
                + "overenchanting.enchantmentLimits = ['" + id + "=8', 'absent:optional=0']";
            reload.accept(config);
            place(h, p);
            TableMenu m = menu(h, p);
            eq(h, m.maxLevel(enchantment), 8, "server override");
            eq(h, mirror(h, p, m).maxLevel(enchantment), 8, "client override");
            insert(h, p, tool(h, Items.IRON_PICKAXE, key, 5));
            deposit(h, p, 2);
            fund(p, 1_600, 8);
            rejected(h, p, request(h, p, key, 5, 9), "past override within global ceiling");
            BuyPayload pending = request(h, p, key, 5, 8);
            reload.accept(config.replace("=8", "=0"));
            rejected(h, p, pending, "override revoked during purchase");
            eq(h, m.rejection(), TableMenu.Rejection.SETTINGS_CHANGED, "stale override warning");
            eq(h, reopen(h, p).maxLevel(enchantment), 5, "explicitly disabled extras");
            reload.accept(config.replace("extraLevels = 4", "extraLevels = 0"));
            eq(h, reopen(h, p).maxLevel(enchantment), 5, "global off with an override");
            reload.accept(config.replace("extraLevels = 4", "extraLevels = 1"));
            eq(h, reopen(h, p).maxLevel(enchantment), 6, "global ceiling below override");
            rejected(h, p, request(h, p, key, 5, 7), "past global ceiling");
            reload.accept(config);
            m = reopen(h, p);
            eq(h, m.quote(enchantment, 5, 8), new Rules.Quote(960, 6, 1_600, 10, false), "three premium levels");
            ask(h, p, key, 5, 8);
            eq(h, Rules.levelOn(m.item(), enchantment), 8, "purchase at override");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount() + "/" + Rules.diamonds(p), "640/0/4", "split premium payment");
        });
    }

    static void policyNeoEnchants(GameTestHelper h) {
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
        invalidConfigReloads(h);
    }

    private static List<String> invalidSettings() {
        List<String> settings = new ArrayList<>(List.of(
            "[[access]]\nrequireEnchantingAccess = true",
            "access = false",
            "pricing = 10",
            "overenchanting = [1, 2]",
            "access.lockedEnchantments = ['minecraft:fortune', 'bad id']",
            "access.lockedEnchantments = ['minecraft:fortune', 42]",
            "access.lockedEnchantments = 'minecraft:fortune'",
            "access.unlockRules = ['minecraft:fortune any tag:pack.magic', false]",
            "access.unlockRules = 'enchanting any tag:pack.magic'",
            "access.unlockRules = ['minecraft:fortune all']",
            "access.unlockRules = ['enchanting any tag:x', 'enchanting all tag:y']",
            "access.requireEnchantingAccess = 'yes'",
            "access.requireOverenchantingAccess = 1",
            "overenchanting.useApothicEnchantingLimits = 'true'",
            "overenchanting.moddedExtraLevels = -2",
            "overenchanting.moddedExtraLevels = 255",
            "overenchanting.moddedExtraLevels = 0.5",
            "overenchanting.moddedExtraLevels = '2'",
            "overenchanting.enchantmentLimits = 'minecraft:fortune=4'",
            "overenchanting.enchantmentLimits = [42]",
            "overenchanting.enchantmentLimits = ['fortune=4']",
            "overenchanting.enchantmentLimits = ['minecraft:Fortune=4']",
            "overenchanting.enchantmentLimits = ['minecraft:fortune=256']",
            "overenchanting.enchantmentLimits = ['minecraft:fortune=-1']",
            "overenchanting.enchantmentLimits = ['minecraft:fortune=4.5']",
            "overenchanting.enchantmentLimits = ['minecraft:fortune=0', 'minecraft:fortune=4']",
            "overenchanting.enchantmentLimits = ['minecraft:fortune']",
            "overenchanting.extraLevelMultiplier = nan"));
        List<String> oversized = new ArrayList<>();
        for (int i = 0; i <= Pricing.MAX_OVERRIDES; i++) {
            oversized.add("'optional:entry_" + i + "=5'");
        }
        settings.add("overenchanting.enchantmentLimits = [" + String.join(", ", oversized) + "]");
        invalidIntegers(settings, "pricing.xpPerLevel", Pricing.MAX_XP);
        invalidIntegers(settings, "pricing.diamondsPerLevel", Pricing.MAX_DIAMONDS);
        invalidIntegers(settings, "overenchanting.extraLevels", Pricing.MAX_EXTRA);
        return settings;
    }

    private static void invalidIntegers(List<String> settings, String key, int max) {
        for (String value : List.of("0.5", "nan", "inf", "-1", Integer.toString(max + 1), "4294967296", "'1'")) {
            settings.add(key + " = " + value);
        }
    }

    private static void validPrices(GameTestHelper h, ServerPlayer p, Consumer<String> reload) {
        reload.accept("pricing.xpPerLevel = 1000000\npricing.diamondsPerLevel = 65535\noverenchanting.extraLevels = 254\n"
            + "access.lockedEnchantments = ['minecraft:fortune']");
        var original = ServerConfig.policy();
        eq(h, original.pricing(), new Pricing(Pricing.MAX_XP, Pricing.MAX_DIAMONDS, Pricing.MAX_EXTRA, 2), "upper limits");
        reload.accept("pricing.xpPerLevel = 0\npricing.diamondsPerLevel = 0.0\noverenchanting.extraLevels = 0");
        eq(h, ServerConfig.pricing(), new Pricing(0, 0, 0, 2), "explicit zero costs");
        TableAccess previous = TableAccess.resolve(p, original.access());
        h.assertTrue(previous.enchanting() && previous.locked("minecraft:fortune"), "reload mutated previous locks");
        h.assertTrue(TableAccess.allows(p, ServerConfig.policy().access(), "minecraft:fortune", false), "valid costs blocked access");
    }

    /** Exercise NeoForge correction and the mod's reload listener without touching the server's file. */
    private static void withConfig(GameTestHelper h, BiConsumer<ServerPlayer, Consumer<String>> test) {
        var mod = ModList.get().getModContainerById(Starforge.MOD_ID).orElseThrow();
        var file = ModConfigs.getFileMap().get(ServerConfig.FILE);
        var spec = file.getSpec();
        var loaded = file.getLoadedConfig();
        CommentedConfig active = loaded.config();
        CommentedConfig original = CommentedConfig.inMemory();
        original.putAll(active);
        Consumer<String> reload = toml -> {
            active.clear();
            active.putAll(new TomlParser().parse(toml));
            // Correct the loaded tree, including its comments. putAll only copies values.
            spec.correct(active);
            h.assertTrue(spec.isCorrect(active), "config correction failed");
            spec.acceptConfig(loaded);
            mod.acceptEvent(new ModConfigEvent.Reloading(file));
        };
        try {
            withPlayer(h, p -> test.accept(p, reload));
        } finally {
            active.clear();
            active.putAll(original);
            spec.correct(active);
            spec.acceptConfig(loaded);
            mod.acceptEvent(new ModConfigEvent.Reloading(file));
        }
    }

    private static void invalidConfigReloads(GameTestHelper h) {
        withConfig(h, (p, reload) -> {
            validPrices(h, p, reload);
            reload.accept("access.lockedEnchantments = []");
            place(h, p);
            TableMenu m = menu(h, p);
            h.assertTrue(m.access().enchanting(), "valid config kept the table locked");
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            deposit(h, p, 5);
            fund(p, 500, 22);
            BuyPayload pending = request(h, p, Enchantments.UNBREAKING, 0, 1);
            reload.accept("pricing.xpPerLevel = 161");
            rejected(h, p, pending, "reloaded price");
            eq(h, m.rejection(), TableMenu.Rejection.SETTINGS_CHANGED, "price change notice");
            misplacedSettings(h, p, reload, pending);
            for (String bad : invalidSettings()) {
                reload.accept(bad);
                h.assertTrue(ServerConfig.access() == null, "accepted malformed config " + bad);
                if (bad.startsWith("[[access]]")) {
                    // If correction writes defaults, the next server start would silently unlock the table.
                    var active = ModConfigs.getFileMap().get(ServerConfig.FILE).getLoadedConfig().config();
                    h.assertTrue(active.getRaw("access") instanceof List<?> sections && sections.size() == 1
                        && sections.getFirst() instanceof CommentedConfig rule && Boolean.TRUE.equals(rule.getRaw("requireEnchantingAccess")),
                        "correction erased the original access lock");
                }
                rejected(h, p, pending, bad);
                reload.accept("access.unlockRules = []");
                h.assertTrue(ServerConfig.access() != null, "failed to recover after " + bad);
                eq(h, ServerConfig.pricing(), Pricing.DEFAULT, "default prices after repair");
            }
            reload.accept("overenchanting.extraLevelMultiplier = nan");
            h.assertTrue(!reopen(h, p).access().enchanting(), "invalid pricing allowed a new purchase");
            reload.accept("access.lockedEnchantments = ['minecraft:fortune']");
            m = reopen(h, p);
            h.assertTrue(m.access().enchanting() && m.access().locked("minecraft:fortune"), "restored lock");
            ask(h, p, Enchantments.UNBREAKING, 0, 1);
            eq(h, level(h, m.item(), Enchantments.UNBREAKING), 1, "purchase after config repair");
        });
    }

    private static void misplacedSettings(GameTestHelper h, ServerPlayer p, Consumer<String> reload, BuyPayload pending) {
        var file = ModConfigs.getFileMap().get(ServerConfig.FILE);
        var active = file.getLoadedConfig().config();
        for (String bad : List.of(
                "pricing.xpPerLevel = 321\n[access.permissions]\nrequireEnchantingAccess = true",
                "[Access]\nrequireEnchantingAccess = true",
                "[access]\nRequireEnchantingAccess = true",
                "[access]\nrequireEnchantingAcess = true",
                "[pricing]\nrequireOverenchantingAccess = true",
                "[overenchanting]\nlockedEnchantments = ['minecraft:unbreaking']",
                "unlockRules = ['enchanting any tag:pack.magic']",
                "[[wrapper.permissions]]\nrequireEnchantingAccess = true",
                "'access.requireEnchantingAccess' = true",
                "[Pricing]\nxpPerLevel = 321",
                "[overenchanting]\nExtraLevels = 2",
                "[pricing]\nenchantmentLimits = ['minecraft:fortune=3']")) {
            var original = new TomlParser().parse(bad);
            h.assertTrue(file.getSpec().isCorrect(original), "FML would rewrite " + bad);
            // Run correction and acceptance twice, using the surviving tree for the second load.
            for (int load = 1; load <= 2; load++) {
                reload.accept(load == 1 ? bad : new TomlWriter().writeToString(active));
                eq(h, active, original, "config changed on load " + load);
                h.assertTrue(ServerConfig.access() == null && !TableAccess.resolve(p).enchanting(),
                    "misplaced setting accepted on load " + load + " of " + bad);
                rejected(h, p, pending, bad);
            }
        }
        reload.accept("pricing.xpPerLevel = 321\n[access]\nrequireEnchantingAccess = true");
        eq(h, ServerConfig.pricing(), new Pricing(321, 1, 0, 2), "repaired price");
        h.assertTrue(ServerConfig.access() != null && !TableAccess.resolve(p).enchanting(), "repaired gate ignored");
        reload.accept("[pricing]\nxpPerLevel = 321\nobsolete = true");
        eq(h, ServerConfig.pricing(), new Pricing(321, 1, 0, 2), "partial config lost its price");
        eq(h, TableAccess.resolve(p), TableAccess.OPEN, "omitted access defaults");
        h.assertTrue(!active.contains("pricing.obsolete"), "unrelated obsolete setting escaped correction");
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
            h.assertTrue(!TableAccess.allows(p, VEIN_MINE_ID, false), "Efficiency unlocked Vein Mine");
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

    static void unlockConversion(GameTestHelper h) {
        withPlayer(h, p -> {
            unlockTable(h, p);
            playerTag(h, p, "pack.enchanting", true);
            playerTag(h, p, "pack.efficiency", true);
            advancement(h, p, "minecraft:story/cure_zombie_villager", true);
            advancement(h, p, "minecraft:story/obtain_armor", true);
            TableMenu m = reopen(h, p);
            // Buying Unbreaking converts the book and activates a second, gated enchantment.
            ItemStack stored = tool(h, Items.ENCHANTED_BOOK, Enchantments.EFFICIENCY, 6);
            ItemStack book = new ItemStack(Items.BOOK);
            book.set(DataComponents.STORED_ENCHANTMENTS, stored.get(DataComponents.STORED_ENCHANTMENTS));
            m.getSlot(INPUT).set(book);
            BuyPayload pending = request(h, p, Enchantments.UNBREAKING, 0, 1);
            playerTag(h, p, "pack.efficiency", false);
            rejected(h, p, pending, "revoked secondary enchantment");
            playerTag(h, p, "pack.efficiency", true);
            advancement(h, p, "minecraft:story/obtain_armor", false);
            rejected(h, p, pending, "revoked secondary extra level");
            advancement(h, p, "minecraft:story/obtain_armor", true);
            TableMenu.request(p, pending);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 6, "restored secondary enchantment");
            eq(h, level(h, m.item(), Enchantments.UNBREAKING), 1, "purchased enchantment");
            eq(h, Experience.points(p) + "/" + m.diamonds().getCount(), "463/15", "book conversion cost");
        });
    }

    static void unlockNeoEnchants(GameTestHelper h) {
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

    /** The mastery example combines an advancement and a tag using the same helpers as Java. */
    static void kubejsMastery(GameTestHelper h) {
        withPlayer(h, p -> {
            String id = "minecraft:story/obtain_armor";
            var check = new StarforgeAccessEvent(p, StarforgeAccessEvent.Gate.OVERENCHANTING, null);
            h.assertTrue(!check.hasAdvancement(null) && !check.hasAdvancement("bad id")
                && !check.hasAdvancement("starforge_enchanting:missing"),
                "invalid advancement granted access");
            playerTag(h, p, "pack.enchanting", true);
            playerTag(h, p, "pack.master", true);
            h.assertTrue(check.hasTag("pack.master") && !check.hasAdvancement(id), "expected only the tag");
            h.assertTrue(!TableAccess.resolve(p).overenchanting(), "mastery tag alone granted access");
            advancement(h, p, id, true);
            h.assertTrue(check.hasAdvancement(id) && TableAccess.resolve(p).overenchanting(), "missing mastery grant");
            playerTag(h, p, "pack.master", false);
            h.assertTrue(!TableAccess.resolve(p).overenchanting(), "revoked mastery tag still worked");
            playerTag(h, p, "pack.master", true);
            advancement(h, p, id, false);
            h.assertTrue(!check.hasAdvancement(id) && !TableAccess.resolve(p).overenchanting(), "revoked advancement still worked");
        });
    }

    static void kubejsEfficiency(GameTestHelper h) {
        kubejsAccess(h, Enchantments.EFFICIENCY, "pack.unlock.minecraft+efficiency", VEIN_MINE_ID);
    }

    static void kubejsNeoEnchants(GameTestHelper h) {
        kubejsAccess(h, veinMineKey(h), "pack.unlock." + VEIN_NAMESPACE + "+vein_mine", EFFICIENCY_ID);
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
            h.assertTrue(!TableAccess.allows(p, otherId, false) && !m.access().overenchanting(), "individual grant leaked");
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
