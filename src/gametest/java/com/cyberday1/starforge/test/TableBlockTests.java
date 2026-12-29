package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.test.GameTestSupport.AT;
import static com.cyberday1.starforge.test.GameTestSupport.clearWorld;
import static com.cyberday1.starforge.test.GameTestSupport.eq;
import static com.cyberday1.starforge.test.GameTestSupport.ground;
import static com.cyberday1.starforge.test.GameTestSupport.place;
import static com.cyberday1.starforge.test.GameTestSupport.savedTable;
import static com.cyberday1.starforge.test.GameTestSupport.stand;
import static com.cyberday1.starforge.test.GameTestSupport.tool;
import static com.cyberday1.starforge.test.GameTestSupport.withPlayer;
import static com.cyberday1.starforge.test.GameTestSupport.world;
import static com.cyberday1.starforge.test.GameTestSupport.worldItems;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.common.StarMotion;
import com.cyberday1.starforge.common.StarSetting;
import com.cyberday1.starforge.common.TableBlockEntity;
import com.cyberday1.starforge.common.Tuning;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.InsertableLinkedOpenCustomHashSet;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

final class TableBlockTests {
    private TableBlockTests() {}

    static void creativeTabs(GameTestHelper h) {
        var key = CreativeModeTabs.FUNCTIONAL_BLOCKS;
        var registry = h.getLevel().registryAccess();
        var tab = registry.lookupOrThrow(Registries.CREATIVE_MODE_TAB).get(key).orElseThrow().value();
        var parameters = new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(), true, registry);
        var mod = ModList.get().getModContainerById(Starforge.MOD_ID).orElseThrow();
        // Each list can independently contain neither item, the anchor, our table, or both.
        for (int parentMask = 0; parentMask < 4; parentMask++) {
            for (int searchMask = 0; searchMask < 4; searchMask++) {
                var parent = tabEntries(parentMask);
                var search = tabEntries(searchMask);
                var event = new BuildCreativeModeTabContentsEvent(tab, key, parameters, parent, search);
                mod.acceptEvent(event);
                checkTab(h, parent, parentMask);
                checkTab(h, search, searchMask);
            }
        }
        h.succeed();
    }

    private static InsertableLinkedOpenCustomHashSet<ItemStack> tabEntries(int mask) {
        var entries = new InsertableLinkedOpenCustomHashSet<ItemStack>(ItemStackLinkedSet.TYPE_AND_TAG);
        if ((mask & 1) != 0) {
            entries.add(new ItemStack(Items.ENCHANTING_TABLE));
        }
        entries.add(new ItemStack(Items.ANVIL));
        if ((mask & 2) != 0) {
            entries.add(new ItemStack(Starforge.item.get()));
        }
        return entries;
    }

    private static void checkTab(GameTestHelper h, InsertableLinkedOpenCustomHashSet<ItemStack> entries, int mask) {
        Item table = Starforge.item.get();
        List<Item> expected = switch (mask) {
            case 1 -> List.of(Items.ENCHANTING_TABLE, table, Items.ANVIL);
            case 3 -> List.of(Items.ENCHANTING_TABLE, Items.ANVIL, table);
            default -> List.of(Items.ANVIL, table);
        };
        eq(h, entries.stream().map(ItemStack::getItem).toList(), expected, "Creative list with mask " + mask);
    }

    static void registration(GameTestHelper h) {
        List<String> found = new ArrayList<>();
        BuiltInRegistries.REGISTRY.entrySet().forEach(r -> r.getValue().keySet().forEach(id -> {
            if (Starforge.MOD_ID.equals(id.getNamespace())) {
                found.add(com.cyberday1.starforge.adapter.Mc.id(r.getKey()) + "=" + id.getPath());
            }
        }));
        found.sort(null);
        eq(h, found, List.of("minecraft:block=enchanting_table", "minecraft:block_entity_type=enchanting_table", "minecraft:item=enchanting_table",
            "minecraft:menu=enchanting_table", "neoforge:attachment_types=menu_recovery"), "registered");
        h.assertTrue(Starforge.item.get().getBlock() == Starforge.block.get(), "item places another block");
        BlockState state = Starforge.block.get().defaultBlockState();
        h.assertTrue(state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE) && state.is(net.minecraft.tags.BlockTags.DRAGON_IMMUNE), "block tags");
        h.succeed();
    }

    static void recipe(GameTestHelper h) {
        Item[] grid = {Items.NETHER_STAR, Items.LAPIS_BLOCK, Items.NETHER_STAR, Items.NETHERITE_INGOT, Items.ENCHANTING_TABLE,
            Items.NETHERITE_INGOT, Items.DIAMOND_BLOCK, Items.DRAGON_HEAD, Items.DIAMOND_BLOCK};
        List<ItemStack> items = new ArrayList<>();
        for (Item i : grid) {
            items.add(new ItemStack(i));
        }
        CraftingInput in = CraftingInput.of(3, 3, items);
        ItemStack out = h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
            //? if >=26 {
            /*.map(r -> r.value().assemble(in)).orElse(ItemStack.EMPTY);
            *///?} else {
            .map(r -> r.value().assemble(in, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
            //?}
        h.assertTrue(out.is(Starforge.item.get()) && out.getCount() == 1, "crafted " + out);
        h.succeed();
    }

    static void shape(GameTestHelper h) {
        h.setBlock(AT, Starforge.block.get());
        BlockPos pos = h.absolutePos(AT);
        var shape = h.getLevel().getBlockState(pos).getCollisionShape(h.getLevel(), pos);
        eq(h, shape.max(Direction.Axis.Y, 0.5, 0.5), 0.75, "height in the middle");
        eq(h, shape.max(Direction.Axis.Y, 0.05, 0.05), 1.0, "height at a post");
        eq(h, shape.bounds(), new net.minecraft.world.phys.AABB(0, 0, 0, 1, 1, 1), "bounds");
        h.succeed();
    }

    /** Drops itself once, whatever breaks it. */
    static void mining(GameTestHelper h) {
        withPlayer(h, p -> {
            for (ItemStack tool : List.of(ItemStack.EMPTY, new ItemStack(Items.WOODEN_SHOVEL), new ItemStack(Items.IRON_PICKAXE),
                tool(h, Items.IRON_PICKAXE, Enchantments.SILK_TOUCH, 1), tool(h, Items.IRON_PICKAXE, Enchantments.FORTUNE, 3))) {
                place(h, p);
                p.setItemInHand(InteractionHand.MAIN_HAND, tool);
                h.assertTrue(p.gameMode.destroyBlock(h.absolutePos(AT)), "not broken with " + tool);
                eq(h, world(h, Starforge.item.get()) + "/" + worldItems(h), "1/1", "mined with " + tool);
                clearWorld(h);
            }
            h.assertTrue(new ItemStack(Starforge.item.get()).getComponentsPatch().isEmpty(), "plain item carries components");
        });
    }

    static void explosions(GameTestHelper h) {
        h.setBlock(AT, Starforge.block.get());
        BlockPos pos = h.absolutePos(AT);
        BlockState state = h.getLevel().getBlockState(pos);
        Vec3 at = Vec3.atCenterOf(pos).add(0, 0.8, 0);
        h.getLevel().explode(null, at.x, at.y, at.z, 6, Level.ExplosionInteraction.TNT);
        h.assertTrue(h.getLevel().getBlockState(pos).is(Starforge.block.get()), "TNT broke it");
        // One strong enough still leaves the item.
        for (int i = 0; i < 50; i++) {
            List<ItemStack> drops = state.getDrops(new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, at)
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY).withParameter(LootContextParams.EXPLOSION_RADIUS, 50F));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(Starforge.item.get()) && drops.get(0).getCount() == 1, "exploded into " + drops);
        }
        h.succeed();
    }

    static void customName(GameTestHelper h) {
        withPlayer(h, p -> {
            stand(h, p);
            h.setBlock(AT.below(), Blocks.STONE);
            ItemStack named = new ItemStack(Starforge.item.get());
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Old Faithful"));
            p.setItemInHand(InteractionHand.MAIN_HAND, named);
            BlockPos below = h.absolutePos(AT.below());
            p.gameMode.useItemOn(p, h.getLevel(), named, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atBottomCenterOf(below).add(0, 1, 0), Direction.UP, below, false));
            BlockPos pos = h.absolutePos(AT);
            h.assertTrue(h.getLevel().getBlockEntity(pos) instanceof TableBlockEntity, "not placed");
            // Through a save, as on a restart.
            eq(h, savedTable(h).getDisplayName().getString(), "Old Faithful", "name after a save");
            p.gameMode.destroyBlock(pos);
            eq(h, ground(h).stream().map(s -> s.getHoverName().getString()).toList(), List.of("Old Faithful"), "dropped");
            clearWorld(h);
        });
    }

    static void stars(GameTestHelper h) {
        // Smooth across ticks and across the wrap of every period, and spread evenly.
        for (long t : new long[] {0, 79, 199, 319, 1599, 123456789}) {
            for (int i = 0; i < Tuning.STARS; i++) {
                StarMotion.Pose a = StarMotion.at(t, 1, i);
                StarMotion.Pose b = StarMotion.at(t + 1, 0, i);
                h.assertTrue(turnApart(a.orbit(), b.orbit()) < 1e-4 && turnApart(a.spin(), b.spin()) < 1e-4 && Math.abs(a.y() - b.y()) < 1e-4, "jump at " + t);
                h.assertTrue(b.y() > 1.2 && b.y() < 1.4, "height " + b.y());
                // The two rotations composed by the renderer must preserve each star's phase and spin period.
                double expected = 2 * Math.PI * ((t + 1) % Tuning.STAR_SPIN / (double) Tuning.STAR_SPIN + (double) i / Tuning.STARS);
                h.assertTrue(turnApart(b.orbit() + b.localSpin(), expected) < 1e-4, "world spin of star " + i + " at " + (t + 1));
            }
            eq(h, Math.round(turnApart(StarMotion.at(t, 0, 0).orbit(), StarMotion.at(t, 0, 1).orbit()) * 1000), 2094L, "gap between stars");
        }
        h.setBlock(AT, Starforge.block.get());
        BlockPos pos = h.absolutePos(AT);
        for (Block open : List.of(Blocks.AIR, Blocks.TORCH, Blocks.SHORT_GRASS)) {
            room(h, pos, open, true);
        }
        for (Block shut : List.of(Blocks.STONE, Blocks.GLASS, Blocks.STONE_SLAB)) {
            room(h, pos, shut, false);
        }
        h.succeed();
    }

    private static void room(GameTestHelper h, BlockPos pos, Block above, boolean want) {
        h.getLevel().setBlock(pos.above(), above.defaultBlockState(), 2 | 16);
        eq(h, StarMotion.hasRoom(h.getLevel(), pos), want, "room under " + above);
    }

    private static double turnApart(double a, double b) {
        double d = Math.abs(a - b) % (2 * Math.PI);
        return Math.min(d, 2 * Math.PI - d);
    }

    static void starSetting(GameTestHelper h) {
        for (String on : List.of("", "table_stars=true", "table_stars=junk", "nonsense", "#table_stars=false", "other=false")) {
            h.assertTrue(StarSetting.parse(on), on);
        }
        for (String off : List.of("table_stars=false", " Table_Stars : OFF ", "table_stars=true\ntable_stars=no")) {
            h.assertTrue(!StarSetting.parse(off), off);
        }
        try {
            java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("starforge");
            StarSetting.load(dir);
            h.assertTrue(StarSetting.on() && java.nio.file.Files.exists(dir.resolve(StarSetting.FILE)), "default file");
            java.nio.file.Files.writeString(dir.resolve(StarSetting.FILE), "table_stars=false");
            StarSetting.load(dir);
            h.assertTrue(!StarSetting.on(), "edited file ignored");
            java.nio.file.Files.delete(dir.resolve(StarSetting.FILE));
            StarSetting.load(dir);
            java.nio.file.Files.delete(dir.resolve(StarSetting.FILE));
            java.nio.file.Files.delete(dir);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        h.succeed();
    }
}
