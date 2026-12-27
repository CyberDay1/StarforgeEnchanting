package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.AT;
import static com.cyberday1.starforge.test.GameTestSupport.DIAMONDS;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.channel;
import static com.cyberday1.starforge.test.GameTestSupport.clearWorld;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.deposit;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.holder;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.inv;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.press;
import static com.cyberday1.starforge.test.GameTestSupport.request;
import static com.cyberday1.starforge.test.GameTestSupport.savedTable;
import static com.cyberday1.starforge.test.GameTestSupport.slotOf;
import static com.cyberday1.starforge.test.GameTestSupport.stand;
import static com.cyberday1.starforge.test.GameTestSupport.removePlayer;
import static com.cyberday1.starforge.test.GameTestSupport.survivalPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.world;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
//? if >=26 {
/*import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
*///?} else {
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

final class DiamondTests {
    private DiamondTests() {}

    private static List<Integer> offhandUpdates(EmbeddedChannel channel) {
        channel.runPendingTasks();
        channel.flushOutbound();
        List<Integer> counts = new ArrayList<>();
        for (Object message : channel.outboundMessages()) {
            //? if >=26 {
            /*if (message instanceof ClientboundSetPlayerInventoryPacket slot && slot.slot() == 40) {
                counts.add(slot.contents().getCount());
            }
            *///?} else {
            if (message instanceof ClientboundContainerSetSlotPacket slot && slot.getContainerId() == -2 && slot.getSlot() == 40) {
                counts.add(slot.getItem().getCount());
            }
            //?}
        }
        channel.outboundMessages().clear();
        return counts;
    }

