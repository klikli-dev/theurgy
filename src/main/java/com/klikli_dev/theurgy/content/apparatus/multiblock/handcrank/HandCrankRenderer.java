// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Renders the wind-up hand crank with procedural counterweight height and handle rotation.
 */
public class HandCrankRenderer extends ApparatusGeoBlockRenderer<HandCrankBlockEntity> {

    private static final DataTicket<Float> WIND_FRACTION = DataTicket.create("theurgy_hand_crank_wind", Float.class);

    /** Vertical travel of the counterweight bone from 0% to 100% wind, in model pixels. */
    private static final float WEIGHT_TRAVEL_PX = 2.8F;
    /** Base rope length in model pixels (y=3.7 to y=6.8). */
    private static final float ROPE_BASE_LEN = 3.1F;

    public static void clearStateCache() {
        PulleyRenderer.clearAngleCache();
    }

    public HandCrankRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.staticModel("hand_crank"), be -> false, false, false, false);
    }

    @Override
    public void addRenderData(HandCrankBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(WIND_FRACTION, animatable.getWindFraction());
    }

    @Override
    public void preRenderPass(RenderPassInfo<RenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.preRenderPass(renderPassInfo, renderTasks);
        float wind = renderPassInfo.renderState().getOrDefaultGeckolibData(WIND_FRACTION, 0.0F);
        BlockPos pos = renderPassInfo.renderState().blockPos;

        float angle = 0.0F;
        Level level = Minecraft.getInstance().level;
        if (pos != null && level != null) {
            angle = PulleyRenderer.crankAngle(level, pos, renderPassInfo.renderState().partialTick);
        }

        final float finalAngle = angle;
        final float lift = wind * WEIGHT_TRAVEL_PX;
        final float ropeScale = Math.max(0.1F, (ROPE_BASE_LEN - lift) / ROPE_BASE_LEN);

        renderPassInfo.addBoneUpdater((info, snapshots) -> updateBones(snapshots, finalAngle, lift, ropeScale));
    }

    private static void updateBones(BoneSnapshots snapshots, float angle, float lift, float ropeScale) {
        snapshots.ifPresent("crank", bone -> bone.setRotZ(angle));
        snapshots.ifPresent("weight", bone -> bone.setTranslateY(lift));
        snapshots.ifPresent("rope", bone -> bone.setScaleY(ropeScale));
    }
}
