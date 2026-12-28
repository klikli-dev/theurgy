// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders the glass chamber on top of the pedestal: the glass with its embryo growth stage, active glowmask,
 * and a small rotating preview of the matched recipe result floating inside the glass egg.
 * <p>
 * The embryo stage, preview and active state come from the pedestal below.
 */
public class IncubationChamberRenderer extends ApparatusGeoBlockRenderer<IncubationChamberBlockEntity> {

    private static final DataTicket<Integer> EMBRYO_STAGE = DataTicket.create("theurgy_incubation_embryo", Integer.class);
    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/incubation_chamber_glass.png");

    /**
     * Height of the preview item above the origin of the glass block, in blocks.
     */
    private static final float PREVIEW_HEIGHT = 6.0F / 16.0F;

    private final ItemModelResolver itemModelResolver;

    public IncubationChamberRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.activeTexture("incubation_chamber", "incubation_chamber_active"),
                IncubationChamberBlockEntity::isPedestalActive, true, false, false);
        this.itemModelResolver = context.itemModelResolver();
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }

    @Override
    public RenderState createRenderState() {
        return new ChamberRenderState();
    }

    @Override
    public void addRenderData(IncubationChamberBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        IncubationPedestalBlockEntity pedestal = animatable.getPedestal();
        renderState.addGeckolibData(EMBRYO_STAGE, pedestal != null ? pedestal.getSyncedEmbryoStage() : 0);
    }

    @Override
    public void extractRenderState(IncubationChamberBlockEntity blockEntity, RenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof ChamberRenderState chamberState) {
            IncubationPedestalBlockEntity pedestal = blockEntity.getPedestal();
            ItemStack preview = pedestal != null ? pedestal.getSyncedPreviewItem() : ItemStack.EMPTY;
            chamberState.hasPreview = !preview.isEmpty();
            chamberState.spinDegrees = blockEntity.getLevel() != null
                    ? ((blockEntity.getLevel().getGameTime() + partialTick) * 1.5F) % 360.0F
                    : 0.0F;
            if (chamberState.hasPreview) {
                this.itemModelResolver.updateForTopItem(
                        chamberState.previewState,
                        preview,
                        ItemDisplayContext.FIXED,
                        blockEntity.getLevel(),
                        null,
                        (int) blockEntity.getBlockPos().asLong()
                );
            } else {
                chamberState.previewState.clear();
            }
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        int stage = renderPassInfo.renderState().getOrDefaultGeckolibData(EMBRYO_STAGE, 0);
        for (int i = 1; i <= IncubationConstants.MAX_FILL_STAGE; i++) {
            final boolean hide = i != stage;
            snapshots.ifPresent("embryo_" + i, bone -> bone.skipRender(hide));
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state instanceof ChamberRenderState chamberState && chamberState.hasPreview && !chamberState.previewState.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, PREVIEW_HEIGHT, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(chamberState.spinDegrees));
            poseStack.scale(0.35F, 0.35F, 0.35F);
            chamberState.previewState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    public static class ChamberRenderState extends RenderState {
        public final ItemStackRenderState previewState = new ItemStackRenderState();
        public boolean hasPreview = false;
        public float spinDegrees = 0.0F;
    }
}
