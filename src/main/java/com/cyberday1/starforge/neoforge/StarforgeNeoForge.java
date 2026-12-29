package com.cyberday1.starforge.neoforge;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.adapter.Mc;
import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.TableBlock;
import com.cyberday1.starforge.common.TableBlockEntity;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.TableSelection;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Starforge.MOD_ID)
public final class StarforgeNeoForge {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, Starforge.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Starforge.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Starforge.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Starforge.MOD_ID);

    static final DeferredHolder<Block, TableBlock> BLOCK = BLOCKS.register(Starforge.TABLE, () -> new TableBlock(TableBlock.properties(Starforge.TABLE)));
    static final DeferredHolder<Item, BlockItem> ITEM = ITEMS.register(Starforge.TABLE,
        () -> new BlockItem(BLOCK.get(), Mc.blockItemProperties(Starforge.TABLE).rarity(Rarity.RARE).fireResistant()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TableBlockEntity>> BLOCK_ENTITY =
        BLOCK_ENTITIES.register(Starforge.TABLE, () -> Mc.blockEntityType(TableBlockEntity::new, BLOCK.get()));
    static final DeferredHolder<MenuType<?>, MenuType<TableMenu>> MENU =
        MENUS.register(Starforge.TABLE, () -> IMenuTypeExtension.create(TableMenu::new));

    public StarforgeNeoForge(IEventBus modBus, ModContainer mod) {
        ServerConfig.register(mod, modBus);
        Starforge.block = BLOCK;
        Starforge.item = ITEM;
        Starforge.blockEntity = BLOCK_ENTITY;
        Starforge.menu = MENU;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        MenuRecovery.register(modBus);
        modBus.addListener(StarforgeNeoForge::onTab);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> TableSelection.tagsUpdated());
        // Not optional: a client without the mod is turned away.
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("7").playToServer(BuyPayload.TYPE, BuyPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer p) {
                TableMenu.request(p, payload);
            }
        }));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                TableMenu.onLeave(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) ->
            TableMenu.onServerStopping(List.copyOf(e.getServer().getPlayerList().getPlayers())));
    }

    private static void onTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            return;
        }
        // Packs can remove the anchor or add our table in just one of these lists.
        addTable(e, e.getParentEntries(), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
        addTable(e, e.getSearchEntries(), CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
    }

    private static void addTable(BuildCreativeModeTabContentsEvent event, Collection<ItemStack> entries,
                                 CreativeModeTab.TabVisibility visibility) {
        ItemStack table = new ItemStack(ITEM.get());
        if (entries.contains(table)) {
            return;
        }
        ItemStack after = new ItemStack(Items.ENCHANTING_TABLE);
        if (entries.contains(after)) {
            event.insertAfter(after, table, visibility);
        } else {
            event.accept(table, visibility);
        }
    }
}
