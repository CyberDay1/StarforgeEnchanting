package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.AT;
import static com.cyberday1.starforge.test.GameTestSupport.INPUT;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.at;
import static com.cyberday1.starforge.test.GameTestSupport.clearWorld;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.inv;
import static com.cyberday1.starforge.test.GameTestSupport.key;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.mirror;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.stand;
import static com.cyberday1.starforge.test.GameTestSupport.removePlayer;
import static com.cyberday1.starforge.test.GameTestSupport.survivalPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.world;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.TableBlockEntity;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.Tuning;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

final class MenuLifecycleTests {
    private MenuLifecycleTests() {}

    static void open(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            h.assertTrue(m.getType() == Starforge.menu.get(), "menu type " + m.getType());
            eq(h, m.slots.size(), TableMenu.SLOTS, "slots");
            TableBlockEntity table = (TableBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(AT));
            eq(h, key(table.getDisplayName()), "container.starforge_enchanting.enchanting_table[]", "title");
            eq(h, table.diamonds().getContainerSize(), 1, "shared slots");
            h.assertTrue(table.diamonds().isEmpty() && m.diamonds().isEmpty(), "new table contains diamonds");
            h.assertTrue(!(h.getLevel().getBlockEntity(h.absolutePos(AT)) instanceof net.minecraft.world.Container), "hopper can reach the table");
            p.setGameMode(GameType.SPECTATOR);
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
        });
    }

    /** The client builds the same slots, and leaves closing to the server. */
    static void clientMenu(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            TableMenu c = mirror(h, p, m);
            eq(h, c.slots.size(), m.slots.size(), "slots");
            for (int i = 0; i < m.slots.size(); i++) {
                var a = c.getSlot(i);
                var b = m.getSlot(i);
                h.assertTrue(a.x == b.x && a.y == b.y && a.getContainerSlot() == b.getContainerSlot(), "slot " + i);
                for (Item item : List.of(Items.IRON_AXE, Items.BOOK, Items.STONE, Items.DIAMOND, Items.DIAMOND_BLOCK)) {
                    h.assertTrue(a.mayPlace(new ItemStack(item)) == b.mayPlace(new ItemStack(item)), item + " in slot " + i);
                }
            }
            h.setBlock(AT, Blocks.AIR);
            h.assertTrue(c.stillValid(p) && !m.stillValid(p), "validity");
        });
    }

    static void close(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            p.containerMenu.setCarried(new ItemStack(Items.IRON_AXE));
            p.doCloseContainer();
            eq(h, inv(p, Items.IRON_PICKAXE) + "/" + inv(p, Items.IRON_AXE) + "/" + worldItems(h), "1/1/0", "returned on close");
            for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
                p.setGameMode(mode);
                p.getInventory().clearContent();
                menu(h, p);
                insert(h, p, new ItemStack(Items.IRON_PICKAXE));
                for (int i = 0; i < 36; i++) {
                    p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
                }
                p.doCloseContainer();
                eq(h, inv(p, Items.IRON_PICKAXE) + "/" + world(h, Items.IRON_PICKAXE), "0/1", mode + ", full inventory");
                eq(h, inv(p, Items.COBBLESTONE), 36 * 64, "cobblestone");
                clearWorld(h);
                menu(h, p);
                p.getInventory().setItem(35, new ItemStack(Items.BOOK, 63));
                p.containerMenu.setCarried(new ItemStack(Items.BOOK, 8));
                p.doCloseContainer();
                eq(h, inv(p, Items.BOOK) + "/" + world(h, Items.BOOK), "64/7", mode + ", one space for eight books");
                clearWorld(h);
            }
        });
    }

    static void shutdown(GameTestHelper h) {
        withPlayer(h, a -> {
            ServerPlayer b = survivalPlayer(h);
            try {
                place(h, a);
                stand(h, b);
                for (ServerPlayer p : List.of(a, b)) {
                    TableMenu m = menu(h, p);
                    insert(h, p, new ItemStack(p == a ? Items.IRON_PICKAXE : Items.IRON_AXE));
                    m.setCarried(new ItemStack(Items.DIAMOND, 4));
                }
                TableMenu.onServerStopping(List.of(a, b));
                for (ServerPlayer p : List.of(a, b)) {
                    h.assertTrue(p.containerMenu == p.inventoryMenu, "open menu at first save");
                    TableMenu.onLeave(p); // A later logout must not return either stack twice.
                    eq(h, inv(p, Items.IRON_PICKAXE) + "/" + inv(p, Items.IRON_AXE) + "/" + inv(p, Items.DIAMOND),
                        p == a ? "1/0/4" : "0/1/4", "shutdown inventory");
                }
                eq(h, worldItems(h), 0, "shutdown drops");
            } finally {
                removePlayer(h, b);
            }
        });
    }

    static void disconnect(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        try {
            place(h, p);
            menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
        } finally {
            removePlayer(h, p);
        }
        eq(h, inv(p, Items.IRON_PICKAXE) + "/" + worldItems(h), "1/0", "inventory/ground after disconnecting");
        h.succeed();
    }

    static void death(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            p.containerMenu.setCarried(new ItemStack(Items.IRON_AXE));
            p.setHealth(0);
            p.tick();
            h.assertTrue(p.containerMenu == p.inventoryMenu, "menu survived death");
            eq(h, world(h, Items.IRON_PICKAXE) + "/" + world(h, Items.IRON_AXE) + "/" + inv(p, Items.IRON_PICKAXE), "1/1/0", "dropped on death");
        });
    }

    static void brokenWhileOpen(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            fund(p, 5000, 5);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            h.setBlock(AT, Blocks.AIR);
            ask(h, p, Enchantments.EFFICIENCY, 0, 5);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 0, "bought from a broken table");
            p.tick();
            h.assertTrue(p.containerMenu == p.inventoryMenu, "menu survived the table");
            eq(h, inv(p, Items.IRON_PICKAXE) + "/" + worldItems(h), "1/0", "item returned");
        });
    }

    static void twoPlayers(GameTestHelper h) {
        withPlayer(h, a -> {
            ServerPlayer b = survivalPlayer(h);
            try {
                place(h, a);
                stand(h, b);
                menu(h, a);
                menu(h, b);
                fund(a, 1000, 5);
                insert(h, a, new ItemStack(Items.IRON_PICKAXE));
                h.assertTrue(at(b, INPUT).isEmpty(), "b sees a's item");
                insert(h, b, new ItemStack(Items.IRON_AXE));
                ask(h, a, Enchantments.EFFICIENCY, 0, 1);
                click(b, INPUT, 0, "QUICK_MOVE");
                click(a, INPUT, 0, "QUICK_MOVE");
                eq(h, inv(a, Items.IRON_PICKAXE) + "/" + inv(a, Items.IRON_AXE) + "/" + inv(b, Items.IRON_PICKAXE) + "/" + inv(b, Items.IRON_AXE),
                    "1/0/0/1", "a pickaxe, a axe, b pickaxe, b axe");
                eq(h, Experience.points(a) + "/" + Experience.points(b), (1000 - Tuning.XP_PER_LEVEL) + "/0", "points");
            } finally {
                removePlayer(h, b);
            }
        });
    }
}
