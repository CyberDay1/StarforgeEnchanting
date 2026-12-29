package com.cyberday1.starforge.test.neoforge;

//? if >=1.21.5 {
/*import com.cyberday1.starforge.test.neoforge.registry.NeoForgeGameTests;
*///?} else {
import com.cyberday1.starforge.test.neoforge.legacy.NeoForgeGameTests;
//?}
import com.cyberday1.starforge.test.StarforgeTests;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Dev-only test mod (gametest source set). */
@Mod("starforge_enchanting_test")
public final class StarforgeTestMod {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("starforge_enchanting_test");
    // Only the second fixture is in #minecraft:enchantable/mining. Both override the tag's answer.
    public static final DeferredItem<Item> OPT_IN = ITEMS.registerItem("opt_in", props -> new Item(props) {
        @Override
        public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
            return enchantment.is(Enchantments.EFFICIENCY);
        }
    });
    public static final DeferredItem<Item> OPT_OUT = ITEMS.registerItem("opt_out", props -> new Item(props) {
        @Override
        public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
            return false;
        }
    });
    public static final DeferredItem<Item> FRESH = ITEMS.registerItem("fresh", props -> new Item(props) {
        @Override
        public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
            return enchantment.is(Enchantments.EFFICIENCY);
        }

        @Override
        public ItemStack applyEnchantments(ItemStack stack, List<EnchantmentInstance> enchantments) {
            return super.applyEnchantments(new ItemStack(Items.DIAMOND_PICKAXE), enchantments);
        }
    });
    public static final DeferredItem<Item> HOOK = ITEMS.registerItem("hook", props -> new Item(props) {
        @Override
        public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
            return enchantment.is(Enchantments.EFFICIENCY);
        }

        @Override
        public ItemStack applyEnchantments(ItemStack stack, List<EnchantmentInstance> enchantments) {
            // Mutate the argument even on refusal to check that the live input stays untouched.
            super.applyEnchantments(stack, enchantments);
            //? if >=26 {
            /*var efficiency = enchantments.getFirst().enchantment();
            *///?} else {
            var efficiency = enchantments.getFirst().enchantment;
            //?}
            return switch (stack.getEnchantments().getLevel(efficiency)) {
                case 2 -> ItemStack.EMPTY;
                case 3 -> {
                    stack.enchant(efficiency, 4);
                    yield stack;
                }
                case 4 -> stack.copyWithCount(2);
                default -> stack.transmuteCopy(Items.DIAMOND_PICKAXE);
            };
        }
    });

    public StarforgeTestMod(IEventBus modBus) {
        ITEMS.register(modBus);
        StarforgeTests.register();
        NeoForgeGameTests.register(modBus);
    }
}
