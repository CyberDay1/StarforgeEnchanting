package com.cyberday1.starforge.test;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.Experience;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableBlockEntity;
import com.cyberday1.starforge.common.TableMenu;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
//? if >=26 {
/*import net.minecraft.world.inventory.ContainerInput;
*///?} else {
import net.minecraft.world.inventory.ClickType;
//?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.jetbrains.annotations.Nullable;

final class GameTestSupport {
    private GameTestSupport() {}

    static final BlockPos AT = new BlockPos(1, 1, 1);
    static final int INPUT = TableMenu.INPUT;
    static final int DIAMONDS = TableMenu.DIAMONDS;

    static Holder<Enchantment> holder(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).orElseThrow(() -> new IllegalStateException("missing " + key));
    }

    /** {@code ench} is (ResourceKey, Integer) pairs. */
    @SuppressWarnings("unchecked")
    static ItemStack tool(GameTestHelper h, Item item, Object... ench) {
        ItemStack stack = new ItemStack(item);
        for (int i = 0; i < ench.length; i += 2) {
            stack.enchant(holder(h, (ResourceKey<Enchantment>) ench[i]), (Integer) ench[i + 1]);
        }
        return stack;
    }

    /** A real survival ServerPlayer; GameTestHelper's mock is creative. */
    static ServerPlayer survivalPlayer(GameTestHelper h) {
        return survivalPlayer(h, null);
    }

    /** Take a player save without closing the menu. Leave the test login's fresh identity intact. */
    static CompoundTag snapshot(ServerPlayer p) {
        //? if >=26 {
        /*var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
            net.minecraft.util.ProblemReporter.DISCARDING, p.registryAccess());
        p.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        *///?} else {
        CompoundTag tag = p.saveWithoutId(new CompoundTag());
        //?}
        tag.remove("UUID");
        return tag;
    }

    static ServerPlayer survivalPlayer(GameTestHelper h, @Nullable CompoundTag saved) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "starforge-test"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        if (saved != null) {
            //? if >=26 {
            /*p.load(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, p.registryAccess(), saved));
            *///?} else {
            p.load(saved);
            //?}
        }
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        var players = level.getServer().getPlayerList();
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        boolean ready = false;
        try {
            // The embedded player skips login negotiation but still receives NeoForge menu data.
            NetworkRegistry.configureMockConnection(connection);
            players.placeNewPlayer(connection, p, cookie);
            p.setGameMode(GameType.SURVIVAL);
            ready = true;
            return p;
        } finally {
            if (!ready) {
                // A login hook can fail after the server has already added the player.
                if (players.getPlayer(p.getUUID()) == p) {
                    removePlayer(h, p);
                } else {
                    channel.finishAndReleaseAll();
                }
            }
        }
    }

    static void removePlayer(GameTestHelper h, ServerPlayer player) {
        EmbeddedChannel channel = channel(player);
        try {
            h.getLevel().getServer().getPlayerList().remove(player);
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /** Runs {@code body} with a fresh survival player, always removes it, then succeeds. */
    static void withPlayer(GameTestHelper h, Consumer<ServerPlayer> body) {
        ServerPlayer p = survivalPlayer(h);
        try {
            body.accept(p);
        } finally {
            removePlayer(h, p);
        }
        h.succeed();
    }

    static int inv(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n;
    }

    //? if >=26.2 {
    /*private static final EntityType<ItemEntity> ITEM_ENTITY = net.minecraft.world.entity.EntityTypes.ITEM;
    *///?} else {
    private static final EntityType<ItemEntity> ITEM_ENTITY = EntityType.ITEM;
    //?}

    static List<ItemStack> ground(GameTestHelper h) {
        return h.getEntities(ITEM_ENTITY).stream().map(ItemEntity::getItem).toList();
    }

    static int world(GameTestHelper h, Item item) {
        return ground(h).stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    static int worldItems(GameTestHelper h) {
        return ground(h).stream().mapToInt(ItemStack::getCount).sum();
    }

    static void clearWorld(GameTestHelper h) {
        h.getEntities(ITEM_ENTITY).forEach(Entity::discard);
    }

    static void eq(GameTestHelper h, Object got, Object want, String what) {
        h.assertTrue(want.equals(got), what + ": expected " + want + ", got " + got);
    }

    static void place(GameTestHelper h, ServerPlayer p) {
        h.setBlock(AT, Starforge.block.get());
        stand(h, p);
    }

    static void stand(GameTestHelper h, ServerPlayer p) {
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(AT.offset(1, 0, 1)));
        p.setPos(at.x, at.y, at.z);
    }

    /** Right-clicks the table at AT. */
    static TableMenu menu(GameTestHelper h, ServerPlayer p) {
        BlockPos pos = h.absolutePos(AT);
        Vec3 at = Vec3.atBottomCenterOf(pos).add(0, 0.75, 0);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(at, Direction.UP, pos, false));
        h.assertTrue(p.containerMenu instanceof TableMenu, "table did not open");
        TableMenu server = (TableMenu) p.containerMenu;
        mirror(h, p, server);
        return server;
    }

    /** Exercise the client's menu factory without a window or a graphics device. */
    static TableMenu mirror(GameTestHelper h, ServerPlayer p, TableMenu server) {
        BlockPos pos = h.absolutePos(AT);
        var provider = h.getLevel().getBlockState(pos).getMenuProvider(h.getLevel(), pos);
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess());
        try {
            //? if >=26.3 {
            /*provider.writeClientSideData(p, server, buf);
            *///?} else {
            provider.writeClientSideData(server, buf);
            //?}
            TableMenu client = Starforge.menu.get().create(server.containerId, p.getInventory(), buf);
            eq(h, buf.readableBytes(), 0, "extra menu data");
            eq(h, client.pricing(), server.pricing(), "client prices");
            eq(h, client.access(), server.access(), "client permissions");
            return client;
        } finally {
            buf.release();
        }
    }

    static void click(ServerPlayer p, int slot, int button, String type) {
        //? if >=26 {
        /*p.containerMenu.clicked(slot, button, ContainerInput.valueOf(type), p);
        *///?} else {
        p.containerMenu.clicked(slot, button, ClickType.valueOf(type), p);
        //?}
        p.containerMenu.broadcastChanges();
    }

    static void press(ServerPlayer p, int slot) {
        click(p, slot, 0, "PICKUP");
    }

    /** Inventory index to menu slot. */
    static int slotOf(int index) {
        return index < 9 ? TableMenu.HOTBAR + index : TableMenu.INVENTORY + index - 9;
    }

    static ItemStack at(ServerPlayer p, int slot) {
        return p.containerMenu.getSlot(slot).getItem();
    }

    static BuyPayload request(GameTestHelper h, ServerPlayer p, ResourceKey<Enchantment> ench, int from, int to) {
        TableMenu m = (TableMenu) p.containerMenu;
        Holder<Enchantment> offer = holder(h, ench);
        // Hostile requests deliberately bypass the range the screen would quote.
        int shared = from >= 0 && to > from && to <= m.maxLevel(offer) ? m.fromTable(m.quote(offer, from, to)) : 0;
        return new BuyPayload(m.containerId, Rules.id(offer), from, to, m.inputRevision(),
            new BuyPayload.Payment(shared, p.hasInfiniteMaterials()));
    }

    static void ask(GameTestHelper h, ServerPlayer p, ResourceKey<Enchantment> ench, int from, int to) {
        TableMenu.request(p, request(h, p, ench, from, to));
    }

    /** Hotbar slot 0 into the table with a shift-click. */
    static void insert(GameTestHelper h, ServerPlayer p, ItemStack stack) {
        p.getInventory().setItem(0, stack);
        click(p, slotOf(0), 0, "QUICK_MOVE");
        h.assertTrue(!at(p, INPUT).isEmpty(), "shift-click did not insert " + stack);
    }

    /** Shift-click a fresh stack from the main inventory into the table. */
    static void deposit(GameTestHelper h, ServerPlayer p, int count) {
        int before = at(p, DIAMONDS).getCount();
        h.assertTrue(p.getInventory().getItem(9).isEmpty(), "deposit would overwrite an item");
        p.getInventory().setItem(9, new ItemStack(Items.DIAMOND, count));
        click(p, slotOf(9), 0, "QUICK_MOVE");
        eq(h, at(p, DIAMONDS).getCount(), before + count, "diamonds deposited");
        h.assertTrue(at(p, slotOf(9)).isEmpty(), "diamonds left in inventory");
    }

    static void fund(ServerPlayer p, long points, int diamonds) {
        int level = Experience.levelAt(points);
        p.setExperienceLevels(level);
        p.setExperiencePoints((int) (points - Experience.atLevel(level)));
        p.getInventory().setItem(20, diamonds == 0 ? ItemStack.EMPTY : new ItemStack(Items.DIAMOND, diamonds));
    }

    static int level(GameTestHelper h, ItemStack s, ResourceKey<Enchantment> key) {
        return Rules.levelOn(s, holder(h, key));
    }

    static String key(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() + List.of(t.getArgs()) : c.getString();
    }

    static TableBlockEntity savedTable(GameTestHelper h) {
        BlockPos pos = h.absolutePos(AT);
        var tag = h.getLevel().getBlockEntity(pos).saveWithFullMetadata(h.getLevel().registryAccess());
        return (TableBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos, h.getLevel().getBlockState(pos), tag, h.getLevel().registryAccess());
    }

    static EmbeddedChannel channel(ServerPlayer player) {
        return (EmbeddedChannel) player.connection.getConnection().channel();
    }
}
