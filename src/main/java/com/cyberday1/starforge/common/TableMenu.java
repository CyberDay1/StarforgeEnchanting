package com.cyberday1.starforge.common;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.adapter.Mc;
import com.cyberday1.starforge.compat.ApothicLevels;
import com.cyberday1.starforge.compat.ClaimAccess;
import com.cyberday1.starforge.neoforge.ServerConfig;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.Nullable;

/** Each player has a private input. Only the diamond slot belongs to the table. */
public final class TableMenu extends AbstractContainerMenu {
    public enum Rejection {
        NONE(""), PAYMENT_CHANGED("payment_changed"), SETTINGS_CHANGED("settings_changed"),
        BALANCE("payment_failed"), ITEM_REFUSED("item_refused");

        // Three low bits identify the reason. The other 13 distinguish attempts on the same input.
        private static final int REASON_MASK = 0b111;
        private static final Rejection[] VALUES = values();
        public final String key;

        Rejection(String key) {
            this.key = key;
        }
    }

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
    private final Map<Holder<Enchantment>, Integer> apothicCeilings;
    private final TableAccess access;
    private final Level level;
    /** Null on the client. */
    private final @Nullable TableBlockEntity table;
    private final SimpleContainer payment;
    private @Nullable ItemStack lastOffhand;
    private final DataSlot revision = addDataSlot(DataSlot.standalone());
    private final DataSlot rejection = addDataSlot(DataSlot.standalone());
    private final DataSlot noOffers = addDataSlot(DataSlot.standalone());
    private int checkedTags = -1;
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
                rejection.set(0);
            }
        }
    };

    public TableMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, inventory.player, null, Pricing.CODEC.decode(buffer),
            TableAccess.CODEC.decode(buffer), ApothicLevels.CODEC.decode(buffer));
    }

    TableMenu(int id, Inventory inventory, ServerPlayer owner, TableBlockEntity table) {
        this(id, inventory, owner, table, ServerConfig.policy());
    }

    private TableMenu(int id, Inventory inventory, ServerPlayer owner, TableBlockEntity table, ServerConfig.Policy policy) {
        this(id, inventory, owner, table, policy.pricing(), TableAccess.resolve(owner, policy.access()),
            ApothicLevels.snapshot(owner.level(), policy.pricing(), policy.useApothicEnchantingLimits()));
    }

    private TableMenu(int id, Inventory inventory, Player owner, @Nullable TableBlockEntity table, Pricing pricing,
                      TableAccess access, Map<Holder<Enchantment>, Integer> apothicCeilings) {
        super(Starforge.menu.get(), id);
        this.owner = owner;
        this.pricing = pricing;
        this.apothicCeilings = Map.copyOf(apothicCeilings);
        this.access = access;
        this.level = owner.level();
        this.table = table;
        syncOffers();
        payment = table == null ? new SimpleContainer(1) : table.diamonds();
        addSlot(new InputSlot(input));
        addSlot(new PlainSlot(payment, 0, DIAMOND_X, DIAMOND_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.DIAMOND) && stillValid(owner);
            }

            @Override
            public boolean mayPickup(Player player) {
                return stillValid(player);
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

    // The offhand is spendable but has no slot in this menu. Track changes from other mods too.
    private void syncOffhand() {
        if (table != null && owner instanceof ServerPlayer player && !player.isRemoved()) {
            ItemStack stack = player.getOffhandItem();
            if (lastOffhand == null || !ItemStack.matches(lastOffhand, stack)) {
                lastOffhand = stack.copy();
                Mc.syncInventorySlot(player, Inventory.SLOT_OFFHAND);
            }
        }
    }

    @Override
    public void broadcastChanges() {
        syncOffers();
        super.broadcastChanges();
        syncOffhand();
    }

    @Override
    public void sendAllDataToRemote() {
        syncOffers();
        super.sendAllDataToRemote();
        syncOffhand();
    }

    // A client can receive an old tag even when the server has no bound holders left.
    private void syncOffers() {
        int tags = TableSelection.tagRevision();
        if (table != null && checkedTags != tags) {
            noOffers.set(Rules.hasOffers(level) ? 0 : 1);
            checkedTags = tags;
        }
    }

    public boolean offersAvailable() {
        return noOffers.get() == 0;
    }

    void writeSettings(RegistryFriendlyByteBuf buffer) {
        Pricing.CODEC.encode(buffer, pricing);
        TableAccess.CODEC.encode(buffer, access);
        ApothicLevels.CODEC.encode(buffer, apothicCeilings);
    }

    public Pricing pricing() {
        return pricing;
    }

    public TableAccess access() {
        return access;
    }

    /** Apothic ceilings can only reduce a pack's Starforge limits, including explicit overrides. */
    public int configuredMax(Holder<Enchantment> ench) {
        int ceiling = apothicCeilings.getOrDefault(ench, Enchantment.MAX_LEVEL);
        return ceiling == ApothicLevels.UNAVAILABLE ? 0 : Math.min(pricing.maxLevel(ench), ceiling);
    }

    public int maxLevel(Holder<Enchantment> ench) {
        if (access.locked(Rules.id(ench))) {
            return 0;
        }
        int limit = configuredMax(ench);
        return access.overenchanting() ? limit : Math.min(limit, Pricing.normalMax(ench));
    }

    public @Nullable Component ruledOut(ItemStack stack, Holder<Enchantment> ench) {
        if (!access.enchanting()) {
            return Component.translatable("starforge_enchanting.enchanting_locked");
        }
        int max = maxLevel(ench);
        if (max == 0) {
            int ceiling = apothicCeilings.getOrDefault(ench, Enchantment.MAX_LEVEL);
            if (ceiling == ApothicLevels.UNAVAILABLE) {
                return Component.translatable("starforge_enchanting.limits_unavailable");
            }
            if (ceiling == 0) {
                return Component.translatable("starforge_enchanting.apothic_disabled");
            }
            return Component.translatable("starforge_enchanting.enchantment_locked");
        }
        int current = Rules.levelOn(stack, ench);
        if (!access.overenchanting() && current >= max && current < configuredMax(ench)) {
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

    /** The rejection belongs to this viewer and input, even when several players share a table. */
    public int rejectionStamp() {
        return rejection.get();
    }

    public Rejection rejection() {
        int id = rejectionStamp() & Rejection.REASON_MASK;
        return id < Rejection.VALUES.length ? Rejection.VALUES[id] : Rejection.NONE;
    }

    private boolean reject(Rejection reason) {
        // Multiple replies can arrive between frames. Keep the sequence in the signed menu short.
        int next = (rejectionStamp() & ~Rejection.REASON_MASK) + (Rejection.REASON_MASK + 1);
        rejection.set((short) (next | reason.ordinal()));
        return false;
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
        var policy = ServerConfig.policy();
        if (!pricing.equals(policy.pricing())
                || to > ApothicLevels.current(ench, policy.useApothicEnchantingLimits())
                || !TableAccess.allows(player, policy.access(), ask.enchantment(), to > Pricing.normalMax(ench))) {
            return reject(Rejection.SETTINGS_CHANGED);
        }
        Rules.Quote quote = quote(ench, on, to);
        int shared = fromTable(quote);
        BuyPayload.Payment shown = ask.payment();
        if (shown.fromTable() < 0) {
            return false;
        }
        // Prices are fixed for this menu. Only a mode change or withdrawal can raise the buyer's share.
        if (!quote.free() && (shown.free() || shared < shown.fromTable())) {
            return reject(Rejection.PAYMENT_CHANGED);
        }
        if (!quote.affordable()) {
            return reject(Rejection.BALANCE);
        }
        // The item can mutate its argument or return a different item. Only commit a valid result.
        List<EnchantmentInstance> enchantments = List.of(new EnchantmentInstance(ench, to));
        ItemStack out = stack.getItem().applyEnchantments(stack.copy(), enchantments);
        if (!validOutput(player, stack, out, ench, to, policy)) {
            return reject(Rejection.ITEM_REFUSED);
        }
        if (!quote.free()) {
            if (quote.points() != 0 && !Experience.take(player, quote.points())) {
                return reject(Rejection.BALANCE);
            }
            if (shared > 0) {
                payment.removeItem(0, shared);
            }
            Rules.takeDiamonds(player, quote.diamonds() - shared);
        }
        input.setItem(0, out);
        CommonHooks.onPlayerEnchantItem(player, out, enchantments);
        player.awardStat(Stats.ENCHANT_ITEM);
        Mc.enchantedItem(player, out, to - on);
        level.playSound(null, table.getBlockPos(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1, level.getRandom().nextFloat() * 0.1F + 0.9F);
        return true;
    }

    private boolean validOutput(ServerPlayer player, ItemStack input, @Nullable ItemStack output,
                                Holder<Enchantment> purchased, int to, ServerConfig.Policy policy) {
        if (output == null || output.getCount() != 1) {
            return false;
        }
        ItemEnchantments before = EnchantmentHelper.getEnchantmentsForCrafting(input);
        ItemEnchantments after = EnchantmentHelper.getEnchantmentsForCrafting(output);
        if (after.getLevel(purchased) != to) {
            return false;
        }
        for (var existing : before.keySet()) {
            if (!existing.equals(purchased) && after.getLevel(existing) != before.getLevel(existing)) {
                return false;
            }
        }
        // A conversion can activate stored book enchantments or add others through an item hook.
        // Leave unrelated pre-existing pairs alone, but never introduce a new conflict.
        for (var applied : after.keySet()) {
            if (!applied.equals(purchased)) {
                if (before.getLevel(applied) > 0) {
                    continue;
                }
                // A grant for this additional enchantment may have expired since the menu opened.
                int added = after.getLevel(applied);
                if (added > maxLevel(applied)
                        || added > ApothicLevels.current(applied, policy.useApothicEnchantingLimits())
                        || !TableAccess.allows(player, policy.access(), Rules.id(applied), added > Pricing.normalMax(applied))) {
                    return false;
                }
            }
            if (Rules.conflict(output, applied) != null) {
                return false;
            }
        }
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

    /** Close on death so private items follow the inventory rule in effect at the body. */
    @Override
    public boolean stillValid(Player who) {
        // The client has no table reference and defers to the server.
        return table == null || (who == owner && who instanceof ServerPlayer p
            && !p.isDeadOrDying() && p.level() == level && !table.isRemoved()
            && level.getBlockEntity(table.getBlockPos()) == table && Mc.inReach(p, table.getBlockPos())
            && ClaimAccess.mayUse(p, table.getBlockPos()));
    }

    @Override
    public void removed(Player who) {
        if (who instanceof ServerPlayer p) {
            giveBack(p, input.removeItemNoUpdate(0));
            ItemStack carried = getCarried();
            setCarried(ItemStack.EMPTY);
            giveBack(p, carried);
            // Returned items can merge into the offhand, even back to its pre-open count.
            syncOffhand();
            // A click predicted just before access was lost can leave a client-only stack.
            // Vanilla drops that click and only compares later changes against server history.
            if (p.isAlive() && !p.hasDisconnected() && !stillValid(p)) {
                p.inventoryMenu.sendAllDataToRemote();
            }
        }
        super.removed(who);
    }

    /** Follow the player's death rules, dropping any inventory overflow at their feet. */
    public static void giveBack(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        // Immediate respawn can remove the old player before the next menu tick. Its inventory
        // is still copied to the replacement player when keepInventory is enabled.
        Entity.RemovalReason reason = player.getRemovalReason();
        boolean died = player.isDeadOrDying() || reason == Entity.RemovalReason.KILLED;
        boolean keep = died ? Mc.keepsInventoryOnDeath(player)
            : !player.isRemoved() || reason == Entity.RemovalReason.CHANGED_DIMENSION;
        // Vanilla's vanishing check only visits inventory slots, so apply it to both private stacks here.
        if (died && !keep && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
            return;
        }
        Inventory inventory = player.getInventory();
        // Creative add() discards overflow, so give it only as much as the chosen slot can hold.
        while (!stack.isEmpty() && keep) {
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
        if (!stack.isEmpty() && keep) {
            MenuOverflow.drop(player, stack);
        } else if (!stack.isEmpty()) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack);
        }
    }

    // ---------------------------------------------------------------- slots

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        if (!stillValid(who)) {
            return ItemStack.EMPTY;
        }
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
            if (!Rules.acceptsInput(level, stack)) {
                return false;
            }
            if (!hasItem() || stack.getCount() <= getMaxStackSize(stack) || !owner.hasInfiniteMaterials()) {
                return true;
            }
            // A hotkey swap splits one off the stack, then Creative inventory.add discards any overflow.
            // The split itself makes room if the old input can stack with the remainder.
            Inventory inventory = owner.getInventory();
            return inventory.getFreeSlot() >= 0 || inventory.getSlotWithRemainingSpace(getItem()) >= 0
                || (stack.isStackable() && stack.getCount() <= inventory.getMaxStackSize(stack)
                    && ItemStack.isSameItemSameComponents(stack, getItem()));
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
