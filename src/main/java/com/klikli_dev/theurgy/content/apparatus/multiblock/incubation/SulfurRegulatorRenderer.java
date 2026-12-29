// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.render.BrassPipeRenderer;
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
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Renders the pipe-mounted sulfur regulator: reuses {@link BrassPipeRenderer} for its hub and arms,
 * renders the dial plate with its full rotating hand behind the small fixed sign, active pip, tinted
 * {@code aspect_ring} (or {@code aspect_ring_empty} when unset), and the selected sulfur's item icon on the sign.
 */
public class SulfurRegulatorRenderer extends ApparatusGeoBlockRenderer<SulfurRegulatorBlockEntity> {

    private static final DataTicket<Integer> DIAL = DataTicket.create("theurgy_sulfur_regulator_dial", Integer.class);
    private static final DataTicket<Float> DIAL_ANGLE = DataTicket.create("theurgy_sulfur_regulator_dial_angle", Float.class);
    private static final DataTicket<Boolean> HAS_ASPECT = DataTicket.create("theurgy_sulfur_regulator_has_aspect", Boolean.class);
    private static final DataTicket<Integer> TINT_COLOR = DataTicket.create("theurgy_sulfur_regulator_tint", Integer.class);

    /**
     * Placement on the fixed {@code sign} bone of {@code sulfur_regulator.geo.json}:
     * {@code dial} hand pivots at [0, 8, -6.7], fixed {@code sign} at [0, 8, -7] (front at block z=0.4 px),
     * and {@code aspect_ring}/{@code aspect_ring_empty} at [0, 8, -7.4].
     */
    private static final PrincipleIconRenderer.Placement ICON_PLACEMENT =
            new PrincipleIconRenderer.Placement(0.5F, 8.0F / 16.0F, 0.35F / 16.0F, 4.0F / 16.0F);

    private final ItemModelResolver itemModelResolver;

    public SulfurRegulatorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.activeTexture("sulfur_regulator", "sulfur_regulator_active"),
                be -> be.getDial() >= IncubationConstants.MIN_DIAL, true, false, false);
        this.itemModelResolver = context.itemModelResolver();
        this.withRenderLayer(new AspectRingTintLayer(this));
    }

    @Override
    public AABB getRenderBoundingBox(SulfurRegulatorBlockEntity blockEntity) {
        return super.getRenderBoundingBox(blockEntity).minmax(new AABB(blockEntity.getBlockPos()).inflate(BrassPipeRenderer.MAX_INSET));
    }

    @Override
    public RenderState createRenderState() {
        return new RegulatorRenderState();
    }

    @Override
    public void addRenderData(SulfurRegulatorBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(DIAL, animatable.getDial());
        renderState.addGeckolibData(DIAL_ANGLE, animatable.getInterpolatedDialAngleRadians(partialTick));
        renderState.addGeckolibData(HAS_ASPECT, animatable.getAspect() != null);
        renderState.addGeckolibData(TINT_COLOR, animatable.getTintColor());
    }

    @Override
    public void extractRenderState(SulfurRegulatorBlockEntity blockEntity, RenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof RegulatorRenderState regState) {
            Level level = blockEntity.getLevel();
            if (level != null) {
                BrassPipeRenderer.extractPipeBoxes(level, blockEntity.getBlockPos(), blockEntity.getBlockState(), regState.pipeBoxes);
            } else {
                regState.pipeBoxes.clear();
            }

            SulfurAspect aspect = blockEntity.getAspect();
            regState.facing = blockEntity.getBlockState().hasProperty(SulfurRegulatorBlock.FACING)
                    ? blockEntity.getBlockState().getValue(SulfurRegulatorBlock.FACING)
                    : Direction.NORTH;
            regState.hasIcon = PrincipleIconRenderer.extract(
                    this.itemModelResolver,
                    regState.iconState,
                    aspect != null ? PrincipleLookup.itemFor(aspect) : null,
                    level,
                    (int) blockEntity.getBlockPos().asLong()
            );
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        int dial = renderPassInfo.renderState().getOrDefaultGeckolibData(DIAL, IncubationConstants.MIN_DIAL);
        boolean hasAspect = renderPassInfo.renderState().getOrDefaultGeckolibData(HAS_ASPECT, false);

        // Aspect ring is always hidden in the untinted main pass; AspectRingTintLayer draws it tinted when set.
        snapshots.ifPresent("aspect_ring", bone -> bone.skipRender(true));
        snapshots.ifPresent("aspect_ring_empty", bone -> bone.skipRender(hasAspect));

        for (int i = IncubationConstants.MIN_DIAL; i <= IncubationConstants.MAX_DIAL; i++) {
            final boolean hide = i != dial;
            snapshots.ifPresent("pip_" + i, bone -> bone.skipRender(hide));
        }
        float angle = renderPassInfo.renderState().getOrDefaultGeckolibData(
                DIAL_ANGLE, SulfurRegulatorBlockEntity.dialAngleDegrees(dial) * (float) (Math.PI / 180.0));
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
                    ICON_PLACEMENT,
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

    private static final class AspectRingTintLayer extends GeoRenderLayer<SulfurRegulatorBlockEntity, Void, RenderState> {

        private AspectRingTintLayer(GeoRenderer<SulfurRegulatorBlockEntity, Void, RenderState> renderer) {
            super(renderer);
        }

        @Override
        protected Identifier getTextureResource(RenderState renderState) {
            return this.renderer.getTextureLocation(renderState);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<RenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender() || renderPassInfo.model().isMissingno()) {
                return;
            }
            RenderState state = renderPassInfo.renderState();
            if (!state.getOrDefaultGeckolibData(HAS_ASPECT, false)) {
                return;
            }
            GeoBone targetBone = renderPassInfo.model().getBone("aspect_ring").orElse(null);
            if (targetBone == null) {
                return;
            }

            int rgb = state.getOrDefaultGeckolibData(TINT_COLOR, 0xFFFFFF);
            int argb = 0xFF000000 | (rgb & 0xFFFFFF);
            RenderType renderType = RenderTypes.entityCutout(this.getTextureResource(state));
            int packedLight = renderPassInfo.packedLight();
            int packedOverlay = renderPassInfo.packedOverlay();

            List<GeoBone> chain = new ArrayList<>();
            for (GeoBone b = targetBone; b != null; b = b.parent()) {
                chain.add(b);
            }
            Collections.reverse(chain);

            renderTasks.order(PrincipleContentTintLayer.RENDER_ORDER).submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, vertexConsumer) -> {
                PoseStack poseStack = renderPassInfo.poseStack();
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> {
                    var snapshot = targetBone.frameSnapshot;
                    boolean wasHidden = snapshot != null && snapshot.isHidden();
                    if (snapshot != null) {
                        snapshot.skipRender(false);
                    }
                    for (GeoBone bone : chain) {
                        poseStack.pushPose();
                        RenderUtil.prepMatrixForBoneAndUpdateListeners(poseStack, bone, renderPassInfo);
                    }
                    targetBone.render(renderPassInfo, poseStack, vertexConsumer, packedLight, packedOverlay, argb);
                    for (int i = 0; i < chain.size(); i++) {
                        poseStack.popPose();
                    }
                    if (snapshot != null) {
                        snapshot.skipRender(wasHidden);
                    }
                });
                poseStack.popPose();
            });
        }
    }
}
