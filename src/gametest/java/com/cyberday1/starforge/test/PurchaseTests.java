package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.AT;
import static com.cyberday1.starforge.test.GameTestSupport.INPUT;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.at;
import static com.cyberday1.starforge.test.GameTestSupport.channel;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.deposit;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.inv;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.mirror;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.press;
import static com.cyberday1.starforge.test.GameTestSupport.slotOf;
import static com.cyberday1.starforge.test.GameTestSupport.stand;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.world;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;

import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.Tuning;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
//? if >=26 {
/*import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
*///?} else {
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
//?}
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.payload.AdvancedContainerSetDataPayload;

final class PurchaseTests {
    private PurchaseTests() {}

    /** Every copy of {@code item} the player could end up with. */
    private static int owned(GameTestHelper h, ServerPlayer p, Item item) {
        ItemStack carried = p.containerMenu.getCarried();
        ItemStack in = p.containerMenu instanceof TableMenu ? at(p, INPUT) : ItemStack.EMPTY;
        return inv(p, item) + world(h, item) + (carried.is(item) ? carried.getCount() : 0) + (in.is(item) ? in.getCount() : 0);
    }

    static void books(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            menu(h, p);
            fund(p, 10000, 64);
            insert(h, p, new ItemStack(Items.BOOK, 16));
            click(p, slotOf(0), 0, "QUICK_MOVE");
            eq(h, at(p, INPUT).getCount() + "/" + inv(p, Items.BOOK), "1/15", "one book at a time");
            ask(h, p, Enchantments.FORTUNE, 0, 3);
            ItemStack book = at(p, INPUT);
            h.assertTrue(book.is(Items.ENCHANTED_BOOK) && book.getCount() == 1 && level(h, book, Enchantments.FORTUNE) == 3, "got " + book);
            // An enchanted book takes more, any item type, but no conflicts.
            ask(h, p, Enchantments.SHARPNESS, 0, 1);
            ask(h, p, Enchantments.SILK_TOUCH, 0, 1);
            eq(h, level(h, at(p, INPUT), Enchantments.SHARPNESS) + "/" + level(h, at(p, INPUT), Enchantments.SILK_TOUCH), "1/0", "Sharpness/Silk Touch");
            eq(h, Experience.points(p), 10000L - 4 * Tuning.XP_PER_LEVEL, "points");
            click(p, INPUT, 0, "QUICK_MOVE");
            eq(h, inv(p, Items.ENCHANTED_BOOK) + "/" + inv(p, Items.BOOK), "1/15", "books at the end");
        });
    }

    static void inputClicks(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            menu(h, p);
            // Things that can't be enchanted never go in.
            p.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 8));
            click(p, slotOf(0), 0, "QUICK_MOVE");
            click(p, INPUT, 0, "SWAP");
            press(p, slotOf(0));
            press(p, INPUT);
            h.assertTrue(at(p, INPUT).isEmpty() && owned(h, p, Items.COBBLESTONE) == 8, "cobblestone went in");
            press(p, slotOf(0));
            p.getInventory().clearContent();

            // Pick up and put down, number key, off hand.
            p.getInventory().setItem(3, new ItemStack(Items.IRON_PICKAXE));
            p.getInventory().setItem(40, new ItemStack(Items.IRON_AXE));
            press(p, slotOf(3));
            press(p, INPUT);
            h.assertTrue(at(p, INPUT).is(Items.IRON_PICKAXE), "place by click");
            click(p, INPUT, 40, "SWAP");
            h.assertTrue(at(p, INPUT).is(Items.IRON_AXE) && p.getOffhandItem().is(Items.IRON_PICKAXE), "off-hand swap");
            click(p, INPUT, 5, "SWAP");
            h.assertTrue(at(p, INPUT).isEmpty() && p.getInventory().getItem(5).is(Items.IRON_AXE), "number key out");
            click(p, INPUT, 5, "SWAP");
            eq(h, owned(h, p, Items.IRON_PICKAXE) + "/" + owned(h, p, Items.IRON_AXE), "1/1", "tools after swaps");

            // Double-click collect.
            click(p, INPUT, 0, "QUICK_MOVE");
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(Items.BOOK, 10));
            p.getInventory().setItem(12, new ItemStack(Items.BOOK, 5));
            click(p, slotOf(0), 0, "QUICK_MOVE");
            press(p, slotOf(0));
            click(p, slotOf(0), 0, "PICKUP_ALL");
            eq(h, p.containerMenu.getCarried().getCount() + "/" + owned(h, p, Items.BOOK), "15/15", "books collected");

            // A drag over the slot puts one book in at most.
            for (int kind = 0; kind < 2; kind++) {
                click(p, -999, kind << 2, "QUICK_CRAFT");
                for (int slot : new int[] {INPUT, slotOf(1), slotOf(2)}) {
                    click(p, slot, 1 | kind << 2, "QUICK_CRAFT");
                }
                click(p, -999, 2 | kind << 2, "QUICK_CRAFT");
                h.assertTrue(at(p, INPUT).getCount() == 1, "input after drag: " + at(p, INPUT));
                eq(h, owned(h, p, Items.BOOK), 15, "books after drag " + kind);
            }
            press(p, INPUT);
            eq(h, at(p, INPUT).getCount() + "/" + owned(h, p, Items.BOOK), "1/15", "after clicking with a stack");

            // Drop key drops it once. Creative middle click copies only to the cursor, as anywhere.
            ItemStack rest = p.containerMenu.getCarried();
            p.containerMenu.setCarried(ItemStack.EMPTY);
            click(p, INPUT, 1, "THROW");
            click(p, INPUT, 0, "THROW");
            eq(h, world(h, Items.BOOK), 1, "books dropped");
            p.containerMenu.setCarried(rest);
            click(p, INPUT, 2, "CLONE");
            eq(h, owned(h, p, Items.BOOK), 15, "books after dropping");
        });
    }

    static void packet(GameTestHelper h) {
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
        try {
            for (BuyPayload.Payment payment : List.of(new BuyPayload.Payment(2, false), new BuyPayload.Payment(0, true))) {
                BuyPayload buy = new BuyPayload(7, "minecraft:efficiency", 3, 5, -123, payment);
                BuyPayload.CODEC.encode(buf, buy);
                eq(h, BuyPayload.CODEC.decode(buf), buy, "packet");
            }
            // A name longer than any real one is refused while reading.
            net.minecraft.network.codec.ByteBufCodecs.VAR_INT.encode(buf, 7);
            net.minecraft.network.codec.ByteBufCodecs.stringUtf8(5000).encode(buf, "x".repeat(5000));
            boolean refused = false;
            try {
                BuyPayload.CODEC.decode(buf);
            } catch (RuntimeException e) {
                refused = true;
            }
            h.assertTrue(refused, "oversized name accepted");
        } finally {
            buf.release();
        }
        h.succeed();
    }

    static void hostileRequests(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            ItemStack item = tool(h, Items.IRON_PICKAXE, Enchantments.SILK_TOUCH, 1, Enchantments.EFFICIENCY, 3);
            fund(p, 1000, 5);
            insert(h, p, item.copy());
            Runnable same = () -> {
                h.assertTrue(ItemStack.matches(m.item(), item), "item changed: " + m.item());
                eq(h, Experience.points(p) + "/" + inv(p, Items.DIAMOND), "1000/5", "XP/diamonds");
                h.assertTrue(p.containerMenu.getCarried().isEmpty() && worldItems(h) == 0, "something appeared");
            };
            int id = m.containerId;
            int[][] levels = {{0, 4}, {2, 5}, {4, 5}, {3, 3}, {3, 2}, {3, 0}, {3, -1}, {3, 6}, {3, Integer.MAX_VALUE}, {-1, 1}, {Integer.MIN_VALUE, Integer.MAX_VALUE}};
            for (int[] l : levels) {
                ask(h, p, Enchantments.EFFICIENCY, l[0], l[1]);
                same.run();
            }
            ask(h, p, Enchantments.FORTUNE, 0, 1); // conflicts with Silk Touch
            same.run();
            ask(h, p, Enchantments.MENDING, 0, 1); // not offered
            same.run();
            ask(h, p, Enchantments.SHARPNESS, 0, 1); // wrong item
            same.run();
            ask(h, p, Enchantments.SILK_TOUCH, 1, 2); // past the max
            same.run();
            for (String s : List.of("", "efficiency", "minecraft:nothing", "Not An Id!!", "minecraft:efficiency ")) {
                TableMenu.request(p, new BuyPayload(id, s, 3, 4, m.inputRevision(), new BuyPayload.Payment(0, false)));
                same.run();
            }
            for (int other : new int[] {id + 1, id - 1, 0, -1}) {
                TableMenu.request(p, new BuyPayload(other, "minecraft:unbreaking", 0, 1, m.inputRevision(), new BuyPayload.Payment(0, false)));
                same.run();
            }
            for (int shared : new int[] {-1, 1, Integer.MAX_VALUE}) {
                TableMenu.request(p, new BuyPayload(id, "minecraft:unbreaking", 0, 1, m.inputRevision(), new BuyPayload.Payment(shared, false)));
                same.run();
            }
            // A fresh quote still requires an eligible item.
            m.getSlot(INPUT).set(new ItemStack(Items.IRON_HELMET));
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY) + "/" + Experience.points(p), "0/1000", "Efficiency on a helmet");
            m.getSlot(INPUT).set(item.copy());
            // Too far away, spectating, table gone, menu closed.
            p.setPos(p.getX() + 30, p.getY(), p.getZ());
            ask(h, p, Enchantments.UNBREAKING, 0, 1);
            same.run();
            stand(h, p);
            p.setGameMode(GameType.SPECTATOR);
            ask(h, p, Enchantments.UNBREAKING, 0, 1);
            same.run();
            p.setGameMode(GameType.SURVIVAL);
            h.setBlock(AT, Blocks.AIR);
            ask(h, p, Enchantments.UNBREAKING, 0, 1);
            same.run();
            p.doCloseContainer();
            TableMenu.request(p, new BuyPayload(id, "minecraft:unbreaking", 0, 1, m.inputRevision(), new BuyPayload.Payment(0, false)));
            eq(h, Experience.points(p) + "/" + inv(p, Items.DIAMOND) + "/" + inv(p, Items.IRON_PICKAXE), "1000/5/1", "after closing");
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                eq(h, level(h, p.getInventory().getItem(i), Enchantments.UNBREAKING), 0, "enchanted after closing, slot " + i);
            }
        });
    }

    private static void syncMenuData(EmbeddedChannel channel, TableMenu client) {
        channel.runPendingTasks();
        channel.flushOutbound();
        for (Object message : channel.outboundMessages()) {
            if (message instanceof ClientboundContainerSetDataPacket data && data.getContainerId() == client.containerId) {
                client.setData(data.getId(), (short) data.getValue());
            } else if (message instanceof ClientboundCustomPayloadPacket packet
                    && packet.payload() instanceof AdvancedContainerSetDataPayload data && data.containerId() == client.containerId) {
                // NeoForge's negotiated channel sends full-width values instead of vanilla short packets.
                client.setData(data.dataId(), data.value());
            }
        }
    }

    /** Ignore table packets as a client that closed before the purchase reply would. */
    private static List<String> inventoryUpdates(EmbeddedChannel channel) {
        channel.runPendingTasks();
        channel.flushOutbound();
        List<String> updates = new ArrayList<>();
        for (Object message : channel.outboundMessages()) {
            //? if >=26 {
            /*if (message instanceof ClientboundSetPlayerInventoryPacket slot) {
                updates.add(slot.slot() + "=" + slot.contents().getCount());
            }
            *///?} else {
            if (message instanceof ClientboundContainerSetSlotPacket slot
                    && slot.getContainerId() == ClientboundContainerSetSlotPacket.PLAYER_INVENTORY) {
                updates.add(slot.getSlot() + "=" + slot.getItem().getCount());
            }
            //?}
        }
        channel.outboundMessages().clear();
        return updates;
    }

    /** An invalid menu can drop a click after the client has already predicted a withdrawal. */
    static void forcedCloseSync(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            deposit(h, p, 5);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            p.getInventory().setItem(8, new ItemStack(Items.DIAMOND, 5));
            m.broadcastChanges();
            EmbeddedChannel channel = channel(p);
            inventoryUpdates(channel);
            p.setPos(p.getX() + 30, p.getY(), p.getZ());
            h.assertTrue(!m.stillValid(p) && m.quickMoveStack(p, TableMenu.DIAMONDS).isEmpty(), "invalid withdrawal");
            p.closeContainer();
            channel.runPendingTasks();
            channel.flushOutbound();
            for (Object message : channel.outboundMessages()) {
                if (message instanceof ClientboundContainerSetContentPacket packet) {
                    //? if >=26 {
                    /*if (packet.containerId() != 0) continue;
                    var items = packet.items();
                    *///?} else {
                    if (packet.getContainerId() != 0) continue;
                    var items = packet.getItems();
                    //?}
                    eq(h, items.stream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum(), 5, "corrected balance");
                    h.assertTrue(items.stream().anyMatch(s -> s.is(Items.IRON_PICKAXE)), "return missing from inventory correction");
                    eq(h, m.diamonds().getCount(), 5, "shared balance");
                    return;
                }
            }
            h.assertTrue(false, "forced close did not correct the player's inventory");
        });
    }

    static void paymentQuickClose(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            fund(p, 800, 10);
            p.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 2));
            p.getInventory().setItem(28, new ItemStack(Items.DIAMOND, 4));
            p.inventoryMenu.broadcastChanges();
            EmbeddedChannel channel = channel(p);
            menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            inventoryUpdates(channel);
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            p.doCloseContainer();
            p.inventoryMenu.broadcastChanges();
            eq(h, inventoryUpdates(channel), List.of("3=1"), "closed hotbar payment");
            eq(h, p.getInventory().getItem(3).getCount(), 1, "server hotbar balance");
            eq(h, level(h, p.getInventory().getItem(0), Enchantments.EFFICIENCY), 1, "first return");

            menu(h, p);
            click(p, slotOf(0), 0, "QUICK_MOVE");
            inventoryUpdates(channel);
            ask(h, p, Enchantments.EFFICIENCY, 1, 3);
            p.doCloseContainer();
            p.inventoryMenu.broadcastChanges();
            eq(h, inventoryUpdates(channel), List.of("3=0", "20=9"), "empty hotbar and partial inventory payment");
            h.assertTrue(p.getInventory().getItem(3).isEmpty(), "spent stack still present");
            eq(h, p.getInventory().getItem(20).getCount(), 9, "server main balance");
            eq(h, p.getInventory().getItem(28).getCount(), 4, "unspent stack");
            eq(h, level(h, p.getInventory().getItem(0), Enchantments.EFFICIENCY), 3, "second return");
            eq(h, Experience.points(p), 320L, "two charges");
        });
    }

    static void paymentFeedback(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu server = menu(h, p);
            TableMenu client = mirror(h, p, server);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            fund(p, 160, 1);
            EmbeddedChannel channel = channel(p);
            syncMenuData(channel, client);
            eq(h, client.rejection(), TableMenu.Rejection.NONE, "fresh menu");
            BuyPayload withdrawn = new BuyPayload(server.containerId, "minecraft:efficiency", 0, 1,
                server.inputRevision(), new BuyPayload.Payment(1, false));
            // A slow client may receive two identical refusals before drawing the next frame.
            for (int attempts : List.of(1, 2)) {
                int previous = client.rejectionStamp();
                channel.outboundMessages().clear();
                for (int i = 0; i < attempts; i++) {
                    TableMenu.request(p, withdrawn);
                }
                syncMenuData(channel, client);
                h.assertTrue(channel.outboundMessages().stream().noneMatch(ClientboundSystemChatPacket.class::isInstance),
                    "payment refusal went to chat");
                eq(h, client.rejection(), TableMenu.Rejection.PAYMENT_CHANGED, "payment notice");
                h.assertTrue(previous != client.rejectionStamp(), "repeated refusal was lost");
            }
            eq(h, Experience.points(p) + "/" + Rules.diamonds(p), "160/1", "rejected charges");
            ask(h, p, Enchantments.EFFICIENCY, 0, 2);
            syncMenuData(channel, client);
            eq(h, client.rejection(), TableMenu.Rejection.BALANCE, "balance notice");
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            syncMenuData(channel, client);
            eq(h, client.rejection(), TableMenu.Rejection.NONE, "notice after successful purchase");
            eq(h, level(h, server.item(), Enchantments.EFFICIENCY), 1, "retry");
        });
    }

    static void inputRevision(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu server = menu(h, p);
            TableMenu client = mirror(h, p, server);
            fund(p, 800, 5);
            server.setData(0, Short.MAX_VALUE);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            eq(h, server.inputRevision(), (int) Short.MIN_VALUE, "signed revision wrap");
            syncMenuData(channel(p), client);
            eq(h, client.inputRevision(), server.inputRevision(), "revision transmitted to client");
            for (Item replacement : List.of(Items.IRON_AXE, Items.IRON_AXE)) {
                int prior = server.inputRevision();
                BuyPayload pending = new BuyPayload(server.containerId, "minecraft:efficiency", 0, 1, prior, new BuyPayload.Payment(0, false));
                p.getInventory().setItem(1, new ItemStack(replacement));
                click(p, INPUT, 1, "SWAP");
                h.assertTrue(server.item().is(replacement) && server.inputRevision() != prior, "swap did not change revision");
                TableMenu.request(p, pending);
                eq(h, level(h, server.item(), Enchantments.EFFICIENCY), 0, "stale purchase on replacement");
                eq(h, Experience.points(p) + "/" + Rules.diamonds(p), "800/5", "charged stale purchase");
            }
            int prior = server.inputRevision();
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            h.assertTrue(server.inputRevision() != prior, "purchase did not change revision");
            eq(h, level(h, server.item(), Enchantments.EFFICIENCY), 1, "valid purchase after swap");
            eq(h, Experience.points(p) + "/" + Rules.diamonds(p), "640/4", "price after swap");
        });
    }
}
