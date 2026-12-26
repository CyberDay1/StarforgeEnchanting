package com.cyberday1.starforge.test.neoforge;

//? if >=1.21.5 {
/*import com.cyberday1.starforge.test.neoforge.registry.NeoForgeGameTests;
*///?} else {
import com.cyberday1.starforge.test.neoforge.legacy.NeoForgeGameTests;
//?}
import com.cyberday1.starforge.test.StarforgeTests;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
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

    public StarforgeTestMod(IEventBus modBus) {
        ITEMS.register(modBus);
        StarforgeTests.register(ModList.get().isLoaded("neoveinminer"));
        NeoForgeGameTests.register(modBus);
    }
}
