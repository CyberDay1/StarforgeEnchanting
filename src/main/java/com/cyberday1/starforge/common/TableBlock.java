package com.cyberday1.starforge.common;

import com.cyberday1.starforge.adapter.Mc;
import com.cyberday1.starforge.compat.ClaimAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
//? if <26.3 {
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.RenderShape;
//?}

public final class TableBlock extends BaseEntityBlock {
    /** Height of the cloth, in pixels. */
    public static final int TOP = 12;
    /** Plinth, body, tabletop and four corner posts up to the horn tips. */
    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 1, 15, 9, 15), Block.box(0, 6, 0, 16, TOP, 16),
        Block.box(0, TOP, 0, 3, 16, 3), Block.box(13, TOP, 0, 16, 16, 3), Block.box(0, TOP, 13, 3, 16, 16), Block.box(13, TOP, 13, 16, 16, 16));

    //? if <26.3 {
    private static final MapCodec<TableBlock> CODEC = simpleCodec(TableBlock::new);

    @Override
    protected MapCodec<TableBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
    //?}

    public TableBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** As tough as an enchanting table, but any tool or a bare hand gets it back. */
    public static BlockBehaviour.Properties properties(String path) {
        return Mc.blockProperties(path).mapColor(MapColor.COLOR_PURPLE).instrument(NoteBlockInstrument.BASEDRUM)
            .strength(5, 1200).lightLevel(s -> 7).noOcclusion();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TableBlockEntity(pos, state);
    }

    //? if <1.21.6 {
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof TableBlockEntity table) {
            table.dropDiamonds();
        }
        super.onRemove(state, level, pos, replacement, moved);
    }
    //?}

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        player.openMenu(state.getMenuProvider(level, pos));
        return InteractionResult.CONSUME;
    }

    @Override
    protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TableBlockEntity table)) {
            return null;
        }
        return new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return table.getDisplayName();
            }

            @Override
            public @Nullable TableMenu createMenu(int id, Inventory inventory, Player who) {
                return who instanceof ServerPlayer p && p.level() == level && ClaimAccess.mayUse(p, pos)
                    ? new TableMenu(id, inventory, p, table) : null;
            }

            @Override
            //? if >=26.3 {
            /*public void writeClientSideData(ServerPlayer player, AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
            *///?} else {
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
            //?}
                ((TableMenu) menu).writeSettings(buffer);
            }
        };
    }
}
