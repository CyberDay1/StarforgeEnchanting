package com.cyberday1.starforge;

import com.cyberday1.starforge.common.TableBlock;
import com.cyberday1.starforge.common.TableBlockEntity;
import com.cyberday1.starforge.common.TableMenu;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class Starforge {
    public static final String MOD_ID = "starforge_enchanting";
    /** Path of the block, item, block entity type and menu type. */
    public static final String TABLE = "enchanting_table";

    // Set by the mod class.
    public static Supplier<TableBlock> block;
    public static Supplier<BlockItem> item;
    public static Supplier<BlockEntityType<TableBlockEntity>> blockEntity;
    public static Supplier<MenuType<TableMenu>> menu;

    private Starforge() {}
}