    static void offhandPayment(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            fund(p, 800, 1);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND));
            p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.DIAMOND, 2));
            TableMenu m = menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            EmbeddedChannel channel = channel(p);
            offhandUpdates(channel);
            eq(h, m.quote(holder(h, Enchantments.EFFICIENCY), 0, 1).haveDiamonds(), 3, "equipped diamond excluded from quote");
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, p.getOffhandItem().getCount(), 2, "inventory before offhand");
            for (int i = 1; i < 3; i++) {
                ask(h, p, Enchantments.EFFICIENCY, i, i + 1);
                eq(h, offhandUpdates(channel), List.of(2 - i), "offhand update before close");
                eq(h, Rules.diamonds(p), 2 - i, "server diamonds");
            }
            ask(h, p, Enchantments.EFFICIENCY, 3, 4);
            eq(h, m.rejection(), TableMenu.Rejection.BALANCE, "equipped diamond cannot fund an upgrade");
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY) + "/" + Experience.points(p), "3/320", "spent last diamond");
            h.assertTrue(p.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND), "equipped diamond removed");
        });
    }

    static void offhandSync(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            fund(p, 800, 0);
            p.getInventory().setItem(40, new ItemStack(Items.DIAMOND, 3));
            p.inventoryMenu.broadcastChanges();
            EmbeddedChannel channel = channel(p);
            offhandUpdates(channel);
            TableMenu m = menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            eq(h, offhandUpdates(channel), List.of(3), "offhand on open");

            p.getOffhandItem().shrink(1);
            m.broadcastChanges();
            m.broadcastChanges();
            eq(h, offhandUpdates(channel), List.of(2), "one update for an external withdrawal");
            p.getInventory().setItem(40, new ItemStack(Items.BOOK, 2));
            m.broadcastChanges();
            eq(h, offhandUpdates(channel), List.of(2), "offhand item changed at the same count");
            p.getInventory().setItem(40, new ItemStack(Items.DIAMOND, 3));
            m.sendAllDataToRemote();
            eq(h, offhandUpdates(channel), List.of(3), "offhand on full menu refresh");

            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, offhandUpdates(channel), List.of(2), "diamond spent");
            // The normal inventory menu already remembers three, so it will not send this change.
            m.setCarried(new ItemStack(Items.DIAMOND));
            p.doCloseContainer();
            eq(h, p.getOffhandItem().getCount(), 3, "cursor merged back into offhand");
            eq(h, offhandUpdates(channel), List.of(3), "offhand after closing");
            eq(h, worldItems(h), 0, "offhand return dropped items");
        });
    }

    static void diamondSlot(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            for (Item other : List.of(Items.DIAMOND_BLOCK, Items.EMERALD, Items.IRON_PICKAXE, Items.BOOK)) {
                p.getInventory().setItem(1, new ItemStack(other));
                click(p, DIAMONDS, 1, "SWAP");
                press(p, slotOf(1));
                press(p, DIAMONDS);
                h.assertTrue(m.diamonds().isEmpty() && m.getCarried().is(other), "diamond slot accepted " + other);
                press(p, slotOf(1));
            }
            p.getInventory().setItem(1, new ItemStack(Items.DIAMOND, 5));
            press(p, slotOf(1));
            press(p, DIAMONDS);
            click(p, DIAMONDS, 1, "PICKUP");
            eq(h, m.diamonds().getCount() + "/" + m.getCarried().getCount(), "2/3", "split stored diamonds");
            press(p, DIAMONDS);
            h.assertTrue(m.getCarried().isEmpty() && m.diamonds().getCount() == 5, "merge by click");
            p.getInventory().setItem(8, new ItemStack(Items.DIAMOND, 64));
            click(p, slotOf(8), 0, "QUICK_MOVE");
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(p), "64/5", "full slot and overflow");
            h.assertTrue(m.item().isEmpty(), "diamonds went into enchantment input");
            h.assertTrue(ItemStack.matches(savedTable(h).diamonds().getItem(0), m.diamonds()), "saved diamond stack");
            p.doCloseContainer();
            eq(h, inv(p, Items.DIAMOND) + "/" + worldItems(h), "5/0", "closing leaves the deposit at the table");
            TableMenu reopened = menu(h, p);
            eq(h, reopened.diamonds().getCount(), 64, "reopened deposit");
            click(p, DIAMONDS, 0, "QUICK_MOVE");
            eq(h, reopened.diamonds().getCount() + "/" + inv(p, Items.DIAMOND), "0/69", "withdraw into inventory");
            h.assertTrue(savedTable(h).diamonds().isEmpty(), "withdrawn diamonds reappeared after saving");
        });
    }

    static void diamondPayment(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            deposit(h, p, 3);
            fund(p, 800, 1);
            eq(h, m.quote(holder(h, Enchantments.EFFICIENCY), 0, 5).shortDiamonds(), 1, "combined shortage");
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(p) + "/" + Experience.points(p), "3/1/800", "one diamond short");
            p.getInventory().setItem(40, new ItemStack(Items.DIAMOND));
            fund(p, 799, 1);
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(p) + "/" + Experience.points(p), "3/2/799", "one point short");
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 0, "rejected purchases");
            fund(p, 800, 1);
            eq(h, m.quote(holder(h, Enchantments.EFFICIENCY), 0, 5), new Rules.Quote(800, 5, 800, 5, false), "table, inventory and offhand quote");
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(p) + "/" + Experience.points(p), "2/2/640", "table first");
            ask(h, p, Enchantments.EFFICIENCY, 1, 5);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 5, "combined purchase");
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(p) + "/" + Experience.points(p), "0/0/0", "exact combined payment");
            deposit(h, p, 2);
            fund(p, 480, 1);
            p.setGameMode(GameType.CREATIVE);
            ask(h, p, Enchantments.UNBREAKING, 0, 3);
            eq(h, level(h, m.item(), Enchantments.UNBREAKING), 3, "creative purchase");
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(p) + "/" + Experience.points(p), "2/1/480", "creative left both supplies intact");
        });
    }

    static void paymentChange(GameTestHelper h) {
        withPlayer(h, player -> {
            place(h, player);
            TableMenu m = menu(h, player);
            insert(h, player, new ItemStack(Items.IRON_PICKAXE));
            deposit(h, player, 1);
            fund(player, 320, 1);
            player.setGameMode(GameType.CREATIVE);
            BuyPayload free = request(h, player, Enchantments.EFFICIENCY, 0, 2);
            eq(h, free.payment(), new BuyPayload.Payment(0, true), "free preview");
            player.setGameMode(GameType.SURVIVAL);
            TableMenu.request(player, free);
            eq(h, m.rejection(), TableMenu.Rejection.PAYMENT_CHANGED, "free preview notice");
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 0, "free preview became paid");
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(player) + "/" + Experience.points(player),
                "1/1/320", "rejected payment");
            ask(h, player, Enchantments.EFFICIENCY, 0, 2);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 2, "fresh survival preview");
            eq(h, m.diamonds().getCount() + "/" + Rules.diamonds(player) + "/" + Experience.points(player),
                "0/0/0", "confirmed payment");
        });
    }

    static void diamondSharing(GameTestHelper h) {
        withPlayer(h, a -> {
            ServerPlayer b = survivalPlayer(h);
            try {
                place(h, a);
                stand(h, b);
                TableMenu first = menu(h, a);
                TableMenu second = menu(h, b);
                insert(h, a, new ItemStack(Items.IRON_PICKAXE));
                insert(h, b, new ItemStack(Items.IRON_AXE));
                fund(a, 480, 2);
                fund(b, 160, 0);
                deposit(h, a, 3);
                eq(h, second.quote(holder(h, Enchantments.EFFICIENCY), 0, 1).haveDiamonds(), 3, "second player sees deposit");
                ask(h, b, Enchantments.EFFICIENCY, 0, 1);
                eq(h, level(h, second.item(), Enchantments.EFFICIENCY), 1, "second player spent a shared diamond");
                eq(h, first.diamonds().getCount(), 2, "first player sees shared purchase");
                BuyPayload pending = request(h, a, Enchantments.EFFICIENCY, 0, 2);
                click(b, DIAMONDS, 0, "QUICK_MOVE");
                eq(h, first.diamonds().getCount() + "/" + inv(b, Items.DIAMOND), "0/2", "second player withdrew remainder");
                eq(h, first.inputRevision(), pending.revision(), "withdrawal changed private input revision");
                TableMenu.request(a, pending);
                eq(h, first.rejection(), TableMenu.Rejection.PAYMENT_CHANGED, "buyer notification");
                eq(h, second.rejection(), TableMenu.Rejection.NONE, "another viewer saw the rejection");
                eq(h, level(h, first.item(), Enchantments.EFFICIENCY), 0, "stale shared purchase");
                eq(h, Rules.diamonds(a) + "/" + Experience.points(a), "2/480", "no surprise personal charge");
                ask(h, a, Enchantments.EFFICIENCY, 0, 2);
                eq(h, level(h, first.item(), Enchantments.EFFICIENCY), 2, "fresh personal purchase");
                eq(h, Rules.diamonds(a) + "/" + Experience.points(a), "0/160", "personal payment");
                h.assertTrue(first.item().is(Items.IRON_PICKAXE) && second.item().is(Items.IRON_AXE), "shared personal inputs");
            } finally {
                removePlayer(h, b);
            }
        });
    }

    static void diamondDrops(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            deposit(h, p, 37);
            h.assertTrue(p.gameMode.destroyBlock(h.absolutePos(AT)), "could not mine a stocked table");
            p.tick();
            eq(h, world(h, Items.DIAMOND) + "/" + world(h, Starforge.item.get()) + "/" + worldItems(h), "37/1/38", "table and deposit dropped once");
            eq(h, inv(p, Items.IRON_PICKAXE) + "/" + inv(p, Items.DIAMOND), "1/0", "only the private input returned");
            clearWorld(h);

            place(h, p);
            TableMenu old = menu(h, p);
            fund(p, 160, 1);
            p.getInventory().setItem(1, new ItemStack(Items.IRON_AXE));
            click(p, slotOf(1), 0, "QUICK_MOVE");
            h.assertTrue(old.item().is(Items.IRON_AXE), "failed to insert axe");
            deposit(h, p, 6);
            h.setBlock(AT, Blocks.STONE);
            place(h, p);
            h.assertTrue(!old.stillValid(p), "old menu revived at the same position");
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, level(h, old.item(), Enchantments.EFFICIENCY), 0, "bought from a replaced table");
            p.tick();
            h.assertTrue(p.containerMenu == p.inventoryMenu, "old menu stayed open after replacement");
            eq(h, inv(p, Items.IRON_AXE) + "/" + inv(p, Items.DIAMOND) + "/" + Experience.points(p), "1/1/160", "private items after replacement");
            eq(h, world(h, Items.DIAMOND) + "/" + worldItems(h), "6/6", "replacement drops deposit once");
            h.assertTrue(menu(h, p).diamonds().isEmpty(), "replacement inherited diamonds");
        });
    }
}
