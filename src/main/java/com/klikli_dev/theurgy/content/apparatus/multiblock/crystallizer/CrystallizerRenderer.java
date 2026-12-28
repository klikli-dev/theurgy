// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders the crystallizer apparatus block, progressively revealing crystal chunks as crystallization advances.
 * In a reformation network it also shows the selected target sulfur aspect as a small floating icon on top.
 */
public class CrystallizerRenderer extends ApparatusGeoBlockRenderer<CrystallizerBlockEntity> {

    private static final DataTicket<Integer> CRYSTAL_STAGE = DataTicket.create("theurgy_crystallizer_stage", Integer.class);

    private final ItemModelResolver itemModelResolver;

    public CrystallizerRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.staticModel("crystallizer"), be -> false, false, false, false);
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public RenderState createRenderState() {
        return new CrystallizerRenderState();
    }

    @Override
    public void addRenderData(CrystallizerBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(CRYSTAL_STAGE, animatable.getCrystalStage());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        int stage = renderPassInfo.renderState().getOrDefaultGeckolibData(CRYSTAL_STAGE, 0);
        for (int i = 1; i <= CrystallizerBlockEntity.MAX_CRYSTAL_STAGES; i++) {
            if (i > stage) {
                snapshots.ifPresent("crystal_chunk_" + i, bone -> bone.skipRender(true));
            }
        }
    }

    @Override
    public void extractRenderState(CrystallizerBlockEntity blockEntity, RenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof CrystallizerRenderState crystallizerState) {
            SulfurAspect target = blockEntity.getTargetAspect();
            crystallizerState.hasIcon = target != null;
            crystallizerState.spinDegrees = blockEntity.getLevel() != null
                    ? ((blockEntity.getLevel().getGameTime() + partialTick) * 1.5F) % 360.0F
                    : 0.0F;
            if (target != null) {
                this.itemModelResolver.updateForTopItem(
                        crystallizerState.iconState,
                        new ItemStack(PrincipleLookup.itemFor(target)),
                        ItemDisplayContext.FIXED,
                        blockEntity.getLevel(),
                        null,
                        (int) blockEntity.getBlockPos().asLong()
                );
            } else {
                crystallizerState.iconState.clear();
            }
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state instanceof CrystallizerRenderState crystallizerState && crystallizerState.hasIcon && !crystallizerState.iconState.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 1.15F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(crystallizerState.spinDegrees));
            poseStack.scale(0.25F, 0.25F, 0.25F);
            crystallizerState.iconState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    public static class CrystallizerRenderState extends RenderState {
        public final ItemStackRenderState iconState = new ItemStackRenderState();
        public boolean hasIcon = false;
        public float spinDegrees = 0.0F;
    }
}
