package com.cyberday1.starforge.adapter;

import com.cyberday1.starforge.Starforge;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
//? if >=1.21.2 {
/*import net.minecraft.core.registries.Registries;
*///?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}
//? if <26 {
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
//?}

/** Every MC call whose shape differs between versions. */
public final class Mc {
    private Mc() {}

    //? if >=1.21.11 {
    /*public static Identifier modId(String path) {
        return Identifier.fromNamespaceAndPath(Starforge.MOD_ID, path);
    }

    public static String id(ResourceKey<?> key) {
        return key.identifier().toString();
    }
    *///?} else {
    public static ResourceLocation modId(String path) {
        return ResourceLocation.fromNamespaceAndPath(Starforge.MOD_ID, path);
    }

    public static String id(ResourceKey<?> key) {
        return key.location().toString();
    }
    //?}

    public static <T> TagKey<T> tag(ResourceKey<? extends Registry<T>> registry, String path) {
        return TagKey.create(registry, modId(path));
    }

    /** Properties carry their id from 1.21.2. */
    public static BlockBehaviour.Properties blockProperties(String path) {
        //? if >=1.21.2 {
        /*return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, modId(path)));
        *///?} else {
        return BlockBehaviour.Properties.of();
        //?}
    }

    public static Item.Properties blockItemProperties(String path) {
        //? if >=1.21.2 {
        /*return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, modId(path))).useBlockDescriptionPrefix();
        *///?} else {
        return new Item.Properties();
        //?}
    }

    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityType.BlockEntitySupplier<T> factory, Block block) {
        //? if >=1.21.2 {
        /*return new BlockEntityType<>(factory, Set.of(block));
        *///?} else {
        return new BlockEntityType<>(factory, Set.of(block), null);
        //?}
    }

    /** Vanilla's container range. */
    public static boolean inReach(ServerPlayer player, BlockPos pos) {
        //? if >=1.21.11 {
        /*return player.isWithinBlockInteractionRange(pos, 4);
        *///?} else {
        return player.canInteractWithBlock(pos, 4);
        //?}
    }

    /** Match the inventory copied by ServerPlayer.restoreFrom on respawn. */
    public static boolean keepsInventoryOnDeath(ServerPlayer player) {
        //? if >=26 {
        /*return player.isSpectator() || player.level().getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY);
        *///?} else {
        return player.isSpectator() || player.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY);
        //?}
    }

    /** The table menu does not mirror the offhand, so send that slot directly to its owner. */
    public static void syncOffhand(ServerPlayer player) {
        //? if >=26 {
        /*player.connection.send(player.getInventory().createInventoryUpdatePacket(Inventory.SLOT_OFFHAND));
        *///?} else {
        player.connection.send(new ClientboundContainerSetSlotPacket(
            ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, Inventory.SLOT_OFFHAND, player.getOffhandItem()));
        //?}
    }

    public static boolean hasPlayerTag(ServerPlayer player, String tag) {
        //? if >=26 {
        /*return player.entityTags().contains(tag);
        *///?} else {
        return player.getTags().contains(tag);
        //?}
    }

    /** Resolve against the current datapacks so removed or unknown advancements never count. */
    public static boolean hasAdvancement(ServerPlayer player, String id) {
        //? if >=26 {
        /*var key = Identifier.tryParse(id);
        var server = player.level().getServer();
        *///?} else {
        var key = ResourceLocation.tryParse(id);
        var server = player.serverLevel().getServer();
        //?}
        var advancement = key == null ? null : server.getAdvancements().get(key);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    /** The "enchant an item" advancement. */
    public static void enchantedItem(ServerPlayer player, ItemStack stack, int levels) {
        //? if >=26.2 {
        /*net.minecraft.advancements.triggers.CriteriaTriggers.ENCHANTED_ITEM.trigger(player, stack, levels);
        *///?} else {
        net.minecraft.advancements.CriteriaTriggers.ENCHANTED_ITEM.trigger(player, stack, levels);
        //?}
    }
}
