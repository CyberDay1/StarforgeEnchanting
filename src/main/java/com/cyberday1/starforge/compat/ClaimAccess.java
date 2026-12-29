package com.cyberday1.starforge.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import xaero.pac.common.server.api.OpenPACServerAPI;

/** Keep open menus subject to the same block protection as a fresh interaction. */
public final class ClaimAccess {
    private static final boolean INSTALLED = ModList.get().isLoaded("openpartiesandclaims");

    private ClaimAccess() {}

    public static boolean mayUse(ServerPlayer player, BlockPos pos) {
        return !INSTALLED || OpenPAC.mayUse(player, (ServerLevel) player.level(), pos);
    }

    private static final class OpenPAC {
        private static boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
            // Check only the block, honor exceptions and suppress repeated protection messages.
            return !OpenPACServerAPI.get(level.getServer()).getChunkProtection()
                .onBlockInteraction(player, null, ItemStack.EMPTY, level, pos, Direction.UP, false, false, true);
        }
    }
}
