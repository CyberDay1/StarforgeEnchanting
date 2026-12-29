package com.cyberday1.starforge.common;

import com.cyberday1.starforge.Starforge;
import net.minecraft.server.level.ServerPlayer;
//? if >=26 {
/*import net.minecraft.util.TriState;
*///?} else {
import net.neoforged.neoforge.common.util.TriState;
//?}
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** Only stacks that could not fit when the table returned the input or cursor. */
public final class MenuOverflow {
    private static final String RETURNED = Starforge.MOD_ID + ":menu_return";

    private MenuOverflow() {}

    static void drop(ServerPlayer player, ItemStack stack) {
        ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack.copyAndClear());
        // A real pickup owner survives saves, keeps the drop separate from unowned stacks and
        // lets claim protection recognize it as the player's own gear. Never mark the item itself.
        drop.setTarget(player.getUUID());
        drop.getPersistentData().putBoolean(RETURNED, true);
        player.level().addFreshEntity(drop);
    }

    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity drop = event.getItemEntity();
        var player = event.getPlayer();
        // Only veto destructive Creative pickups. Normal pickup delays, ownership and other vetoes stand.
        if (player.hasInfiniteMaterials() && drop.getTarget() != null && drop.getPersistentData().contains(RETURNED)
                && !fits(player.getInventory(), drop.getItem())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    // Creative Inventory.add deletes any remainder, even if only part of the stack fits.
    // Empty offhands are never filled by pickup, but matching offhand stacks can grow.
    private static boolean fits(Inventory inventory, ItemStack stack) {
        int remaining = stack.getCount() - mergeSpace(inventory, inventory.getItem(Inventory.SLOT_OFFHAND), stack);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE && remaining > 0; slot++) {
            ItemStack current = inventory.getItem(slot);
            remaining -= current.isEmpty() ? inventory.getMaxStackSize(stack) : mergeSpace(inventory, current, stack);
        }
        return remaining <= 0;
    }

    private static int mergeSpace(Inventory inventory, ItemStack current, ItemStack stack) {
        return current.isStackable() && ItemStack.isSameItemSameComponents(current, stack)
            ? Math.max(0, inventory.getMaxStackSize(current) - current.getCount()) : 0;
    }
}
