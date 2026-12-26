package com.cyberday1.starforge.common;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.adapter.Mc;
import com.cyberday1.starforge.neoforge.ServerConfig;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Each player has a private input. Only the diamond slot belongs to the table. */
public final class TableMenu extends AbstractContainerMenu {
    public static final int INPUT = 0;
    public static final int DIAMONDS = 1;
    public static final int INVENTORY = 2;
    public static final int HOTBAR = INVENTORY + 27;
    public static final int SLOTS = HOTBAR + 9;
    /** Item positions in the screen. */
    public static final int INPUT_X = 10;
    public static final int INPUT_Y = 20;
    public static final int INVENTORY_X = 64;
    public static final int INVENTORY_Y = 144;
    public static final int DIAMOND_X = 262;
    public static final int DIAMOND_Y = INPUT_Y;

    private final Player owner;
    private final Pricing pricing;
    private final TableAccess access;
    private final Level level;
    /** Null on the client. */
    private final @Nullable TableBlockEntity table;
    private final SimpleContainer payment;
    private final DataSlot revision = addDataSlot(DataSlot.standalone());
    private final SimpleContainer input = new SimpleContainer(1) {
        private ItemStack previous = ItemStack.EMPTY;

        @Override
        public void setChanged() {
            super.setChanged();
            // A slot can notify several times per click. Only the server numbers actual replacements.
            ItemStack current = getItem(0);
            if (table != null && current != previous) {
                previous = current;
                revision.set((short) (revision.get() + 1)); // Vanilla menu data travels as a signed short.
            }
        }
    };

