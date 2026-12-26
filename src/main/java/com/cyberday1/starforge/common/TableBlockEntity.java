package com.cyberday1.starforge.common;

import com.cyberday1.starforge.Starforge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.Nameable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
//? if >=1.21.6 {
/*import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?} else {
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
//?}

/** The table shares its diamond supply across menus. Each player keeps a separate enchantment input. */
public final class TableBlockEntity extends BlockEntity implements Nameable, Clearable {
    private static final String DIAMONDS = "Diamonds";
    private @Nullable Component name;

    // Keep the inventory internal so hoppers cannot access the table.
    private final SimpleContainer diamonds = new SimpleContainer(1) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == 0 && stack.is(Items.DIAMOND);
        }

        @Override
        public boolean canAddItem(ItemStack stack) {
            return canPlaceItem(0, stack) && super.canAddItem(stack);
        }

        @Override
        public ItemStack addItem(ItemStack stack) {
            return canPlaceItem(0, stack) ? super.addItem(stack) : stack;
        }

        @Override
        //? if >=1.21.6 {
        /*public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
            if (stack.isEmpty() || canPlaceItem(slot, stack)) {
                super.setItem(slot, stack, insideTransaction);
            }
        *///?} else {
        public void setItem(int slot, ItemStack stack) {
            if (stack.isEmpty() || canPlaceItem(slot, stack)) {
                super.setItem(slot, stack);
            }
        //?}
        }

        @Override
        public void setChanged() {
            super.setChanged();
            TableBlockEntity.this.setChanged();
        }
    };

    public TableBlockEntity(BlockPos pos, BlockState state) {
        super(Starforge.blockEntity.get(), pos, state);
    }

    /** Persistent storage shared by every viewer of this table. */
    public SimpleContainer diamonds() {
        return diamonds;
    }

    @Override
    public void clearContent() {
        diamonds.clearContent();
    }

    private void loadDiamonds(ItemStack stack) {
        // Restore without marking the chunk dirty. Older tables have no saved stack.
        if (!diamonds.canPlaceItem(0, stack)) {
            stack = ItemStack.EMPTY;
        } else {
            stack.limitSize(diamonds.getMaxStackSize(stack));
        }
        diamonds.getItems().set(0, stack);
    }

    void dropDiamonds() {
        if (level == null || level.isClientSide() || diamonds.isEmpty()) {
            return;
        }
        ItemStack stack = diamonds.removeItemNoUpdate(0);
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    @Override
    public Component getName() {
        return name != null ? name : Component.translatable("container.starforge_enchanting.enchanting_table");
    }

    @Override
    public @Nullable Component getCustomName() {
        return name;
    }

    //? if >=1.21.6 {
    /*@Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        dropDiamonds();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.storeNullable("CustomName", ComponentSerialization.CODEC, name);
        if (!diamonds.isEmpty()) {
            out.store(DIAMONDS, ItemStack.CODEC, diamonds.getItem(0));
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        name = parseCustomNameSafe(in, "CustomName");
        loadDiamonds(in.read(DIAMONDS, ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        name = components.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput out) {
        out.discard("CustomName");
        out.discard(DIAMONDS);
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (name != null) {
            tag.putString("CustomName", Component.Serializer.toJson(name, registries));
        }
        if (!diamonds.isEmpty()) {
            tag.put(DIAMONDS, diamonds.getItem(0).save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        name = tag.contains("CustomName", 8) ? parseCustomNameSafe(tag.getString("CustomName"), registries) : null;
        loadDiamonds(ItemStack.parseOptional(registries, tag.getCompound(DIAMONDS)));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        name = components.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("CustomName");
        tag.remove(DIAMONDS);
    }
    //?}

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.CUSTOM_NAME, name);
    }
}
