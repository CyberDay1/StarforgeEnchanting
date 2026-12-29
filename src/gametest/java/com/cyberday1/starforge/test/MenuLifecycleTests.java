package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.AT;
import static com.cyberday1.starforge.test.GameTestSupport.INPUT;
import static com.cyberday1.starforge.test.GameTestSupport.ask;
import static com.cyberday1.starforge.test.GameTestSupport.at;
import static com.cyberday1.starforge.test.GameTestSupport.clearWorld;
import static com.cyberday1.starforge.test.GameTestSupport.click;
import static com.cyberday1.starforge.test.GameTestSupport.deposit;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.fund;
import static com.cyberday1.starforge.test.GameTestSupport.insert;
import static com.cyberday1.starforge.test.GameTestSupport.inv;
import static com.cyberday1.starforge.test.GameTestSupport.key;
import static com.cyberday1.starforge.test.GameTestSupport.level;
import static com.cyberday1.starforge.test.GameTestSupport.menu;
import static com.cyberday1.starforge.test.GameTestSupport.mirror;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.snapshot;
import static com.cyberday1.starforge.test.GameTestSupport.stand;
import static com.cyberday1.starforge.test.GameTestSupport.removePlayer;
import static com.cyberday1.starforge.test.GameTestSupport.survivalPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.world;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.TableBlockEntity;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.Tuning;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
//? if >=26 {
/*import net.minecraft.util.TriState;
*///?} else {
import net.neoforged.neoforge.common.util.TriState;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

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

    static void inputSwap(GameTestHelper h) {
        withPlayer(h, p -> {
            p.setGameMode(GameType.CREATIVE);
            place(h, p);
            TableMenu m = menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_PICKAXE));
            var inventory = p.getInventory();
            for (int i = 0; i < 36; i++) {
                inventory.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            }
            inventory.setItem(2, new ItemStack(Items.IRON_AXE));
            inventory.setItem(3, new ItemStack(Items.BOOK, 64));
            ItemStack named = new ItemStack(Items.BOOK, 4);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Journal"));
            inventory.setItem(40, named);

            int revision = m.inputRevision();
            for (int button : new int[] {3, 40}) {
                click(p, INPUT, button, "SWAP");
                h.assertTrue(m.item().is(Items.IRON_PICKAXE), "Creative swap lost the pickaxe: " + button);
                eq(h, m.inputRevision(), revision, "blocked swap revision");
                eq(h, inventory.getItem(3).getCount() + "/" + p.getOffhandItem().getCount(), "64/4", "blocked swap stacks");
                eq(h, worldItems(h), 0, "blocked swap drops");
            }

            click(p, INPUT, 2, "SWAP");
            h.assertTrue(m.item().is(Items.IRON_AXE) && inventory.getItem(2).is(Items.IRON_PICKAXE), "direct swap");
            inventory.setItem(35, ItemStack.EMPTY);
            click(p, INPUT, 3, "SWAP");
            h.assertTrue(m.item().is(Items.BOOK) && inventory.getItem(35).is(Items.IRON_AXE), "swap with a free slot");
            eq(h, inventory.getItem(3).getCount(), 63, "books after split");

            // No empty slots, but the plain book fits back into the hotbar stack.
            click(p, INPUT, 40, "SWAP");
            h.assertTrue(ItemStack.isSameItemSameComponents(m.item(), named), "offhand swap");
            eq(h, inventory.getItem(3).getCount() + "/" + p.getOffhandItem().getCount(), "64/3", "books after merge");

            click(p, INPUT, 2, "SWAP");
            p.setGameMode(GameType.SURVIVAL);
            click(p, INPUT, 3, "SWAP");
            h.assertTrue(m.item().is(Items.BOOK) && m.item().getCount() == 1, "Survival swap");
            eq(h, inventory.getItem(3).getCount(), 63, "Survival books after split");
            eq(h, world(h, Items.IRON_PICKAXE), 1, "Survival overflow");
        });
    }

    static void close(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            vanishingTools(h, p);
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

    static void overflowPickup(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
                p.setGameMode(mode);
                Inventory inventory = p.getInventory();
                inventory.clearContent();
                fund(p, 800, 0);
                TableMenu m = menu(h, p);
                if (mode == GameType.SURVIVAL) {
                    deposit(h, p, 1);
                }
                for (int i = 1; i < Inventory.INVENTORY_SIZE; i++) {
                    inventory.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
                }
                insert(h, p, new ItemStack(Items.BOOK, 2));
                ask(h, p, Enchantments.EFFICIENCY, 0, 1);
                eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 1, "full inventory purchase");
                ItemStack expected = m.item().copy();
                ItemStack paper = new ItemStack(Items.PAPER, 4);
                paper.set(DataComponents.CUSTOM_NAME, Component.literal("Notes"));
                m.setCarried(paper.copy());
                p.doCloseContainer();
                eq(h, inventory.getFreeSlot(), -1, "full after close");
                ItemEntity book = returnedDrop(h, p, Items.ENCHANTED_BOOK);
                ItemEntity cursor = returnedDrop(h, p, Items.PAPER);
                book.playerTouch(p);
                cursor.playerTouch(p);
                eq(h, worldItems(h), 5, mode + " immediate pickup");

                // A larger identical ground stack would normally absorb the cursor and any entity-only marker.
                ItemEntity ordinary = new ItemEntity(h.getLevel(), cursor.getX(), cursor.getY(), cursor.getZ(), paper.copyWithCount(6));
                h.getLevel().addFreshEntity(ordinary);
                for (ItemEntity drop : List.of(book, cursor, ordinary)) {
                    drop.setNoGravity(true);
                    drop.setDeltaMovement(Vec3.ZERO);
                }
                for (int tick = 0; tick < 64; tick++) {
                    book.tick();
                    cursor.tick();
                    ordinary.tick();
                }
                book.playerTouch(p);
                cursor.playerTouch(p);
                h.assertTrue(!book.isRemoved() && ItemStack.matches(book.getItem(), expected), mode + " delayed book pickup");
                h.assertTrue(!cursor.isRemoved() && ItemStack.matches(cursor.getItem(), paper), mode + " delayed cursor pickup");
                eq(h, ordinary.getItem().getCount(), 6, "merged into an unprotected stack");
                ordinary.discard();

                inventory.setItem(2, ItemStack.EMPTY);
                checkPickupRestrictions(h, p, book);
                book.playerTouch(p);
                h.assertTrue(book.isRemoved() && ItemStack.matches(inventory.getItem(2), expected), mode + " recovered book");
                inventory.setItem(3, paper.copyWithCount(62));
                cursor.playerTouch(p);
                eq(h, world(h, Items.PAPER), mode == GameType.CREATIVE ? 4 : 2, mode + " partial capacity");
                inventory.setItem(Inventory.SLOT_OFFHAND, paper.copyWithCount(62));
                cursor.playerTouch(p);
                h.assertTrue(cursor.isRemoved() && ItemStack.matches(inventory.getItem(3), paper.copyWithCount(64))
                    && ItemStack.matches(p.getOffhandItem(), paper.copyWithCount(64)), mode + " recovered cursor");
                eq(h, worldItems(h), 0, mode + " leftovers");
            }
        });
    }

    private static ItemEntity returnedDrop(GameTestHelper h, ServerPlayer p, Item item) {
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(1), e -> e.getItem().is(item));
        eq(h, drops.size(), 1, "returned " + item);
        eq(h, drops.getFirst().getTarget(), p.getUUID(), "overflow pickup owner");
        return drops.getFirst();
    }

    private static void checkPickupRestrictions(GameTestHelper h, ServerPlayer p, ItemEntity book) {
        book.setDefaultPickUpDelay();
        book.playerTouch(p);
        h.assertTrue(!book.isRemoved(), "pickup delay bypassed");
        book.setNoPickUpDelay();
        Consumer<ItemEntityPickupEvent.Pre> veto = event -> {
            if (event.getItemEntity() == book) {
                event.setCanPickup(TriState.FALSE);
            }
        };
        NeoForge.EVENT_BUS.addListener(ItemEntityPickupEvent.Pre.class, veto);
        try {
            book.playerTouch(p);
            h.assertTrue(!book.isRemoved(), "another mod's veto bypassed");
        } finally {
            NeoForge.EVENT_BUS.unregister(veto);
        }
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
            vanishingTools(h, p);
        } finally {
            removePlayer(h, p);
        }
        eq(h, inv(p, Items.IRON_PICKAXE) + "/" + inv(p, Items.IRON_AXE) + "/" + worldItems(h), "1/1/0", "returned on disconnect");
        h.succeed();
    }

    static void autosave(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            fund(p, 800, 0);
            TableMenu m = menu(h, p);
            deposit(h, p, 7);
            ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
            tool.set(DataComponents.CUSTOM_NAME, Component.literal("Quarry"));
            insert(h, p, tool);
            ask(h, p, Enchantments.EFFICIENCY, 0, 1);
            eq(h, level(h, m.item(), Enchantments.EFFICIENCY), 1, "purchased upgrade");
            m.setCarried(new ItemStack(Items.DIAMOND, 3));
            ItemStack expected = m.item().copy();
            var open = snapshot(p);
            eq(h, inv(p, Items.IRON_PICKAXE) + "/" + m.getCarried().getCount(), "0/3", "save disturbed the menu");
            eq(h, m.diamonds().getCount(), 6, "shared balance");
            p.doCloseContainer();

            // Restore the last completed save, then save and log in again. Neither a
            // subsequent login nor a normal menu close should return the stacks twice.
            var recovered = checkLogin(h, open, expected);
            checkLogin(h, recovered, expected);
            checkLogin(h, snapshot(p), expected);
            eq(h, worldItems(h), 0, "unexpected recovery drops");
        });
    }

    private static CompoundTag checkLogin(GameTestHelper h, CompoundTag save, ItemStack expected) {
        ServerPlayer loaded = survivalPlayer(h, save);
        try {
            eq(h, inv(loaded, Items.IRON_PICKAXE) + "/" + inv(loaded, Items.DIAMOND), "1/3", "saved private stacks");
            h.assertTrue(ItemStack.matches(loaded.getInventory().getItem(0), expected), "lost name or enchantment");
            eq(h, Experience.points(loaded), 640L, "saved XP");
            return snapshot(loaded);
        } finally {
            removePlayer(h, loaded);
        }
    }

    static void autosaveOverflow(GameTestHelper h) {
        withPlayer(h, p -> {
            place(h, p);
            TableMenu m = menu(h, p);
            insert(h, p, new ItemStack(Items.IRON_AXE));
            for (int i = 0; i < 36; i++) {
                p.getInventory().setItem(i, new ItemStack(Items.BOOK, 64));
            }
            p.getInventory().getItem(10).shrink(2);
            m.setCarried(new ItemStack(Items.BOOK, 5));
            ServerPlayer loaded = survivalPlayer(h, snapshot(p));
            try {
                eq(h, inv(loaded, Items.BOOK), 36 * 64, "saved partial stack");
                eq(h, inv(loaded, Items.IRON_AXE), 0, "full inventory");
                eq(h, world(h, Items.IRON_AXE) + "/" + world(h, Items.BOOK), "1/3", "only overflow dropped on login");
            } finally {
                removePlayer(h, loaded);
                p.getInventory().clearContent();
            }
        });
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

    private static TableMenu vanishingTools(GameTestHelper h, ServerPlayer p) {
        TableMenu m = menu(h, p);
        insert(h, p, tool(h, Items.IRON_PICKAXE, Enchantments.VANISHING_CURSE, 1));
        m.setCarried(tool(h, Items.IRON_AXE, Enchantments.VANISHING_CURSE, 1));
        return m;
    }

    static void vanishing(GameTestHelper h) {
        boolean previous = setKeepInventory(h, false);
        try {
            for (boolean keep : List.of(false, true)) {
                setKeepInventory(h, keep);
                ServerPlayer p = survivalPlayer(h);
                try {
                    place(h, p);
                    TableMenu m = vanishingTools(h, p);
                    int shared = m.diamonds().getCount();
                    deposit(h, p, 3);
                    p.getInventory().setItem(5, tool(h, Items.IRON_SHOVEL, Enchantments.VANISHING_CURSE, 1));
                    p.setHealth(0);
                    p.die(p.damageSources().generic());
                    p.tick();
                    p = h.getLevel().getServer().getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
                    int expected = keep ? 1 : 0;
                    eq(h, inv(p, Items.IRON_SHOVEL), expected, "vanilla inventory control");
                    eq(h, inv(p, Items.IRON_PICKAXE), expected, "cursed input");
                    eq(h, inv(p, Items.IRON_AXE), expected, "cursed cursor");
                    eq(h, worldItems(h), 0, "cursed tools dropped on death");
                    eq(h, m.diamonds().getCount(), shared + 3, "shared diamonds on death");
                    h.assertTrue(m.item().isEmpty() && m.getCarried().isEmpty(), "old menu retained cursed tools");
                } finally {
                    removePlayer(h, p);
                }
            }
        } finally {
            setKeepInventory(h, previous);
        }
        h.succeed();
    }

    private static boolean setKeepInventory(GameTestHelper h, boolean value) {
        var rules = h.getLevel().getGameRules();
        //? if >=26 {
        /*var rule = net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY;
        boolean previous = rules.get(rule);
        rules.set(rule, value, h.getLevel().getServer());
        *///?} else {
        var rule = rules.getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(value, h.getLevel().getServer());
        //?}
        return previous;
    }

    static void deathKeepInventory(GameTestHelper h) {
        boolean previous = setKeepInventory(h, true);
        try {
            for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
                ServerPlayer p = survivalPlayer(h);
                try {
                    p.setGameMode(mode);
                    place(h, p);
                    TableMenu m = menu(h, p);
                    int shared = m.diamonds().getCount();
                    deposit(h, p, 3);
                    insert(h, p, new ItemStack(Items.IRON_PICKAXE));
                    m.setCarried(new ItemStack(Items.DIAMOND, 4));
                    p.setHealth(0);
                    p.die(p.damageSources().generic());
                    if (mode == GameType.SURVIVAL) {
                        p.tick();
                        h.assertTrue(p.containerMenu == p.inventoryMenu, "menu survived death");
                    }
                    // Also cover immediate respawn, where Player.remove closes the menu.
                    p = h.getLevel().getServer().getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
                    eq(h, inv(p, Items.IRON_PICKAXE) + "/" + inv(p, Items.DIAMOND), "1/4", mode + " inventory after respawn");
                    h.assertTrue(m.item().isEmpty() && m.getCarried().isEmpty(), "old menu retained items");
                    eq(h, m.diamonds().getCount(), shared + 3, "shared diamonds after respawn");
                    eq(h, worldItems(h), 0, "unexpected keepInventory drops");
                } finally {
                    removePlayer(h, p);
                }
            }
        } finally {
            setKeepInventory(h, previous);
        }
        h.succeed();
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
