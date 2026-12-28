package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.INPUT;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.at;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.holder;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.inv;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;

import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.Tuning;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

final class PricingTests {
    private PricingTests() {}

    static void price(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            eq(h, m.pricing(), Pricing.DEFAULT, "default pricing");
            eq(h, Tuning.XP_PER_LEVEL + "/" + Tuning.DIAMONDS_PER_LEVEL, "160/1", "price per level");
            eq(h, Experience.atLevel(10), 160L, "points for level 0 to 10");
            // Same points whatever level the player is.
            for (long start : new long[] {800, 5000, 200000}) {
                fund(p, start, 64);
                insert(h, p, new ItemStack(Items.IRON_PICKAXE));
                Rules.Quote quote = m.quote(holder(h, Enchantments.EFFICIENCY), 0, 5);
                eq(h, quote, new Rules.Quote(800, 5, start, 64, false), "quote");
                eq(h, quote.levelAfter(), Experience.levelAt(start - 800), "level shown");
                ask(h, p, Enchantments.EFFICIENCY, 0, 5);
                eq(h, level(h, at(p, INPUT), Enchantments.EFFICIENCY), 5, "level bought");
                eq(h, Experience.points(p) + "/" + inv(p, Items.DIAMOND), (start - 800) + "/59", "left from " + start);
                click(p, INPUT, 0, "QUICK_MOVE");
                p.getInventory().clearContent();
            }
            // Upgrades pay the difference and leave the rest alone; asking twice, as a double click does, charges once.
            fund(p, 1000, 10);
            insert(h, p, tool(h, Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 3, Enchantments.FORTUNE, 2));
            ask(h, p, Enchantments.EFFICIENCY, 3, 5);
            ask(h, p, Enchantments.EFFICIENCY, 3, 5);
            eq(h, Experience.points(p) + "/" + inv(p, Items.DIAMOND), "680/8", "left after III to V");
            eq(h, level(h, at(p, INPUT), Enchantments.EFFICIENCY) + "/" + level(h, at(p, INPUT), Enchantments.FORTUNE), "5/2", "levels");
            // Creative is free.
            p.setGameMode(GameType.CREATIVE);
            fund(p, 0, 0);
            ask(h, p, Enchantments.UNBREAKING, 0, 3);
            eq(h, level(h, at(p, INPUT), Enchantments.UNBREAKING), 3, "creative purchase");
        });
    }

    static void priceBoundary(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            fund(p, 799, 5);
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, level(h, at(p, INPUT), Enchantments.EFFICIENCY) + "/" + Experience.points(p) + "/" + inv(p, Items.DIAMOND), "0/799/5", "one point short");
            fund(p, 800, 4);
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, level(h, at(p, INPUT), Enchantments.EFFICIENCY) + "/" + Experience.points(p) + "/" + inv(p, Items.DIAMOND), "0/800/4", "one diamond short");
            fund(p, 800, 5);
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, level(h, at(p, INPUT), Enchantments.EFFICIENCY) + "/" + Experience.points(p) + "/" + inv(p, Items.DIAMOND), "5/0/0", "exact price");
            h.assertTrue(p.experienceLevel == 0 && p.experienceProgress == 0, "bar not empty: " + p.experienceProgress);
        });
    }

    static void upgradeCosts(GameTestHelper h) {
        Holder<Enchantment> efficiency = holder(h, Enchantments.EFFICIENCY);
        eq(h, Pricing.DEFAULT, new Pricing(160, 1, 0, 2.0), "default rates");
        eq(h, Pricing.DEFAULT.maxLevel(efficiency), 5, "default Efficiency cap");
        eq(h, Pricing.DEFAULT.cost(5, 3, 5), new Pricing.Cost(320, 2), "normal upgrade");
        Pricing rates = new Pricing(37, 3, 3, 1.25, -1, Map.of("minecraft:efficiency", 8));
        eq(h, rates.maxLevel(efficiency), 8, "configured Efficiency cap");
        eq(h, rates.cost(5, 3, 5), new Pricing.Cost(74, 6), "custom normal rates");
        eq(h, rates.cost(5, 3, 7), new Pricing.Cost(168, 14), "two normal and two extra levels");
        eq(h, rates.cost(5, 6, 8), new Pricing.Cost(94, 8), "two extra levels rounded individually");
        eq(h, rates.cost(5, 7, 8), new Pricing.Cost(47, 4), "one extra level");
        // Binary floating point multiplication gives 110.00000000000001 here.
        eq(h, new Pricing(100, 100, 1, 1.1).cost(1, 1, 2), new Pricing.Cost(110, 110), "exact decimal product");
        eq(h, new Pricing(0, 1, 1, 1.5).cost(1, 0, 2), new Pricing.Cost(0, 3), "diamond only");
        eq(h, new Pricing(1, 0, 1, 1.5).cost(1, 0, 2), new Pricing.Cost(3, 0), "XP only");
        eq(h, new Pricing(0, 0, 1, 1.0).cost(1, 0, 2), new Pricing.Cost(0, 0), "zero price");
        h.succeed();
    }

    private static void expectInvalidPricing(GameTestHelper h, Runnable action, String what) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        h.assertTrue(false, "accepted invalid " + what);
    }

    static void pricingBounds(GameTestHelper h) {
        Pricing highest = new Pricing(1_000_000, 65_535, 254, 100.0, 254, Map.of("minecraft:efficiency", 255));
        eq(h, highest.maxLevel(holder(h, Enchantments.EFFICIENCY)), 255, "loaded cap plus extras clamped");
        eq(h, highest.cost(1, 0, 255), new Pricing.Cost(25_401_000_000L, 1_664_654_535), "largest combined cost");
        eq(h, highest.cost(255, 254, 255), new Pricing.Cost(1_000_000, 65_535), "level 255 within normal cap");
        for (int[] range : new int[][] {{0, 0, 1}, {256, 0, 1}, {5, -1, 1}, {5, 3, 3}, {5, 3, 2}, {5, 0, 6}, {5, 0, Integer.MAX_VALUE}}) {
            expectInvalidPricing(h, () -> Pricing.DEFAULT.cost(range[0], range[1], range[2]), java.util.Arrays.toString(range));
        }
        expectInvalidPricing(h, () -> highest.cost(5, 255, 256), "upgrade past storage cap");
        for (int value : new int[] {-1, 1_000_001}) {
            expectInvalidPricing(h, () -> new Pricing(value, 1, 0, 1), "XP " + value);
        }
        for (int value : new int[] {-1, 65_536}) {
            expectInvalidPricing(h, () -> new Pricing(1, value, 0, 1), "diamonds " + value);
        }
        for (int value : new int[] {-1, 255}) {
            expectInvalidPricing(h, () -> new Pricing(1, 1, value, 1), "extra levels " + value);
        }
        for (int value : new int[] {-2, 255}) {
            expectInvalidPricing(h, () -> new Pricing(1, 1, 1, 1, value, Map.of()), "modded extras " + value);
        }
        for (int value : new int[] {-1, 256}) {
            expectInvalidPricing(h, () -> new Pricing(1, 1, 1, 1, -1, Map.of("minecraft:fortune", value)), "override " + value);
        }
        for (double value : new double[] {0.99, 100.01, Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) {
            expectInvalidPricing(h, () -> new Pricing(1, 1, 1, value), "multiplier " + value);
        }
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
        try {
            for (Pricing rates : List.of(Pricing.DEFAULT, new Pricing(0, 0, 0, 1), new Pricing(37, 3, 3, 1.1), highest)) {
                Pricing.CODEC.encode(buf, rates);
                eq(h, Pricing.CODEC.decode(buf), rates, "menu pricing round trip");
                eq(h, buf.readableBytes(), 0, "trailing pricing data");
            }
            buf.writeZero(3).writeDouble(Double.NaN).writeZero(2);
            expectInvalidPricing(h, () -> Pricing.CODEC.decode(buf), "multiplier from menu data");
        } finally {
            buf.release();
        }
        h.succeed();
    }

    /** What the screen says is missing: both things when both are. */
    static void shortage(GameTestHelper h) {
        String xp = "starforge_enchanting.short_xp";
        String gem = "starforge_enchanting.short_diamond";
        eq(h, new Rules.Quote(800, 5, 390, 2, false).shortage().stream().map(GameTestSupport::key).toList(), List.of(xp + "[410]", gem + "s[3]"), "both");
        eq(h, new Rules.Quote(800, 5, 390, 5, false).shortage().stream().map(GameTestSupport::key).toList(), List.of(xp + "[410]"), "XP only");
        eq(h, new Rules.Quote(800, 5, 800, 4, false).shortage().stream().map(GameTestSupport::key).toList(), List.of(gem + "[1]"), "one diamond");
        h.assertTrue(new Rules.Quote(800, 5, 800, 5, false).affordable() && new Rules.Quote(800, 5, 0, 0, true).shortage().isEmpty(), "enough");
        h.succeed();
    }

    static void xpMath(GameTestHelper h) {
        withPlayer(h, p -> {
            long sum = 0;
            for (int l = 0; l < 200; l++) {
                p.setExperienceLevels(l);
                p.setExperiencePoints(0);
                eq(h, Experience.toNext(l), (long) p.getXpNeededForNextLevel(), "points to next at " + l);
                eq(h, Experience.atLevel(l), sum, "points at level " + l);
                eq(h, Experience.levelAt(sum), l, "level at " + sum);
                if (l > 0) {
                    eq(h, Experience.levelAt(sum - 1), l - 1, "level at " + (sum - 1));
                }
                sum += p.getXpNeededForNextLevel();
            }
            // Collected in odd bits, as orbs do, then spent in odd bits: no drift.
            p.setExperienceLevels(0);
            p.setExperiencePoints(0);
            long have = 0;
            for (int i = 0; i < 2000; i++) {
                p.giveExperiencePoints(1 + i % 7);
                have += 1 + i % 7;
                eq(h, Experience.points(p), have, "points after gain " + i);
            }
            for (int i = 0; i < 1000; i++) {
                int n = 1 + i % 5;
                h.assertTrue(Experience.take(p, n), "take " + i);
                have -= n;
                eq(h, Experience.points(p), have, "points after take " + i);
            }
            h.assertTrue(!Experience.take(p, have + 1), "went negative");
            eq(h, Experience.points(p), have, "points after a refused take");
            // The lifetime counter is not what is spent.
            p.totalExperience = 0;
            eq(h, Experience.points(p), have, "points with a drifted total");
            // Half a point in the bar is neither spent nor lost.
            p.setExperienceLevels(20);
            p.experienceProgress = 10.5F / 62;
            h.assertTrue(Experience.take(p, 10), "take 10");
            h.assertTrue(p.experienceLevel == 20 && Math.abs(p.experienceProgress * 62 - 0.5) < 0.001, "part point: " + p.experienceProgress * 62);
        });
    }

    static void xpExtreme(GameTestHelper h) {
        eq(h, Experience.levelAt(-1), 0, "negative XP");
        eq(h, Experience.levelAt(Experience.atLevel(1_073_741_825L) - 160), 1_073_741_824, "past int doubling limit");
        eq(h, Experience.atLevel(1_431_655_783L), 9_223_372_031_843_981_383L, "last exact start");
        eq(h, Experience.levelAt(Long.MAX_VALUE), 1_431_655_783, "highest representable level");
        eq(h, Experience.atLevel(Integer.MAX_VALUE), Long.MAX_VALUE, "saturate high level");
        withPlayer(h, p -> {
            fund(p, 0, 1);
            p.setExperienceLevels(Integer.MAX_VALUE);
            p.experienceProgress = 0.5F;
            eq(h, Experience.points(p), Long.MAX_VALUE, "saturate point sum");
            h.assertTrue(!Rules.Quote.of(p, new Pricing.Cost(160, 1), 0).affordable() && !Experience.take(p, 160), "imprecise charge");
            h.assertTrue(Rules.Quote.of(p, new Pricing.Cost(0, 1), 0).affordable(), "zero XP price");
            h.assertTrue(p.experienceLevel == Integer.MAX_VALUE && p.experienceProgress == 0.5F, "changed XP after refusal");
            p.setExperienceLevels(0);
            p.setExperiencePoints(0);
        });
    }
}
