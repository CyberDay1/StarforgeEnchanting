package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.AT;
import static com.cyberday1.starforge.test.GameTestSupport.DIAMONDS;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.deposit;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.inv;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.request;
import static com.cyberday1.starforge.test.GameTestSupport.slotOf;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;

import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.TableMenu;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import xaero.pac.common.server.api.OpenPACServerAPI;

/** Run only in the Open Parties and Claims profile, in a disposable GameTest world. */
final class ClaimTests {
    private ClaimTests() {}

    static void claimAccess(GameTestHelper h) {
        withPlayer(h, p -> {
            var world = h.getLevel();
            var api = OpenPACServerAPI.get(world.getServer());
            var claims = api.getServerClaimsManager();
            //? if >=26 {
            /*var dimension = world.dimension().identifier();
            *///?} else {
            var dimension = world.dimension().location();
            //?}
            var pos = h.absolutePos(AT);
            int x = pos.getX() >> 4;
            int z = pos.getZ() >> 4;
            h.assertTrue(claims.get(dimension, pos) == null, "test chunk already claimed");
            place(h, p);
            h.assertTrue(menu(h, p).stillValid(p), "wilderness table denied");
            p.doCloseContainer();

            try {
                var own = claims.claim(dimension, p.getUUID(), -1, x, z, false);
                h.assertTrue(own != null && own.getPlayerId().equals(p.getUUID()), "owner claim failed");
                TableMenu m = menu(h, p);
                h.assertTrue(m.stillValid(p), "owner denied");
                fund(p, 800, 2);
                deposit(h, p, 3);
                insert(h, p, new ItemStack(Items.IRON_PICKAXE));
                ask(h, p, Enchantments.EFFICIENCY, 0, 1);
                eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 1, "owner purchase");
                ItemStack input = m.item().copy();
                ItemStack cursor = new ItemStack(Items.BOOK, 3);
                m.setCarried(cursor.copy());
                var pending = request(h, p, Enchantments.EFFICIENCY, 1, 4);
                var provider = world.getBlockState(pos).getMenuProvider(world, pos);

                // Transfer the chunk between quoting and charging, without another server tick.
                UUID other = UUID.randomUUID();
                var changed = claims.claim(dimension, other, -1, x, z, false);
                h.assertTrue(changed != null && changed.getPlayerId().equals(other), "claim transfer failed");
                h.assertTrue(api.getChunkProtection().onBlockInteraction(p, InteractionHand.MAIN_HAND, ItemStack.EMPTY,
                    world, pos, Direction.UP, false, false, true), "fixture did not protect the table");
                h.assertTrue(!m.stillValid(p), "outsider kept access");
                h.assertTrue(!m.getSlot(DIAMONDS).mayPickup(p) && !m.getSlot(DIAMONDS).mayPlace(new ItemStack(Items.DIAMOND)),
                    "shared slot remained interactive");
                h.assertTrue(m.quickMoveStack(p, DIAMONDS).isEmpty(), "outsider withdrew shared diamonds");
                TableMenu.request(p, pending);
                eq(h, Experience.points(p), 640L, "stale purchase spent XP");
                eq(h, inv(p, Items.DIAMOND), 2, "personal diamonds changed");
                eq(h, m.diamonds().getCount(), 2, "shared diamonds changed");

                p.tick();
                h.assertTrue(p.containerMenu == p.inventoryMenu, "invalid menu stayed open");
                h.assertTrue(m.item().isEmpty() && m.getCarried().isEmpty(), "closed menu retained private stacks");
                h.assertTrue(ItemStack.matches(p.getInventory().getItem(0), input)
                    && ItemStack.matches(p.getInventory().getItem(1), cursor), "private input or cursor lost on close");
                eq(h, inv(p, Items.IRON_PICKAXE) + "/" + inv(p, Items.BOOK), "1/3", "private items returned once");
                eq(h, worldItems(h), 0, "private items dropped");
                h.assertTrue(provider != null && provider.createMenu(10, p.getInventory(), p) == null,
                    "cached menu provider admitted an outsider");
                var fresh = world.getBlockState(pos).getMenuProvider(world, pos);
                h.assertTrue(fresh == null || fresh.createMenu(11, p.getInventory(), p) == null,
                    "fresh menu provider admitted an outsider");

                var returned = claims.claim(dimension, p.getUUID(), -1, x, z, false);
                h.assertTrue(returned != null && returned.getPlayerId().equals(p.getUUID()), "claim restoration failed");
                TableMenu restored = menu(h, p);
                click(p, slotOf(0), 0, "QUICK_MOVE");
                ask(h, p, Enchantments.EFFICIENCY, 1, 4);
                eq(h, level(h, restored.item(), Enchantments.EFFICIENCY), 4, "restored owner purchase");
                eq(h, Experience.points(p) + "/" + inv(p, Items.DIAMOND) + "/" + restored.diamonds().getCount(),
                    "160/1/0", "restored purchase charged once");
                p.doCloseContainer();
            } finally {
                claims.unclaim(dimension, x, z);
            }
            h.assertTrue(claims.get(dimension, pos) == null, "test claim left behind");
        });
    }
}
