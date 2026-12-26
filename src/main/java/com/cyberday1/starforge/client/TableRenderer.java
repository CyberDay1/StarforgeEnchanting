package com.cyberday1.starforge.client;

import com.cyberday1.starforge.common.StarMotion;
import com.cyberday1.starforge.common.StarSetting;
import com.cyberday1.starforge.common.TableBlockEntity;
import com.cyberday1.starforge.common.Tuning;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
//? if >=26 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
*///?} else {
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
//?}

/** The nether stars circling above the table. The table itself is a plain block model. */
//? if >=26 {
/*public final class TableRenderer implements BlockEntityRenderer<TableBlockEntity, TableRenderer.State> {
*///?} else {
public final class TableRenderer implements BlockEntityRenderer<TableBlockEntity> {
//?}
    private ItemStack star = ItemStack.EMPTY;

    /** Renderers can be constructed before item components are bound. Wait for a visible table. */
    private ItemStack star() {
        if (star.isEmpty()) {
            star = new ItemStack(Items.NETHER_STAR);
        }
        return star;
    }

    @Override
    public int getViewDistance() {
        return Tuning.STAR_RANGE;
    }

    /** NeoForge culls by this: the stars are above the block itself. */
    @Override
    public AABB getRenderBoundingBox(TableBlockEntity table) {
        return new AABB(table.getBlockPos()).expandTowards(0, 1, 0);
    }

    private static boolean shown(TableBlockEntity table) {
        return StarSetting.on() && table.getLevel() != null && StarMotion.hasRoom(table.getLevel(), table.getBlockPos());
    }

    private static void turn(PoseStack pose, float angle) {
        //? if >=26.3 {
        /*pose.rotate(Axis.YP, angle);
        *///?} else {
        pose.mulPose(Axis.YP.rotation(angle));
        //?}
    }

    private static void positionStar(PoseStack pose, StarMotion.Pose motion) {
        pose.translate(0.5F, motion.y(), 0.5F);
        turn(pose, motion.orbit());
        pose.translate(0, 0, (float) Tuning.STAR_RADIUS);
        turn(pose, motion.localSpin());
        float size = (float) Tuning.STAR_SIZE;
        pose.scale(size, size, size);
    }

    // LightCoordsUtil has it from 26.2.
    //? if >=26.2 {
    /*private static int lightAt(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
    }
    *///?} else if >=26 {
    /*private static int lightAt(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.client.renderer.LevelRenderer.getLightCoords(level, pos);
    }
    *///?}

    //? if >=26 {
    /*private final ItemModelResolver items;

    public TableRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState star = new ItemStackRenderState();
        boolean shown;
        long time;
        float partial;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TableBlockEntity table, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(table, state, partial, camera, cracks);
        state.shown = shown(table);
        if (!state.shown) {
            return;
        }
        state.time = table.getLevel().getGameTime();
        state.partial = partial;
        // Lit like the block above, which is where they are.
        state.lightCoords = lightAt(table.getLevel(), table.getBlockPos().above());
        items.updateForTopItem(state.star, star(), ItemDisplayContext.NONE, table.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (!state.shown) {
            return;
        }
        for (int i = 0; i < Tuning.STARS; i++) {
            StarMotion.Pose p = StarMotion.at(state.time, state.partial, i);
            pose.pushPose();
            positionStar(pose, p);
            state.star.submit(pose, out, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
    *///?} else {
    private final ItemRenderer items;

    public TableRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(TableBlockEntity table, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!shown(table)) {
            return;
        }
        ItemStack star = star();
        // Lit like the block above, which is where they are.
        int lightAbove = LevelRenderer.getLightColor(table.getLevel(), table.getBlockPos().above());
        for (int i = 0; i < Tuning.STARS; i++) {
            StarMotion.Pose p = StarMotion.at(table.getLevel().getGameTime(), partial, i);
            pose.pushPose();
            positionStar(pose, p);
            items.renderStatic(star, ItemDisplayContext.NONE, lightAbove, OverlayTexture.NO_OVERLAY, pose, buffers, table.getLevel(), 0);
            pose.popPose();
        }
    }
    //?}
}
