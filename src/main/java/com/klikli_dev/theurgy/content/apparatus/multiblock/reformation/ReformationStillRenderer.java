// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.reformation;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusBoneTintLayer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renders the reformation still with its active texture and glowmask, the tinted and fill-scaled {@code liquid} bone,
 * the six wheel segments ({@code aspect_1}..{@code aspect_6}) tinted in their sulfur aspect colours with source and
 * target highlighted, and the glass overlay from {@code reformation_still_glass.png}.
 */
public class ReformationStillRenderer extends ApparatusGeoBlockRenderer<ReformationStillBlockEntity> {

    private static final DataTicket<Float> LIQUID_FILL = DataTicket.create("theurgy_reformation_liquid_fill", Float.class);
    private static final DataTicket<Integer> LIQUID_COLOR = DataTicket.create("theurgy_reformation_liquid_color", Integer.class);
    private static final DataTicket<Integer> SOURCE_ASPECT = DataTicket.create("theurgy_reformation_source_aspect", Integer.class);
    private static final DataTicket<Integer> TARGET_ASPECT = DataTicket.create("theurgy_reformation_target_aspect", Integer.class);
    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/reformation_still_glass.png");

    private static final float DRAIN_TICKS = 6.0F;
    private static final float REFILL_TICKS = 6.0F;
    private static final float RESET_DROP_THRESHOLD = 0.15F;

    private static final Map<ReformationStillBlockEntity, LiquidVisualState> LIQUID_STATES = new WeakHashMap<>();

    public static void clearVisualCache() {
        LIQUID_STATES.clear();
    }

    public ReformationStillRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.activeTexture("reformation_still", "reformation_still_active"),
                be -> be.getBlockState().hasProperty(ReformationStillBlock.ACTIVE) && be.getBlockState().getValue(ReformationStillBlock.ACTIVE),
                true, false, false);
        this.withRenderLayer(new ApparatusBoneTintLayer<>(this, "liquid", LIQUID_FILL, LIQUID_COLOR));
        this.withRenderLayer(new AspectWheelTintLayer(this));
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }

    @Override
    public void addRenderData(ReformationStillBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        Level level = animatable.getLevel();
        double now = level != null ? level.getGameTime() + partialTick : 0.0;
        float targetFill = animatable.getLiquidFill();
        int targetColor = animatable.getLiquidColor();

        LiquidVisualState visual = updateLiquidVisual(animatable, targetFill, targetColor, now);
        renderState.addGeckolibData(LIQUID_FILL, visual.displayFill);
        renderState.addGeckolibData(LIQUID_COLOR, visual.displayColor);
        renderState.addGeckolibData(SOURCE_ASPECT, animatable.getSourceAspectOrdinal());
        renderState.addGeckolibData(TARGET_ASPECT, animatable.getTargetAspectOrdinal());
    }

    private static LiquidVisualState updateLiquidVisual(ReformationStillBlockEntity animatable, float targetFill, int targetColor, double now) {
        LiquidVisualState state = LIQUID_STATES.get(animatable);
        if (state == null) {
            state = new LiquidVisualState(targetFill, targetColor, targetFill, now, false);
            if (targetFill > 0.001F) {
                LIQUID_STATES.put(animatable, state);
            }
            return state;
        }

        float dt = (float) Mth.clamp(now - state.lastTime, 0.0, 2.0);
        state.lastTime = now;

        if (!state.draining && state.displayFill > 0.001F
                && (targetFill <= 0.001F || targetFill < state.lastTargetFill - RESET_DROP_THRESHOLD)) {
            state.draining = true;
        }
        state.lastTargetFill = targetFill;

        if (state.draining) {
            state.displayFill = Math.max(0.0F, state.displayFill - dt / DRAIN_TICKS);
            if (state.displayFill <= 0.001F) {
                state.displayFill = 0.0F;
                state.draining = false;
                if (targetFill > 0.001F) {
                    state.displayColor = targetColor;
                }
            }
        } else if (targetFill > 0.001F) {
            state.displayColor = targetColor;
            state.displayFill = moveTowards(state.displayFill, targetFill, dt / REFILL_TICKS);
        } else {
            state.displayFill = 0.0F;
        }

        if (state.displayFill <= 0.001F && targetFill <= 0.001F && !state.draining) {
            LIQUID_STATES.remove(animatable);
        }
        return state;
    }

    private static float moveTowards(float current, float target, float maxDelta) {
        if (current < target) {
            return Math.min(target, current + maxDelta);
        }
        return Math.max(target, current - maxDelta);
    }

    private static final class LiquidVisualState {
        float displayFill;
        int displayColor;
        float lastTargetFill;
        double lastTime;
        boolean draining;

        private LiquidVisualState(float displayFill, int displayColor, float lastTargetFill, double lastTime, boolean draining) {
            this.displayFill = displayFill;
            this.displayColor = displayColor;
            this.lastTargetFill = lastTargetFill;
            this.lastTime = lastTime;
            this.draining = draining;
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // Hide liquid and wheel segments from the untinted main pass; the tint layers draw them tinted.
        snapshots.ifPresent("liquid", bone -> bone.skipRender(true));
        for (int i = 1; i <= SulfurAspect.values().length; i++) {
            snapshots.ifPresent("aspect_" + i, bone -> bone.skipRender(true));
        }
    }

    private static final class AspectWheelTintLayer extends GeoRenderLayer<ReformationStillBlockEntity, Void, RenderState> {

        private AspectWheelTintLayer(GeoRenderer<ReformationStillBlockEntity, Void, RenderState> renderer) {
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
            int source = state.getOrDefaultGeckolibData(SOURCE_ASPECT, -1);
            int target = state.getOrDefaultGeckolibData(TARGET_ASPECT, -1);
            boolean hasHighlight = source >= 0 || target >= 0;

            List<GeoBone> bones = new ArrayList<>();
            for (int i = 1; i <= SulfurAspect.values().length; i++) {
                renderPassInfo.model().getBone("aspect_" + i).ifPresent(bones::add);
            }
            if (bones.isEmpty()) {
                return;
            }

            RenderType renderType = RenderTypes.entityCutout(this.getTextureResource(state));
            int packedLight = renderPassInfo.packedLight();
            int packedOverlay = renderPassInfo.packedOverlay();

            renderTasks.order(ApparatusBoneTintLayer.RENDER_ORDER).submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, vertexConsumer) -> {
                PoseStack poseStack = renderPassInfo.poseStack();
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> {
                    for (int index = 0; index < bones.size(); index++) {
                        GeoBone targetBone = bones.get(index);
                        SulfurAspect aspect = SulfurAspect.values()[index];
                        boolean highlighted = !hasHighlight || aspect.ordinal() == source || aspect.ordinal() == target;
                        int rgb = highlighted ? aspect.color() : dim(aspect.color());
                        int argb = 0xFF000000 | (rgb & 0xFFFFFF);

                        List<GeoBone> chain = new ArrayList<>();
                        for (GeoBone b = targetBone; b != null; b = b.parent()) {
                            chain.add(b);
                        }
                        Collections.reverse(chain);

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
                    }
                });
                poseStack.popPose();
            });
        }

        private static int dim(int rgb) {
            int r = (int) (((rgb >> 16) & 0xFF) * 0.35F);
            int g = (int) (((rgb >> 8) & 0xFF) * 0.35F);
            int b = (int) ((rgb & 0xFF) * 0.35F);
            return (r << 16) | (g << 8) | b;
        }
    }
}