    public TableMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, inventory.player, null, Pricing.CODEC.decode(buffer), TableAccess.CODEC.decode(buffer));
    }

    TableMenu(int id, Inventory inventory, ServerPlayer owner, TableBlockEntity table) {
        this(id, inventory, owner, table, ServerConfig.pricing(), TableAccess.resolve(owner));
    }

    private TableMenu(int id, Inventory inventory, Player owner, @Nullable TableBlockEntity table, Pricing pricing, TableAccess access) {
        super(Starforge.menu.get(), id);
        this.owner = owner;
        this.pricing = pricing;
        this.access = access;
        this.level = owner.level();
        this.table = table;
        payment = table == null ? new SimpleContainer(1) : table.diamonds();
        addSlot(new InputSlot(input));
        addSlot(new PlainSlot(payment, 0, DIAMOND_X, DIAMOND_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.DIAMOND);
            }
        });
        for (int i = 9; i < 36; i++) {
            addSlot(new PlainSlot(inventory, i, INVENTORY_X + i % 9 * 18, INVENTORY_Y + (i / 9 - 1) * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new PlainSlot(inventory, i, INVENTORY_X + i * 18, INVENTORY_Y + 58));
        }
    }

    public ItemStack item() {
        return input.getItem(0);
    }

    /** The shared stack shown in this menu's payment slot. */
    public ItemStack diamonds() {
        return payment.getItem(0);
    }

    void writeSettings(RegistryFriendlyByteBuf buffer) {
        Pricing.CODEC.encode(buffer, pricing);
        TableAccess.CODEC.encode(buffer, access);
    }

    public Pricing pricing() {
        return pricing;
    }

    public TableAccess access() {
        return access;
    }

    public int maxLevel(Holder<Enchantment> ench) {
        if (access.locked(Rules.id(ench))) {
            return 0;
        }
        return access.overenchanting() ? pricing.maxLevel(ench) : Pricing.normalMax(ench);
    }

    public @Nullable Component ruledOut(ItemStack stack, Holder<Enchantment> ench) {
        if (!access.enchanting()) {
            return Component.translatable("starforge_enchanting.enchanting_locked");
        }
        int max = maxLevel(ench);
        if (max == 0) {
            return Component.translatable("starforge_enchanting.enchantment_locked");
        }
        if (!access.overenchanting() && pricing.maxLevel(ench) > max && Rules.levelOn(stack, ench) >= max) {
            return Component.translatable("starforge_enchanting.extra_locked");
        }
        return Rules.ruledOut(stack, ench, max);
    }

    public Rules.Quote quote(Holder<Enchantment> ench, int from, int to) {
        return Rules.Quote.of(owner, pricing.cost(Pricing.normalMax(ench), from, to), diamonds().getCount());
    }

    public int fromTable(Rules.Quote quote) {
        return quote.free() ? 0 : Math.min(diamonds().getCount(), quote.diamonds());
    }

    public int inputRevision() {
        return revision.get();
    }

    // ---------------------------------------------------------------- buying

    /** A client's request. Only for the table it has open now. */
    public static void request(ServerPlayer player, BuyPayload ask) {
        if (player.isSpectator() || !(player.containerMenu instanceof TableMenu menu) || menu.containerId != ask.container()) {
            return;
        }
        menu.buy(player, ask);
    }

    /** Everything is looked up here; a bad or stale request changes nothing. */
    private void buy(ServerPlayer player, BuyPayload ask) {
        if (ask.revision() != inputRevision()) {
            sendAllDataToRemote();
            return;
        }
        Holder<Enchantment> ench = Rules.findOffer(level, item(), ask.enchantment());
        if (ench != null && tryPurchase(player, ench, ask)) {
            broadcastChanges();
        } else {
            sendAllDataToRemote();
        }
    }

    /** The only place that charges and enchants. */
    private boolean tryPurchase(ServerPlayer player, Holder<Enchantment> ench, BuyPayload ask) {
        ItemStack stack = item();
        int to = ask.to();
        int on = Rules.levelOn(stack, ench);
        if (ask.from() != on || table == null || !stillValid(player) || ruledOut(stack, ench) != null
                || to <= on || to > maxLevel(ench)) {
            return false;
        }
        // A menu snapshot is a preview. Revoked grants and changed prices must take effect before payment.
        if (!pricing.equals(ServerConfig.pricing()) || !TableAccess.allows(player, ask.enchantment(), to > Pricing.normalMax(ench))) {
            player.sendSystemMessage(Component.translatable("starforge_enchanting.settings_changed"));
            return false;
        }
        Rules.Quote quote = quote(ench, on, to);
        int shared = fromTable(quote);
        // A second viewer may have withdrawn diamonds since the click. Never silently raise the buyer's share.
        if (!quote.affordable() || ask.fromTable() < 0 || (!quote.free() && shared < ask.fromTable())) {
            return false;
        }
        ItemStack out = Rules.enchanted(stack, ench, to);
        if (out.isEmpty()) {
            return false;
        }
        if (!quote.free()) {
            if (quote.points() != 0 && !Experience.take(player, quote.points())) {
                return false;
            }
            if (shared > 0) {
                payment.removeItem(0, shared);
            }
            int offhandCount = player.getOffhandItem().getCount();
            Rules.takeDiamonds(player, quote.diamonds() - shared);
            if (player.getOffhandItem().getCount() != offhandCount) {
                Mc.syncOffhand(player);
            }
        }
        input.setItem(0, out);
        player.awardStat(Stats.ENCHANT_ITEM);
        Mc.enchantedItem(player, out, to - on);
        level.playSound(null, table.getBlockPos(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1, level.getRandom().nextFloat() * 0.1F + 0.9F);
        return true;
    }

    // ---------------------------------------------------------------- lifetime

    /** Before the player is saved on logout, so the item goes to the inventory and not onto the ground. */
    public static void onLeave(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu) {
            player.doCloseContainer();
        }
    }

    /** Return every input and cursor before the shutdown save. Older servers can skip individual logout events. */
    public static void onServerStopping(Iterable<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            onLeave(player);
        }
    }

    /** Also closes on death, so the item drops at the body and not at respawn. */
    @Override
    public boolean stillValid(Player who) {
        // The client has no table reference and defers to the server.
        return table == null || (who == owner && who instanceof ServerPlayer p
            && !p.isDeadOrDying() && p.level() == level && !table.isRemoved()
            && level.getBlockEntity(table.getBlockPos()) == table && Mc.inReach(p, table.getBlockPos()));
    }

    @Override
    public void removed(Player who) {
        if (who instanceof ServerPlayer p) {
            giveBack(p, input.removeItemNoUpdate(0));
            ItemStack carried = getCarried();
            setCarried(ItemStack.EMPTY);
            giveBack(p, carried);
        }
        super.removed(who);
    }

    /** Into the inventory if that will be kept, else (or if full) onto the ground. */
    private static void giveBack(ServerPlayer player, ItemStack stack) {
        boolean leaving = player.isRemoved() && player.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION;
        Inventory inventory = player.getInventory();
        // Creative add() discards overflow, so give it only as much as the chosen slot can hold.
        while (!stack.isEmpty() && !leaving && !player.isDeadOrDying()) {
            int slot = inventory.getSlotWithRemainingSpace(stack);
            if (slot < 0) {
                slot = inventory.getFreeSlot();
            }
            if (slot < 0) {
                break;
            }
            int room = inventory.getMaxStackSize(stack) - inventory.getItem(slot).getCount();
            if (room <= 0) {
                break;
            }
            inventory.add(slot, stack.split(room));
        }
        if (!stack.isEmpty()) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack);
        }
    }

    // ---------------------------------------------------------------- slots

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int target = stack.is(Items.DIAMOND) ? DIAMONDS : INPUT;
        boolean moved = index < INVENTORY ? moveItemStackTo(stack, INVENTORY, SLOTS, true) : moveItemStackTo(stack, target, target + 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    private static class PlainSlot extends Slot {
        PlainSlot(Container container, int index, int x, int y) {
            //? if >=26.4 {
            /*super(container, index, x, y, !(container instanceof Inventory) ? Slot.Section.INPUT
                : index < 9 ? Slot.Section.HOTBAR : Slot.Section.INVENTORY);
            *///?} else {
            super(container, index, x, y);
            //?}
        }
    }

    private final class InputSlot extends PlainSlot {
        InputSlot(Container container) {
            super(container, 0, INPUT_X, INPUT_Y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return Rules.acceptsInput(level, stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
