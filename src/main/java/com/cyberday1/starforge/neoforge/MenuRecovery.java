package com.cyberday1.starforge.neoforge;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.common.MenuOverflow;
import com.cyberday1.starforge.common.TableMenu;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Vanilla saves the inventory but omits stacks held by an open menu. Save both in the same player record. */
public final class MenuRecovery {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Starforge.MOD_ID);
    private static final MapCodec<Contents> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ItemStack.lenientOptionalFieldOf("input").forGetter(Contents::inputToSave),
        ItemStack.lenientOptionalFieldOf("cursor").forGetter(Contents::cursorToSave)
    ).apply(instance, (input, cursor) -> new Contents(null, input, cursor)));
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Contents>> TYPE =
        TYPES.register("menu_recovery", () -> AttachmentType.builder(holder -> new Contents(holder, ItemStack.EMPTY, ItemStack.EMPTY))
            //? if >=26 {
            /*.serialize(CODEC, Contents::hasItems)
            *///?} else {
            .serialize(CODEC.codec(), Contents::hasItems)
            //?}
            // Returning from the End can copy serializable attachments. Only disk loads need recovery.
            .copyHandler((contents, holder, provider) -> null)
            .build());

    private MenuRecovery() {}

    // Read the active menu at save time. Only a record loaded from disk holds actual stacks.
    private record Contents(@Nullable IAttachmentHolder owner, ItemStack input, ItemStack cursor) {
        ItemStack inputToSave() {
            return owner instanceof ServerPlayer p && p.containerMenu instanceof TableMenu menu ? menu.item() : input;
        }

        ItemStack cursorToSave() {
            return owner instanceof ServerPlayer p && p.containerMenu instanceof TableMenu menu ? menu.getCarried() : cursor;
        }

        boolean hasItems() {
            return !inputToSave().isEmpty() || !cursorToSave().isEmpty();
        }
    }

    static void register(IEventBus modBus) {
        TYPES.register(modBus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MenuOverflow::onPickup);
        NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Open e) -> {
            if (e.getContainer() instanceof TableMenu && e.getEntity() instanceof ServerPlayer player) {
                player.getData(TYPE);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                restore(player);
            }
        });
    }

    /** Consume a saved pair once, using the same death and overflow rules as closing the menu. */
    public static void restore(ServerPlayer player) {
        Contents saved = player.getExistingDataOrNull(TYPE);
        if (saved == null || saved.owner() != null) {
            return;
        }
        player.removeData(TYPE);
        if (player.containerMenu instanceof TableMenu) {
            player.getData(TYPE);
        }
        TableMenu.giveBack(player, saved.input());
        TableMenu.giveBack(player, saved.cursor());
        player.inventoryMenu.broadcastChanges();
    }
}
