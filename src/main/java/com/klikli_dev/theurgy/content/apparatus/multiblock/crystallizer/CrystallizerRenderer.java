// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.PrincipleIconRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders the crystallizer apparatus block, progressively revealing crystal chunks as crystallization advances.
 * In a reformation network it also shows the selected target sulfur aspect as a flat icon on its front sign plate.
 */
public class CrystallizerRenderer extends ApparatusGeoBlockRenderer<CrystallizerBlockEntity> {

    private static final DataTicket<Integer> CRYSTAL_STAGE = DataTicket.create("theurgy_crystallizer_stage", Integer.class);

    /**
     * Placement recessed inside the 6x6 px icon_plate of crystallizer.geo.json (4x4 px backing, x 6..10, y 1..5, surface z 1.55).
     */
    private static final PrincipleIconRenderer.Placement ICON_PLACEMENT =
            new PrincipleIconRenderer.Placement(0.5F, 3.0F / 16.0F, 1.45F / 16.0F, 3.5F / 16.0F);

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
            crystallizerState.facing = blockEntity.getBlockState().hasProperty(CrystallizerBlock.FACING)
                    ? blockEntity.getBlockState().getValue(CrystallizerBlock.FACING)
                    : Direction.NORTH;
            crystallizerState.hasIcon = PrincipleIconRenderer.extract(
                    this.itemModelResolver,
                    crystallizerState.iconState,
                    target != null ? PrincipleLookup.itemFor(target) : null,
                    blockEntity.getLevel(),
                    (int) blockEntity.getBlockPos().asLong()
            );
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state instanceof CrystallizerRenderState crystallizerState) {
            PrincipleIconRenderer.submit(
                    crystallizerState.iconState,
                    crystallizerState.hasIcon,
                    false,
                    crystallizerState.facing,
                    ICON_PLACEMENT,
                    state.lightCoords,
                    poseStack,
                    submitNodeCollector
            );
        }
    }

    public static class CrystallizerRenderState extends RenderState {
        public final ItemStackRenderState iconState = new ItemStackRenderState();
        public boolean hasIcon = false;
        public Direction facing = Direction.NORTH;
    }
}
