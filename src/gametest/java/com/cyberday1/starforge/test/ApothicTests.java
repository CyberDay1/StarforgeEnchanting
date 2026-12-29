package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.holder;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.mirror;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;

import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
//? if <26.2 {
import dev.shadowsoffire.apothic_enchanting.ApothicEnchanting;
//?}
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
//? if >=26 && <26.2 {
/*import net.minecraft.network.chat.Component;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

final class ApothicTests {
    private ApothicTests() {}

    private static int apothicMax(Holder<Enchantment> ench) {
        //? if >=26.2 {
        /*throw new UnsupportedOperationException("No Apothic Enchanting fixture for this version");
        *///?} else if >=26 {
        /*var info = ApothicEnchanting.getEnchInfo(ench);
        return info.levelCap() >= 0 ? Math.min(info.levelCap(), info.getMaxLevel(ench)) : info.getMaxLevel(ench);
        *///?} else {
        return ApothicEnchanting.getEnchInfo(ench).getMaxLevel();
        //?}
    }

    private static void checkLimit(GameTestHelper h, TableMenu view, Holder<Enchantment> ench, int starforge, int apothic) {
        String id = Rules.id(ench);
        eq(h, view.pricing().maxLevel(ench), starforge, id + " before Apothic limit");
        int limit = Math.min(starforge, apothic);
        eq(h, view.configuredMax(ench), limit, id + " combined limit");
        eq(h, view.maxLevel(ench), limit, id + " unlocked limit");
    }

    /** Apothic limits the final level. The extra-level price still starts above Minecraft's maximum. */
    static void apothicLevels(GameTestHelper h) {
        //? if <26 {
        if (ApothicEnchanting.ENCHANTMENT_INFO.isEmpty() && h.getTick() < 20) {
            h.runAfterDelay(1, () -> apothicLevels(h));
            return;
        }
        //?}
        var efficiency = holder(h, Enchantments.EFFICIENCY);
        var unbreaking = holder(h, Enchantments.UNBREAKING);
        var silk = holder(h, Enchantments.SILK_TOUCH);
        int normal = Pricing.normalMax(efficiency);
        int maximum = apothicMax(efficiency);
        //? if >=26 && <26.2 {
        /*var fortune = holder(h, Enchantments.FORTUNE);
        eq(h, ApothicEnchanting.getEnchInfo(efficiency).getMaxLevel(efficiency), 9, "fixture advertised maximum");
        eq(h, maximum, 6, "fixture effective limit");
        eq(h, apothicMax(fortune), 0, "fixture disabled Fortune");
        *///?}
        int unbreakingMax = apothicMax(unbreaking);
        int silkMax = apothicMax(silk);
        h.assertTrue(maximum > normal && maximum < 255, "fixture needs a raised Efficiency limit below 255");
        h.assertTrue(unbreakingMax > 5, "fixture needs an Apothic limit above Starforge's Unbreaking V");
        eq(h, silkMax, 1, "fixture needs a single-level enchantment");
        int extra = maximum - normal;
        long points = 320L * (extra + 2);
        int diamonds = 2 * (extra + 2);
        withPlayer(h, p -> {
            place(h, p);
            TableMenu server = menu(h, p);
            insert(h, p, tool(h, Items.IRON_PICKAXE, Enchantments.EFFICIENCY, normal, Enchantments.UNBREAKING, 1));
            fund(p, points, diamonds);
            for (TableMenu view : List.of(server, mirror(h, p, server))) {
                checkLimit(h, view, efficiency, 255, maximum);
                checkLimit(h, view, unbreaking, 5, unbreakingMax);
                checkLimit(h, view, silk, 255, silkMax);
                //? if >=26 && <26.2 {
                /*eq(h, view.maxLevel(fortune), 0, "zero ceiling must not allow level I");
                eq(h, view.ruledOut(server.item(), fortune), Component.translatable("starforge_enchanting.apothic_disabled"),
                    "a zero cap is not missing data");
                *///?}
                eq(h, view.quote(efficiency, normal - 1, normal), new Rules.Quote(160, 1, points, diamonds, false),
                    "last Minecraft level costs the ordinary rate");
                eq(h, view.quote(efficiency, normal, normal + 1), new Rules.Quote(320, 2, points, diamonds, false),
                    "first extra level costs double");
                eq(h, view.quote(efficiency, normal, maximum), new Rules.Quote(320L * extra, 2 * extra, points, diamonds, false),
                    "all levels up to the Apothic ceiling cost the premium rate");
            }
            // A conversion must not activate another enchantment above its hard ceiling.
            ItemStack original = server.item().copy();
            ItemStack book = new ItemStack(Items.BOOK);
            ItemStack hidden = tool(h, Items.ENCHANTED_BOOK, Enchantments.SILK_TOUCH, 2);
            book.set(DataComponents.STORED_ENCHANTMENTS, hidden.get(DataComponents.STORED_ENCHANTMENTS));
            server.getSlot(TableMenu.INPUT).set(book);
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, server.rejection(), TableMenu.Rejection.ITEM_REFUSED, "converted book exceeded Apothic limit");
            h.assertTrue(ItemStack.matches(server.item(), book), "failed conversion modified input");
            server.getSlot(TableMenu.INPUT).set(original);

            //? if <26 {
            // A lowered IMC ceiling must stop an already quoted upgrade. Restore the registry on failure too.
            var caps = ApothicEnchanting.ENCH_HARD_CAPS;
            boolean present = caps.containsKey(Enchantments.EFFICIENCY);
            int previous = caps.getInt(Enchantments.EFFICIENCY);
            try {
                caps.put(Enchantments.EFFICIENCY, normal - 1);
                ask(h, p, Enchantments.EFFICIENCY, normal, normal + 1);
                eq(h, server.rejection(), TableMenu.Rejection.SETTINGS_CHANGED, "live cap reduction");
                eq(h, Rules.levelOn(server.item(), efficiency), normal, "existing above-cap level changed");
            } finally {
                if (present) {
                    caps.put(Enchantments.EFFICIENCY, previous);
                } else {
                    caps.removeInt(Enchantments.EFFICIENCY);
                }
            }
            //?}

            // Both forged upgrades are affordable and within Starforge's own overrides.
            ask(h, p, Enchantments.EFFICIENCY, normal, maximum + 1);
            ask(h, p, Enchantments.SILK_TOUCH, 0, 2);
            //? if >=26 && <26.2 {
            /*ask(h, p, Enchantments.FORTUNE, 0, 1);
            eq(h, Rules.levelOn(server.item(), fortune), 0, "disabled Fortune purchased");
            *///?}
            eq(h, Rules.levelOn(server.item(), efficiency), normal, "forged level above the Apothic limit");
            eq(h, Rules.levelOn(server.item(), silk), 0, "Silk Touch override bypassed the Apothic limit");
            eq(h, Experience.points(p), points, "rejected requests spent XP");
            eq(h, Rules.diamonds(p), diamonds, "rejected requests spent diamonds");

            ask(h, p, Enchantments.EFFICIENCY, normal, normal + 1);
            eq(h, Rules.levelOn(server.item(), efficiency), normal + 1, "first extra level");
            eq(h, Experience.points(p), points - 320, "first premium XP charge");
            eq(h, Rules.diamonds(p), diamonds - 2, "first premium diamond charge");
            if (normal + 1 < maximum) {
                ask(h, p, Enchantments.EFFICIENCY, normal + 1, maximum);
            }
            eq(h, Rules.levelOn(server.item(), efficiency), maximum, "stored level at the Apothic limit");
            eq(h, Rules.levelOn(server.item(), unbreaking), 1, "unrelated enchantment");
            eq(h, Experience.points(p), 640L, "XP after reaching the limit");
            eq(h, Rules.diamonds(p), 4, "diamonds after reaching the limit");
        });
    }
}
