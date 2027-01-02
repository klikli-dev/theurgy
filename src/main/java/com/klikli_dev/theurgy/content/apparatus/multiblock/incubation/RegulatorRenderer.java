// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.render.BrassPipeRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared renderer for the incubation multiblock's pipe-mounted principle controls. Reuses
 * {@link BrassPipeRenderer} for the hub and arms, renders the control model (with the sulfur regulator's dial pointer
 * and corner pip lights where present), and draws the selected principle's item icon on the icon panel/frame.
 */
public abstract class RegulatorRenderer<T extends RegulatorBlockEntity<?>>
        extends ApparatusGeoBlockRenderer<T> {

    /** Maximum number of dial pips (only the sulfur regulator model has them, four positions). */
    private static final int MAX_PIPS = 4;

    private static final DataTicket<Integer> SELECTED_PIP = DataTicket.create("theurgy_regulator_selected_pip", Integer.class);
    private static final DataTicket<Float> DIAL_ANGLE = DataTicket.create("theurgy_regulator_dial_angle", Float.class);

    private final ItemModelResolver itemModelResolver;
    private final PrincipleIconRenderer.Placement iconPlacement;

    protected RegulatorRenderer(BlockEntityRendererProvider.Context context, ApparatusGeoModel<T> model,
                                boolean hasActiveGlowmask, PrincipleIconRenderer.Placement iconPlacement) {
        super(context, model, T::shouldUseActiveTexture, hasActiveGlowmask, false, false);
        this.itemModelResolver = context.itemModelResolver();
        this.iconPlacement = iconPlacement;
    }

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        return super.getRenderBoundingBox(blockEntity).minmax(new AABB(blockEntity.getBlockPos()).inflate(BrassPipeRenderer.MAX_INSET));
    }

    @Override
    public RenderState createRenderState() {
        return new RegulatorRenderState();
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SELECTED_PIP, animatable.getSelectedPip());
        renderState.addGeckolibData(DIAL_ANGLE, animatable.getInterpolatedDialAngleRadians(partialTick));
    }

    @Override
    public void extractRenderState(T blockEntity, RenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof RegulatorRenderState regState) {
            Level level = blockEntity.getLevel();
            if (level != null) {
                BrassPipeRenderer.extractPipeBoxes(level, blockEntity.getBlockPos(), blockEntity.getBlockState(), regState.pipeBoxes);
            } else {
                regState.pipeBoxes.clear();
            }

            regState.facing = blockEntity.getBlockState().hasProperty(RegulatorBlock.FACING)
                    ? blockEntity.getBlockState().getValue(RegulatorBlock.FACING)
                    : Direction.NORTH;
            regState.hasIcon = PrincipleIconRenderer.extract(
                    this.itemModelResolver,
                    regState.iconState,
                    blockEntity.getTypeItem(),
                    level,
                    (int) blockEntity.getBlockPos().asLong()
            );
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        int selectedPip = renderPassInfo.renderState().getOrDefaultGeckolibData(SELECTED_PIP, -1);

        for (int i = 1; i <= MAX_PIPS; i++) {
            final boolean hide = selectedPip <= 0 || i != selectedPip;
            snapshots.ifPresent("pip_" + i, bone -> bone.skipRender(hide));
        }
        float angle = renderPassInfo.renderState().getOrDefaultGeckolibData(DIAL_ANGLE, 0.0F);
        snapshots.ifPresent("dial", bone -> bone.setRotZ(angle));
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        if (state instanceof RegulatorRenderState regState) {
            BrassPipeRenderer.submitPipeBoxes(regState.pipeBoxes, poseStack, submitNodeCollector, state.lightCoords, state.breakProgress);
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state instanceof RegulatorRenderState regState) {
            PrincipleIconRenderer.submit(
                    regState.iconState,
                    regState.hasIcon,
                    false,
                    regState.facing,
                    this.iconPlacement,
                    state.lightCoords,
                    poseStack,
                    submitNodeCollector
            );
        }
    }

    public static class RegulatorRenderState extends RenderState {
        public final List<BrassPipeRenderer.QuadBox> pipeBoxes = new ArrayList<>();
        public final ItemStackRenderState iconState = new ItemStackRenderState();
        public boolean hasIcon = false;
        public Direction facing = Direction.NORTH;
    }
}
